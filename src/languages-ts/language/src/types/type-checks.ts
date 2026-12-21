import { AstUtils, type LangiumCoreServices, type ValidationAcceptor } from 'langium';

import { isComparisonOfAConstraint, isSideOfAConstraint } from '../constraints.js';
import {
    isAddOrSubtractExpression,
    isArrayExpression,
    isBooleanLiteral,
    isCall,
    isComparisonExpression,
    isExpression,
    isInstance,
    isNumberLiteral,
    isStringLiteral,
    isValueDefinitionReference,
    type AddOrSubtractExpression,
    type Call,
    type ComparisonExpression,
    type EvoalAstType,
    type Expression,
    type Parameter
} from '../generated/ast.js';
import { isOrder } from '../interpreter/comparison-operations.js';
import type { ConstantEvaluator } from '../interpreter/constant-evaluator.js';
import { fitsInt, isNumber, textOfValue, toDouble, type NumberValue } from '../interpreter/values.js';
import { describeType, isNumberType, isSameDefinition, isSubtype, type EvoalType } from './evoal-type.js';
import { expectationOf, type Expectation } from './expected-type.js';
import { canBeEqual, hasOrder } from './operand-types.js';
import { declaredType, operandTypeOf, typeOf, typeOfChain, typeOfComparisons } from './type-inference.js';

/** A type that the context of an expression asks for. */
type ExpectedType = Expectation['type'];

/** The text of the expected types without parts, for the messages. */
const EXPECTED_KINDS: ReadonlyMap<ExpectedType['kind'], string> = new Map<ExpectedType['kind'], string>([
    ['array', 'an array'],
    ['boolean', 'a boolean'],
    ['data', 'data'],
    ['int', 'an integer'],
    ['literal', 'a literal'],
    ['number', 'a number'],
    ['ordered', 'a number or a literal of an ordinal enum'],
    ['path', 'a path'],
    ['real', 'a real'],
    ['string', 'a string']
]);

/** The kinds of values that the type `literal` takes. A step is part of an `array literal` of a call. */
const LITERAL_KINDS: ReadonlySet<EvoalType['kind']> = new Set(['boolean', 'enum', 'int', 'real', 'step', 'string']);

/**
 * Checks the types of expressions: each against what its context asks for, and the operators and calls inside it.
 */
export class TypeChecks {
    /**
     * @param evaluator Evaluates the numbers that the types leave open, e.g. whether a real is whole.
     */
    constructor(private readonly evaluator: ConstantEvaluator) {
    }

    /**
     * Reports an expression that does not fit what its context asks for. The message of an attribute that expects an
     *   instance or a literal is the one of Java's `AttributeTypeValidator`. A side of the comparison of a constraint
     *   has the error of the check of the constraints instead, which asks for a number.
     */
    checkType(expression: Expression, accept: ValidationAcceptor): void {
        const expectation = isSideOfAConstraint(expression) ? undefined : expectationOf(expression);
        if(expectation === undefined) {
            return;
        }

        const { subject, type: expected } = expectation;
        const checksElements = expected.kind === 'array' && isArrayExpression(expression);
        if(checksElements) {
            // each element is checked by itself
            return;
        }

        const actual = typeIn(expectation, expression);
        if(!fits(actual, expected)) {
            const mismatch = describeMismatch(expression, actual, expected);
            accept('error', `${subject} expects ${describeExpected(expected)}, but ${mismatch}.`, { node: expression });

            return;
        }

        if(expected.kind === 'int') {
            this.checkWholeNumber(expression, actual, expectation, accept);
        }
    }

    /**
     * Reports a number that is no integer where one is expected. The fraction of a division of integers is cut, here
     *   and in a run, so it is no error. Another real that is only known during the run can be whole, so it is an
     *   information.
     */
    private checkWholeNumber(expression: Expression,
                             type: EvoalType,
                             { subject, isConstant }: Expectation,
                             accept: ValidationAcceptor): void {
        const isDivision = type.kind === 'real' && type.isIntDivision;
        const whatRunDoes = isConstant ? 'uses the constant with its fraction' : 'stops at a fraction';
        const evaluation = this.evaluator.evaluate(expression);
        if(evaluation.kind !== 'value' || !isNumber(evaluation.value)) {
            const isOpen = type.kind === 'real' && evaluation.kind === 'notComputable' && !evaluation.isIncomplete;
            if(isOpen && !isDivision) {
                accept('info',
                       `${subject} expects an integer, but the value is a real that is only known during the run. `
                       + `A run ${whatRunDoes}.`,
                       { node: expression });
            }

            return;
        }

        const value = evaluation.value;
        if(fitsInt(value)) {
            return;
        }

        const whole = Math.trunc(toDouble(value));
        const isCut = isDivision && fitsInt({ kind: 'real', value: whole });
        if(!isCut) {
            accept('error', `${subject} expects an integer, but the value is ${describeNumber(value)}.`,
                   { node: expression });
        }
    }

