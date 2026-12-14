import {
    isAttributeDefinition,
    isBaseDataDescription,
    isConstantDefinition,
    isCounterRange,
    isEnumDataDescription,
    isEnumLiteralDefinition,
    isForStatement,
    isParameter,
    isStructuredDataDescription,
    isValueRange,
    type AddOrSubtractExpression,
    type AndExpression,
    type ArrayExpression,
    type ArrayType,
    type AttributeReference,
    type Call,
    type ClassDefinitionReference,
    type ComparisonExpression,
    type DataDescription,
    type EnumDefinition,
    type EnumDefinitionReference,
    type Expression,
    type Instance,
    type IntegerLiteral,
    type MultiplyDivideModuloExpression,
    type NamedVariable,
    type NotExpression,
    type OrExpression,
    type PowerOfExpression,
    type Type,
    type TypeDefinitionReference,
    type UnaryAddOrSubtractExpression,
    type ValueDefinitionReference,
    type XorExpression
} from '../generated/ast.js';
import { AstSwitch } from '../interpreter/generated/ast-switch.js';
import { valueOfIntegerLiteral } from '../interpreter/number-literals.js';
import { supertypesOf } from '../scope-provider.js';
import {
    BOOLEAN,
    INT,
    isNumberType,
    isSameDefinition,
    isSubtype,
    REAL,
    STRING,
    UNKNOWN,
    withoutOpenType,
    type EvoalType
} from './evoal-type.js';
import { isComparable } from './operand-types.js';

/** The operators whose result depends on the types of both sides. */
type NumberOperator = AddOrSubtractExpression['operators'][number]
                      | MultiplyDivideModuloExpression['operators'][number]
                      | '^';

/** The types of the base data, by their representation. */
const REPRESENTATIONS: ReadonlyMap<string | undefined, EvoalType> = new Map([
    ['boolean', BOOLEAN],
    ['integer', INT],
    ['real', REAL],
    ['string', STRING]
]);

/**
 * Finds the type of an expression from its leaves to its root, and the type that a DL file declares, e.g. for an
 *   attribute. An operator with an operand that it cannot take has the type `unknown`, as does a name that
 *   links to nothing, so that a mistake is reported only where it is made.
 */
class TypeInference extends AstSwitch<EvoalType> {
    override caseAddOrSubtractExpression(expression: AddOrSubtractExpression): EvoalType {
        return typeOfChain(expression, expression.operators.length);
    }

    override caseAndExpression(expression: AndExpression): EvoalType {
        return typeOfCondition(expression.subExpressions);
    }

    override caseArrayExpression(expression: ArrayExpression): EvoalType {
        return { kind: 'array', elements: typeOfElements(expression.values) };
    }

    override caseArrayType(type: ArrayType): EvoalType {
        return { kind: 'array', elements: declaredType(type.elements) };
    }

    override caseAttributeReference(reference: AttributeReference): EvoalType {
        return declaredType(reference.attribute?.ref?.type);
    }

    override caseBooleanLiteral(): EvoalType {
        return BOOLEAN;
    }

    override caseBooleanType(): EvoalType {
        return BOOLEAN;
    }

    override caseCall(call: Call): EvoalType {
        const definition = call.function?.ref;
        const type = declaredType(definition?.type);

        return type.kind === 'void' ? { kind: 'void', definition } : type;
    }

    override caseClassDefinitionReference(reference: ClassDefinitionReference): EvoalType {
        const definition = reference.definition?.ref;

        return definition === undefined ? UNKNOWN : { kind: 'instance', definition };
    }

    override caseComparisonExpression(expression: ComparisonExpression): EvoalType {
        return typeOfComparisons(expression, expression.comparison.length);
    }

    override caseDataType(): EvoalType {
        return { kind: 'data' };
    }

    override caseEnumDefinitionReference(reference: EnumDefinitionReference): EvoalType {
        return literalOf(reference.definition?.ref);
    }

    override caseExpressionType(): EvoalType {
        return { kind: 'expression' };
    }

    override caseInstance(instance: Instance): EvoalType {
        const definition = instance.definition?.ref;

        return definition === undefined ? UNKNOWN : { kind: 'instance', definition };
    }

    override caseIntegerLiteral(literal: IntegerLiteral): EvoalType {
        const evaluation = valueOfIntegerLiteral(literal);
        if(evaluation.kind !== 'value') {
            return UNKNOWN;
        }

        return evaluation.value.kind === 'int' ? INT : REAL;
    }

    override caseIntType(): EvoalType {
        return INT;
    }

