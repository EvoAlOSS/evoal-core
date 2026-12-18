import {
    isCall,
    isComparisonExpression,
    isDataDescriptionModule,
    isPartialComparisonExpression,
    type Call,
    type ComparisonExpression,
    type Expression
} from './generated/ast.js';
import { qualifiedNameOf } from './names.js';

/** The function that declares a constraint in the section `constraints:` of a DDL module. */
const CONSTRAINT = 'de.evoal.optimisation.constraint.constraint';

/**
 * @returns The comparison of the call if it declares a constraint in a DDL module, otherwise `undefined`.
 */
export function comparisonOf(call: Call): Expression | undefined {
    const definition = call.function?.ref;
    const isConstraint = isDataDescriptionModule(call.$container) && definition !== undefined
                         && qualifiedNameOf(definition) === CONSTRAINT;

    return isConstraint ? call.parameters[0] : undefined;
}

/**
 * @returns Whether the expression is a side of the comparison of a constraint, i.e. of one operator at the top of
 *   the constraint, e.g. `data 'x'` and `1` of `data 'x' < 1`. The check of the constraints reports the type of such a
 *   side, so the check of the types leaves it alone.
 */
export function isSideOfAConstraint(expression: Expression): boolean {
    const container = expression.$container;
    const comparison = isPartialComparisonExpression(container) ? container.$container : container;
    const isSide = expression.$containerProperty === 'leftOperand'
                   || expression.$containerProperty === 'subExpression';

    return isSide && isComparisonExpression(comparison) && isComparisonOfAConstraint(comparison);
}

/**
 * @returns Whether the comparison is the one of a constraint and has one operator, e.g. `data 'x' < 1`, and no chain.
 */
export function isComparisonOfAConstraint(comparison: ComparisonExpression): boolean {
    const call = comparison.$container;

    return isCall(call) && comparisonOf(call) === comparison && comparison.comparison.length === 1;
}
