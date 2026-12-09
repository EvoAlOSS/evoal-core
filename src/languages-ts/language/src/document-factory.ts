import {
    Cancellation,
    DefaultLangiumDocumentFactory,
    type AstNode,
    type ParseResult,
    type ParserOptions,
    type URI
} from 'langium';

import { addMissingSections } from './machine-learning.js';

/**
 * Creates and updates the documents as Langium does, and completes the syntax tree right after
 *   parsing, as Xtext does before linking: an MLL module gets the sections that it leaves out.
 *   Every text is parsed here, whether the document is created, read from a file or updated, so
 *   the syntax tree is complete from the phase `Parsed` on.
 */
export class EvoalDocumentFactory extends DefaultLangiumDocumentFactory {
    /**
     * @returns The parse result of the text, with the sections that an MLL module leaves out.
     */
    protected override parse<T extends AstNode>(uri: URI, text: string, options?: ParserOptions): ParseResult<T> {
        const result = super.parse<T>(uri, text, options);
        addMissingSections(result.value);

        return result;
    }

    /**
     * @returns The parse result of the text, with the sections that an MLL module leaves out.
     */
    protected override async parseAsync<T extends AstNode>(uri: URI,
                                                          text: string,
                                                          cancelToken: Cancellation.CancellationToken)
                                                          : Promise<ParseResult<T>> {
        const result = await super.parseAsync<T>(uri, text, cancelToken);
        addMissingSections(result.value);

        return result;
    }
}
