import type { LangiumCoreServices, LangiumDocument } from 'langium';

import { isDefinitionModule } from '../generated/ast.js';
import type { KnownTypes } from '../interpreter/path-evaluator.js';
import type { EvoalSharedServices } from '../services.js';
import { FINAL_SEMICOLON_HINT, type Override, type OverrideProblem } from './override-text.js';
import { applySplice, PositionMap } from './position-map.js';
import { ruleOfExpression, spliceOf, type ExpressionRule, type InsertedPart, type Splice } from './splice.js';
import { findTarget } from './targets.js';
import { TextOverlayFileSystemProvider } from './text-overlay.js';

/** A position in a text, both counted from 0, as in LSP. */
export interface TextPosition {
    readonly line: number;
    readonly character: number;
}

/** A problem of an override, at a position in its text. */
export interface OverrideDiagnostic extends TextPosition {
    /** The number of the override, from 1 on in the order of the overrides. */
    readonly override: number;
    readonly message: string;
}

/**
 * Where a position of the overridden document is: in the file, or in the text of an override with its number.
 */
export interface OverriddenPlace extends TextPosition {
    /** The number of the override, `undefined` for a position in the file. */
    readonly override?: number;
}

/** What {@link applyOverrides} did. */
export interface OverrideResult {
    /** The problems of the overrides that were not applied, in the order of the overrides. */
    readonly diagnostics: readonly OverrideDiagnostic[];

    /**
     * @param position A position in the overridden document, e.g. the start of a diagnostic.
     * @returns Where it is: in the file, or in the text of an override. A position in text that a splice writes itself,
     *   e.g. `'<name>' := `, is at the last step of the path of the override.
     */
    placeOf(position: TextPosition): OverriddenPlace;

    /**
     * @param offset A position in the overridden document.
     * @returns The line of the file, from 1 on: that of the position, or for a position in the text of an override the
     *   line of the place that the override changed.
     */
    lineOf(offset: number): number;
}

/**
 * Applies the overrides one after the other to the configuration file, each to the result of the ones before it:
 *
 * 1. It finds the target of the path in the document as it is (see `findTarget`).
 * 2. It parses the expression of `:=` and `+=` alone with the grammar rule of the place, so that a syntax error is
 *    reported in the override and the text is exactly one expression. An expression that ends in a line comment gets a
 *    line break, so that the comment does not hide what the splice writes after it.
 * 3. It splices the text of the file (see `spliceOf`), puts it into the text overlay and updates the document, which
 *    parses and links it again, without checks.
 *
 * An override with a problem is not applied, the overrides after it still are. The caller validates the documents
 *   afterwards, so that every check of the languages runs on the result, and maps the positions of their diagnostics
 *   with {@link OverrideResult.placeOf}. The file itself stays as it is.
 *
 * It needs a workspace of its own, as in evoal-lang: the text of a document that an editor has open wins over the
 *   text overlay, so the overrides of such a document would be lost.
 *
 * @param document The configuration file, built and linked, with its CST.
 * @param overrides The overrides, or the syntax errors of their texts, in their order.
 * @param shared The shared services, whose file system provider is a {@link TextOverlayFileSystemProvider}.
 * @returns The problems of the overrides and the map of the positions.
 * @throws Error If the file system provider is no text overlay, or the document is open in the text documents of the
 *   workspace, e.g. in an editor.
 */
export async function applyOverrides(document: LangiumDocument,
                                     overrides: readonly (Override | OverrideProblem)[],
                                     shared: EvoalSharedServices): Promise<OverrideResult> {
    const overlay = shared.workspace.FileSystemProvider;
    if(!(overlay instanceof TextOverlayFileSystemProvider)) {
        throw new Error('The overrides need a TextOverlayFileSystemProvider as the file system provider.');
    }

    if(shared.workspace.TextDocuments?.get(document.uri) !== undefined) {
        throw new Error(`The overrides need a workspace of their own, as in evoal-lang, but ${document.uri} is open in `
                        + 'the text documents of this workspace, whose text wins over the overrides.');
    }

    const original = document.textDocument.getText();
    const map = new PositionMap();
    const diagnostics: OverrideDiagnostic[] = [];
    const builder = shared.workspace.DocumentBuilder;
    const updateOptions = builder.updateBuildOptions;
    let text = original;
    builder.updateBuildOptions = { validation: false };
    try {
        for(const [index, override] of overrides.entries()) {
            const number = index + 1;
            const applied = override.kind === 'problem' ? [override] : spliceOfOverride(override, document, shared);
            if(!Array.isArray(applied)) {
                text = applySplice(text, applied);
                map.add(applied, number, (override as Override).lastStep);
                overlay.replaceText(document.uri, text);
                await builder.update([document.uri], []);
            } else {
                diagnostics.push(...applied.map(problem => diagnosticOf(problem, number, override.text)));
            }
        }
    } finally {
        builder.updateBuildOptions = updateOptions;
    }

    return resultOf(diagnostics, map, original, text, overrides);
}

/** A problem at an offset in the text of an override. */
interface OffsetProblem {
    readonly offset: number;
    readonly message: string;
}

/**
 * @param overrideText The text of the override.
 * @returns The diagnostic at the line and the column of the problem in the text of the override.
 */
function diagnosticOf(problem: OffsetProblem, number: number, overrideText: string): OverrideDiagnostic {
    const position = positionAt(overrideText, problem.offset);

    return { override: number, message: problem.message, ...position };
}

