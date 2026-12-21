import type { AstNode } from 'langium';

import { AstSwitch } from './generated/ast-switch.js';
import {
    isArrayExpression,
    isArrayType,
    isConstantDefinition,
    isIntType,
    isNamedVariable,
    type AddOrSubtractExpression,
    type AndExpression,
    type ArrayExpression,
    type BooleanLiteral,
    type Call,
    type ComparisonExpression,
    type ConstantDefinition,
    type Expression,
    type Instance,
    type IntegerLiteral,
    type MultiplyDivideModuloExpression,
    type NotExpression,
    type OrExpression,
    type PowerOfExpression,
    type RealLiteral,
    type Step,
    type StringLiteral,
    type Type,
    type TypeDefinitionReference,
    type UnaryAddOrSubtractExpression,
    type ValueDefinitionReference,
    type XorExpression
} from '../generated/ast.js';
import { isIntDivision } from '../types/type-inference.js';
import { add, divide, modulo, multiply, power, subtract } from './arithmetic.js';
import { compare } from './comparison-operations.js';
import { allOf, andThen, computed, incomplete, notComputable, type Evaluation } from './evaluation.js';
import { and, not, or, xor } from './logical-operations.js';
import { valueOfIntegerLiteral, valueOfRealLiteral } from './number-literals.js';
import { constantInPlace, holdsInstances } from './placed-values.js';
import { fitsInt, intOf, isList, isNode, isNumber, textOfValue, toDouble, type Value } from './values.js';

/**
 * Keeps the values of constants.
 */
export interface ConstantValues {
    get(constant: ConstantDefinition): Evaluation | undefined;
    set(constant: ConstantDefinition, value: Evaluation): void;
}

/** The operations of the operators `*`, `/` and `%`. */
const FACTOR_OPERATIONS = { '*': multiply, '/': divide, '%': modulo } as const;

/** The factor that changes the sign of a number. */
const MINUS_ONE = intOf(-1);

/**
 * Evaluates the expressions of the languages, with the results of Java's `AbstractExpressionEvaluator`.
 *   Subclasses resolve what needs a context, such as the attributes of an instance.
 */
export abstract class AbstractExpressionEvaluator extends AstSwitch<Evaluation> {
    /** The values of constants and attributes that are being evaluated, to find one that uses itself. */
    private readonly pending = new Set<Expression>();

    /**
     * @param constants Keeps the values of the constants, so that each is evaluated once. An evaluator that outlives
     *   a change of the files needs one that the change clears.
     */
    constructor(private readonly constants: ConstantValues = new Map()) {
        super();
    }

    override caseAddOrSubtractExpression(expression: AddOrSubtractExpression): Evaluation {
        let result = this.evaluate(expression.leftOperand);
        for(const [index, operator] of expression.operators.entries()) {
            result = andThen(result, left => {
                const operand = this.evaluate(expression.operands[index]);

                return andThen(operand, right => addOrSubtract(left, operator, right));
            });
        }

        return result;
    }

    override caseAndExpression(expression: AndExpression): Evaluation {
        return and(this.evaluateEach(expression.subExpressions));
    }

    override caseArrayExpression(expression: ArrayExpression): Evaluation {
        return allOf(this.evaluateEach(expression.values));
    }

    override caseAttributeReference(): Evaluation {
        return notComputable("'self' can only be part of a constraint expression");
    }

    override caseBooleanLiteral(literal: BooleanLiteral): Evaluation {
        return computed(literal.literal);
    }

    override caseCall(call: Call): Evaluation {
        return notComputable(`the function '${call.function?.$refText}' is only called during the run`);
    }

    override caseComparisonExpression(expression: ComparisonExpression): Evaluation {
        let result = this.evaluate(expression.leftOperand);
        for(const comparison of expression.comparison) {
            result = andThen(result, left => {
                const operand = this.evaluate(comparison.subExpression);

                return andThen(operand, right => compare(left, comparison.operator, right));
            });
        }

        return result;
    }

    override caseInstance(instance: Instance): Evaluation {
        return computed(instance);
    }

