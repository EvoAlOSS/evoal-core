import {
    AstUtils,
    GrammarAST,
    type AstNodeDescription,
    type MaybePromise,
    type ReferenceInfo,
    type Stream
} from 'langium';
import {
    DefaultCompletionProvider,
    type CompletionAcceptor,
    type CompletionContext,
    type CompletionValueItem,
    type LangiumServices,
    type NextFeature
} from 'langium/lsp';

import { DEPRECATED_INTEGER } from './checks/deprecation-checks.js';
import { qualifiedNameOf } from './names.js';
import { isSameNode, type CrossReferenceInfo } from './scope-provider.js';

/** A name that needs no quotes, as the terminal `ID` of the grammars. */
const ID = /^[a-zA-Z_][a-zA-Z_0-9]*$/;

/** The quote of names. */
const QUOTE = "'";

/** The position of a token in the text. */
interface TokenRange {
    readonly startOffset: number;
    readonly endOffset?: number;
}

/**
 * The text of a name that completion replaces, and how the name is written there.
 */
interface WrittenName {
    /** The offset of the first character that the name replaces. */
    readonly start: number;
    /** The offset after the last character that the name replaces. */
    readonly end: number;
    /** Whether the name is written in one pair of quotes, since the text starts with a quote. */
    readonly quoted: boolean;
    /** The text before the cursor without quotes, e.g. `de.x` for `'de'.'x`. */
    readonly typed: string;
}

/**
 * Proposes the names that a reference can name, written with the quotes that they need. It
 *   proposes only names that link: no short name that two imported modules define or that a name
 *   of the module hides, and after `instance` only structured data.
 *
 * A name in a qualified name gets quotes if it is no `ID` or a keyword of the language, e.g.
 *   `de.x.'learning-task'` or `'data'`. If the text of the name starts with a quote, the whole
 *   name is written in one pair of quotes, e.g. `'de.x.m.A'`, and a closing quote right after the
 *   cursor is replaced.
 */
export class EvoalCompletionProvider extends DefaultCompletionProvider {
    /** The cross reference of the grammar whose names are proposed, while they are proposed. */
    private crossReference: GrammarAST.CrossReference | undefined;

    /** The keywords of the language, which a name can only be in quotes. */
    private readonly keywords: ReadonlySet<string>;

    /** The last text that was split into tokens, with its tokens, since every proposal needs them. */
    private tokenized: { readonly text: string, readonly tokens: readonly TokenRange[] } | undefined;

    /** The text of the name at the cursor, while the names of a cross reference are proposed. */
    private writtenName: WrittenName | undefined;

    constructor(services: LangiumServices) {
        super(services);

        const keywords = AstUtils.streamAllContents(services.Grammar)
                                 .filter(GrammarAST.isKeyword)
                                 .map(keyword => keyword.value);
        this.keywords = new Set(keywords);
    }

    /**
     * Proposes the names of the cross reference, see {@link getReferenceCandidates}. The text of the
     *   name at the cursor is read once for all of them.
     */
    protected override completionForCrossReference(context: CompletionContext,
                                                   next: NextFeature<GrammarAST.CrossReference>,
                                                   acceptor: CompletionAcceptor): MaybePromise<void> {
        // Langium proposes the names synchronously, so the cross reference and the name are the ones
        //   of this call
        this.crossReference = next.feature;
        this.writtenName = this.writtenNameAt(context);
        try {
            return super.completionForCrossReference(context, next, acceptor);
        } finally {
            this.crossReference = undefined;
            this.writtenName = undefined;
        }
    }

