import {
    AstUtils,
    CstUtils,
    isLeafCstNode,
    type AstNode,
    type CstNode,
    type LangiumDocument,
    type Reference,
    type ScopeProvider
} from 'langium';
import type { CodeActionProvider, LangiumServices } from 'langium/lsp';
import {
    CodeActionTriggerKind,
    type CodeAction,
    type CodeActionContext,
    type Range,
    type TextEdit
} from 'vscode-languageserver-types';

import { extendsQualifiedType, writersOfRun, type RunWriter } from './checks/problem-checks.js';
import { OPTIMISATION_MODULE } from './checks/type-checker.js';
import { JAR_SCHEME } from './definition-source.js';
import {
    isOptimisationModule,
    type AlgorithmInstance,
    type ArrayExpression,
    type ProblemInstance
} from './generated/ast.js';
import { ConstantEvaluator } from './interpreter/constant-evaluator.js';
import { qualifiedNameOf } from './names.js';
import { appendingTo, insertedDocumentation, leafOf, type InsertedPart, type Splice } from './overrides/splice.js';
import type { CrossReferenceInfo } from './scope-provider.js';

/**
 * The kind of the code action that adds the `'memory-model'` writer to a run, a kind below `refactor.rewrite`. A client
 *   asks for this action alone with this kind in `only` of the request, e.g. EvoAl Workbench, which shows a run only if
 *   the run writes its memory model.
 */
export const ADD_MEMORY_MODEL_KIND = 'refactor.rewrite.evoal.memory-model';

/**
 * The kinds of the code actions of the languages, which the language server announces in its capabilities. There are no
 *   quick fixes.
 */
export const CODE_ACTION_KINDS: readonly string[] = [ADD_MEMORY_MODEL_KIND];

/** The title of the code action that adds the `'memory-model'` writer. */
const ADD_MEMORY_MODEL_TITLE = "Add the 'memory-model' writer";

/** The name of the writer as an OL file writes it. */
const MEMORY_MODEL_NAME = 'memory-model';

/** The qualified name of the type of the writer. */
const MEMORY_MODEL = `${OPTIMISATION_MODULE}.${MEMORY_MODEL_NAME}`;

/** The entry that the action adds. */
const WRITER = `'${MEMORY_MODEL_NAME}' {}`;

/** The indentation of one level, when the file shows none. */
const INDENTATION = '    ';

/** What a code action request gives: the range in the document, and the context of the request. */
export interface CodeActionRequest {
    readonly range: Range;
    readonly context: CodeActionContext;
}

/** The parts of the run of the algorithm of an OL module that the action reads and edits. */
interface Run {
    readonly document: LangiumDocument;
    readonly algorithm: AlgorithmInstance;

    /** The problem that the algorithm configures, `undefined` if it is in another file. */
    readonly localProblem?: ProblemInstance;
}

/**
 * The code actions of the languages. One action adds the `'memory-model'` writer to the run of an OL module, since
 *   EvoAl Workbench shows a run only if the run writes its memory model. It is offered only in a module with an
 *   algorithm, if neither the list of the problem that the algorithm configures (possibly in another file) nor that of
 *   the algorithm has the writer (`writersOfRun`), and if every entry of both lists is known, since an unknown one
 *   could be the writer. The short name `'memory-model'` has to link to the type of EvoAl in the module: the action
 *   adds no import. A request that the editor sends by itself (the light bulb) gets the action on the lists of the run
 *   in the file, or on the first lines of the algorithm and of its problem if the file has no list of the run. A
 *   request of the user gets it anywhere in the algorithm and in its problem in the file.
 *
 * The action appends the writer to the list of the run under the range, or else to the list of the problem in the file,
 *   or else to that of the algorithm. Without any of them, it adds `document := ['memory-model' {}];` to the problem in
 *   the file, or else to the algorithm. A run never gets a second list or a second writer. Files in jars, files with
 *   syntax errors and requests whose `only` excludes the kind get no action.
 */
export class EvoalCodeActionProvider implements CodeActionProvider {
    private readonly scopeProvider: ScopeProvider;

