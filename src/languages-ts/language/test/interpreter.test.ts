import type { AstNode } from 'langium';
import { describe, expect, test } from 'vitest';

import {
    isAddOrSubtractExpression,
    isArrayExpression,
    isMultiplyDivideModuloExpression
} from '../src/generated/ast.js';
import { add, modulo, multiply, power, subtract } from '../src/interpreter/arithmetic.js';
import {
    AST_FEATURES,
    AstSwitch,
    intOf,
    longOf,
    realOf,
    textOfExpression,
    textOfReal
} from '../src/interpreter/index.js';
import { isEqual } from '../src/interpreter/logical-operations.js';
import { describeEvaluation, evaluate, expressionOf, moduleOf } from './expressions.js';

/** Records which methods a node visits, and lets one of them give the result. */
class RecordingSwitch extends AstSwitch<string> {
    readonly visited: string[] = [];

    constructor(private readonly handled: string | undefined) {
        super();
    }

    override caseAttributeDefinition(): string | undefined {
        return this.visit('AttributeDefinition');
    }

    override caseDefinition(): string | undefined {
        return this.visit('Definition');
    }

    override caseValueDefinition(): string | undefined {
        return this.visit('ValueDefinition');
    }

    override defaultCase(node: AstNode): string {
        return `default of ${node.$type}`;
    }

    private visit(name: string): string | undefined {
        this.visited.push(name);

        return this.handled === name ? name : undefined;
    }
}

async function expectValue(expression: string, expected: string): Promise<void> {
    // when
    const evaluation = await evaluate(expression);

    // then
    expect(describeEvaluation(evaluation)).toBe(expected);
}

describe('given the generated visitor', () => {
    test('a node visits its class, then the supertypes, then the default', async () => {
        // given
        const module = await moduleOf("type 'T' { 'a' : integer; }");
        const attribute = module.types[0].attributes[0];
        const visitor = new RecordingSwitch(undefined);

        // when
        const result = visitor.doSwitch(attribute);

        // then
        expect(visitor.visited).toEqual(['AttributeDefinition', 'ValueDefinition', 'Definition']);
        expect(result).toBe('default of AttributeDefinition');
    });

    test('the first method with a result ends the visit', async () => {
        // given
        const module = await moduleOf("type 'T' { 'a' : integer; }");
        const attribute = module.types[0].attributes[0];
        const visitor = new RecordingSwitch('ValueDefinition');

        // when
        const result = visitor.doSwitch(attribute);

        // then
        expect(visitor.visited).toEqual(['AttributeDefinition', 'ValueDefinition']);
        expect(result).toBe('ValueDefinition');
    });

    test('a node of an unknown class has the default', () => {
        // given
        const visitor = new RecordingSwitch(undefined);

        // when
        const result = visitor.doSwitch({ $type: 'Unknown' });

        // then
        expect(result).toBe('default of Unknown');
    });

    test('every class has a method', () => {
        // given
        const methods = Object.getOwnPropertyNames(AstSwitch.prototype);

        // when
        const missing = [...AST_FEATURES.keys()].filter(name => !methods.includes(`case${name}`));

        // then
        expect(AST_FEATURES.size).toBeGreaterThan(80);
        expect(missing).toEqual([]);
    });

    test('the features are in the order of the metamodels, inherited ones first, with their defaults', () => {
        // when
        const features = AST_FEATURES.get('UntypedBaseDataDescription');

        // then
        expect(features).toEqual([
            { name: 'constraints', isContainment: true, isRequired: false },
            { name: 'name', isContainment: false, isRequired: false },
            { name: 'representation', isContainment: false, isRequired: true, defaultValue: 'real' },
            { name: 'scale', isContainment: false, isRequired: false, defaultValue: 'nominal' }
        ]);
    });
});

