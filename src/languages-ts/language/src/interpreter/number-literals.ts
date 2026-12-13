import type { NumberLiteral } from '../generated/ast.js';
import { andThen, computed, incomplete, type Evaluation } from './evaluation.js';
import { SI_PREFIXES } from './si-prefixes.js';
import { intOf, LARGEST_INT, realOf, type NumberValue } from './values.js';

/** A literal with its number, as the grammar defines the two kinds of number literals. */
type Scalable = NumberLiteral & { literal: number };

/**
 * @returns The value of an integer literal, scaled by its SI prefix: an integer if the result is whole and
 *   in the range of `int` (`5k`, `3000m`), otherwise a real (`100µ`, `5G`).
 */
export function valueOfIntegerLiteral(literal: Scalable): Evaluation<NumberValue> {
    if(!(literal.literal <= LARGEST_INT)) {
        return incomplete(`${literal.literal} is too large for an integer`);
    }

    const scaled = scaledValueOf(literal);

    return andThen(scaled, value => {
        const isInt = Number.isInteger(value) && value <= LARGEST_INT;

        return computed(isInt ? intOf(value) : realOf(value));
    });
}

/**
 * @returns The value of a real literal, scaled by its SI prefix.
 */
export function valueOfRealLiteral(literal: Scalable): Evaluation<NumberValue> {
    const scaled = scaledValueOf(literal);

    return andThen(scaled, value => computed(realOf(value)));
}

/**
 * @returns The number scaled by its SI prefix and rounded once, as Java's `BigDecimal`: the prefix shifts
 *   the exponent of the decimal text.
 */
function scaledValueOf(literal: Scalable): Evaluation<number> {
    const power = literal.prefix === undefined ? 0 : SI_PREFIXES.get(literal.prefix);
    if(power === undefined) {
        return incomplete(`the SI prefix '${literal.prefix}' is unknown`);
    }

    const [mantissa, exponent = '0'] = String(literal.literal).split('e');
    const value = Number(`${mantissa}e${Number(exponent) + power}`);

    return Number.isFinite(value) ? computed(value) : incomplete('a number is beyond the range of a real');
}
