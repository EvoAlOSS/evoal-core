import { DefaultValueConverter, ValueConverter, type CstNode, type GrammarAST, type ValueType } from 'langium';

import { MICRO_SIGN } from './interpreter/si-prefixes.js';

/** The Greek small letter mu U+03BC, a second spelling of micro. */
const GREEK_MU = 'μ';

/** An escape in a string. The group is the code of a character that is written as `\u` and four digits. */
const ESCAPE = /\\(?:u([0-9a-fA-F]{4})|[\s\S])/g;

/**
 * Converts names and strings as Xtext's `ValueConverterService` does: a name loses its quotes, so
 *   `'a.b'`, `a.b` and `'a'.'b'` are the same name. The Greek mu as SI prefix becomes the micro sign. An
 *   escape in a string becomes its character, also one such as `\u0041`, which Langium does not know.
 */
export class EvoalValueConverter extends DefaultValueConverter {
    /**
     * @returns The value of the text of a rule: a name without its quotes, the micro sign for the
     *   Greek mu as SI prefix, a string with the characters of its escapes, and Langium's value for
     *   the other rules.
     */
    protected override runConverter(rule: GrammarAST.AbstractRule, input: string, cstNode: CstNode): ValueType {
        switch(rule.name) {
            case 'StringOrId':
            case 'ImportTarget':
                return withoutEnclosingQuotes(input);
            case 'QualifiedName':
                // the parts are converted by StringOrId already, the quotes left are inside a name
                return input.replaceAll("'", '');
            case 'SiPrefixRule':
                return input === GREEK_MU ? MICRO_SIGN : input;
            case 'STRING':
                return textOfString(input);
            default:
                return super.runConverter(rule, input, cstNode);
        }
    }
}

/**
 * @returns The text of the string, without the quotes around it and with the characters of its escapes,
 *   e.g. `A` for `"\u0041"`. The check of the escapes reports those that Java does not know.
 */
function textOfString(string: string): string {
    return string.substring(1, string.length - 1)
                 .replace(ESCAPE, (escape, code: string | undefined) => {
                     return code === undefined
                            ? ValueConverter.convertString(`"${escape}"`)
                            : String.fromCharCode(Number.parseInt(code, 16));
                 });
}

/**
 * @returns The name without the quotes around it, e.g. `a` for `'a'`. Escapes stay as they are.
 */
function withoutEnclosingQuotes(name: string): string {
    return name.startsWith("'") ? name.substring(1, name.length - 1) : name;
}
