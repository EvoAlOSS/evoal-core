package de.evoal.languages.interpreter;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.eclipse.emf.ecore.EObject;

import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.BaseDataDescription;
import de.evoal.languages.v202704.base.definitions.ConstantDefinition;
import de.evoal.languages.v202704.base.definitions.Parameter;
import de.evoal.languages.v202704.base.definitions.RepresentationType;
import de.evoal.languages.v202704.base.expressions.AddOrSubtractExpression;
import de.evoal.languages.v202704.base.expressions.ArrayExpression;
import de.evoal.languages.v202704.base.expressions.AttributeReference;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.IntegerLiteral;
import de.evoal.languages.v202704.base.expressions.MultiplyDivideModuloExpression;
import de.evoal.languages.v202704.base.expressions.MultiplyDivideModuloOperator;
import de.evoal.languages.v202704.base.expressions.PowerOfExpression;
import de.evoal.languages.v202704.base.expressions.RealLiteral;
import de.evoal.languages.v202704.base.expressions.TypeDefinitionReference;
import de.evoal.languages.v202704.base.expressions.UnaryAddOrSubtractExpression;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;
import de.evoal.languages.v202704.base.types.ArrayType;
import de.evoal.languages.v202704.base.types.IntType;
import de.evoal.languages.v202704.base.types.RealType;
import de.evoal.languages.v202704.base.types.Type;
import de.evoal.languages.v202704.execution.CounterRange;
import de.evoal.languages.v202704.execution.ForStatement;
import de.evoal.languages.v202704.execution.NamedVariable;
import de.evoal.languages.v202704.execution.ValueRange;

/**
 * Cuts the fraction of a division of integers where an {@code integer} is expected, as the Langium packages do
 *   ({@code evaluateAs}, {@code evaluateAsInt} and {@code isIntDivision} of
 *   {@code language/src/interpreter/expression-evaluator.ts}): {@code 5 / 2} is 2 and {@code -5 / 2} is -2.
 *   The intermediate results are computed as reals and only the value of the whole expression is cut:
 *   {@code 1 / 2 * 4} is 2.0, which is whole, so it is kept, and an {@code integer} target makes it 2. A division of
 *   integers whose value is whole keeps its value, e.g. {@code 10 / 2} is 5.0, and so does a value whose whole
 *   part does not fit into an {@code int}. An array of {@code integer} cuts each element.
 */
public final class IntDivisions {
    private IntDivisions() {
    }

    /**
     * @param expressions The elements of an array where an array of {@code integer} is expected.
     * @param evaluate Evaluates an expression.
     * @return The values of the elements, each cut, see {@link #evaluateAsInt(Expression, Function)}.
     */
    public static List<Object> evaluateAllAsInt(final List<? extends Expression> expressions,
                                                final Function<Expression, Object> evaluate) {
        return expressions.stream()
                          .map(expression -> evaluateAsInt(expression, evaluate))
                          .collect(Collectors.toList());
    }

    /**
     * @param expression The expression.
     * @param type The type that the context declares, e.g. that of a constant, an attribute or a parameter,
     *   {@code null} if it declares none.
     * @param evaluate Evaluates an expression.
     * @return The value of the expression where the type is expected, see the class.
     */
    public static Object evaluateAs(final Expression expression,
                                    final Type type,
                                    final Function<Expression, Object> evaluate) {
        if(type instanceof ArrayType array && expression instanceof ArrayExpression values) {
            return values.getValues()
                         .stream()
                         .map(value -> evaluateAs(value, array.getElements(), evaluate))
                         .collect(Collectors.toList());
        }

        return type instanceof IntType ? evaluateAsInt(expression, evaluate) : evaluate.apply(expression);
    }

    /**
     * @param expression The expression.
     * @param evaluate Evaluates an expression.
     * @return The value of the expression where an {@code integer} is expected, see the class.
     */
    public static Object evaluateAsInt(final Expression expression, final Function<Expression, Object> evaluate) {
        final Object value = evaluate.apply(expression);

        return isIntDivision(expression) ? withoutFraction(value) : value;
    }

    /**
     * @return Whether the expression divides integers and has no other reals, e.g. {@code n / 4} or
     *   {@code 1 / 2 * 4}.
     */
    public static boolean isIntDivision(final Expression expression) {
        return kindOf(expression) == Kind.INT_DIVISION;
    }

    /**
     * @return The kind of the number of the expression as an operand: data counts as its representation.
     */
    private static Kind kindOf(final Expression expression) {
        return switch(expression) {
            case IntegerLiteral literal -> literal.getValue() instanceof Integer ? Kind.INT : Kind.REAL;
            case RealLiteral literal -> Kind.REAL;
            case UnaryAddOrSubtractExpression unary -> kindOf(unary.getSubExpression());
            case AddOrSubtractExpression chain -> kindOfAddOrSubtract(chain);
            case MultiplyDivideModuloExpression chain -> kindOfMultiplyDivideModulo(chain);
            case PowerOfExpression power -> kindOfPowerOf(power);
            case ValueDefinitionReference reference -> kindOfDefinition(reference.getDefinition());
            case TypeDefinitionReference reference -> kindOfData(reference.getDefinition());
            case AttributeReference reference -> reference.getAttribute() == null
                                                 ? Kind.OTHER
                                                 : kindOf(reference.getAttribute().getType());
            case Call call -> call.getFunction() == null ? Kind.OTHER : kindOf(call.getFunction().getType());
            case null, default -> Kind.OTHER;
        };
    }

    private static Kind kindOf(final Type type) {
        return switch(type) {
            case IntType integer -> Kind.INT;
            case RealType real -> Kind.REAL;
            case null, default -> Kind.OTHER;
        };
    }