describe('given an arithmetic expression', () => {
    test.each([
        ['1 / 5', 'real 0.2'],
        ['10 / 2', 'real 5.0'],
        ['1 / 0', 'real Infinity'],
        ['-4', 'int -4'],
        ['- 4', 'int -4'],
        ['-5.12', 'real -5.12'],
        ['4 - -3', 'int 7'],
        ['1.0e-4', 'real 1.0E-4'],
        ['-2e-4', 'real -2.0E-4'],
        ['10 - 3 - 2', 'int 5'],
        ['2 * 5 * 4', 'int 40'],
        ['- - 4', 'int 4'],
        ['4-1', 'int 3'],
        ['4.0-1.5', 'real 2.5'],
        ['1 / 2 * 4', 'real 2.0'],
        ['2 ^ 3', 'int 8'],
        ['2 ^ 3 ^ 2', 'int 512'],
        ['2 ^ -1', 'real 0.5'],
        ['-2^2', 'int 4'],
        ['-(2^2)', 'int -4'],
        ['(2^3)^2', 'int 64'],
        ['1 + 2 * 3', 'int 7'],
        ['(1 + 2) * 3', 'int 9'],
        ['2.0 ^ 2', 'real 4.0'],
        ['10 % 3', 'int 1'],
        ['-10 % 3', 'int -1'],
        ['5.5 % 2.0', 'long 1'],
        ['5.5 % 2.0 + 1', 'long 2'],
        ['2147483647 + 1', 'int -2147483648'],
        ['2147483647 * 2', 'int -2'],
        ["'three' * 2", 'int 6'],
        ['[1 + 1, 2 * 3, 1 / 2]', '[2, 6, 0.5]'],
        ['[]', '[]']
    ])('%s is %s, as in Java', expectValue);

    test.each(['1 % 0', '1.0 % 0.5', '-"a"', '"a" - 1', 'true * 2', '1 + true', "'f'()", 'path "."'])(
        '%s has no value before the run', async expression => {
            await expectValue(expression, 'not computable');
        });

    test.each(["'first'", "'missing' + 1", "data 'missing'", '1.0 x', '2147483648'])('%s is incomplete', async expression => {
        await expectValue(expression, 'incomplete');
    });

    test('a large exponent does not block the editor', async () => {
        // given
        const start = performance.now();
        const expected = BigInt.asIntN(32, powerModulo(3n, 2147483647n, 1n << 32n));

        // when
        const even = await evaluate('2 ^ 2000000000');
        const odd = await evaluate('3 ^ 2147483647');

        // then: the results of the loop in Java, modulo 2^32
        expect(describeEvaluation(even)).toBe('int 0');
        expect(describeEvaluation(odd)).toBe(`int ${expected}`);
        expect(performance.now() - start).toBeLessThan(2000);
    });
});

/**
 * @returns The power modulo the number, for the expected result of a large exponent.
 */
function powerModulo(base: bigint, exponent: bigint, modulus: bigint): bigint {
    if(exponent === 0n) {
        return 1n;
    }

    const half = powerModulo(base * base % modulus, exponent / 2n, modulus);

    return exponent % 2n === 1n ? half * base % modulus : half;
}

describe('given constants that use others', () => {
    /**
     * @returns The definitions of `c0` to `c30`. Each but the first is the sum of the one before and itself.
     */
    function chain(first: string): string {
        const others = Array.from({ length: 30 },
                                  (_, index) => `const integer 'c${index + 1}' := 'c${index}' + 'c${index}';`);

        return `const integer 'c0' := ${first}; ${others.join(' ')}`;
    }

    test('each is evaluated once', async () => {
        // when
        const evaluation = await evaluate("'c30'", chain('1'));

        // then
        expect(describeEvaluation(evaluation)).toBe('int 1073741824');
    });

    test('constants that use each other have no value', async () => {
        // when
        const evaluation = await evaluate("'c30'", chain("'c30'"));

        // then
        expect(describeEvaluation(evaluation)).toBe('incomplete');
    });
});

describe('given a number with an exponent', () => {
    test.each([
        ['1E-7', 'real 1.0E-7'],
        ['1e-7', 'real 1.0E-7'],
        ['1E7', 'real 1.0E7'],
        ['1E+7', 'real 1.0E7'],
        ['1e+7', 'real 1.0E7'],
        ['2.5E-3', 'real 0.0025']
    ])('%s is %s', expectValue);
});

