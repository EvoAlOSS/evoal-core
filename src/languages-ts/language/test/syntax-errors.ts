import { EmptyFileSystem, URI } from 'langium';

import { createEvoalServices } from '../src/index.js';

const services = createEvoalServices(EmptyFileSystem);

/**
 * @returns The messages of the lexer and parser errors of the text, parsed by the language of the
 *   file's extension. Names are not linked.
 */
export function syntaxErrorsOf(fileName: string, text: string): string[] {
    const language = services.shared.ServiceRegistry.getServices(URI.file(fileName));
    const result = language.parser.LangiumParser.parse(text);

    return [...result.lexerErrors, ...result.parserErrors].map(error => error.message);
}