    private static Kind kindOfAddOrSubtract(final AddOrSubtractExpression chain) {
        final Expression leftOperand = chain.getLeftOperand();
        final List<Expression> operands = chain.getOperands();
        Kind kind = kindOf(leftOperand);
        for(int i = 0; i < chain.getOperators().size(); ++i) {
            final Expression operand = operands.get(i);
            final Kind right = kindOf(operand);
            // + with a text joins texts, and a text is no number
            kind = kindOfOperation(kind, false, right);
        }

        return kind;
    }

    private static Kind kindOfData(final EObject definition) {
        if(!(definition instanceof BaseDataDescription data)) {
            return Kind.OTHER;
        }

        if(data.getRepresentation() == RepresentationType.INTEGER) {
            return Kind.INT;
        }

        return data.getRepresentation() == RepresentationType.REAL ? Kind.REAL : Kind.OTHER;
    }

    /**
     * @return The kind of the declared type of a constant, an attribute or a parameter, and of the values of its
     *   loop for a variable.
     */
    private static Kind kindOfDefinition(final EObject definition) {
        return switch(definition) {
            case ConstantDefinition constant -> kindOf(constant.getType());
            case AttributeDefinition attribute -> kindOf(attribute.getType());
            case Parameter parameter -> kindOf(parameter.getType());
            case NamedVariable variable when variable.eContainer() instanceof ForStatement loop -> kindOfLoop(loop);
            case null, default -> Kind.OTHER;
        };
    }

    /**
     * @return The kind of the values that the loop gives its variable: an {@code integer} for a counter, a real if
     *   one of the values is no {@code integer}.
     */
    private static Kind kindOfLoop(final ForStatement loop) {
        if(loop.getRange() instanceof CounterRange) {
            return Kind.INT;
        }

        final List<Expression> values = loop.getRange() instanceof ValueRange range ? range.getElements() : List.of();
        if(values.isEmpty()) {
            return Kind.OTHER;
        }

        Kind kind = Kind.INT;
        for(final Expression value : values) {
            final Kind element = kindOf(value);
            if(!element.isNumber()) {
                return Kind.OTHER;
            }

            if(element != Kind.INT) {
                kind = Kind.REAL;
            }
        }

        return kind;
    }

    private static Kind kindOfMultiplyDivideModulo(final MultiplyDivideModuloExpression chain) {
        final Expression leftOperand = chain.getLeftOperand();
        final List<MultiplyDivideModuloOperator> operators = chain.getOperators();
        final List<Expression> operands = chain.getOperands();
        Kind kind = kindOf(leftOperand);
        for(int i = 0; i < operators.size(); ++i) {
            final MultiplyDivideModuloOperator operator = operators.get(i);
            final Expression operand = operands.get(i);
            final Kind right = kindOf(operand);
            if(operator == MultiplyDivideModuloOperator.MODULO) {
                kind = kind.isNumber() && right.isNumber() ? Kind.INT : Kind.OTHER;
            } else {
                final boolean isDivision = operator == MultiplyDivideModuloOperator.DIVIDE;
                kind = kindOfOperation(kind, isDivision, right);
            }
        }

        return kind;
    }

    /**
     * @param isDivision Whether the operator is {@code /}.
     * @return The kind of the result of {@code +}, {@code -}, {@code *}, {@code /} or {@code ^}: a division gives
     *   a real also for integers.
     */
    private static Kind kindOfOperation(final Kind left, final boolean isDivision, final Kind right) {
        if(!left.isNumber() || !right.isNumber()) {
            return Kind.OTHER;
        }

        final boolean hasReal = left == Kind.REAL || right == Kind.REAL
                                || left == Kind.INT_DIVISION || right == Kind.INT_DIVISION;
        if(!hasReal && !isDivision) {
            return Kind.INT;
        }

        return left.isComputedFromInts() && right.isComputedFromInts() ? Kind.INT_DIVISION : Kind.REAL;
    }

    /**
     * @return The kind of the result of {@code ^}, see {@link #kindOfOperation(Kind, boolean, Kind)}.
     */
    private static Kind kindOfPowerOf(final PowerOfExpression power) {
        final Expression base = power.getLeftOperand();
        final Expression exponent = power.getRightOperand();
        final Kind baseKind = kindOf(base);
        final Kind exponentKind = kindOf(exponent);

        return kindOfOperation(baseKind, false, exponentKind);
    }

    /**
     * @return The whole part of a number with a fraction as an {@link Integer} if it fits into an {@code int},
     *   otherwise the value itself.
     */
    public static Object withoutFraction(final Object value) {
        if(!(value instanceof Double || value instanceof Float)) {
            return value;
        }

        final double number = ((Number) value).doubleValue();
        final boolean hasFraction = Double.isFinite(number) && number != Math.rint(number);
        if(!hasFraction) {
            return value;
        }

        final double whole = number < 0 ? Math.ceil(number) : Math.floor(number);
        final boolean fitsInt = whole >= Integer.MIN_VALUE && whole <= Integer.MAX_VALUE;

        return fitsInt ? Integer.valueOf((int) whole) : value;
    }

    /**
     * The kind of the number that an expression computes.
     */
    private enum Kind {
        /** A whole number. */
        INT,
        /** A real that is computed only from whole numbers and has a division, e.g. {@code n / 4}. */
        INT_DIVISION,
        /** Another real. */
        REAL,
        /** No number, or not known. */
        OTHER;

        private boolean isNumber() {
            return this != OTHER;
        }

        private boolean isComputedFromInts() {
            return this == INT || this == INT_DIVISION;
        }
    }
}
