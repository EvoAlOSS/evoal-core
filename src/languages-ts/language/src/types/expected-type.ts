import {
    isAddOrSubtractExpression,
    isAndExpression,
    isArrayExpression,
    isAttribute,
    isAttributeDefinition,
    isCall,
    isComparisonExpression,
    isConstantDefinition,
    isCounterRange,
    isMultiplyDivideModuloExpression,
    isNotExpression,
    isOrExpression,
    isPartialComparisonExpression,
    isPowerOfExpression,
    isSplitTarget,
    isTargetGoal,
    isUnaryAddOrSubtractExpression,
    isWriteStatement,
    isXorExpression,
    type AddOrSubtractExpression,
    type ArrayExpression,
    type Call,
    type ComparisonExpression,
    type ComparisonOperator,
    type Expression,
    type MultiplyDivideModuloExpression,
    type PartialComparisonExpression,
    type TargetGoal
} from '../generated/ast.js';
import { isOrder } from '../interpreter/comparison-operations.js';
import { qualifiedNameOf } from '../names.js';
import { BOOLEAN, INT, REAL, type EvoalType } from './evoal-type.js';
import { hasOrder } from './operand-types.js';
import { declaredType, operandTypeOf, typeOfChain, typeOfComparisons } from './type-inference.js';

/** A number, and a value with an order: a number or a literal of an ordinal enum. Only operators expect them. */
export interface OperandType {
    readonly kind: 'number' | 'ordered';
}

/**
 * What the context of an expression asks for.
 */
export interface Expectation {
    /** What asks for the type, as the messages name it, e.g. `'rate'` for an attribute. */
    readonly subject: string;

    readonly type: EvoalType | OperandType;

    /** Whether an operator asks for it. Data counts as its values then. */
    readonly isOperand?: boolean;

    /** Whether the value is the one of a constant or an element of it. A run does not convert it to the type. */
    readonly isConstant?: boolean;
}

/** The attribute whose `expression` is a condition. */
const CONDITION = 'de.evoal.core.constraints.MultiVariateConstraint.expression';

const NUMBER: OperandType = { kind: 'number' };

const ORDERED: OperandType = { kind: 'ordered' };

/** What the properties of a counter range are, for the messages. */
const RANGE_SUBJECTS: ReadonlyMap<string | undefined, string> = new Map([
    ['start', 'The start of a loop'],
    ['end', 'The end of a loop'],
    ['increment', 'The increment of a loop']
]);

/**
 * @returns What the context of the expression asks for: the declared type of an attribute, a constant or a
 *   parameter, the elements of an array, the operands of an operator, the numbers of a loop, the number of
 *   samples, the share of a file of a split or the target of a goal. It is `undefined` if the context takes
 *   anything or if the type that it asks for is not known.
 */
export function expectationOf(expression: Expression): Expectation | undefined {
    const container = expression.$container;
    if(isAttribute(container)) {
        const definition = container.definition?.ref;
        if(definition === undefined) {
            return undefined;
        }

        const subject = `'${definition.name}'`;
        const isCondition = qualifiedNameOf(definition) === CONDITION;

        return isCondition ? { subject, type: BOOLEAN } : declared(subject, definition.type);
    }

    // the annotations of an attribute are no values of it
    const isValue = expression.$containerProperty !== 'constraints';
    const isDeclared = isAttributeDefinition(container) || isConstantDefinition(container);
    if(isDeclared && isValue) {
        const expectation = declared(`'${container.name}'`, container.type);

        return { ...expectation, isConstant: isConstantDefinition(container) };
    }

    if(isCounterRange(container)) {
        const subject = RANGE_SUBJECTS.get(expression.$containerProperty) ?? 'A loop';

        return { subject, type: INT };
    }

    if(isWriteStatement(container) && expression.$containerProperty === 'count') {
        return { subject: 'The number of samples', type: INT };
    }

    if(isSplitTarget(container)) {
        return { subject: `The share of "${container.file}"`, type: REAL };
    }

    if(isTargetGoal(container) && expression.$containerProperty === 'value') {
        return expectationOfTarget(container);
    }

    if(isCall(container)) {
        return expectationOfArgument(container, expression);
    }

    return isArrayExpression(container) ? expectationOfElement(container) : expectationOfOperand(expression);
}

/**
 * @returns The expectation of the declared type.
 */
function declared(subject: string, type: Parameters<typeof declaredType>[0]): Expectation {
    return { subject, type: declaredType(type) };
}

/**
 * @returns What the parameter of the function asks for. An argument too many has no parameter.
 */