    override caseIntegerLiteral(literal: IntegerLiteral): Evaluation {
        return valueOfIntegerLiteral(literal);
    }

    override caseMultiplyDivideModuloExpression(expression: MultiplyDivideModuloExpression): Evaluation {
        let result = this.evaluate(expression.leftOperand);
        for(const [index, operator] of expression.operators.entries()) {
            const operation = FACTOR_OPERATIONS[operator];
            result = andThen(result, left => {
                const operand = this.evaluate(expression.operands[index]);

                return andThen(operand, right => operation(left, right));
            });
        }

        return result;
    }

    override caseNotExpression(expression: NotExpression): Evaluation {
        const operand = this.evaluate(expression.operand);

        return not(operand);
    }

    override caseOrExpression(expression: OrExpression): Evaluation {
        return or(this.evaluateEach(expression.subExpressions));
    }

    override casePathExpression(): Evaluation {
        return notComputable('a path can only be part of a constraint expression');
    }

    override casePowerOfExpression(expression: PowerOfExpression): Evaluation {
        const base = this.evaluate(expression.leftOperand);

        return andThen(base, left => {
            const exponent = this.evaluate(expression.rightOperand);

            return andThen(exponent, right => power(left, right));
        });
    }

    override caseRealLiteral(literal: RealLiteral): Evaluation {
        return valueOfRealLiteral(literal);
    }

    override caseStep(step: Step): Evaluation {
        return computed(step);
    }

    override caseStringLiteral(literal: StringLiteral): Evaluation {
        return computed(literal.literal);
    }

    override caseTypeDefinitionReference(reference: TypeDefinitionReference): Evaluation {
        const definition = reference.definition?.ref;

        return definition === undefined ? unresolved(reference.definition?.$refText) : computed(definition);
    }

    override caseUnaryAddOrSubtractExpression(expression: UnaryAddOrSubtractExpression): Evaluation {
        const operand = this.evaluate(expression.subExpression);

        return andThen(operand, value => {
            if(!isNumber(value)) {
                return notComputable(`the sign of ${textOfValue(value)}, which is no number`);
            }

            const isNegated = expression.operators.filter(operator => operator === '-').length % 2 === 1;

            return isNegated ? multiply(value, MINUS_ONE) : computed(value);
        });
    }

    /**
     * @returns The value of the constant, or the definition itself, e.g. an enum literal. Each reference to a constant
     *   has instances of its own, in the place of the reference. A variable and a pipeline have no value before the
     *   run.
     */
    override caseValueDefinitionReference(reference: ValueDefinitionReference): Evaluation {
        const definition = reference.definition?.ref;
        if(definition === undefined) {
            return unresolved(reference.definition?.$refText);
        }

        if(isConstantDefinition(definition)) {
            return holdsInstances(definition.type)
                   ? this.evaluateInPlace(reference, definition)
                   : this.evaluateConstant(definition);
        }

        if(isNamedVariable(definition)) {
            return notComputable(`the variable '${definition.name}' has no value before the run`);
        }

        return computed(definition);
    }

    override caseXorExpression(expression: XorExpression): Evaluation {
        return xor(this.evaluateEach(expression.subExpressions));
    }

    override defaultCase(node: AstNode): Evaluation {
        return notComputable(`a ${node.$type} has no value`);
    }

    /**
     * @param expression The expression, `undefined` if the file lacks it after a syntax error.
     * @returns Its evaluation.
     */
    evaluate(expression: Expression | undefined): Evaluation {
        return expression === undefined ? incomplete('an expression is missing') : this.doSwitch(expression);
    }

    /**
     * @param expression The expression, `undefined` if the file lacks it after a syntax error.
     * @param type The type that the context declares, e.g. that of an attribute.
     * @returns The evaluation of the expression where the type is expected: where an `integer` is expected,
     *   the fraction of a division of integers is cut, e.g. `5 / 2` is 2.
     */
    evaluateAs(expression: Expression | undefined, type: Type | undefined): Evaluation {
        if(isArrayType(type) && isArrayExpression(expression)) {
            const values = expression.values.map(value => this.evaluateAs(value, type.elements));

            return allOf(values);
        }

        return isIntType(type) ? this.evaluateAsInt(expression) : this.evaluate(expression);
    }