describe('given a number with an SI prefix', () => {
    test.each([
        ['100M', 'int 100000000'],
        ['100 M', 'int 100000000'],
        ['2da', 'int 20'],
        ['2.5 k', 'real 2500.0'],
        ['280µ', 'real 2.8E-4'],
        ['2 E', 'real 2.0E18'],
        ['5k', 'int 5000'],
        ['3000m', 'int 3'],
        ['1500m', 'real 1.5'],
        ['100µ', 'real 1.0E-4'],
        ['100μ', 'real 1.0E-4'],
        ['5G', 'real 5.0E9'],
        ['100.0µ', 'real 1.0E-4'],
        ['5.0k', 'real 5000.0']
    ])('%s is %s', expectValue);

    test.each([
        ['Q', 30], ['R', 27], ['Y', 24], ['Z', 21], ['E', 18], ['P', 15], ['T', 12], ['G', 9], ['M', 6], ['k', 3],
        ['h', 2], ['da', 1], ['d', -1], ['c', -2], ['m', -3], ['µ', -6], ['n', -9], ['p', -12], ['f', -15],
        ['a', -18], ['z', -21], ['y', -24], ['r', -27], ['q', -30]
    ])('%s scales by 10^%i', async (symbol, exponent) => {
        const scaled = Number(`2.5E${exponent}`);

        await expectValue(`2.5 ${symbol}`, `real ${textOfReal(scaled)}`);
    });
});

describe('given a text', () => {
    test.each([
        ['"a" + "b"', 'ab'],
        ['"a" + 1.0', 'a1.0'],
        ['1 + 2 + "a"', '3a'],
        ['"a" + 1 + 2', 'a12'],
        ['"a" + true', 'atrue'],
        ['"a" + [1, 2.0]', 'a[1, 2.0]']
    ])('%s is %s', expectValue);
});

describe('given a real of Java', () => {
    test.each([
        [1, '1.0'],
        [100, '100.0'],
        [0.001, '0.001'],
        [0.00099, '9.9E-4'],
        [9999999, '9999999.0'],
        [10000000, '1.0E7'],
        [12345678.9, '1.23456789E7'],
        [0.1 + 0.2, '0.30000000000000004'],
        [1e21, '1.0E21'],
        [2e23, '2.0E23'],
        [5e-324, '4.9E-324'],
        [Number.MAX_VALUE, '1.7976931348623157E308'],
        [-0, '-0.0'],
        [0, '0.0'],
        [-1.5, '-1.5'],
        [Number.NaN, 'NaN'],
        [Number.NEGATIVE_INFINITY, '-Infinity']
    ])('%d is written as %s', (value, expected) => {
        expect(textOfReal(value)).toBe(expected);
    });
});

describe('given a logical expression', () => {
    test.each([
        ['true XOR false', 'true'],
        ['true XOR true', 'false'],
        ['true XOR true XOR true', 'true'],
        ['true XOR false XOR false', 'true'],
        ['false XOR false XOR false', 'false'],
        ['1 < 2 XOR 3 < 2', 'true'],
        ['true AND true AND true', 'true'],
        ['true AND false AND true', 'false'],
        ['false OR false OR true', 'true'],
        ['false OR false', 'false'],
        ['! true', 'false'],
        ['! 2 < 1', 'true'],
        ['false AND 1', 'false'],
        ['true OR 1', 'true'],
        ["true OR 'missing'", 'true']
    ])('%s is %s', expectValue);

    test.each([
        ['true AND 1', 'invalid: The operands of AND must be boolean, but one is 1 (Integer).'],
        ['false OR 1.0', 'invalid: The operands of OR must be boolean, but one is 1.0 (Double).'],
        ['"a" XOR true', 'invalid: The operands of XOR must be boolean, but one is a (String).'],
        ['! 1', 'invalid: The operands of NOT must be boolean, but one is 1 (Integer).']
    ])('%s is %s', expectValue);
});

