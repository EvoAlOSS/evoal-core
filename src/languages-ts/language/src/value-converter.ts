import { DefaultValueConverter, type CstNode, type GrammarAST, type ValueType } from 'langium';

import { MICRO_SIGN } from './interpreter/si-prefixes.js';

/** The Greek small letter mu U+03BC, a second spelling of micro. */
const GREEK_MU = 'μ';

/**
 * Converts names as Xtext's `ValueConverterService` does: a name loses its quotes, so `'a.b'`,
 *   `a.b` and `'a'.'b'` are the same name. The Greek mu as SI prefix becomes the micro sign.
 */
export class EvoalValueConverter extends DefaultValueConverter {
    /**
     * @returns The value of the text of a rule: a name without its quotes, the micro sign for the
     *   Greek mu as SI prefix, and Langium's value for the other rules.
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
            default:
                return super.runConverter(rule, input, cstNode);
        }
    }
}

/**
 * @returns The name without the quotes around it, e.g. `a` for `'a'`. Escapes stay as they are.
 */
function withoutEnclosingQuotes(name: string): string {
    return name.startsWith("'") ? name.substring(1, name.length - 1) : name;
}
