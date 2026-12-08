package de.evoal.optimisation.main.constraints;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.apache.commons.math3.util.Pair;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.definitions.DefinitionsFactory;
import de.evoal.languages.v202704.base.definitions.FunctionDefinition;
import de.evoal.languages.v202704.base.definitions.RepresentationType;
import de.evoal.languages.v202704.base.definitions.UntypedBaseDataDescription;
import de.evoal.languages.v202704.base.expressions.AddOrSubtractExpression;
import de.evoal.languages.v202704.base.expressions.AddOrSubtractOperator;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.base.expressions.ComparisonExpression;
import de.evoal.languages.v202704.base.expressions.ComparisonOperator;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.MultiplyDivideModuloExpression;
import de.evoal.languages.v202704.base.expressions.MultiplyDivideModuloOperator;
import de.evoal.languages.v202704.base.expressions.NotExpression;
import de.evoal.languages.v202704.base.expressions.PartialComparisonExpression;
import de.evoal.languages.v202704.base.expressions.RealLiteral;
import de.evoal.languages.v202704.base.expressions.StringLiteral;
import de.evoal.languages.v202704.base.expressions.TypeDefinitionReference;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.languages.v202704.ddl.DdlFactory;
import de.evoal.languages.v202704.ol.MinimiseGoal;
import de.evoal.languages.v202704.ol.OLFactory;
import de.evoal.languages.v202704.ol.ProblemInstance;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.api.constraints.Constraint;
import de.evoal.optimisation.api.constraints.ConstraintKind;
import de.evoal.optimisation.api.constraints.Constraints;
import de.evoal.optimisation.api.constraints.LinearForm;

/**
 * The {@link ConstraintCompiler} on DDL constraints that are built as syntax trees: a problem
 *   searches for {@code x0} and {@code x1} and minimises {@code y}. {@code z} is declared, but
 *   not used by the problem.
 */
public class ConstraintCompilerTest {
    private static final ExpressionsFactory EXPRESSIONS = ExpressionsFactory.eINSTANCE;

    private final ConstraintCompiler compiler = new ConstraintCompiler(new EAnnotationHelper());

    private final DataDescriptionModule module = DdlFactory.eINSTANCE.createDataDescriptionModule();

    private EClass objectiveClass;

    private EClass searchClass;

    private final DataDescription x0 = description("x0");

    private final DataDescription x1 = description("x1");

    private final DataDescription y = description("y");

    private final DataDescription z = description("z");

    private static Call call(final String function, final Expression... parameters) {
        final FunctionDefinition definition = DefinitionsFactory.eINSTANCE.createFunctionDefinition();
        definition.setName(function);

        final List<Expression> parameterList = List.of(parameters);
        final Call call = EXPRESSIONS.createCall();
        call.setFunction(definition);
        call.getParameters().addAll(parameterList);

        return call;
    }

    private static ComparisonExpression comparison(final Expression left,
                                                   final ComparisonOperator operator,
                                                   final Expression right) {
        final PartialComparisonExpression partial = EXPRESSIONS.createPartialComparisonExpression();
        partial.setOperator(operator);
        partial.setSubExpression(right);

        final ComparisonExpression comparison = EXPRESSIONS.createComparisonExpression();
        comparison.setLeftOperand(left);
        comparison.getComparison().add(partial);

        return comparison;
    }

    private Constraints compile() {
        final List<EStructuralFeature> searchFeatures = searchClass.getEAllStructuralFeatures();
        final List<EStructuralFeature> objectiveFeatures = objectiveClass.getEAllStructuralFeatures();

        return compiler.compile(searchFeatures, objectiveFeatures);
    }

    private Call constraint(final Expression comparison, final String group) {
        final StringLiteral groupLiteral = EXPRESSIONS.createStringLiteral();
        groupLiteral.setLiteral(group);

        final Call call = call("constraint", comparison, groupLiteral);
        module.getConstraints().add(call);

        return call;
    }

    @BeforeEach
    public void createProblem() {
        final TypeDefinitionReference x0Reference = data(x0);
        final TypeDefinitionReference x1Reference = data(x1);
        final TypeDefinitionReference yReference = data(y);

        final ProblemInstance problem = OLFactory.eINSTANCE.createProblemInstance();
        problem.getSearchSpace().add(x0Reference);
        problem.getSearchSpace().add(x1Reference);

        final MinimiseGoal goal = OLFactory.eINSTANCE.createMinimiseGoal();
        goal.setData(yReference);
        problem.getOptimisationSpace().add(goal);

        final Pair<EClass, EClass> spaces = new EClassProvider().eClassFor(problem);
        searchClass = spaces.getFirst();
        objectiveClass = spaces.getSecond();
    }

