package de.evoal.optimisation.main.constraints;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleBinaryOperator;
import java.util.function.ToDoubleFunction;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.languages.ExpressionText;
import de.evoal.core.api.math.EvoalMath;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.definitions.TypeDefinition;
import de.evoal.languages.v202704.base.expressions.AddOrSubtractExpression;
import de.evoal.languages.v202704.base.expressions.AddOrSubtractOperator;
import de.evoal.languages.v202704.base.expressions.AndExpression;
import de.evoal.languages.v202704.base.expressions.ComparisonExpression;
import de.evoal.languages.v202704.base.expressions.ComparisonOperator;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.MultiplyDivideModuloExpression;
import de.evoal.languages.v202704.base.expressions.MultiplyDivideModuloOperator;
import de.evoal.languages.v202704.base.expressions.NotExpression;
import de.evoal.languages.v202704.base.expressions.NumberLiteral;
import de.evoal.languages.v202704.base.expressions.OrExpression;
import de.evoal.languages.v202704.base.expressions.Parentheses;
import de.evoal.languages.v202704.base.expressions.PartialComparisonExpression;
import de.evoal.languages.v202704.base.expressions.PowerOfExpression;
import de.evoal.languages.v202704.base.expressions.TypeDefinitionReference;
import de.evoal.languages.v202704.base.expressions.UnaryAddOrSubtractExpression;
import de.evoal.languages.v202704.base.expressions.XorExpression;
import de.evoal.languages.v202704.base.expressions.util.ExpressionsSwitch;

import de.evoal.optimisation.api.constraints.Constraint;
import de.evoal.optimisation.api.constraints.ConstraintKind;
import de.evoal.optimisation.api.constraints.FeatureValues;
import de.evoal.optimisation.api.constraints.LinearForm;

/**
 * Compiles the comparison of a DDL constraint into its normal form g:
 *   {@code a > b}, {@code a >= b} and {@code a = b} become {@code a - b},
 *   {@code a < b} and {@code a <= b} become {@code b - a}. The comparison is the only one of the
 *   constraint. The operands are arithmetic expressions ({@code + - * / %}, powers, unary
 *   signs, parentheses) over numbers, search features and objectives. Logical operators,
 *   {@code !=}, calls, strings, booleans and references to other data are rejected.
 * <p>
 * Alongside the function, the compiler tracks whether g is affine in the search features
 *   (sums of features multiplied by constants), which repairs need.
 */
final class ConditionCompiler extends ExpressionsSwitch<ConditionCompiler.Term> {
    /**
     * Whether the comparison is an equality or an inequality, {@code null} until it is found.
     */
    private ConstraintKind kind;

    /**
     * The objectives of the problem by their data description.
     */
    private final Map<DataDescription, EStructuralFeature> objectivesByData;

    /**
     * The objectives the constraint reads, in the order of their first use.
     */
    private final Set<EStructuralFeature> objectivesUsed = new LinkedHashSet<>();

    /**
     * The search features of the problem by their data description.
     */
    private final Map<DataDescription, EStructuralFeature> searchByData;

    /**
     * The search features the constraint reads, in the order of their first use.
     */
    private final Set<EStructuralFeature> searchFeaturesUsed = new LinkedHashSet<>();

    /**
     * Whether the comparison is strict ({@code <} or {@code >}).
     */
    private boolean strict;

    /**
     * @param searchByData The search features of the problem by their data description.
     * @param objectivesByData The objectives of the problem by their data description.
     */
    ConditionCompiler(final Map<DataDescription, EStructuralFeature> searchByData,
                      final Map<DataDescription, EStructuralFeature> objectivesByData) {
        this.searchByData = searchByData;
        this.objectivesByData = objectivesByData;
    }

    @Override
    public Term caseAddOrSubtractExpression(final AddOrSubtractExpression object) {
        final Expression leftOperand = object.getLeftOperand();
        Term result = doSwitch(leftOperand);

        for(int index = 0; index < object.getOperators().size(); ++index) {
            final AddOrSubtractOperator operator = object.getOperators()
                                                         .get(index);
            final Expression operandExpression = object.getOperands()
                                                       .get(index);
            final Term operand = doSwitch(operandExpression);

            result = switch(operator) {
                case ADD -> result.plus(operand);
                case SUBTRACT -> result.minus(operand);
            };
        }

        return result;
    }

