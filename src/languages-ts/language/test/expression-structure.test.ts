import { AstUtils, isReference, type AstNode } from 'langium';
import { describe, expect, test } from 'vitest';

import { expressionOf } from './expressions.js';

/**
 * @returns The expression with its operators and values, and its parts in parentheses, e.g.
 *   `AddOrSubtractExpression + (IntegerLiteral 1, IntegerLiteral 2)` for `1 + 2`.
 */
function structureOf(node: AstNode): string {
    const values = Object.entries(node).filter(([name]) => !name.startsWith('$'))
                                       .flatMap(([, value]) => value as unknown[])
                                       .map(value => isReference(value) ? value.$refText : value)
                                       .filter(value => typeof value !== 'object')
                                       .map(String);
    const parts = AstUtils.streamContents(node)
                          .map(structureOf)
                          .toArray();
    const ownText = [node.$type, ...values].join(' ');

    return parts.length === 0 ? ownText : `${ownText} (${parts.join(', ')})`;
}

async function expectStructure(text: string, expected: string): Promise<void> {
    // when
    const expression = await expressionOf(text);

    // then
    expect(structureOf(expression)).toBe(expected);
}

describe('given an expression without operators', () => {
    test.each([
        ['3', 'IntegerLiteral 3'],
        ['[1, (2)]', 'ArrayExpression (IntegerLiteral 1, IntegerLiteral 2)']
    ])('%s has an object for each value only', expectStructure);
});

describe('given an expression with operators', () => {
    test.each([
        ['a negation applies to the comparison after it', '!a = b OR c',
         'OrExpression (NotExpression (ComparisonExpression (ValueDefinitionReference a, PartialComparisonExpression = '
         + '(ValueDefinitionReference b))), ValueDefinitionReference c)'],
        ['a product is an operand of the sum', 'a + b * c',
         'AddOrSubtractExpression + (ValueDefinitionReference a, MultiplyDivideModuloExpression * '
         + '(ValueDefinitionReference b, ValueDefinitionReference c))'],
        ['a repeated operator is one object', '10 - 3 - 2',
         'AddOrSubtractExpression - - (IntegerLiteral 10, IntegerLiteral 3, IntegerLiteral 2)'],
        ['a sign belongs to the base of the power', '-2^2',
         'PowerOfExpression (UnaryAddOrSubtractExpression - (IntegerLiteral 2), IntegerLiteral 2)'],
        ['a power is grouped from the right', '2^3^2',
         'PowerOfExpression (IntegerLiteral 2, PowerOfExpression (IntegerLiteral 3, IntegerLiteral 2))'],
        ['parentheses group their content', '(a + b) * c',
         'MultiplyDivideModuloExpression * (AddOrSubtractExpression + (ValueDefinitionReference a, '
         + 'ValueDefinitionReference b), ValueDefinitionReference c)']
    ])('%s', (_, text, expected) => expectStructure(text, expected));

    test.each([
        ['a^b', 'ValueDefinitionReference a', 'b'],
        ['2^x', 'IntegerLiteral 2', 'x'],
        ['2^k', 'IntegerLiteral 2', 'k'],
        ['a ^ b', 'ValueDefinitionReference a', 'b'],
        ["a^'b'", 'ValueDefinitionReference a', 'b']
    ])('the exponent of %s is a name', async (text, base, exponent) => {
        await expectStructure(text, `PowerOfExpression (${base}, ValueDefinitionReference ${exponent})`);
    });

    test.each(['>', '>=', '=', '!=', '<=', '<'])('the operator of a comparison is %s', async operator => {
        await expectStructure(`1 ${operator} 2`,
                              `ComparisonExpression (IntegerLiteral 1, PartialComparisonExpression ${operator} `
                              + '(IntegerLiteral 2))');
    });
});

describe('given an expression in parentheses', () => {
    test.each(['3', '"text"', 'true', '[1, 2]', '1 + 2', '-3', '1 < 2', 'true OR false'])(
        '%s is the same expression as without them', async text => {
            // given
            const without = await expressionOf(text);

            // when
            const withParentheses = await expressionOf(`((${text}))`);

            // then
            expect(structureOf(withParentheses)).toBe(structureOf(without));
        });
});
