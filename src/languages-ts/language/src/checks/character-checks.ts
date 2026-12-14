import {
    CstUtils,
    isLeafCstNode,
    type AstNode,
    type LangiumCoreServices,
    type LeafCstNode,
    type ValidationAcceptor
} from 'langium';

import { rangeOf } from './ranges.js';

/** The characters that XML 1.0 does not allow: most control characters, and halves of surrogate pairs. */
const NOT_IN_XML = /[^\t\n\r\u{20}-\u{D7FF}\u{E000}-\u{FFFD}\u{10000}-\u{10FFFF}]/gu;

/** A character of a string: an escape, whose group is the code after `\u`, or the character itself. */
const CHARACTER_OF_STRING = /\\(?:u([0-9a-fA-F]{4})|[\s\S])|[\s\S]/g;

/** The escapes of a letter whose character XML does not allow. */
const CONTROL_ESCAPES: ReadonlyMap<string, string> = new Map([['\\b', '\b'], ['\\f', '\f']]);

/**
 * Reports each character in the strings and the quoted names of the document that XML does not allow,
 *   written directly or in a string as an escape, e.g. `\b` or `\u0001`: EvoAl's models are exported as
 *   XML. Tabs and line breaks are allowed. The check of the escapes reports unknown escapes.
 *
 * @param root The root of the document.
 */
function checkCharacters(root: AstNode, accept: ValidationAcceptor): void {
    const leaves = root.$cstNode === undefined ? [] : CstUtils.streamCst(root.$cstNode)
                                                              .filter(isLeafCstNode);
    for(const leaf of leaves) {
        if(leaf.tokenType.name === 'STRING') {
            checkLeaf(leaf, 'a string', [...leaf.text.matchAll(CHARACTER_OF_STRING)], accept);
        } else if(leaf.tokenType.name === 'QUOTED_ID') {
            // an escape in a name stays as it is written
            checkLeaf(leaf, 'a name', [...leaf.text.matchAll(/[\s\S]/g)], accept);
        }
    }
}

/**
 * Reports the characters of the leaf that XML does not allow.
 *
 * @param kind What the leaf is, for the message.
 * @param written The characters of the leaf as they are written.
 */
function checkLeaf(leaf: LeafCstNode,
                   kind: string,
                   written: readonly RegExpMatchArray[],
                   accept: ValidationAcceptor): void {
    // each written character has one place in the text, so that the halves of a pair are read together
    const text = written.map(characterOf).join('');
    for(const match of text.matchAll(NOT_IN_XML)) {
        const character = written[match.index];
        const code = match[0].charCodeAt(0)
                             .toString(16)
                             .toUpperCase()
                             .padStart(4, '0');
        const range = rangeOf(leaf, character.index!, character[0].length);
        accept('error',
               `The character U+${code} is not allowed in ${kind}, since the models of EvoAl are stored as XML.`,
               { node: leaf.astNode, range });
    }
}

/**
 * @param written A match of {@link CHARACTER_OF_STRING}.
 * @returns One character: the one that the escape stands for if XML does not allow it, otherwise any
 *   allowed one.
 */
function characterOf(written: RegExpMatchArray): string {
    const [text, code] = written;

    return code === undefined
           ? CONTROL_ESCAPES.get(text) ?? text.charAt(text.length - 1)
           : String.fromCharCode(Number.parseInt(code, 16));
}

/**
 * Registers the check of the characters in strings and names with the language.
 *
 * @param services The services of the language.
 */
export function registerCharacterChecks(services: LangiumCoreServices): void {
    services.validation.ValidationRegistry.registerAfterDocument(checkCharacters);
}