    override caseLiteralType(): EvoalType {
        return { kind: 'literal' };
    }

    override caseMultiplyDivideModuloExpression(expression: MultiplyDivideModuloExpression): EvoalType {
        return typeOfChain(expression, expression.operators.length);
    }

    override caseNotExpression(expression: NotExpression): EvoalType {
        return typeOfCondition([expression.operand]);
    }

    override caseOrExpression(expression: OrExpression): EvoalType {
        return typeOfCondition(expression.subExpressions);
    }

    override casePathExpression(): EvoalType {
        return { kind: 'path' };
    }

    override casePathType(): EvoalType {
        return { kind: 'path' };
    }

    override casePowerOfExpression(expression: PowerOfExpression): EvoalType {
        const base = operandTypeOf(expression.leftOperand);
        const exponent = operandTypeOf(expression.rightOperand);

        return typeOfOperation(base, '^', exponent);
    }

    override caseRealLiteral(): EvoalType {
        return REAL;
    }

    override caseRealType(): EvoalType {
        return REAL;
    }

    override caseStep(): EvoalType {
        return { kind: 'step' };
    }

    override caseStringLiteral(): EvoalType {
        return STRING;
    }

    override caseStringType(): EvoalType {
        return STRING;
    }

    override caseTypeDefinitionReference(reference: TypeDefinitionReference): EvoalType {
        const description = reference.definition?.ref as DataDescription | undefined;

        return description === undefined ? UNKNOWN : { kind: 'data', description };
    }

    override caseUnaryAddOrSubtractExpression(expression: UnaryAddOrSubtractExpression): EvoalType {
        const type = operandTypeOf(expression.subExpression);

        return isNumberType(type) ? type : UNKNOWN;
    }

    /**
     * @returns The declared type of a constant, an attribute or a parameter, the enum of a literal and the
     *   type of the elements of its loop for a variable. A pipeline has no type of the DL.
     */
    override caseValueDefinitionReference(reference: ValueDefinitionReference): EvoalType {
        const definition = reference.definition?.ref;
        if(isEnumLiteralDefinition(definition)) {
            return literalOf(definition.$container as EnumDefinition);
        }

        const isDeclared = isConstantDefinition(definition) || isAttributeDefinition(definition)
                           || isParameter(definition);
        if(isDeclared) {
            return declaredType(definition.type);
        }

        return isForStatement(definition?.$container) ? typeOfVariable(definition as NamedVariable) : UNKNOWN;
    }

    override caseVoidType(): EvoalType {
        return { kind: 'void' };
    }

    override caseXorExpression(expression: XorExpression): EvoalType {
        return typeOfCondition(expression.subExpressions);
    }

    override defaultCase(): EvoalType {
        return UNKNOWN;
    }
}

/** The inference has no state, so that all expressions share it. */
const INFERENCE = new TypeInference();

/**
 * @returns The type that the DL declares, `unknown` if the file lacks it.
 */
export function declaredType(type: Type | undefined): EvoalType {
    return type === undefined ? UNKNOWN : INFERENCE.doSwitch(type);
}

/**
 * @returns Whether the expression divides integers and has no other reals, e.g. `n / 4`.
 */
export function isIntDivision(expression: Expression): boolean {
    const type = typeOf(expression);

    return type.kind === 'real' && type.isIntDivision;
}

/**
 * @param expression The expression, `undefined` if the file lacks it after a syntax error.
 * @returns The type that the expression has as an operand: data counts as its representation, e.g. as a real,
 *   and the selection of a path is unknown.
 */
export function operandTypeOf(expression: Expression | undefined): EvoalType {
    const type = typeOf(expression);

    return type.kind === 'data' ? representationOf(type.description) : withoutOpenType(type);
}

/**
 * @param expression The expression, `undefined` if the file lacks it after a syntax error.
 * @returns The type of the expression.
 */
export function typeOf(expression: Expression | undefined): EvoalType {
    return expression === undefined ? UNKNOWN : INFERENCE.doSwitch(expression);
}

/**
 * @param count The number of operators that are applied.
 * @returns The type of the first operators of the chain, e.g. that of `1 + 2` for `1 + 2 + "a"` and one
 *   operator, and that of the left operand for none.
 */
export function typeOfChain(expression: AddOrSubtractExpression | MultiplyDivideModuloExpression,
                            count: number): EvoalType {
    let type = operandTypeOf(expression.leftOperand);
    for(const [index, operator] of expression.operators.slice(0, count).entries()) {
        const operand = operandTypeOf(expression.operands[index]);
        type = typeOfOperation(type, operator, operand);
    }

    return type;
}