    @Override
    public Term caseAndExpression(final AndExpression object) {
        final List<? extends Expression> subExpressions = object.getSubExpressions();
        requireSingle(subExpressions, "'and'");

        final Expression subExpression = subExpressions.get(0);

        return doSwitch(subExpression);
    }

    @Override
    public Term caseComparisonExpression(final ComparisonExpression object) {
        final List<PartialComparisonExpression> comparisons = object.getComparison();

        final Expression leftOperand = object.getLeftOperand();
        if(comparisons.isEmpty()) {
            return doSwitch(leftOperand);
        }

        requireSingle(comparisons, "a chain of comparisons");
        if(kind != null) {
            throw new IllegalArgumentException("a constraint contains exactly one comparison.");
        }

        final PartialComparisonExpression comparison = comparisons.get(0);
        final ComparisonOperator operator = comparison.getOperator();
        final Expression rightOperand = comparison.getSubExpression();
        final Term left = doSwitch(leftOperand);
        final Term right = doSwitch(rightOperand);

        kind = operator == ComparisonOperator.EQUAL ? ConstraintKind.EQUALITY : ConstraintKind.INEQUALITY;
        strict = operator == ComparisonOperator.LESS_THAN || operator == ComparisonOperator.GREATER_THAN;

        return switch(operator) {
            case GREATER_THAN, GREATER_EQUAL, EQUAL -> left.minus(right);
            case LESS_THAN, LESS_EQUAL -> right.minus(left);
            case UNEQUAL -> throw new IllegalArgumentException("'!=' is not supported in a constraint.");
        };
    }

    @Override
    public Term caseMultiplyDivideModuloExpression(final MultiplyDivideModuloExpression object) {
        final Expression leftOperand = object.getLeftOperand();
        Term result = doSwitch(leftOperand);

        for(int index = 0; index < object.getOperators().size(); ++index) {
            final MultiplyDivideModuloOperator operator = object.getOperators()
                                                                .get(index);
            final Expression operandExpression = object.getOperands()
                                                       .get(index);
            final Term operand = doSwitch(operandExpression);

            result = switch(operator) {
                case MULTIPLY -> result.times(operand);
                case DIVIDE -> result.dividedBy(operand);
                case MODULO -> result.modulo(operand);
            };
        }

        return result;
    }

    @Override
    public Term caseNotExpression(final NotExpression object) {
        if(object.isNegated()) {
            throw new IllegalArgumentException("'!' is not supported.");
        }

        final Expression operand = object.getOperand();

        return doSwitch(operand);
    }

    @Override
    public Term caseNumberLiteral(final NumberLiteral object) {
        final double value = object.getValue()
                                   .doubleValue();

        return Term.constant(value);
    }

    @Override
    public Term caseOrExpression(final OrExpression object) {
        final List<? extends Expression> subExpressions = object.getSubExpressions();
        requireSingle(subExpressions, "'or'");

        final Expression subExpression = subExpressions.get(0);

        return doSwitch(subExpression);
    }

    @Override
    public Term caseParentheses(final Parentheses object) {
        final Expression subExpression = object.getSubExpression();

        return doSwitch(subExpression);
    }

    @Override
    public Term casePowerOfExpression(final PowerOfExpression object) {
        final Expression baseExpression = object.getLeftOperand();
        final Term base = doSwitch(baseExpression);

        final Expression exponentExpression = object.getRightOperand();
        if(exponentExpression == null) {
            return base;
        }

        final Term exponent = doSwitch(exponentExpression);

        return base.power(exponent);
    }

    @Override
    public Term caseTypeDefinitionReference(final TypeDefinitionReference object) {
        final TypeDefinition definition = object.getDefinition();

        if(!(definition instanceof DataDescription description)) {
            final String name = definition.getName();

            throw new IllegalArgumentException("'" + name + "' is no data.");
        }

        final EStructuralFeature searchFeature = searchByData.get(description);
        if(searchFeature != null) {
            searchFeaturesUsed.add(searchFeature);

            return Term.searchFeature(searchFeature);
        }

        final EStructuralFeature objective = objectivesByData.get(description);
        if(objective != null) {
            objectivesUsed.add(objective);

            return Term.objective(objective);
        }

        final String name = description.getName();

        throw new IllegalArgumentException("the data '" + name + "' is neither searched for nor an objective of the"
                                           + " problem.");
    }

