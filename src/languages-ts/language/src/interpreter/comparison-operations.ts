import {
    isEnumDefinition,
    isEnumLiteralDefinition,
    type ComparisonOperator,
    type EnumDefinition,
    type EnumLiteralDefinition
} from '../generated/ast.js';
import { qualifiedNameOf } from '../names.js';
import { computed, incomplete, invalid, notComputable, type Evaluation, type Invalid } from './evaluation.js';
import { isEqual } from './logical-operations.js';
import { isNumber, textOfValue, toDouble, type NumberValue, type Value } from './values.js';

/**
 * Compares the values as Java's `ComparisonOperations`:
 *
 * - An enum literal is compared only with a literal of the same enum. The literals of an ordinal enum
 *   have an order, the one of their definition. Any other comparison of a literal is invalid.
 * - Other values are equal as {@link isEqual} says, and only numbers have an order.
 *
 * @returns Whether the comparison is true.
 */
export function compare(left: Value, operator: ComparisonOperator, right: Value): Evaluation<boolean> {
    if(isEnumLiteral(left) || isEnumLiteral(right)) {
        return compareLiterals(left, operator, right);
    }

    if(operator === '=' || operator === '!=') {
        const isEqualValue = isEqual(left, right);

        return computed(isEqualValue === (operator === '='));
    }

    if(!isNumber(left) || !isNumber(right)) {
        return notComputable(`${describe(left)} and ${describe(right)} have no order`);
    }

    const result = isOrdered(compareNumbers(left, right), operator);

    return computed(result);
}

/**
 * @returns Whether the first number is larger (1), smaller (-1) or neither (0), NaN if one is NaN.
 */
export function compareNumbers(left: NumberValue, right: NumberValue): number {
    const isReal = left.kind === 'real' || right.kind === 'real';
    const first = isReal ? toDouble(left) : left.value;
    const second = isReal ? toDouble(right) : right.value;
    if(first > second) {
        return 1;
    }

    if(first < second) {
        return -1;
    }

    return first == second ? 0 : Number.NaN;
}

/**
 * @returns Whether the operator compares an order, e.g. `<`.
 */
export function isOrder(operator: ComparisonOperator): boolean {
    return operator !== '=' && operator !== '!=';
}

/**
 * Compares two enum literals by the positions in their enum.
 */
function compareLiterals(left: Value, operator: ComparisonOperator, right: Value): Evaluation<boolean> {
    if(!isEnumLiteral(left) || !isEnumLiteral(right)) {
        return invalidComparison(left, right, 'both have to be literals of the same enum');
    }

    const leftEnum = enumOf(left);
    const rightEnum = enumOf(right);
    if(leftEnum === undefined || rightEnum === undefined) {
        return incomplete('a literal has no enum');
    }

    // a file can be loaded twice, e.g. from a folder and from a jar, so the names decide
    if(qualifiedNameOf(leftEnum) !== qualifiedNameOf(rightEnum)) {
        return invalidComparison(left, right, 'both have to be literals of the same enum');
    }

    if(isOrder(operator) && leftEnum.scale !== 'ordinal') {
        return invalidComparison(left, right, `the literals of the nominal enum '${leftEnum.name}' have no order`);
    }

    const difference = positionOf(left, leftEnum) - positionOf(right, rightEnum);
    const result = isOrdered(Math.sign(difference), operator);

    return computed(result);
}

/**
 * @returns The value as an expression would state it, e.g. `'colour.red'` or `"red"`.
 */
function describe(value: Value): string {
    if(isEnumLiteral(value)) {
        return `'${enumOf(value)?.name}.${value.name}'`;
    }

    return typeof value === 'string' ? `"${value}"` : textOfValue(value);
}

/**
 * @returns The enum of the literal.
 */
function enumOf(literal: EnumLiteralDefinition): EnumDefinition | undefined {
    return isEnumDefinition(literal.$container) ? literal.$container : undefined;
}

/**
 * @returns The invalid evaluation of a comparison with the reason.
 */
function invalidComparison(left: Value, right: Value, reason: string): Invalid {
    return invalid(`Cannot compare ${describe(left)} with ${describe(right)}: ${reason}.`);
}

function isEnumLiteral(value: Value): value is EnumLiteralDefinition {
    return isEnumLiteralDefinition(value);
}

/**
 * @returns Whether the operator accepts the comparison, e.g. `<` accepts -1. NaN is only unequal.
 */
function isOrdered(comparison: number, operator: ComparisonOperator): boolean {
    switch(operator) {
        case '=': return comparison === 0;
        case '!=': return comparison !== 0;
        case '<': return comparison < 0;
        case '<=': return comparison <= 0;
        case '>': return comparison > 0;
        case '>=': return comparison >= 0;
    }
}

/**
 * @returns The position of the literal in its enum.
 */
function positionOf(literal: EnumLiteralDefinition, definition: EnumDefinition): number {
    return definition.literals.findIndex(candidate => candidate.name === literal.name);
}