    constructor(services: LangiumServices) {
        this.scopeProvider = services.references.ScopeProvider;
    }

    /**
     * @returns The action that adds the `'memory-model'` writer, if it is offered at the range, see
     *   {@link EvoalCodeActionProvider}.
     */
    getCodeActions(document: LangiumDocument, params: CodeActionRequest): CodeAction[] {
        const edits = this.memoryModelEditsOf(document, params);
        if(edits === undefined) {
            return [];
        }

        const uri = document.uri.toString();

        return [{ title: ADD_MEMORY_MODEL_TITLE, kind: ADD_MEMORY_MODEL_KIND, edit: { changes: { [uri]: edits } } }];
    }

    /**
     * @returns Whether `'memory-model'` links to the type of EvoAl where the algorithm names its type.
     */
    private linksMemoryModel(algorithm: AlgorithmInstance): boolean {
        const reference = { $refText: MEMORY_MODEL_NAME } as Reference;
        const info: CrossReferenceInfo = { reference, container: algorithm, property: 'definition' };
        const scope = this.scopeProvider.getScope(info);
        const linked = scope.getElement(MEMORY_MODEL_NAME)?.node;

        return linked !== undefined && qualifiedNameOf(linked) === MEMORY_MODEL;
    }

    /**
     * @returns The edits that add the writer, `undefined` if the action is not offered.
     */
    private memoryModelEditsOf(document: LangiumDocument, { range, context }: CodeActionRequest)
        : TextEdit[] | undefined {
        const root = document.parseResult.value;
        const algorithm = isOptimisationModule(root) ? root.algorithm : undefined;
        if(algorithm === undefined || !isEditable(document) || !isAskedFor(context)) {
            return undefined;
        }

        const { problem, entries } = writersOfRun(algorithm, new ConstantEvaluator());
        const isKnown = problem !== undefined && entries.every(entry => entry.kind === 'writer');
        if(!isKnown || entries.some(isMemoryModel) || !this.linksMemoryModel(algorithm)) {
            return undefined;
        }

        const isLocal = AstUtils.getDocument(problem) === document;
        const run: Run = { document, algorithm, localProblem: isLocal ? problem : undefined };
        const isInvoked = context.triggerKind === CodeActionTriggerKind.Invoked;
        const isOffered = isInvoked ? isInBlocks(run, range) : isAtListOrStart(run, range);

        return isOffered ? editsOf(run, range) : undefined;
    }
}

/**
 * @returns The splice that appends the writer to the list: after the last entry on a list on one line, else on a new
 *   line, with the indentation of the last entry, or in an empty list that of the line inside or one level more than
 *   the `]`. The new line follows the comments that start on the line of the last entry or of the `[`, also a block
 *   comment that ends on a later line, so that the entry is never inside a comment. If the `]` is on the line where
 *   these comments end, the new line starts directly after the last entry or the `[`.
 */
function appendedWriter(list: ArrayExpression, document: LangiumDocument): Splice[] {
    const listNode = list.$cstNode!;
    const opening = leafOf(listNode, '[', 'first')!;
    const closing = leafOf(listNode, ']', 'last')!;
    const last = list.values[list.values.length - 1]?.$cstNode;
    if(opening.range.start.line === closing.range.start.line) {
        return [appendingTo(list, [part(WRITER)])];
    }

    const text = document.textDocument.getText();
    const start = last === undefined ? endOf(opening) : endOf(last);
    const indentation = last === undefined ? indentationInside(text, opening, closing) : indentationAt(text, last.offset);
    const entryOnNewLine = part(`${lineBreakOf(text)}${indentation}${WRITER}`);
    const comma = last === undefined ? [] : [part(',')];
    const commentsEnd = endOfComments(listNode, start, closing.offset, text);
    const lineEnd = lineEndAt(text, commentsEnd);
    if(closing.offset < lineEnd || text.substring(start, lineEnd).trim() === '') {
        return [{ offset: start, removed: 0, parts: [...comma, entryOnNewLine] }];
    }

    // the comments stay after the last entry, and the new entry follows on the next line
    const commaSplices = comma.length === 0 ? [] : [{ offset: start, removed: 0, parts: comma }];

    return [...commaSplices, { offset: lineEnd, removed: 0, parts: [entryOnNewLine] }];
}