/**
 * Parses the expression alone with the grammar rule of its place.
 *
 * @returns The parts of the expression as it is spliced, with a line break after a final line comment, or its syntax
 *   errors.
 */
function expressionOf(override: Override, rule: ExpressionRule, services: LangiumCoreServices)
                      : readonly InsertedPart[] | OffsetProblem[] {
    const expression = override.expression!;
    if(expression.text.trim() === '') {
        return [{ offset: expression.offset, message: `The override has no expression after '${override.operator}'.` }];
    }

    const result = services.parser.LangiumParser.parse(expression.text, { rule });
    const end = expression.text.trimEnd().length;
    const lexerErrors = result.lexerErrors.map(error => ({ offset: expression.offset + error.offset,
                                                           message: error.message }));
    const parserErrors = result.parserErrors.map(error => {
        const start = Number.isNaN(error.token.startOffset) ? end : error.token.startOffset;
        const isFinalSemicolon = error.token.image === ';' && start === end - 1;
        const message = isFinalSemicolon ? `${error.message} ${FINAL_SEMICOLON_HINT}` : error.message;

        return { offset: expression.offset + start, message };
    });
    if(lexerErrors.length > 0 || parserErrors.length > 0) {
        return [...lexerErrors, ...parserErrors];
    }

    const parts: InsertedPart[] = [{ text: expression.text, overrideOffset: expression.offset }];

    return endsInLineComment(expression.text, services) ? [...parts, { text: '\n' }] : parts;
}

/**
 * @returns Whether the last token of the text is a line comment, which would hide the text after it.
 */
function endsInLineComment(text: string, services: LangiumCoreServices): boolean {
    const { tokens, hidden } = services.parser.Lexer.tokenize(text);
    const lastToken = tokens[tokens.length - 1];
    const lastHidden = hidden[hidden.length - 1];
    if(lastHidden === undefined || lastHidden.tokenType.name !== 'SL_COMMENT') {
        return false;
    }

    return lastToken === undefined || lastHidden.startOffset > lastToken.startOffset;
}

/**
 * @returns The names of the DL types of the document and of the modules that it imports, directly or through their
 *   imports.
 */
function knownTypesOf(document: LangiumDocument, shared: EvoalSharedServices): KnownTypes {
    const { documents, isComplete } = shared.imports.ImportedModules.withImportedDocuments(document);
    const names = documents.map(candidate => candidate.parseResult.value)
                           .filter(isDefinitionModule)
                           .flatMap(module => module.types)
                           .map(type => type.name)
                           .filter(name => name !== undefined);

    return { names: new Set(names), isComplete };
}

/**
 * @returns The line starts of the text, the offset of each line.
 */
function lineStartsOf(text: string): number[] {
    const starts = [0];
    for(let offset = 0; offset < text.length; ++offset) {
        const character = text.charAt(offset);
        const isCarriageReturnAlone = character === '\r' && text.charAt(offset + 1) !== '\n';
        if(character === '\n' || isCarriageReturnAlone) {
            starts.push(offset + 1);
        }
    }

    return starts;
}

/**
 * @returns The line and the column of the offset in the text, both from 0 on.
 */
function positionAt(text: string, offset: number): TextPosition {
    return positionIn(lineStartsOf(text), offset);
}

/**
 * @returns The line and the column of the offset, both from 0 on.
 */
function positionIn(lineStarts: readonly number[], offset: number): TextPosition {
    let line = 0;
    while(line + 1 < lineStarts.length && lineStarts[line + 1] <= offset) {
        ++line;
    }

    return { line, character: offset - lineStarts[line] };
}

/**
 * @returns The result with the map of the positions of the overridden text.
 */
function resultOf(diagnostics: readonly OverrideDiagnostic[],
                  map: PositionMap,
                  original: string,
                  overridden: string,
                  overrides: readonly (Override | OverrideProblem)[]): OverrideResult {
    const originalLines = lineStartsOf(original);
    const overriddenLines = lineStartsOf(overridden);

    return {
        diagnostics,
        placeOf: position => {
            const lineStart = overriddenLines[position.line] ?? overridden.length;
            const origin = map.originOf(lineStart + position.character);
            if(origin.kind === 'file') {
                return positionIn(originalLines, origin.offset);
            }

            const override = overrides[origin.number - 1] as Override;

            return { override: origin.number, ...positionAt(override.text, origin.offset) };
        },
        lineOf: offset => positionIn(originalLines, map.originalOffsetOf(offset)).line + 1
    };
}

/**
 * Finds the target of the override, checks its expression and plans the splice.
 *
 * @returns The splice, or the problems of the override.
 */
function spliceOfOverride(override: Override,
                          document: LangiumDocument,
                          shared: EvoalSharedServices): Splice | OffsetProblem[] {
    const services = shared.ServiceRegistry.getServices(document.uri);
    const knownTypes = knownTypesOf(document, shared);
    const found = findTarget(override, document.parseResult.value, knownTypes);
    if(found.kind === 'problem') {
        return [found];
    }

    let expression: readonly InsertedPart[] = [];
    if(override.expression !== undefined) {
        const rule = ruleOfExpression(override, found.target);
        const parsed = expressionOf(override, rule, services);
        if(isProblemList(parsed)) {
            return parsed;
        }

        expression = parsed;
    }

    const splice = spliceOf(override, found.target, expression);

    return 'kind' in splice ? [splice] : splice;
}

/**
 * @returns Whether the parts are problems.
 */
function isProblemList(parts: readonly InsertedPart[] | OffsetProblem[]): parts is OffsetProblem[] {
    return parts.length > 0 && 'message' in parts[0];
}