    private static TypeDefinitionReference data(final DataDescription description) {
        final TypeDefinitionReference reference = EXPRESSIONS.createTypeDefinitionReference();
        reference.setDefinition(description);

        return reference;
    }

    private DataDescription description(final String name) {
        final UntypedBaseDataDescription description = DefinitionsFactory.eINSTANCE.createUntypedBaseDataDescription();
        description.setName(name);
        description.setRepresentation(RepresentationType.REAL);
        module.getDescriptions().add(description);

        return description;
    }

    private EStructuralFeature feature(final EClass eClass, final String name) {
        return eClass.getEStructuralFeature(name);
    }

    private static RealLiteral number(final double value) {
        final RealLiteral literal = EXPRESSIONS.createRealLiteral();
        literal.setLiteral(value);

        return literal;
    }

    private TypedEObject objectives(final double valueOfY) {
        final EStructuralFeature yFeature = feature(objectiveClass, "y");
        final TypedEObject point = new Space(objectiveClass).newEObject();
        point.eSet(yFeature, valueOfY);

        return point;
    }

    /**
     * @return The product {@code first op second}.
     */
    private static MultiplyDivideModuloExpression product(final Expression first,
                                                          final MultiplyDivideModuloOperator operator,
                                                          final Expression second) {
        final MultiplyDivideModuloExpression product = EXPRESSIONS.createMultiplyDivideModuloExpression();
        product.setLeftOperand(first);
        product.getOperators().add(operator);
        product.getOperands().add(second);

        return product;
    }

    private TypedEObject searchPoint(final double valueOfX0, final double valueOfX1) {
        final EStructuralFeature x0Feature = feature(searchClass, "x0");
        final EStructuralFeature x1Feature = feature(searchClass, "x1");
        final TypedEObject point = new Space(searchClass).newEObject();
        point.eSet(x0Feature, valueOfX0);
        point.eSet(x1Feature, valueOfX1);

        return point;
    }

    /**
     * @return The sum {@code first op second}.
     */
    private static AddOrSubtractExpression sum(final Expression first,
                                               final AddOrSubtractOperator operator,
                                               final Expression second) {
        final AddOrSubtractExpression sum = EXPRESSIONS.createAddOrSubtractExpression();
        sum.setLeftOperand(first);
        sum.getOperators().add(operator);
        sum.getOperands().add(second);

        return sum;
    }

    @Nested
    @DisplayName("given the constraint x0 < x1 in the group 'strict'")
    class LessThan {
        @BeforeEach
        public void declare() {
            final TypeDefinitionReference left = data(x0);
            final TypeDefinitionReference right = data(x1);
            final ComparisonExpression lessThan = comparison(left, ComparisonOperator.LESS_THAN, right);
            constraint(lessThan, "strict");
        }

        @Test
        public void theConstraintReadsOnlySearchFeatures() {
            // when
            final Constraint constraint = compile().get(1);

            // then
            final boolean usesObjectives = constraint.usesObjectives();
            final EStructuralFeature x0Feature = feature(searchClass, "x0");
            final EStructuralFeature x1Feature = feature(searchClass, "x1");
            final List<EStructuralFeature> expectedFeatures = List.of(x0Feature, x1Feature);
            final List<EStructuralFeature> searchFeatures = constraint.searchFeatures();
            Assertions.assertFalse(usesObjectives);
            Assertions.assertEquals(expectedFeatures, searchFeatures);
        }

        @Test
        public void theNormalFormIsLinear() {
            // when
            final Constraint constraint = compile().get(1);

            // then
            final LinearForm linear = constraint.linearForm().orElseThrow();
            final EStructuralFeature x0Feature = feature(searchClass, "x0");
            final EStructuralFeature x1Feature = feature(searchClass, "x1");
            final Map<EStructuralFeature, Double> expectedCoefficients = Map.of(x0Feature, -1.0, x1Feature, 1.0);
            final Map<EStructuralFeature, Double> coefficients = linear.coefficients();
            final double constant = linear.constant();
            Assertions.assertEquals(expectedCoefficients, coefficients);
            Assertions.assertEquals(0.0, constant);
        }

        @Test
        public void theNormalFormIsTheRightMinusTheLeftSide() {
            // given
            final TypedEObject point = searchPoint(1.0, 2.5);

            // when
            final Constraint constraint = compile().get(1);

            // then
            final ConstraintKind kind = constraint.kind();
            final String group = constraint.group();
            final double value = constraint.valueOf(point, null);
            Assertions.assertEquals(ConstraintKind.INEQUALITY, kind);
            Assertions.assertEquals("strict", group);
            Assertions.assertEquals(1.5, value);
        }
    }