function expectationOfArgument(call: Call, argument: Expression): Expectation | undefined {
    const definition = call.function?.ref;
    const parameter = definition?.parameters[argument.$containerIndex ?? 0];
    if(definition === undefined || parameter === undefined) {
        return undefined;
    }

    return declared(`The parameter '${parameter.name}' of '${definition.name}'`, parameter.type);
}

/**
 * @returns What the context of the array asks for its elements.
 */
function expectationOfElement(array: ArrayExpression): Expectation | undefined {
    const expectation = expectationOf(array);

    return expectation?.type.kind === 'array'
           ? { ...expectation, type: expectation.type.elements }
           : undefined;
}

/**
 * @returns What the operator asks for its operand, `undefined` if the expression is no operand.
 */
function expectationOfOperand(expression: Expression): Expectation | undefined {
    const container = expression.$container;
    if(isAndExpression(container)) {
        return operand('AND', BOOLEAN);
    }

    if(isOrExpression(container)) {
        return operand('OR', BOOLEAN);
    }

    if(isXorExpression(container)) {
        return operand('XOR', BOOLEAN);
    }

    if(isNotExpression(container)) {
        return operand('!', BOOLEAN);
    }

    if(isPowerOfExpression(container)) {
        return operand('^', NUMBER);
    }

    if(isUnaryAddOrSubtractExpression(container)) {
        return operand(container.operators[0], NUMBER);
    }

    if(isAddOrSubtractExpression(container) || isMultiplyDivideModuloExpression(container)) {
        return expectationOfChain(container, expression);
    }

    if(isPartialComparisonExpression(container)) {
        return expectationOfComparison(container);
    }

    return isComparisonExpression(container) ? expectationOfLeftSide(container) : undefined;
}

/**
 * @returns What the operator next to the operand asks for: a number, but `+` takes anything if one side is a
 *   text or the other side can be one.
 */
function expectationOfChain(chain: AddOrSubtractExpression | MultiplyDivideModuloExpression,
                            expression: Expression): Expectation | undefined {
    const isLeft = expression.$containerProperty === 'leftOperand';
    const index = isLeft ? 0 : expression.$containerIndex ?? 0;
    const operator = chain.operators[index];
    const other = isLeft ? operandTypeOf(chain.operands[0]) : typeOfChain(chain, index);
    const isText = operandTypeOf(expression).kind === 'string' || other.kind === 'string';
    const joinsTexts = operator === '+' && (isText || other.kind === 'unknown');

    return joinsTexts ? undefined : operand(operator, NUMBER);
}

/**
 * @returns What the comparison asks for its right side: a literal of the enum if the left side is one, and a
 *   value with an order for an order. If the left side already does not fit, that one is the mistake.
 */
function expectationOfComparison(comparison: PartialComparisonExpression): Expectation | undefined {
    const chain = comparison.$container as ComparisonExpression;
    const left = typeOfComparisons(chain, comparison.$containerIndex ?? 0);
    const operator = comparison.operator;
    if(isOrder(operator) && !hasOrder(left)) {
        return undefined;
    }

    if(left.kind === 'enum') {
        return operand(operator, left);
    }

    if(left.kind === 'unknown') {
        return isOrder(operator) ? operand(operator, ORDERED) : undefined;
    }

    return isOrder(operator) ? operand(operator, NUMBER) : undefined;
}

/**
 * @returns What the first comparison asks for its left side: a value with an order for an order, and a literal of
 *   the enum if only the right side is one.
 */
function expectationOfLeftSide(chain: ComparisonExpression): Expectation | undefined {
    const [comparison] = chain.comparison;
    if(comparison === undefined) {
        return undefined;
    }

    const operator: ComparisonOperator = comparison.operator;
    if(isOrder(operator)) {
        return operand(operator, ORDERED);
    }

    const left = operandTypeOf(chain.leftOperand);
    const right = operandTypeOf(comparison.subExpression);
    const isOnlyRightLiteral = left.kind !== 'enum' && right.kind === 'enum';

    return isOnlyRightLiteral ? operand(operator, right) : undefined;
}

/**
 * @returns The expectation of a number for the target of the goal.
 */
function expectationOfTarget(goal: TargetGoal): Expectation {
    const name = goal.data?.definition?.ref?.name;
    const subject = name === undefined ? 'The target of a goal' : `The target of '${name}'`;

    return { subject, type: NUMBER };
}

/**
 * @returns The expectation of the operator.
 */
function operand(operator: string, type: Expectation['type']): Expectation {
    return { subject: `The operator '${operator}'`, type, isOperand: true };
}
