package de.evoal.optimisation.main.comparator;

import java.lang.reflect.Field;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.mockito.Mockito;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;

import de.evoal.optimisation.api.evaluation.EvaluationService;
import de.evoal.optimisation.api.fitness.Evaluator;
import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessLayout;
import de.evoal.optimisation.api.fitness.FitnessPipeline;
import de.evoal.optimisation.api.fitness.FitnessStep;
import de.evoal.optimisation.api.fitness.Goal;
import de.evoal.optimisation.api.fitness.Goals;

/**
 * The numeric and the hierarchical comparator on the canonical fitness, and the
 *   {@link FitnessValue} they create.
 */
public class FitnessComparatorsTest {
    private final Space space = space("a", "b");

    private final EStructuralFeature b = space.getEClass().getEStructuralFeature("b");

    private final EStructuralFeature a = space.getEClass().getEStructuralFeature("a");

    /**
     * @return The layout of the canonical fitness of the goals.
     */
    private static FitnessLayout layoutOf(final Goal... goals) {
        final List<Goal> list = List.of(goals);
        final Goals all = new Goals(list);

        return FitnessLayout.of(all);
    }

    private TypedEObject objectives(final double valueOfA, final double valueOfB) {
        final TypedEObject objectives = space.newEObject();
        objectives.eSet(a, valueOfA);
        objectives.eSet(b, valueOfB);

        return objectives;
    }

    private static Space space(final String... names) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();

        for(final String name : names) {
            final EAttribute feature = EcoreFactory.eINSTANCE.createEAttribute();
            feature.setName(name);
            feature.setEType(EcorePackage.Literals.EDOUBLE);
            eClass.getEStructuralFeatures().add(feature);
        }

        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    @Nested
    @DisplayName("given the numeric comparator and a maximised objective")
    class Numeric {
        private final NumericOptimisationComparator comparator = new NumericOptimisationComparator();

        private final FitnessLayout layout = layoutOf(new Goal.Maximise(a));

        // a fitness with several components is rejected when the run builds its fitness
        // pipeline (@RequiresFitnessComponents of 'numeric-comparator')

        @Test
        public void aValueOfAnotherComparatorCannotBeCompared() {
            // given
            final OptimisationValue other = Mockito.mock(OptimisationValue.class);
            final FitnessValue value = valueOf(1.0);

            // when
            final Executable comparison = () -> value.compareTo(other);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, comparison);
        }

        @Test
        public void theDistanceIsTheAbsoluteDifferenceOfTheFitness() {
            // given
            final FitnessValue five = valueOf(5.0);
            final FitnessValue three = valueOf(3.0);

            // when
            final double fromFiveToThree = five.distanceFrom(three);
            final double fromThreeToFive = three.distanceFrom(five);

            // then
            Assertions.assertEquals(2.0, fromFiveToThree);
            Assertions.assertEquals(2.0, fromThreeToFive);
        }

        @Test
        public void theOptimisationSpaceValueAreTheObjectives() {
            // given
            final TypedEObject objectives = objectives(5.0, 0.0);
            final Fitness fitness = new Fitness(layout, new double[] {-5.0});

            // when
            final FitnessValue value = comparator.toValue(objectives, fitness);

            // then
            final TypedEObject optimisationSpaceValue = value.toOptimisationSpace();
            final Fitness valueFitness = value.getFitness();
            Assertions.assertSame(objectives, optimisationSpaceValue);
            Assertions.assertSame(fitness, valueFitness);
        }

        @Test
        public void theSmallerFitnessIsBetter() {
            // given
            final FitnessValue greaterObjective = valueOf(5.0);
            final FitnessValue smallerObjective = valueOf(3.0);
            final FitnessValue sameAsSmallerObjective = valueOf(3.0);

            // when
            final boolean greaterIsBetter = greaterObjective.isBetter(smallerObjective);
            final boolean smallerIsWorse = smallerObjective.isWorse(greaterObjective);
            final boolean sameIsEqual = sameAsSmallerObjective.isEqual(smallerObjective);

            // then
            Assertions.assertTrue(greaterIsBetter);
            Assertions.assertTrue(smallerIsWorse);
            Assertions.assertTrue(sameIsEqual);
        }