    @Nested
    @DisplayName("given the constraint x0 + 2 * x1 >= 3")
    class WeightedSum {
        @BeforeEach
        public void declare() {
            final RealLiteral two = number(2.0);
            final TypeDefinitionReference x1Reference = data(x1);
            final Expression twoTimesX1 = product(two, MultiplyDivideModuloOperator.MULTIPLY, x1Reference);
            final TypeDefinitionReference x0Reference = data(x0);
            final Expression left = sum(x0Reference, AddOrSubtractOperator.ADD, twoTimesX1);
            final RealLiteral three = number(3.0);
            final ComparisonExpression greaterEqual = comparison(left, ComparisonOperator.GREATER_EQUAL, three);
            constraint(greaterEqual, "linear");
        }

        @Test
        public void theLinearFormHasTheCoefficientsAndTheConstant() {
            // when
            final LinearForm linear = compile().get(1).linearForm().orElseThrow();

            // then
            final EStructuralFeature x0Feature = feature(searchClass, "x0");
            final EStructuralFeature x1Feature = feature(searchClass, "x1");
            final Map<EStructuralFeature, Double> expectedCoefficients = Map.of(x0Feature, 1.0, x1Feature, 2.0);
            final Map<EStructuralFeature, Double> coefficients = linear.coefficients();
            final double constant = linear.constant();
            Assertions.assertEquals(expectedCoefficients, coefficients);
            Assertions.assertEquals(-3.0, constant);
        }

        @Test
        public void theValueIsTheLeftMinusTheRightSide() {
            // given
            final TypedEObject point = searchPoint(1.0, 0.5);

            // when
            final double value = compile().get(1).valueOf(point, null);

            // then
            Assertions.assertEquals(-1.0, value);
        }
    }

    @Nested
    @DisplayName("given the non-linear constraint x0 * x1 <= 1")
    class Product {
        @BeforeEach
        public void declare() {
            final TypeDefinitionReference x0Reference = data(x0);
            final TypeDefinitionReference x1Reference = data(x1);
            final Expression product = product(x0Reference, MultiplyDivideModuloOperator.MULTIPLY, x1Reference);
            final RealLiteral one = number(1.0);
            final ComparisonExpression lessEqual = comparison(product, ComparisonOperator.LESS_EQUAL, one);
            constraint(lessEqual, "nonlinear");
        }

        @Test
        public void theConstraintHasNoLinearForm() {
            // given
            final TypedEObject point = searchPoint(2.0, 3.0);

            // when
            final Constraint constraint = compile().get(1);

            // then
            final boolean withoutLinearForm = constraint.linearForm().isEmpty();
            final double value = constraint.valueOf(point, null);
            Assertions.assertTrue(withoutLinearForm);
            Assertions.assertEquals(-5.0, value);
        }
    }

    @Nested
    @DisplayName("given the equality x0 = 1 and the objective constraint y < 10")
    class EqualityAndObjective {
        @BeforeEach
        public void declare() {
            final TypeDefinitionReference x0Reference = data(x0);
            final RealLiteral one = number(1.0);
            final ComparisonExpression equality = comparison(x0Reference, ComparisonOperator.EQUAL, one);
            constraint(equality, "first");

            final TypeDefinitionReference yReference = data(y);
            final RealLiteral ten = number(10.0);
            final ComparisonExpression objectiveConstraint = comparison(yReference, ComparisonOperator.LESS_THAN, ten);
            constraint(objectiveConstraint, "second");
        }

        @Test
        public void theConstraintsAreNumberedInTheirOrder() {
            // when
            final Constraints constraints = compile();

            // then
            final int size = constraints.size();
            final Set<String> groups = constraints.groups();
            final List<String> groupList = List.copyOf(groups);
            final List<String> expectedGroups = List.of("first", "second");
            final ConstraintKind firstKind = constraints.get(1).kind();
            Assertions.assertEquals(2, size);
            Assertions.assertEquals(expectedGroups, groupList);
            Assertions.assertEquals(ConstraintKind.EQUALITY, firstKind);
        }

        @Test
        public void theObjectiveConstraintCannotBeMeasuredWithoutObjectives() {
            // given
            final Constraint constraint = compile().get(2);
            final TypedEObject input = searchPoint(0.0, 0.0);

            // when
            final Executable measurement = () -> constraint.valueOf(input, null);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, measurement);
        }