    /**
     * @returns The proposal of the name, with an edit that writes it with the quotes that it needs,
     *   and the type and full name of its node as detail, e.g. `ClassDefinition de.x.m.A`.
     */
    protected override createReferenceCompletionItem(nodeDescription: AstNodeDescription,
                                                     refInfo: ReferenceInfo,
                                                     context: CompletionContext): CompletionValueItem {
        const item = super.createReferenceCompletionItem(nodeDescription, refInfo, context);
        const written = this.writtenName ?? this.writtenNameAt(context);
        const newText = written.quoted
                        ? `${QUOTE}${nodeDescription.name}${QUOTE}`
                        : this.withQuotes(nodeDescription.name);
        const range = {
            start: context.textDocument.positionAt(written.start),
            end: context.textDocument.positionAt(written.end)
        };

        const node = nodeDescription.node;
        const fullName = node === undefined ? undefined : qualifiedNameOf(node);
        const detail = fullName === undefined ? item.detail : `${nodeDescription.type} ${fullName}`;

        return { ...item, detail, filterText: newText, textEdit: { newText, range } };
    }

    /**
     * @returns Whether the keyword is proposed. The deprecated name of the type `integer` is not.
     */
    protected override filterKeyword(context: CompletionContext, keyword: GrammarAST.Keyword): boolean {
        return keyword.value !== DEPRECATED_INTEGER && super.filterKeyword(context, keyword);
    }

    /**
     * @returns The names that the reference can name and that link as they are written, of the type
     *   that the cross reference of the grammar names, which match the text before the cursor.
     */
    protected override getReferenceCandidates(refInfo: ReferenceInfo,
                                              context: CompletionContext): Stream<AstNodeDescription> {
        const info: CrossReferenceInfo = { ...refInfo, crossReference: this.crossReference };
        const scope = this.scopeProvider.getScope(info);
        const typed = (this.writtenName ?? this.writtenNameAt(context)).typed;

        return scope.getAllElements()
                    .filter(description => this.fuzzyMatcher.match(typed, description.name))
                    .filter(description => {
                        const linked = scope.getElement(description.name);

                        return linked !== undefined && isSameNode(linked, description);
                    });
    }

    /**
     * @returns Whether the name needs quotes: it is no `ID` or a keyword of the language.
     */
    private needsQuotes(name: string): boolean {
        return !ID.test(name) || this.keywords.has(name);
    }

    /**
     * @returns The tokens of the text. The tokens of the last text are kept, since the proposals of a
     *   request ask for the same text.
     */
    private tokensOf(text: string): readonly TokenRange[] {
        if(this.tokenized?.text !== text) {
            this.tokenized = { text, tokens: this.lexer.tokenize(text).tokens };
        }

        return this.tokenized.tokens;
    }

    /**
     * @returns The name with quotes around each part that needs them. A reference with a qualified
     *   name can have parts, e.g. `de.x.'learning-task'`. Any other reference is one name.
     */
    private withQuotes(name: string): string {
        const rule = this.crossReference?.terminal;
        const isQualified = GrammarAST.isRuleCall(rule) && rule.rule.ref?.name === 'QualifiedName';
        const parts = isQualified ? name.split('.') : [name];

        return parts.map(part => this.needsQuotes(part) ? `${QUOTE}${part}${QUOTE}` : part)
                    .join('.');
    }

    /**
     * @returns The text of the name at the cursor, which the proposal replaces: from the start of the
     *   token, or from a quote before it that starts the name, to the cursor, and a closing quote right
     *   after the cursor of a name in quotes.
     */
    private writtenNameAt(context: CompletionContext): WrittenName {
        const text = context.textDocument.getText();
        const startsAtStrayQuote = context.tokenOffset > 0
                                   && text[context.tokenOffset - 1] === QUOTE
                                   && !isInToken(this.tokensOf(text), context.tokenOffset - 1);
        const start = startsAtStrayQuote ? context.tokenOffset - 1 : context.tokenOffset;
        const before = text.substring(start, context.offset);
        const quoted = before.startsWith(QUOTE);
        const closesAtCursor = quoted && text[context.offset] === QUOTE;
        const end = closesAtCursor ? context.offset + 1 : context.offset;

        return { start, end, quoted, typed: before.replaceAll(QUOTE, '') };
    }
}

/**
 * @returns Whether a token covers the offset. A quote outside every token starts a name whose
 *   closing quote is missing.
 */
function isInToken(tokens: readonly TokenRange[], offset: number): boolean {
    return tokens.some(token => token.startOffset <= offset && offset <= (token.endOffset ?? token.startOffset));
}
