import type { ComparisonOperator } from '../generated/ast.js';
import { isOrder } from '../interpreter/comparison-operations.js';
import { isNumberType, isSameDefinition, type EvoalType } from './evoal-type.js';

/**
 * @returns Whether the operator can compare values of the types, as Java's `ComparisonOperations`: a literal is
 *   compared only with one of the same enum, and only numbers and the literals of an ordinal enum have an
 *   order. An `unknown` type can be any of them.
 */
export function isComparable(left: EvoalType, operator: ComparisonOperator, right: EvoalType): boolean {
    if(isOrder(operator) && (!hasOrder(left) || !hasOrder(right))) {
        return false;
    }

    if(left.kind === 'unknown' || right.kind === 'unknown') {
        return true;
    }

    if(left.kind === 'enum' && right.kind === 'enum') {
        return isSameDefinition(left.definition, right.definition);
    }

    return left.kind !== 'enum' && right.kind !== 'enum';
}

/**
 * @returns Whether values of the types can be equal: numbers with numbers, otherwise only values of the same
 *   kind. An `unknown` type can be any.
 */
export function canBeEqual(left: EvoalType, right: EvoalType): boolean {
    const isOpen = left.kind === 'unknown' || right.kind === 'unknown';
    const areNumbers = isNumberType(left) && isNumberType(right);

    return isOpen || areNumbers || left.kind === right.kind;
}

/**
 * @returns Whether the values of the type have an order. The ones of an `unknown` type can have one.
 */
export function hasOrder(type: EvoalType): boolean {
    const isOrdinal = type.kind === 'enum' && type.definition.scale === 'ordinal';

    return isNumberType(type) || isOrdinal || type.kind === 'unknown';
}
