package de.evoal.languages.interpreter;

import java.util.Objects;
import java.util.stream.Collectors;

import org.eclipse.emf.ecore.EObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import de.evoal.languages.interpreter.numeric.ArithmeticNumberOperations;
import de.evoal.languages.v202704.base.definitions.ConstantDefinition;
import de.evoal.languages.v202704.base.expressions.AddOrSubtractExpression;
import de.evoal.languages.v202704.base.expressions.AddOrSubtractOperator;
import de.evoal.languages.v202704.base.expressions.AndExpression;
import de.evoal.languages.v202704.base.expressions.ArrayExpression;
import de.evoal.languages.v202704.base.expressions.Attribute;
import de.evoal.languages.v202704.base.expressions.AttributeReference;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.base.expressions.ComparisonExpression;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.base.expressions.Literal;
import de.evoal.languages.v202704.base.expressions.MultiplyDivideModuloExpression;
import de.evoal.languages.v202704.base.expressions.NotExpression;
import de.evoal.languages.v202704.base.expressions.OrExpression;
import de.evoal.languages.v202704.base.expressions.PartialComparisonExpression;
import de.evoal.languages.v202704.base.expressions.PowerOfExpression;
import de.evoal.languages.v202704.base.expressions.TypeDefinitionReference;
import de.evoal.languages.v202704.base.expressions.UnaryAddOrSubtractExpression;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;
import de.evoal.languages.v202704.base.expressions.ValueReference;
import de.evoal.languages.v202704.base.expressions.XorExpression;
import de.evoal.languages.v202704.base.types.Type;
import de.evoal.languages.v202704.base.expressions.util.ExpressionsSwitch;
import de.evoal.languages.v202704.execution.NamedVariable;

/**
 * Evaluates expressions of the base language. Subclasses resolve references, such as the
 *   attributes of an instance or the values of a symbol table. The logical operators follow
 *   {@link LogicalOperations} and the comparisons {@link ComparisonOperations}, as in core's
 *   {@code ValueConverter}. A constant of type {@code integer} cuts the fraction of a division of
 *   integers ({@link IntDivisions}).
 */
public abstract class AbstractExpressionEvaluator extends ExpressionsSwitch<Object> {
    /**
     * Logger instance.
     */
    private final static Logger log = LoggerFactory.getLogger(AbstractExpressionEvaluator.class);

    @Override
    public Object caseAddOrSubtractExpression(final AddOrSubtractExpression object) {
        Object result = this.doSwitch(object.getLeftOperand());

        for(int i = 0; i < object.getOperands().size(); ++i) {
            final Object rOp = doSwitch(object.getOperands().get(i));

            result = switch(object.getOperators().get(i)) {
                case ADD:
                    if(result instanceof Number && rOp instanceof Number) {
                        yield ArithmeticNumberOperations.add(result, rOp);
                    } else if(result instanceof String || rOp instanceof String) {
                        yield Objects.toString(result) + Objects.toString(rOp);
                    } else {
                        throw new IllegalStateException("Failed to add values " + Objects.toString(result)
                                                    + " and " + Objects.toString(rOp));
                    }

                case SUBTRACT:
                    if(result instanceof Number && rOp instanceof Number) {
                        yield ArithmeticNumberOperations.minus(result, rOp);
                    } else {
                        throw new IllegalStateException("Failed to subtract values " + Objects.toString(result)
                                                    + " and " + Objects.toString(rOp));
                    }
            };
        }

        return result;
    }

    @Override
    public Object caseAndExpression(final AndExpression object) {
        return LogicalOperations.and(object.getSubExpressions(), this::doSwitch);
    }

    @Override
    public Object caseArrayExpression(final ArrayExpression object) {
        return object.getValues()
                     .stream()
                     .map(this::doSwitch)
                     .collect(Collectors.toList());
    }

    @Override
    public Object caseAttribute(Attribute object) {
        throw new IllegalStateException("Not yet implemented");
    }

    @Override
    public Object caseAttributeReference(final AttributeReference reference) {
        throw new IllegalArgumentException("'self' can only be part of a constraint expression.");
    }

    @Override
    public Object caseCall(Call object) {
        throw new IllegalStateException("Not yet implemented");
    }