    @Override
    public Term caseUnaryAddOrSubtractExpression(final UnaryAddOrSubtractExpression object) {
        final Expression operandExpression = object.getSubExpression();
        final Term operand = doSwitch(operandExpression);
        final long negations = object.getOperators()
                                     .stream()
                                     .filter(AddOrSubtractOperator.SUBTRACT::equals)
                                     .count();

        return negations % 2 == 0 ? operand : operand.negated();
    }

    @Override
    public Term caseXorExpression(final XorExpression object) {
        final List<? extends Expression> subExpressions = object.getSubExpressions();
        requireSingle(subExpressions, "'xor'");

        final Expression subExpression = subExpressions.get(0);

        return doSwitch(subExpression);
    }

    /**
     * Compiles a constraint.
     *
     * @param number The position of the constraint in the DDL, from 1.
     * @param group The name of the group.
     * @param text The constraint as written in the DDL.
     * @param comparison The comparison of the constraint.
     * @param deviations The standard deviations of the features of the problem.
     * @return The constraint.
     * @throws IllegalArgumentException if the comparison cannot be compiled.
     */
    Constraint compile(final int number,
                       final String group,
                       final String text,
                       final Expression comparison,
                       final Map<EStructuralFeature, Double> deviations) {
        final Term normalForm = doSwitch(comparison);

        if(kind == null) {
            throw new IllegalArgumentException("a constraint needs a comparison ('<', '<=', '>', '>=' or '=').");
        }

        final Map<EStructuralFeature, Double> constraintDeviations = new LinkedHashMap<>();
        copyDeviations(searchFeaturesUsed, deviations, constraintDeviations);
        copyDeviations(objectivesUsed, deviations, constraintDeviations);

        final boolean isLinear = normalForm.affine() != null && objectivesUsed.isEmpty();
        final LinearForm linearForm = isLinear ? normalForm.affine().toLinearForm() : null;
        final List<EStructuralFeature> searchFeatures = List.copyOf(searchFeaturesUsed);
        final List<EStructuralFeature> objectives = List.copyOf(objectivesUsed);
        final ToDoubleFunction<FeatureValues> function = normalForm.function();

        return new Constraint(number,
                              group,
                              text,
                              kind,
                              strict,
                              searchFeatures,
                              objectives,
                              constraintDeviations,
                              function,
                              linearForm);
    }

    /**
     * Copies the standard deviations of the features that have one, in the order of the
     *   features.
     */
    private static void copyDeviations(final Set<EStructuralFeature> features,
                                       final Map<EStructuralFeature, Double> deviations,
                                       final Map<EStructuralFeature, Double> constraintDeviations) {
        for(final EStructuralFeature feature : features) {
            if(deviations.containsKey(feature)) {
                final Double deviation = deviations.get(feature);
                constraintDeviations.put(feature, deviation);
            }
        }
    }

    @Override
    public Term defaultCase(final EObject object) {
        final String element = object.eClass().getName();

        final String text = ExpressionText.of(object);

        throw new IllegalArgumentException("'" + text + "' (" + element + ") is not supported.");
    }

    private static void requireSingle(final List<?> elements, final String construct) {
        if(elements.size() != 1) {
            throw new IllegalArgumentException(construct + " is not supported.");
        }
    }

    /**
     * An affine function of search features: sum of coefficient(f) * x(f) + constant.
     *
     * @param coefficients The coefficients in the order of the first use of their features.
     * @param constant The constant term.
     */
    record Affine(Map<EStructuralFeature, Double> coefficients, double constant) {
        /**
         * @return Whether the function is a constant.
         */
        boolean isConstant() {
            return coefficients.isEmpty();
        }

        /**
         * @return The sum of both functions.
         */
        Affine plus(final Affine other) {
            final Map<EStructuralFeature, Double> sum = new LinkedHashMap<>(coefficients);
            other.coefficients.forEach((feature, coefficient) -> sum.merge(feature, coefficient, Double::sum));

            return new Affine(sum, constant + other.constant);
        }

        /**
         * @return The function multiplied by a factor.
         */
        Affine scaled(final double factor) {
            final Map<EStructuralFeature, Double> scaled = new LinkedHashMap<>();
            coefficients.forEach((feature, coefficient) -> scaled.put(feature, coefficient * factor));

            return new Affine(scaled, constant * factor);
        }

        /**
         * @return The linear form without coefficients that are 0.
         */
        LinearForm toLinearForm() {
            final Map<EStructuralFeature, Double> nonZero = new LinkedHashMap<>();
            coefficients.forEach((feature, coefficient) -> {
                if(coefficient != 0.0) {
                    nonZero.put(feature, coefficient);
                }
            });

            return new LinearForm(nonZero, constant);
        }
    }