        @Test
        public void theObjectiveConstraintReadsTheObjectives() {
            // given
            final TypedEObject point = searchPoint(0.0, 0.0);
            final TypedEObject objectives = objectives(4.0);

            // when
            final Constraint constraint = compile().get(2);

            // then
            final boolean usesObjectives = constraint.usesObjectives();
            final boolean withoutLinearForm = constraint.linearForm().isEmpty();
            final double value = constraint.valueOf(point, objectives);
            Assertions.assertTrue(usesObjectives);
            Assertions.assertTrue(withoutLinearForm);
            Assertions.assertEquals(6.0, value);
        }
    }

    @Nested
    @DisplayName("given a standard deviation of x0")
    class StandardDeviation {
        @Test
        public void theConstraintsOfTheFeatureKnowTheDeviation() {
            // given
            final TypeDefinitionReference deviationFeature = data(x0);
            final RealLiteral deviation = number(0.25);
            final Call standardDeviation = call("standard-deviation", deviationFeature, deviation);
            module.getConstraints().add(standardDeviation);

            final TypeDefinitionReference left = data(x0);
            final TypeDefinitionReference right = data(x1);
            final ComparisonExpression lessThan = comparison(left, ComparisonOperator.LESS_THAN, right);
            constraint(lessThan, "strict");

            // when
            final Constraint constraint = compile().get(1);

            // then
            final EStructuralFeature x0Feature = feature(searchClass, "x0");
            final Map<EStructuralFeature, Double> expectedDeviations = Map.of(x0Feature, 0.25);
            final Map<EStructuralFeature, Double> deviations = constraint.deviations();
            Assertions.assertEquals(expectedDeviations, deviations);
        }

        // a negative deviation is rejected when the DDL file is loaded, by the annotation of
        // the parameter 'deviation' (constraint.dl)
    }

    @Nested
    @DisplayName("given an unsupported constraint")
    class Unsupported {
        @Test
        public void aCallInAConstraintIsRejected() {
            // given
            final TypeDefinitionReference x0Reference = data(x0);
            final Call call = call("sin", x0Reference);
            final RealLiteral one = number(1.0);
            final ComparisonExpression lessThan = comparison(call, ComparisonOperator.LESS_THAN, one);
            constraint(lessThan, "strict");

            // when
            final Executable compilation = ConstraintCompilerTest.this::compile;

            // then
            Assertions.assertThrows(IllegalArgumentException.class, compilation);
        }

        @Test
        public void aConstraintWithoutComparisonIsRejected() {
            // given
            final TypeDefinitionReference x0Reference = data(x0);
            constraint(x0Reference, "strict");

            // when
            final Executable compilation = ConstraintCompilerTest.this::compile;

            // then
            Assertions.assertThrows(IllegalArgumentException.class, compilation);
        }

        @Test
        public void aNegationIsRejected() {
            // given
            final TypeDefinitionReference x0Reference = data(x0);
            final RealLiteral one = number(1.0);
            final ComparisonExpression lessThan = comparison(x0Reference, ComparisonOperator.LESS_THAN, one);
            final NotExpression negation = EXPRESSIONS.createNotExpression();
            negation.setOperand(lessThan);
            constraint(negation, "strict");

            // when
            final Executable compilation = ConstraintCompilerTest.this::compile;

            // then
            final Exception exception = Assertions.assertThrows(IllegalArgumentException.class, compilation);
            final String message = exception.getMessage();
            Assertions.assertTrue(message.contains("'!' is not supported."), message);
        }

        @Test
        public void anUnequalComparisonIsRejected() {
            // given
            final TypeDefinitionReference left = data(x0);
            final TypeDefinitionReference right = data(x1);
            final ComparisonExpression unequal = comparison(left, ComparisonOperator.UNEQUAL, right);
            constraint(unequal, "strict");

            // when
            final Executable compilation = ConstraintCompilerTest.this::compile;

            // then
            Assertions.assertThrows(IllegalArgumentException.class, compilation);
        }

        @Test
        public void dataOutsideTheProblemIsRejected() {
            // given
            final TypeDefinitionReference left = data(z);
            final RealLiteral one = number(1.0);
            final ComparisonExpression lessThan = comparison(left, ComparisonOperator.LESS_THAN, one);
            constraint(lessThan, "strict");

            // when
            final Executable compilation = ConstraintCompilerTest.this::compile;

            // then
            Assertions.assertThrows(IllegalArgumentException.class, compilation);
        }
    }

    @Nested
    @DisplayName("given no constraints")
    class NoConstraints {
        @Test
        public void theProblemHasNoConstraints() {
            // when
            final Constraints constraints = compile();

            // then
            final boolean isEmpty = constraints.isEmpty();
            Assertions.assertTrue(isEmpty);
        }
    }
}
