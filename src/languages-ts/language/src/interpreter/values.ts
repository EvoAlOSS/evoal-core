import { isAstNode, type AstNode } from 'langium';

import { isDefinition, isInstance } from '../generated/ast.js';

/** An integer of the languages, an `int` of Java. */
export interface IntValue {
    readonly kind: 'int';
    readonly value: number;
}

/** A 64-bit integer, which only the modulo of reals gives, a `long` of Java. */
export interface LongValue {
    readonly kind: 'long';
    readonly value: bigint;
}

/** A real number, a `double` of Java. */
export interface RealValue {
    readonly kind: 'real';
    readonly value: number;
}

/**
 * A number with the kind that it has in Java, so that the results and the messages are the same.
 */
export type NumberValue = IntValue | LongValue | RealValue;

/**
 * A value of an expression: a number, a text, a boolean, a list or a node of the syntax tree. A node is an
 *   instance, a definition, e.g. an enum literal or the data of a reference, a generator step, or what a
 *   path selects, e.g. a module.
 */
export type Value = NumberValue | string | boolean | AstNode | readonly Value[];

/** The largest `int` of Java. */
export const LARGEST_INT = 2147483647;

/** The smallest `int` of Java. */
export const SMALLEST_INT = -2147483648;

/** The smallest absolute value that Java writes without an exponent. */
const SMALLEST_PLAIN_REAL = 1e-3;

/** The absolute value from which on Java writes a real with an exponent. */
const SMALLEST_LARGE_REAL = 1e7;

/**
 * @returns The integer. The number has to be whole and in the range of `int`.
 */
export function intOf(value: number): IntValue {
    return { kind: 'int', value };
}

/**
 * @returns The 64-bit integer. The number has to be in the range of `long`.
 */
export function longOf(value: bigint): LongValue {
    return { kind: 'long', value };
}

/**
 * @returns The real number.
 */
export function realOf(value: number): RealValue {
    return { kind: 'real', value };
}

/**
 * @returns Whether the value is a list, the value of an array.
 */
export function isList(value: Value): value is readonly Value[] {
    return Array.isArray(value);
}

/**
 * @returns Whether the value is an instance, a definition or another node of the syntax tree.
 */
export function isNode(value: Value): value is AstNode {
    return isAstNode(value);
}

/**
 * @returns Whether the value is a number.
 */
export function isNumber(value: Value): value is NumberValue {
    return typeof value === 'object' && 'kind' in value;
}

/**
 * @returns Whether the number is whole and in the range of `int`, so that an `int` can hold it.
 */
export function fitsInt(value: NumberValue): boolean {
    const number = toDouble(value);

    return Number.isInteger(number) && number >= SMALLEST_INT && number <= LARGEST_INT;
}

/**
 * @returns The number as a real.
 */
export function toDouble(value: NumberValue): number {
    return Number(value.value);
}

/**
 * @returns Whether the values are equal as `equals` of Java says: numbers of different kinds are not.
 */
export function isSameValue(left: Value, right: Value): boolean {
    if(isList(left) && isList(right)) {
        return left.length === right.length && left.every((element, index) => isSameValue(element, right[index]));
    }

    if(isList(left) || isList(right)) {
        return false;
    }

    if(isNumber(left) && isNumber(right)) {
        return left.kind === right.kind && Object.is(left.value, right.value);
    }

    return left === right;
}

/**
 * @returns The real as `Double.toString` of Java writes it, e.g. `1.0`, `1.0E-4` or `1.2E7`.
 */
export function textOfReal(value: number): string {
    if(!Number.isFinite(value)) {
        return String(value);
    }

    if(value === 0) {
        return Object.is(value, -0) ? '-0.0' : '0.0';
    }

    const sign = value < 0 ? '-' : '';
    const [digits, exponent] = decimalOf(Math.abs(value));
    const isPlain = Math.abs(value) >= SMALLEST_PLAIN_REAL && Math.abs(value) < SMALLEST_LARGE_REAL;
    if(!isPlain) {
        return `${sign}${digits[0]}.${digits.substring(1) || '0'}E${exponent}`;
    }

    if(exponent < 0) {
        return `${sign}0.${'0'.repeat(-exponent - 1)}${digits}`;
    }

    const whole = digits.substring(0, exponent + 1)
                        .padEnd(exponent + 1, '0');
    const fraction = digits.substring(exponent + 1) || '0';

    return `${sign}${whole}.${fraction}`;
}

/**
 * @returns The shortest digits that name the positive real and the exponent of the first one. As in
 *   Java, a number with one digit is the closest one with two digits, e.g. 4.9E-324.
 */
function decimalOf(value: number): [digits: string, exponent: number] {
    const shortest = value.toExponential();
    const hasOneDigit = !shortest.includes('.');
    const text = hasOneDigit ? value.toExponential(1) : shortest;
    const [mantissa, exponent] = text.split('e');
    const digits = mantissa.replace('.', '')
                           .replace(/(?<=.)0+$/, '');

    return [digits, Number(exponent)];
}

/**
 * @returns The value as Java writes it, e.g. `1.0`, `[1, 2]` or a text without quotes. An instance and
 *   a definition have their name in quotes, e.g. `'red'`.
 */
export function textOfValue(value: Value): string {
    if(isList(value)) {
        return `[${value.map(textOfValue).join(', ')}]`;
    }

    if(isNode(value)) {
        return textOfNode(value);
    }

    if(!isNumber(value)) {
        return String(value);
    }

    return value.kind === 'real' ? textOfReal(value.value) : String(value.value);
}

/**
 * @returns The name of the node in quotes, that of its type for an instance, or its class if it has
 *   neither.
 */
function textOfNode(node: AstNode): string {
    const name = isInstance(node) ? node.definition?.$refText : undefined;
    const definitionName = isDefinition(node) ? node.name : undefined;
    const text = (name ?? definitionName)?.replaceAll("'", '');

    return text === undefined ? node.$type : `'${text}'`;
}