/**
 * @returns The edits that add the writer: to the list of the run under the range, the list of the problem in the file,
 *   the list of the algorithm, a new list in the problem in the file, or a new list in the algorithm, the first that
 *   exists.
 */
function editsOf(run: Run, range: Range): TextEdit[] {
    const lists = listsOf(run);
    const list = lists.find(candidate => intersectsLines(candidate.$cstNode!, range))
                 ?? run.localProblem?.documentation
                 ?? run.algorithm.documentation;
    const block = run.localProblem ?? run.algorithm;
    const splices = list === undefined ? insertedList(block, run.document) : appendedWriter(list, run.document);

    return splices.map(splice => toTextEdit(splice, run.document));
}

/**
 * @returns The offset after the node.
 */
function endOf(node: CstNode): number {
    return node.offset + node.length;
}

/**
 * @param start An offset in the list, e.g. after its last entry.
 * @param end The offset up to which comments count, e.g. that of the `]`.
 * @returns The end of the comments in the list that start on the line of the offset, or on the line where such a
 *   comment ends, the offset itself without comments.
 */
function endOfComments(listNode: CstNode, start: number, end: number, text: string): number {
    const comments = CstUtils.streamCst(listNode)
                             .filter(isLeafCstNode)
                             .filter(leaf => leaf.hidden && leaf.text.trim() !== '')
                             .filter(leaf => leaf.offset >= start && leaf.offset < end)
                             .toArray()
                             .toSorted((first, second) => first.offset - second.offset);
    let commentsEnd = start;
    for(const comment of comments) {
        if(comment.offset >= lineEndAt(text, commentsEnd)) {
            break;
        }

        commentsEnd = Math.max(commentsEnd, endOf(comment));
    }

    return commentsEnd;
}

/**
 * @returns The whitespace before the offset on its line, with the other characters before it as spaces, so that a line
 *   that starts with it starts in the same column, also after tabs.
 */
function indentationAt(text: string, offset: number): string {
    const lineStart = text.lastIndexOf('\n', offset - 1) + 1;
    const before = text.substring(lineStart, offset);

    return before.replace(/[^\t]/g, ' ');
}

/**
 * @returns The indentation of an entry of the empty list: that of the first line inside that has text, e.g. a comment,
 *   or one level more than the line of the `]`.
 */
function indentationInside(text: string, opening: CstNode, closing: CstNode): string {
    const closingLineStart = text.lastIndexOf('\n', closing.offset - 1) + 1;
    const closingIndentation = text.substring(closingLineStart, closing.offset).match(/^[ \t]*/)![0];
    const firstInside = text.substring(endOf(opening), closing.offset).match(/\n([ \t]*)\S/);
    const unit = closingIndentation.includes('\t') ? '\t' : INDENTATION;

    return firstInside?.[1] ?? `${closingIndentation}${unit}`;
}

/**
 * @returns The splice that adds `document := ['memory-model' {}];` to the block, on a new line before its `}` with the
 *   indentation of its first line inside, or directly before its `}` if the `}` follows other text on its line.
 */
function insertedList(block: AstNode, document: LangiumDocument): Splice[] {
    const blockNode = block.$cstNode!;
    const opening = leafOf(blockNode, '{', 'first')!;
    const closing = leafOf(blockNode, '}', 'last')!;
    const text = document.textDocument.getText();
    const closingLineStart = text.lastIndexOf('\n', closing.offset - 1) + 1;
    const isClosingAlone = text.substring(closingLineStart, closing.offset).trim() === '';
    const isOnOneLine = opening.range.start.line === closing.range.start.line;
    if(!isClosingAlone || isOnOneLine) {
        const splice = insertedDocumentation(block, [part(`[${WRITER}]`)]);
        const isAfterSpace = /\s/.test(text.charAt(splice.offset - 1));

        return [isAfterSpace ? splice : { ...splice, parts: [part(' '), ...splice.parts] }];
    }

    const closingIndentation = text.substring(closingLineStart, closing.offset);
    const firstInside = text.substring(endOf(opening), closing.offset).match(/\n([ \t]*)\S/);
    const unit = closingIndentation.includes('\t') ? '\t' : INDENTATION;
    const indentation = firstInside?.[1] ?? `${closingIndentation}${unit}`;
    const line = `${indentation}document := [${WRITER}];${lineBreakOf(text)}`;

    return [{ offset: closingLineStart, removed: 0, parts: [part(line)] }];
}