    /**
     * @returns Whether the checks of the types report no error in the expression, so that another check can use its
     *   value. The attributes of an instance inside it are not looked at.
     */
    isWellTyped(expression: Expression): boolean {
        let hasError = false;
        const accept: ValidationAcceptor = severity => {
            hasError ||= severity === 'error';
        };
        const parts = AstUtils.streamAst(expression).iterator();
        for(let part = parts.next(); !part.done && !hasError; part = parts.next()) {
            const node = part.value;
            if(isInstance(node)) {
                parts.prune();
            }

            if(isExpression(node)) {
                this.checkType(node, accept);
            }

            if(isAddOrSubtractExpression(node)) {
                checkChain(node, accept);
            } else if(isComparisonExpression(node)) {
                checkComparisons(node, accept);
            } else if(isCall(node)) {
                checkNumberOfArguments(node, accept);
            }
        }

        return !hasError;
    }
}

/**
 * Registers the checks of the types with the language.
 */
export function registerTypeChecks(services: LangiumCoreServices, checks: TypeChecks): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({
        AddOrSubtractExpression: checkChain,
        Call: checkNumberOfArguments,
        ComparisonExpression: [checkComparisons, checkEquality],
        Expression: checks.checkType
    }, checks);
}

/**
 * Reports an operator whose left side is the result of the operators before it and no number, e.g. the `-` of
 *   `"a" + 1 - 2`. No operand is wrong by itself then.
 */
function checkChain(chain: AddOrSubtractExpression, accept: ValidationAcceptor): void {
    for(const index of chain.operators.keys()) {
        const left = typeOfChain(chain, index);
        const isWrong = index > 0 && chain.operators[index] === '-' && left.kind === 'string';
        if(isWrong) {
            accept('error', "The operator '-' expects a number, but the value on its left is a string.",
                   { node: chain, property: 'operators', index });
        }
    }
}

/**
 * Reports an order whose left side is the result of the comparison before it, e.g. the second `<` of
 *   `1 < 2 < 3`: a boolean has no order.
 */
function checkComparisons(chain: ComparisonExpression, accept: ValidationAcceptor): void {
    for(const [index, comparison] of chain.comparison.entries()) {
        const left = typeOfComparisons(chain, index);
        const isWrong = index > 0 && isOrder(comparison.operator) && !hasOrder(left);
        if(isWrong) {
            accept('error',
                   `The operator '${comparison.operator}' expects a number, but the value on its left is the `
                   + 'boolean of the comparison before it.',
                   { node: comparison, property: 'operator' });
        }
    }
}

/**
 * Reports `=` and `!=` between values that are never equal, e.g. a number and a string, since a run accepts
 *   them. A comparison of an enum literal with another value is an error of {@link TypeChecks.checkType}. The
 *   comparison of a constraint compares only numbers, and the check of the constraints reports each side that is
 *   none.
 */
function checkEquality(chain: ComparisonExpression, accept: ValidationAcceptor): void {
    if(isComparisonOfAConstraint(chain)) {
        return;
    }

    for(const [index, { operator, subExpression }] of chain.comparison.entries()) {
        const left = typeOfComparisons(chain, index);
        const right = operandTypeOf(subExpression);
        const hasLiteral = left.kind === 'enum' || right.kind === 'enum';
        const isDecided = !isOrder(operator) && !hasLiteral && !canBeEqual(left, right);
        if(isDecided) {
            const result = operator === '=';
            accept('warning',
                   `The comparison is always ${!result}: ${describeType(left)} is never equal to `
                   + `${describeType(right)}.`,
                   { node: chain.comparison[index], property: 'operator' });
        }
    }
}

/**
 * Reports a call with more or fewer arguments than the function has parameters. The message of a call with fewer
 *   arguments names the missing parameters and what they take, e.g. the literals of an enum, so that it says what to
 *   write.
 */
