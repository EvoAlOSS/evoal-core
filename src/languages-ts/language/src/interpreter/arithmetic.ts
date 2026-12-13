import { computed, notComputable, type Evaluation } from './evaluation.js';
import { intOf, isNumber, longOf, realOf, textOfValue, toDouble, type NumberValue, type Value } from './values.js';

/** The number of bits of a `long` of Java. */
const LONG_BITS = 64;

/** The largest `long` of Java. */
const LARGEST_LONG = (1n << 63n) - 1n;

/** The smallest `long` of Java. */
const SMALLEST_LONG = -(1n << 63n);

/** An operation on two numbers, by the kind that both have after the conversion to a common one. */
interface Operation {
    int(left: number, right: number): NumberValue;
    long(left: bigint, right: bigint): NumberValue;
    real(left: number, right: number): NumberValue;
}

const ADD: Operation = {
    int: (left, right) => intOf((left + right) | 0),
    long: (left, right) => longOf(BigInt.asIntN(LONG_BITS, left + right)),
    real: (left, right) => realOf(left + right)
};

const DIVIDE: Operation = {
    int: (left, right) => realOf(left / right),
    long: (left, right) => realOf(Number(left) / Number(right)),
    real: (left, right) => realOf(left / right)
};

const MODULO: Operation = {
    int: (left, right) => intOf((left % right) | 0),
    long: (left, right) => longOf(left % right),
    real: (left, right) => longOf(toLong(left) % toLong(right))
};

const MULTIPLY: Operation = {
    int: (left, right) => intOf(Math.imul(left, right)),
    long: (left, right) => longOf(BigInt.asIntN(LONG_BITS, left * right)),
    real: (left, right) => realOf(left * right)
};

const POWER: Operation = {
    int: (left, right) => right < 0 ? realOf(left ** right) : intOf(powerOfInt(left, right)),
    long: (left, right) => right < 0n ? realOf(Number(left) ** Number(right)) : longOf(powerOfLong(left, right)),
    real: (left, right) => realOf(left ** right)
};

const SUBTRACT: Operation = {
    int: (left, right) => intOf((left - right) | 0),
    long: (left, right) => longOf(BigInt.asIntN(LONG_BITS, left - right)),
    real: (left, right) => realOf(left - right)
};

/**
 * Computes the operation with the numbers converted to their common kind, as Java's
 *   `ArithmeticNumberOperations`: real if one of them is real, otherwise long if one is long.
 */
function compute(operation: Operation, left: NumberValue, right: NumberValue): NumberValue {
    if(left.kind === 'real' || right.kind === 'real') {
        return operation.real(toDouble(left), toDouble(right));
    }

    if(left.kind === 'int' && right.kind === 'int') {
        return operation.int(left.value, right.value);
    }

    return operation.long(BigInt(left.value), BigInt(right.value));
}

/**
 * @returns The result of the operation, or why it has none: an operand is no number.
 */
function apply(operation: Operation, left: Value, right: Value): Evaluation {
    for(const operand of [left, right]) {
        if(!isNumber(operand)) {
            return notComputable(`${textOfValue(operand)} is no number`);
        }
    }

    const result = compute(operation, left as NumberValue, right as NumberValue);

    return computed(result);
}

/**
 * @returns The sum, an integer that overflows as in Java if both are integers.
 */
export function add(left: Value, right: Value): Evaluation {
    return apply(ADD, left, right);
}

/**
 * @returns The quotient, a real also for two integers: `1 / 5` is 0.2.
 */
export function divide(left: Value, right: Value): Evaluation {
    return apply(DIVIDE, left, right);
}

/**
 * @returns The remainder. As in Java, reals are cut to whole numbers first and give a `long`.
 */
export function modulo(left: Value, right: Value): Evaluation {
    const isDivisionByZero = isNumber(right) && toLong(toDouble(right)) === 0n;
    if(isDivisionByZero) {
        return notComputable('the remainder of a division by zero');
    }

    return apply(MODULO, left, right);
}

/**
 * @returns The product, an integer that overflows as in Java if both are integers.
 */
export function multiply(left: Value, right: Value): Evaluation {
    return apply(MULTIPLY, left, right);
}

/**
 * @returns The power, an integer that overflows as in Java if both are integers and the exponent is
 *   not negative.
 */
export function power(base: Value, exponent: Value): Evaluation {
    return apply(POWER, base, exponent);
}

/**
 * @returns The difference, an integer that overflows as in Java if both are integers.
 */
export function subtract(left: Value, right: Value): Evaluation {
    return apply(SUBTRACT, left, right);
}

/**
 * Computes the power by squaring. A loop up to the exponent, as in Java, has the same result, but
 *   blocks the editor for `2 ^ 2000000000`.
 */
function powerOfInt(base: number, exponent: number): number {
    let result = 1;
    let square = base;
    for(let rest = exponent; rest > 0; rest = Math.floor(rest / 2)) {
        if(rest % 2 === 1) {
            result = Math.imul(result, square);
        }

        square = Math.imul(square, square);
    }

    return result;
}

/**
 * Computes the power by squaring, see {@link powerOfInt}.
 */
function powerOfLong(base: bigint, exponent: bigint): bigint {
    let result = 1n;
    let square = base;
    for(let rest = exponent; rest > 0n; rest /= 2n) {
        if(rest % 2n === 1n) {
            result = BigInt.asIntN(LONG_BITS, result * square);
        }

        square = BigInt.asIntN(LONG_BITS, square * square);
    }

    return result;
}

/**
 * @returns The real as a `long`, as Java converts it: without its fraction, the nearest `long` for a
 *   number beyond the range and 0 for NaN.
 */
function toLong(value: number): bigint {
    if(Number.isNaN(value)) {
        return 0n;
    }

    if(!Number.isFinite(value)) {
        return value < 0 ? SMALLEST_LONG : LARGEST_LONG;
    }

    const whole = BigInt(Math.trunc(value));
    if(whole > LARGEST_LONG) {
        return LARGEST_LONG;
    }

    return whole < SMALLEST_LONG ? SMALLEST_LONG : whole;
}