        @Test
        public void theStatisticsShowTheObjective() {
            // given
            final FitnessValue value = valueOf(5.0);

            // when
            final List<Object> statistics = value.toStatistics();

            // then
            final List<Double> expected = List.of(5.0);
            Assertions.assertEquals(expected, statistics);
        }

        private FitnessValue valueOf(final double objective) {
            final Fitness fitness = new Fitness(layout, new double[] {0.0 - objective});
            final TypedEObject objectives = objectives(objective, 0.0);

            return comparator.toValue(objectives, fitness);
        }
    }

    @Nested
    @DisplayName("given the hierarchical comparator with the order b, a")
    class Hierarchical {
        private final HierarchicalComparator comparator = new HierarchicalComparator();

        private final FitnessLayout layout = layoutOf(new Goal.Minimise(a), new Goal.Minimise(b));

        @BeforeEach
        public void configureOrder() throws Exception {
            final Field field = HierarchicalComparator.class.getDeclaredField("dimensionOrder");
            final List<EStructuralFeature> order = List.of(b, a);
            field.setAccessible(true);
            field.set(comparator, order);
            comparator.bind(layout);
        }

        @Test
        public void theDistanceSumsTheComparedComponents() {
            // given
            final FitnessValue first = valueOf(1.0, 2.0);
            final FitnessValue second = valueOf(3.0, -1.0);

            // when
            final double distance = first.distanceFrom(second);

            // then
            Assertions.assertEquals(5.0, distance);
        }

        @Test
        public void theFirstObjectiveOfTheOrderDecides() {
            // given
            final FitnessValue smallerB = valueOf(9.0, 1.0);
            final FitnessValue largerB = valueOf(0.0, 2.0);

            // when
            final boolean smallerBIsBetter = smallerB.isBetter(largerB);

            // then
            Assertions.assertTrue(smallerBIsBetter);
        }

        @Test
        public void theNextObjectiveDecidesOnEquality() {
            // given
            final FitnessValue smallerA = valueOf(1.0, 2.0);
            final FitnessValue largerA = valueOf(3.0, 2.0);
            final FitnessValue sameAsSmallerA = valueOf(1.0, 2.0);

            // when
            final boolean smallerAIsBetter = smallerA.isBetter(largerA);
            final boolean sameIsEqual = smallerA.isEqual(sameAsSmallerA);

            // then
            Assertions.assertTrue(smallerAIsBetter);
            Assertions.assertTrue(sameIsEqual);
        }

        @Test
        public void theStatisticsShowTheObjectivesInTheOrder() {
            // given
            final FitnessValue value = valueOf(1.0, 2.0);

            // when
            final List<Object> statistics = value.toStatistics();

            // then
            final List<Double> expected = List.of(2.0, 1.0);
            Assertions.assertEquals(expected, statistics);
        }

        private FitnessValue valueOf(final double valueOfA, final double valueOfB) {
            final Fitness fitness = new Fitness(layout, new double[] {valueOfA, valueOfB});
            final TypedEObject objectives = objectives(valueOfA, valueOfB);

            return comparator.toValue(objectives, fitness);
        }
    }

    @Nested
    @DisplayName("given the hierarchical comparator configured with an order")
    class ConfiguredHierarchical {
        /**
         * The data of the configuration: other features than those of the optimisation space,
         *   with the names of its objectives and one more.
         */
        private final Space data = space("a", "b", "c");

        private final FitnessLayout layout = layoutOf(new Goal.Minimise(a), new Goal.Minimise(b));

        @Test
        public void anObjectiveWithoutFitnessComponentIsRejectedWhenTheComparatorIsBound() throws Exception {
            // given
            final HierarchicalComparator comparator = comparator("b", "a");
            final FitnessLayout layoutOfA = layoutOf(new Goal.Minimise(a));

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> comparator.bind(layoutOfA));

            // then
            final String message = e.getMessage();
            final boolean namesTheObjective = message.contains("'b'");
            Assertions.assertTrue(namesTheObjective, message);
        }

        @Test
        public void anObjectiveWithoutFitnessComponentIsRejectedWhenTheEvaluatorIsCreated() throws Exception {
            // given
            final HierarchicalComparator comparator = comparator("b", "a");
            final List<Goal> goalsOfA = List.of(new Goal.Minimise(a));
            final Goals goals = new Goals(goalsOfA);
            final List<FitnessStep> steps = List.of();
            final FitnessPipeline pipeline = new FitnessPipeline(goals, steps);
            final EvaluationService evaluationService = Mockito.mock(EvaluationService.class);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> new Evaluator(evaluationService, pipeline, comparator));

            // then
            final String message = e.getMessage();
            final boolean namesTheObjective = message.contains("'b'");
            Assertions.assertTrue(namesTheObjective, message);
        }

        @Test
        public void anUnboundComparatorCreatesNoValue() throws Exception {
            // given
            final HierarchicalComparator comparator = comparator("b", "a");
            final TypedEObject objectives = objectives(1.0, 2.0);
            final Fitness fitness = new Fitness(layout, new double[] {1.0, 2.0});

            // when
            final Executable conversion = () -> comparator.toValue(objectives, fitness);

            // then
            Assertions.assertThrows(IllegalStateException.class, conversion);
        }

        private HierarchicalComparator comparator(final String... order) throws Exception {
            final EClass type = EcoreFactory.eINSTANCE.createEClass();
            type.setName("hierarchical-comparator");
            final EAttribute orderAttribute = EcoreFactory.eINSTANCE.createEAttribute();
            orderAttribute.setName("order");
            orderAttribute.setEType(EcorePackage.Literals.ESTRUCTURAL_FEATURE);
            orderAttribute.setUpperBound(EStructuralFeature.UNBOUNDED_MULTIPLICITY);
            orderAttribute.setUnique(false);
            type.getEStructuralFeatures().add(orderAttribute);
            final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
            ePackage.getEClassifiers().add(type);

            final EObject configuration = EcoreUtil.create(type);
            @SuppressWarnings("unchecked")
            final List<Object> values = (List<Object>) configuration.eGet(orderAttribute);
            for(final String name : order) {
                final EStructuralFeature feature = data.getEClass().getEStructuralFeature(name);
                values.add(feature);
            }

            final AttributeHelper attributes = new AttributeHelper();
            inject(AttributeHelper.class, attributes, "evaluator", new AttributeEvaluator());
            final HierarchicalComparator comparator = new HierarchicalComparator();
            inject(HierarchicalComparator.class, comparator, "attributes", attributes);
            inject(HierarchicalComparator.class, comparator, "optimisationSpace", space);

            return comparator.init(configuration);
        }

        @Test
        public void dataThatIsNotOptimisationDataIsRejected() {
            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                    () -> comparator("b", "c"));

            // then
            final String message = e.getMessage();
            final boolean namesTheData = message.contains("'c'");
            Assertions.assertTrue(namesTheData, message);
        }

        private static void inject(final Class<?> type, final Object target, final String fieldName, final Object value)
                throws Exception {
            final Field field = type.getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        }

        @Test
        public void theObjectivesAreComparedInTheConfiguredOrder() throws Exception {
            // given
            final HierarchicalComparator comparator = comparator("b", "a");
            final TypedEObject betterObjectives = objectives(9.0, 1.0);
            final TypedEObject worseObjectives = objectives(0.0, 2.0);
            final Fitness betterFitness = new Fitness(layout, new double[] {9.0, 1.0});
            final Fitness worseFitness = new Fitness(layout, new double[] {0.0, 2.0});

            // when
            comparator.bind(layout);
            final FitnessValue better = comparator.toValue(betterObjectives, betterFitness);
            final FitnessValue worse = comparator.toValue(worseObjectives, worseFitness);

            // then
            final boolean betterIsBetter = better.isBetter(worse);
            final List<Object> statistics = better.toStatistics();
            final List<Double> expectedStatistics = List.of(1.0, 9.0);
            Assertions.assertTrue(betterIsBetter);
            Assertions.assertEquals(expectedStatistics, statistics);
        }
    }
}