function checkNumberOfArguments(call: Call, accept: ValidationAcceptor): void {
    const definition = call.function?.ref;
    if(definition === undefined) {
        return;
    }

    const expected = definition.parameters.length;
    const given = call.parameters.length;
    if(expected !== given) {
        const parameters = expected === 1 ? '1 argument' : `${expected} arguments`;
        const missing = definition.parameters.slice(given).map(describeParameter);
        const hint = missing.length === 0 ? '' : ` Missing: ${missing.join(', ')}.`;
        accept('error', `'${definition.name}' expects ${parameters}, but gets ${given}.${hint}`,
               { node: call, property: 'function' });
    }
}

/**
 * @returns The parameter and what it takes for a message, e.g. `'mean' (one of 'reference-mean.assessment',
 *   'reference-mean.training')` or `'k' (an integer)`.
 */
function describeParameter(parameter: Parameter): string {
    const type = declaredType(parameter.type);
    if(type.kind !== 'enum') {
        return `'${parameter.name}' (${describeExpected(type)})`;
    }

    const enumName = type.definition.name;
    const literals = type.definition.literals.map(literal => `'${enumName}.${literal.name}'`);

    return `'${parameter.name}' (one of ${literals.join(', ')})`;
}

/**
 * @returns The expected type for a message, e.g. `an instance of 'mover'`.
 */
function describeExpected(type: ExpectedType): string {
    if(type.kind === 'instance') {
        return `an instance of '${type.definition.name}'`;
    }

    if(type.kind === 'enum') {
        return `a literal of the enum '${type.definition.name}'`;
    }

    return EXPECTED_KINDS.get(type.kind) ?? type.kind;
}

/**
 * @returns Why the expression does not fit, e.g. `the value is an array`.
 */
function describeMismatch(expression: Expression, actual: EvoalType, expected: ExpectedType): string {
    if(actual.kind === 'instance' && expected.kind === 'instance') {
        return `'${actual.definition.name}' is not a subtype of it`;
    }

    const isLiteral = isValueDefinitionReference(expression) && actual.kind === 'enum';
    if(isLiteral && expected.kind === 'enum') {
        return `'${expression.definition?.ref?.name}' is a literal of '${actual.definition.name}'`;
    }

    if(actual.kind === 'array' && expected.kind === 'array') {
        return `each element is ${describeType(actual.elements)}`;
    }

    if(isStringLiteral(expression)) {
        return `the value is the string "${expression.literal}"`;
    }

    if(isNumberLiteral(expression)) {
        return 'the value is a number';
    }

    if(isBooleanLiteral(expression)) {
        return 'the value is a boolean';
    }

    return isArrayExpression(expression) ? 'the value is an array' : `the value is ${describeType(actual)}`;
}

/**
 * @returns The number for a message, with the largest integer if it is beyond it.
 */
function describeNumber(value: NumberValue): string {
    return Number.isInteger(toDouble(value))
           ? `${textOfValue(value)}, which is beyond the range of an integer`
           : textOfValue(value);
}

/**
 * @returns Whether a value of the type can be used where the other one is expected: an integer is also a real,
 *   an instance of a subtype one of its supertype, and an `expression` is anything. A real fits an integer here,
 *   since its value decides.
 */
function fits(actual: EvoalType, expected: ExpectedType): boolean {
    const isOpen = actual.kind === 'unknown' || actual.kind === 'literal' || actual.kind === 'expression';
    if(isOpen) {
        return true;
    }

    switch(expected.kind) {
        case 'array': return actual.kind === 'array' && fits(actual.elements, expected.elements);
        case 'enum': return actual.kind === 'enum' && isSameDefinition(actual.definition, expected.definition);
        case 'instance': return actual.kind === 'instance' && isSubtype(actual.definition, expected.definition);
        case 'literal': return LITERAL_KINDS.has(actual.kind);
        case 'int':
        case 'number':
        case 'real': return isNumberType(actual);
        case 'ordered': return hasOrder(actual);
        case 'expression':
        case 'unknown':
        case 'void': return true;
        default: return actual.kind === expected.kind;
    }
}

/**
 * @returns The type of the expression where the expectation holds: for an operator, data counts as its values.
 */
function typeIn(expectation: Expectation, expression: Expression): EvoalType {
    return expectation.isOperand ? operandTypeOf(expression) : typeOf(expression);
}
