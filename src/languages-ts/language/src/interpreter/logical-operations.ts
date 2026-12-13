import { andThen, computed, invalid, type Evaluation } from './evaluation.js';
import {
    isList,
    isNode,
    isNumber,
    isSameValue,
    textOfValue,
    toDouble,
    type NumberValue,
    type Value
} from './values.js';

/** The names of the classes of Java's numbers, by the kind of the number. */
const NUMBER_CLASSES: Readonly<Record<NumberValue['kind'], string>> = { int: 'Integer', long: 'Long', real: 'Double' };

/**
 * Evaluates the operands from left to right until one is false, as Java's `LogicalOperations`.
 *
 * @returns Whether every operand is true.
 */
export function and(operands: Iterable<Evaluation>): Evaluation<boolean> {
    for(const operand of operands) {
        const value = toBoolean('AND', operand);
        if(value.kind !== 'value' || !value.value) {
            return value;
        }
    }

    return computed(true);
}

/**
 * @returns Whether both are equal: numbers by their values, whatever their kinds, other values as Java's
 *   `equals` says.
 */
export function isEqual(left: Value, right: Value): boolean {
    if(isNumber(left) && isNumber(right)) {
        const isReal = left.kind === 'real' || right.kind === 'real';

        return isReal ? toDouble(left) === toDouble(right) : BigInt(left.value) === BigInt(right.value);
    }

    return isSameValue(left, right);
}

/**
 * @returns The negated operand.
 */
export function not(operand: Evaluation): Evaluation<boolean> {
    const value = toBoolean('NOT', operand);

    return andThen(value, isTrue => computed(!isTrue));
}

/**
 * Evaluates the operands from left to right until one is true.
 *
 * @returns Whether at least one operand is true.
 */
export function or(operands: Iterable<Evaluation>): Evaluation<boolean> {
    for(const operand of operands) {
        const value = toBoolean('OR', operand);
        if(value.kind !== 'value' || value.value) {
            return value;
        }
    }

    return computed(false);
}

/**
 * @returns Whether an odd number of the operands is true.
 */
export function xor(operands: Iterable<Evaluation>): Evaluation<boolean> {
    let result = false;
    for(const operand of operands) {
        const value = toBoolean('XOR', operand);
        if(value.kind !== 'value') {
            return value;
        }

        result = result !== value.value;
    }

    return computed(result);
}

/**
 * @returns The boolean, or an invalid evaluation that names the operator and the value.
 */
function toBoolean(operator: string, operand: Evaluation): Evaluation<boolean> {
    return andThen(operand, value => {
        if(typeof value === 'boolean') {
            return computed(value);
        }

        const text = textOfValue(value);
        const type = typeNameOf(value);

        return invalid(`The operands of ${operator} must be boolean, but one is ${text} (${type}).`);
    });
}

/**
 * @returns The name of the value's class as in the messages of Java, e.g. `Integer`.
 */
function typeNameOf(value: Value): string {
    if(isList(value)) {
        return 'ArrayList';
    }

    if(isNode(value)) {
        return value.$type;
    }

    return isNumber(value) ? NUMBER_CLASSES[value.kind] : 'String';
}