    /**
     * @param expression The expression, `undefined` if the file lacks it after a syntax error.
     * @returns The evaluation of the expression where an `integer` is expected, see {@link evaluateAs}.
     */
    evaluateAsInt(expression: Expression | undefined): Evaluation {
        const evaluation = this.evaluate(expression);
        const isCut = expression !== undefined && isIntDivision(expression);

        return isCut ? andThen(evaluation, withoutFraction) : evaluation;
    }

    /**
     * @returns The value of the constant. One that uses itself has none. Only a value is kept: a constant can lack one
     *   since it uses a constant that is being evaluated.
     */
    private evaluateConstant(constant: ConstantDefinition): Evaluation {
        const known = this.constants.get(constant);
        if(known !== undefined) {
            return known;
        }

        // a check reports the constants that use themselves
        const usesItself = incomplete(`the constant '${constant.name}' uses itself`);
        const result = this.evaluateGuarded(constant.value, constant.type, usesItself);
        if(result.kind === 'value') {
            this.constants.set(constant, result);
        }

        return result;
    }

    /**
     * Evaluates the value of a definition that other expressions refer to, e.g. of a constant.
     *
     * @param usesItself The result if the evaluation of the expression needs the value itself.
     */
    protected evaluateGuarded(expression: Expression | undefined,
                              type: Type | undefined,
                              usesItself: Evaluation): Evaluation {
        if(expression === undefined) {
            return this.evaluate(expression);
        }

        if(this.pending.has(expression)) {
            return usesItself;
        }

        this.pending.add(expression);
        const result = this.evaluateAs(expression, type);
        this.pending.delete(expression);

        return result;
    }

    /**
     * @returns The value of the constant with the instances of the reference. A constant that uses itself has none, as
     *   in {@link evaluateConstant}.
     */
    private evaluateInPlace(reference: ValueDefinitionReference, constant: ConstantDefinition): Evaluation {
        const placed = constantInPlace(reference);

        return placed === undefined
               ? incomplete(`the constant '${constant.name}' has no value or uses itself`)
               : this.evaluateAs(placed.expression, constant.type);
    }

    /**
     * Evaluates the expressions one after the other, each only when it is needed, since `AND` and `OR`
     *   stop at the operand that decides.
     */
    protected *evaluateEach(expressions: readonly Expression[]): Generator<Evaluation> {
        for(const expression of expressions) {
            yield this.evaluate(expression);
        }
    }
}

/**
 * @returns The sum or the difference. `+` joins texts as soon as one side is a string.
 */
function addOrSubtract(left: Value, operator: '+' | '-', right: Value): Evaluation {
    if(operator === '-') {
        return subtract(left, right);
    }

    const isText = typeof left === 'string' || typeof right === 'string';
    if(!isText) {
        return add(left, right);
    }

    const node = [left, right].find(containsNode);
    if(node !== undefined) {
        return notComputable(`${textOfValue(node)} has no text`);
    }

    return computed(textOfValue(left) + textOfValue(right));
}

/**
 * @returns Whether the value is or contains a node of the syntax tree, whose text differs in Java.
 */
function containsNode(value: Value): boolean {
    return isList(value) ? value.some(containsNode) : isNode(value);
}

/**
 * @returns The evaluation of a name that links to nothing.
 */
function unresolved(name: string | undefined): Evaluation {
    return incomplete(`the name ${name} links to nothing`);
}

/**
 * @returns The evaluation of a real without its fraction, e.g. 2 for 2.5. A whole number stays as it is, and
 *   a number beyond the range of an integer does not fit anyway.
 */
function withoutFraction(value: Value): Evaluation {
    const hasFraction = isNumber(value) && !Number.isInteger(toDouble(value));
    if(!hasFraction) {
        return computed(value);
    }

    const whole = intOf(Math.trunc(toDouble(value)));

    return computed(fitsInt(whole) ? whole : value);
}