    /**
     * A compiled arithmetic expression: its function and, if it is affine in the search
     *   features, its affine form.
     *
     * @param function Computes the value from the feature values.
     * @param affine The affine form, {@code null} if the expression is not affine.
     */
    record Term(ToDoubleFunction<FeatureValues> function, Affine affine) {
        private Term combine(final Term other, final DoubleBinaryOperator operator, final Affine combinedAffine) {
            final ToDoubleFunction<FeatureValues> left = function;
            final ToDoubleFunction<FeatureValues> right = other.function;

            final ToDoubleFunction<FeatureValues> combined = values -> {
                final double leftValue = left.applyAsDouble(values);
                final double rightValue = right.applyAsDouble(values);

                return operator.applyAsDouble(leftValue, rightValue);
            };

            return new Term(combined, combinedAffine);
        }

        /**
         * @return A constant.
         */
        static Term constant(final double value) {
            final Affine constantForm = constantAffine(value);

            return new Term(values -> value, constantForm);
        }

        /**
         * @return The affine form of a constant.
         */
        private static Affine constantAffine(final double value) {
            return new Affine(Map.of(), value);
        }

        /**
         * @return The affine form of this constant term to the power of the constant exponent.
         */
        private Affine constantPower(final Term exponent) {
            final double value = EvoalMath.pow(affine.constant, exponent.affine.constant);

            return constantAffine(value);
        }

        /**
         * @return The quotient of both terms, affine if the divisor is a constant other than 0.
         */
        Term dividedBy(final Term divisor) {
            final boolean byNonZeroConstant = divisor.isConstant() && divisor.affine.constant != 0.0;
            final boolean isAffine = affine != null && byNonZeroConstant;
            final Affine quotient = isAffine ? affine.scaled(1.0 / divisor.affine.constant) : null;

            return combine(divisor, (a, b) -> a / b, quotient);
        }

        /**
         * @return Whether the term is a constant.
         */
        boolean isConstant() {
            return affine != null && affine.isConstant();
        }

        /**
         * @return The difference of both terms.
         */
        Term minus(final Term subtrahend) {
            final Term negatedSubtrahend = subtrahend.negated();

            return plus(negatedSubtrahend);
        }

        /**
         * @return The remainder of both terms, affine only if both are constants.
         */
        Term modulo(final Term divisor) {
            final boolean bothConstant = isConstant() && divisor.isConstant();
            final Affine remainder = bothConstant ? constantAffine(affine.constant % divisor.affine.constant) : null;

            return combine(divisor, (a, b) -> a % b, remainder);
        }

        /**
         * @return The negated term.
         */
        Term negated() {
            final ToDoubleFunction<FeatureValues> inner = function;
            final Affine negatedAffine = affine == null ? null : affine.scaled(-1.0);

            return new Term(values -> -inner.applyAsDouble(values), negatedAffine);
        }

        /**
         * @return An objective, which is never part of an affine form.
         */
        static Term objective(final EStructuralFeature feature) {
            return new Term(values -> values.valueOf(feature), null);
        }

        /**
         * @return The sum of both terms.
         */
        Term plus(final Term summand) {
            final boolean bothAffine = affine != null && summand.affine != null;
            final Affine sum = bothAffine ? affine.plus(summand.affine) : null;

            return combine(summand, Double::sum, sum);
        }

        /**
         * @return This term to the power of the exponent, affine only if both are constants.
         */
        Term power(final Term exponent) {
            final boolean bothConstant = isConstant() && exponent.isConstant();
            final Affine result = bothConstant ? constantPower(exponent) : null;

            return combine(exponent, EvoalMath::pow, result);
        }

        /**
         * @return A search feature with coefficient 1.
         */
        static Term searchFeature(final EStructuralFeature feature) {
            final Map<EStructuralFeature, Double> coefficients = Map.of(feature, 1.0);
            final Affine featureForm = new Affine(coefficients, 0.0);

            return new Term(values -> values.valueOf(feature), featureForm);
        }

        /**
         * @return The product of both terms, affine if one of them is a constant.
         */
        Term times(final Term factor) {
            Affine product = null;
            if(affine != null && factor.isConstant()) {
                product = affine.scaled(factor.affine.constant);
            } else if(isConstant() && factor.affine != null) {
                product = factor.affine.scaled(affine.constant);
            }

            return combine(factor, (a, b) -> a * b, product);
        }
    }
}