describe('given a comparison', () => {
    test.each([
        ['1 = 1.0', 'true'],
        ['1 != 1.0', 'false'],
        ['2 = 2.5', 'false'],
        ['4 / 2 = 2', 'true'],
        ['"a" = "a"', 'true'],
        ['"a" != "b"', 'true'],
        ['1 = "1"', 'false'],
        ['[1, 2] = [1, 2]', 'true'],
        ['[1] = [1.0]', 'false'],
        ['1 <= 1', 'true'],
        ['1.5 > 1', 'true'],
        ["'colour.red' = 'colour.red'", 'true'],
        ["'colour.red' != 'colour.green'", 'true'],
        ["'size.small' < 'size.large'", 'true'],
        ["'size.small' >= 'size.large'", 'false']
    ])('%s is %s', expectValue);

    test.each([
        ["'colour.red' = \"red\"",
         "invalid: Cannot compare 'colour.red' with \"red\": both have to be literals of the same enum."],
        ["'size.small' = 'other.small'",
         "invalid: Cannot compare 'size.small' with 'other.small': both have to be literals of the same enum."],
        ["'colour.red' < 'colour.green'",
         "invalid: Cannot compare 'colour.red' with 'colour.green': the literals of the nominal enum 'colour' have "
         + 'no order.']
    ])('%s is %s', expectValue);

    test.each(['"a" < "b"', '1 < 2 < 3'])('%s has no value, since only numbers have an order', async expression => {
        await expectValue(expression, 'not computable');
    });

    test('NaN equals nothing, and zero equals negative zero', () => {
        expect(isEqual(realOf(Number.NaN), realOf(Number.NaN))).toBe(false);
        expect(isEqual(realOf(0), realOf(-0))).toBe(true);
    });

    test('large longs are compared exactly', () => {
        // given
        const large = (1n << 53n) + 1n;

        // when, then
        expect(isEqual(longOf(large), longOf(large - 1n))).toBe(false);
        expect(isEqual(intOf(3), longOf(3n))).toBe(true);
    });
});

describe('given longs', () => {
    test.each([
        ['sum', add(longOf(7n), longOf(3n)), 'long 10'],
        ['difference', subtract(longOf(10n), intOf(5)), 'long 5'],
        ['product', multiply(longOf(4n), intOf(5)), 'long 20'],
        ['overflow', multiply(longOf(1n << 62n), longOf(2n)), 'long -9223372036854775808'],
        ['remainder', modulo(longOf(14n), longOf(3n)), 'long 2'],
        ['power', power(longOf(3n), longOf(3n)), 'long 27'],
        ['power with a negative exponent', power(longOf(2n), longOf(-2n)), 'real 0.25'],
        ['remainder of a number beyond the range', modulo(realOf(1e30), intOf(10)), 'long 7']
    ])('the %s is as in Java', (_, evaluation, expected) => {
        expect(describeEvaluation(evaluation)).toBe(expected);
    });
});

describe('given the text of an expression', () => {
    test.each([
        ['1 + 2 < 3 AND !(true = false)', '1 + 2 < 3 AND !(true = false)'],
        ['2.5   * /* factor */ 2.0', '2.5 * 2.0'],
        ['1\n   + // a comment\n   2', '1 + 2'],
        ['-1.0', '-1.0'],
        ["'T' { 'a'   := 1; }", "'T' { 'a' := 1; }"]
    ])('%j is written as %j', async (text, expected) => {
        // given
        const expression = await expressionOf(text);

        // when, then
        expect(textOfExpression(expression)).toBe(expected);
    });

    test('an operand in parentheses has them', async () => {
        // given
        const product = await expressionOf('(1 + 2) * (3 - 4)');
        if(!isMultiplyDivideModuloExpression(product)) {
            throw new Error('The expression is no product.');
        }

        // when, then
        expect(textOfExpression(product)).toBe('(1 + 2) * (3 - 4)');
        expect(textOfExpression(product.leftOperand)).toBe('(1 + 2)');
        expect(textOfExpression(product.operands[0])).toBe('(3 - 4)');
    });

    test('the operands do not contain the operator', async () => {
        // given
        const sum = await expressionOf('2 * 3 + 4 ^ 5');
        if(!isAddOrSubtractExpression(sum)) {
            throw new Error('The expression is no sum.');
        }

        // when, then
        expect(textOfExpression(sum.leftOperand)).toBe('2 * 3');
        expect(textOfExpression(sum.operands[0])).toBe('4 ^ 5');
    });

    test('an element of an array is the element', async () => {
        // given
        const array = await expressionOf('[1 + 2, 3]');
        if(!isArrayExpression(array)) {
            throw new Error('The expression is no array.');
        }

        // when, then
        expect(array.values.map(textOfExpression)).toEqual(['1 + 2', '3']);
    });
});