    @Override
    public Object caseComparisonExpression(final ComparisonExpression object) {
        Object result = doSwitch(object.getLeftOperand());

        for(final PartialComparisonExpression subExpression : object.getComparison()) {
            final Object rOp = doSwitch(subExpression.getSubExpression());

            result = ComparisonOperations.compare(result, subExpression.getOperator(), rOp);
        }

        return result;
    }

    @Override
    public Object caseInstance(final Instance object) {
        return object;
    }

    @Override
    public Object caseLiteral(final Literal object) {
        log.trace("Visiting {}", object);

        return object.getValue();
    }

    @Override
    public Object caseMultiplyDivideModuloExpression(MultiplyDivideModuloExpression object) {
        Object result = doSwitch(object.getLeftOperand());

        for(int i = 0; i < object.getOperands().size(); ++i) {
            final Object rOp = doSwitch(object.getOperands().get(i));

            result = switch(object.getOperators().get(i)) {
                case DIVIDE:   yield ArithmeticNumberOperations.divide(result, rOp);
                case MODULO:   yield ArithmeticNumberOperations.modulo(result, rOp);
                case MULTIPLY: yield ArithmeticNumberOperations.multiply(result, rOp);
            };
        }

        return result;
    }

    @Override
    public Object caseNotExpression(final NotExpression object) {
        final Object operand = doSwitch(object.getOperand());

        return LogicalOperations.not(operand);
    }

    @Override
    public Object caseOrExpression(final OrExpression object) {
        return LogicalOperations.or(object.getSubExpressions(), this::doSwitch);
    }

    @Override
    public Object casePowerOfExpression(final PowerOfExpression object) {
        final Object base = doSwitch(object.getLeftOperand());
        final Object exponent = doSwitch(object.getRightOperand());

        return ArithmeticNumberOperations.pow(base, exponent);
    }

    @Override
    public Object caseUnaryAddOrSubtractExpression(final UnaryAddOrSubtractExpression object) {
        Object result = doSwitch(object.getSubExpression());

        if(!(result instanceof Number)) {
            throw new IllegalStateException("Cannot apply unary add/subtract to value " + result);
        }

        for(final AddOrSubtractOperator op : object.getOperators()) {
            result = switch(op) {
                case ADD:      yield result;
                case SUBTRACT: yield ArithmeticNumberOperations.multiply(result, -1);
            };
        }

        return result;
    }

    @Override
    public Object caseValueReference(final ValueReference object) {
        if(object instanceof ValueDefinitionReference reference) {
            if(reference.getDefinition() instanceof ConstantDefinition constant) {
                return evaluateAs(constant.getValue(), constant.getType());
            }

            if(reference.getDefinition() instanceof NamedVariable variable) {
                throw new IllegalArgumentException("The variable '" + variable.getName() + "' has no value here. "
                                                   + "Variables and pipelines can only be used in statements, not "
                                                   + "in the attributes of their steps.");
            }

            return reference.getDefinition();
        } else if(object instanceof TypeDefinitionReference type) {
            return type.getDefinition();
        } else {
            throw new IllegalStateException("Not yet implemented: " + object.eClass() + " -- " + object);
        }
    }

    @Override
    public Object caseXorExpression(final XorExpression object) {
        return LogicalOperations.xor(object.getSubExpressions(), this::doSwitch);
    }

    @Override
    public Object defaultCase(EObject object) {
        throw new IllegalStateException("Not yet implemented: " + object.eClass().getName());
    }

    /**
     * @param expression The expression.
     * @param type The type that the context declares, e.g. that of an attribute or a parameter,
     *   {@code null} if it declares none.
     * @return The value of the expression where the type is expected: where an {@code integer} is
     *   expected, the fraction of a division of integers is cut ({@link IntDivisions}).
     */
    public Object evaluateAs(final Expression expression, final Type type) {
        return IntDivisions.evaluateAs(expression, type, this::doSwitch);
    }

    /**
     * @return The value of the expression where an {@code integer} is expected, see
     *   {@link #evaluateAs(Expression, Type)}.
     */
    public Object evaluateAsInt(final Expression expression) {
        return IntDivisions.evaluateAsInt(expression, this::doSwitch);
    }
}