/**
 * @returns Whether the range touches the problem in the file or the algorithm.
 */
function isInBlocks(run: Run, range: Range): boolean {
    const blocks = [run.localProblem, run.algorithm].filter(block => block !== undefined);
    const start = run.document.textDocument.offsetAt(range.start);
    const end = run.document.textDocument.offsetAt(range.end);

    return blocks.some(block => {
        const node = block.$cstNode!;

        return start <= endOf(node) && end >= node.offset;
    });
}

/**
 * @returns Whether the request asks for actions of the kind: it names no kinds, or the kind or a kind above it, e.g.
 *   `refactor`.
 */
function isAskedFor(context: CodeActionContext): boolean {
    const kinds = context.only;

    return kinds === undefined
           || kinds.some(kind => kind === '' || kind === ADD_MEMORY_MODEL_KIND
                                 || ADD_MEMORY_MODEL_KIND.startsWith(`${kind}.`));
}

/**
 * @returns Whether the range is on a line of a list of the run in the file, or, if the file has none, on the first line
 *   of the algorithm or of the problem in the file.
 */
function isAtListOrStart(run: Run, range: Range): boolean {
    const lists = listsOf(run);
    if(lists.length > 0) {
        return lists.some(list => intersectsLines(list.$cstNode!, range));
    }

    const blocks = [run.localProblem, run.algorithm].filter(block => block !== undefined);

    return blocks.some(block => {
        const line = block.$cstNode!.range.start.line;

        return range.start.line <= line && range.end.line >= line;
    });
}

/**
 * @returns Whether the action may change the document: it is no file of a jar and has no syntax errors, since the
 *   offsets of a recovered syntax tree can be wrong.
 */
function isEditable(document: LangiumDocument): boolean {
    const { lexerErrors, parserErrors } = document.parseResult;

    return document.uri.scheme !== JAR_SCHEME && lexerErrors.length === 0 && parserErrors.length === 0;
}

/**
 * @returns Whether the entry is a `'memory-model'` or an instance of a subtype.
 */
function isMemoryModel(entry: RunWriter): boolean {
    return entry.kind === 'writer' && extendsQualifiedType(entry.type, MEMORY_MODEL);
}

/**
 * @returns Whether the range touches a line of the node.
 */
function intersectsLines(node: CstNode, range: Range): boolean {
    return range.start.line <= node.range.end.line && range.end.line >= node.range.start.line;
}

/**
 * @returns The line break of the text: `\r\n` if it has one, otherwise `\n`.
 */
function lineBreakOf(text: string): string {
    return text.includes('\r\n') ? '\r\n' : '\n';
}

/**
 * @returns The offset of the end of the line of the offset, before its line break.
 */
function lineEndAt(text: string, offset: number): number {
    const lineFeed = text.indexOf('\n', offset);
    const end = lineFeed < 0 ? text.length : lineFeed;

    return text.charAt(end - 1) === '\r' ? end - 1 : end;
}

/**
 * @returns The lists of the run in the file: that of the problem in the file, then that of the algorithm.
 */
function listsOf(run: Run): ArrayExpression[] {
    return [run.localProblem?.documentation, run.algorithm.documentation].filter(list => list !== undefined);
}

/**
 * @returns Text that the action writes.
 */
function part(text: string): InsertedPart {
    return { text };
}

/**
 * @returns The edit of the document that makes the splice.
 */
function toTextEdit(splice: Splice, document: LangiumDocument): TextEdit {
    const start = document.textDocument.positionAt(splice.offset);
    const end = document.textDocument.positionAt(splice.offset + splice.removed);
    const newText = splice.parts.map(inserted => inserted.text)
                                .join('');

    return { range: { start, end }, newText };
}