/**
 * @param count The number of comparisons that are applied.
 * @returns The type of the first comparisons of the chain, that of the left operand for none.
 */
export function typeOfComparisons(expression: ComparisonExpression, count: number): EvoalType {
    let type = operandTypeOf(expression.leftOperand);
    for(const { operator, subExpression } of expression.comparison.slice(0, count)) {
        const operand = operandTypeOf(subExpression);
        type = isComparable(type, operator, operand) ? BOOLEAN : UNKNOWN;
    }

    return type;
}

/**
 * @returns The type of the values that the loop gives its variable.
 */
export function typeOfVariable(variable: NamedVariable): EvoalType {
    const loop = variable.$container;
    const range = isForStatement(loop) ? loop.range : undefined;
    if(isCounterRange(range)) {
        return INT;
    }

    const type = typeOfElements(isValueRange(range) ? range.elements : []);

    return type.kind === 'real' ? REAL : type;
}

/**
 * @returns The type that the values of both types have: a real for an integer and a real, data without a description
 *   for different data, the nearest common supertype for instances, otherwise `unknown` for different types.
 */
function commonTypeOf(first: EvoalType, second: EvoalType): EvoalType {
    if(isNumberType(first) && isNumberType(second)) {
        return first.kind === 'int' && second.kind === 'int' ? INT : REAL;
    }

    if(first.kind === 'enum' && second.kind === 'enum') {
        return isSameDefinition(first.definition, second.definition) ? first : UNKNOWN;
    }

    if(first.kind === 'data' && second.kind === 'data') {
        return first.description === second.description ? first : { kind: 'data' };
    }

    if(first.kind === 'instance' && second.kind === 'instance') {
        const definition = supertypesOf(first.definition).find(supertype => isSubtype(second.definition, supertype));

        return definition === undefined ? UNKNOWN : { kind: 'instance', definition };
    }

    const isSamePlainType = first.kind === second.kind && (first.kind === 'string' || first.kind === 'boolean');

    return isSamePlainType ? first : UNKNOWN;
}

/**
 * @returns The type that all values have, see {@link commonTypeOf}, `unknown` without a value.
 */
function typeOfElements(elements: readonly Expression[]): EvoalType {
    const [first = UNKNOWN, ...others] = elements.map(typeOf);

    return others.reduce(commonTypeOf, first);
}

/**
 * @returns The type of a literal of the enum, `unknown` without an enum.
 */
function literalOf(definition: EnumDefinition | undefined): EvoalType {
    return definition === undefined ? UNKNOWN : { kind: 'enum', definition };
}

/**
 * @returns The type of the values of the data, e.g. a real for `real data 'x';`.
 */
function representationOf(description: DataDescription | undefined): EvoalType {
    if(isStructuredDataDescription(description)) {
        const definition = description.type?.ref;

        return definition === undefined ? UNKNOWN : { kind: 'instance', definition };
    }

    if(isEnumDataDescription(description)) {
        return literalOf(description.type?.ref);
    }

    const representation = isBaseDataDescription(description) ? description.representation : undefined;

    return REPRESENTATIONS.get(representation) ?? UNKNOWN;
}

/**
 * @returns A boolean if each operand can be one, otherwise `unknown`.
 */
function typeOfCondition(operands: readonly (Expression | undefined)[]): EvoalType {
    const types = operands.map(operandTypeOf);
    const isCondition = types.every(type => type.kind === 'boolean' || type.kind === 'unknown');

    return isCondition ? BOOLEAN : UNKNOWN;
}

/**
 * @returns The type of the result, as Java computes it: `+` joins texts as soon as one side is a string, `/`
 *   gives a real also for integers, and `%` gives a whole number also for reals.
 */
function typeOfOperation(left: EvoalType, operator: NumberOperator, right: EvoalType): EvoalType {
    const isText = operator === '+' && (left.kind === 'string' || right.kind === 'string');
    if(isText) {
        return STRING;
    }

    if(!isNumberType(left) || !isNumberType(right)) {
        return UNKNOWN;
    }

    if(operator === '%') {
        return INT;
    }

    const operands = [left, right];
    const hasReal = operands.some(type => type.kind === 'real');
    if(!hasReal && operator !== '/') {
        return INT;
    }

    return { kind: 'real', isIntDivision: operands.every(isComputedFromInts) };
}

/**
 * @returns Whether only integers are computed for a number of the type.
 */
function isComputedFromInts(type: EvoalType): boolean {
    return type.kind === 'int' || (type.kind === 'real' && type.isIntDivision);
}
