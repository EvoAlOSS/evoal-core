package de.evoal.optimisation.main.comparator;

import java.lang.reflect.Field;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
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

    private final EStructuralFeature a = space.getEClass().getEStructuralFeature("a");

    private final EStructuralFeature b = space.getEClass().getEStructuralFeature("b");

    private static Space space(final String... names) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();

        for(final String name : names) {
            final EAttribute feature = EcoreFactory.eINSTANCE.createEAttribute();
            feature.setName(name);
            feature.setEType(EcorePackage.Literals.EDOUBLE);
            eClass.getEStructuralFeatures().add(feature);
        }

        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    private TypedEObject objectives(final double valueOfA, final double valueOfB) {
        final TypedEObject objectives = space.newEObject();
        objectives.eSet(a, valueOfA);
        objectives.eSet(b, valueOfB);

        return objectives;
    }

    @Nested
    @DisplayName("given the numeric comparator and a maximised objective")
    class Numeric {
        private final FitnessLayout layout = FitnessLayout.of(new Goals(List.of(new Goal.Maximise(a))));

        private final NumericOptimisationComparator comparator = new NumericOptimisationComparator();

        private FitnessValue valueOf(final double objective) {
            final Fitness fitness = new Fitness(layout, new double[] {0.0 - objective});

            return comparator.toValue(objectives(objective, 0.0), fitness);
        }

        @Test
        public void theSmallerFitnessIsBetter() {
            // given
            final FitnessValue greaterObjective = valueOf(5.0);
            final FitnessValue smallerObjective = valueOf(3.0);

            // then
            Assertions.assertTrue(greaterObjective.isBetter(smallerObjective));
            Assertions.assertTrue(smallerObjective.isWorse(greaterObjective));
            Assertions.assertTrue(valueOf(3.0).isEqual(smallerObjective));
        }

        @Test
        public void theStatisticsShowTheObjective() {
            Assertions.assertEquals(List.of(5.0), valueOf(5.0).toStatistics());
        }

        @Test
        public void theDistanceIsTheAbsoluteDifferenceOfTheFitness() {
            Assertions.assertEquals(2.0, valueOf(5.0).distanceFrom(valueOf(3.0)));
            Assertions.assertEquals(2.0, valueOf(3.0).distanceFrom(valueOf(5.0)));
        }

        @Test
        public void theOptimisationSpaceValueAreTheObjectives() {
            // given
            final TypedEObject objectives = objectives(5.0, 0.0);
            final Fitness fitness = new Fitness(layout, new double[] {-5.0});

            // when
            final FitnessValue value = comparator.toValue(objectives, fitness);

            // then
            Assertions.assertSame(objectives, value.toOptmisationSpace());
            Assertions.assertSame(fitness, value.getFitness());
        }

        // a fitness with several components is rejected when the run builds its fitness
        // pipeline (@RequiresFitnessComponents of 'numeric-comparator')

        @Test
        public void aValueOfAnotherComparatorCannotBeCompared() {
            // given
            final OptimisationValue other = Mockito.mock(OptimisationValue.class);
            final FitnessValue value = valueOf(1.0);

            // when, then
            Assertions.assertThrows(IllegalArgumentException.class, () -> value.compareTo(other));
        }
    }

    @Nested
    @DisplayName("given the hierarchical comparator with the order b, a")
    class Hierarchical {
        private final FitnessLayout layout = FitnessLayout.of(new Goals(List.of(new Goal.Minimise(a), new Goal.Minimise(b))));

        private final HierarchicalComparator comparator = new HierarchicalComparator();

        @BeforeEach
        public void configureOrder() throws Exception {
            final Field field = HierarchicalComparator.class.getDeclaredField("dimensionOrder");
            field.setAccessible(true);
            field.set(comparator, List.of(b, a));
            comparator.bind(layout);
        }

        private FitnessValue valueOf(final double valueOfA, final double valueOfB) {
            final Fitness fitness = new Fitness(layout, new double[] {valueOfA, valueOfB});

            return comparator.toValue(objectives(valueOfA, valueOfB), fitness);
        }

        @Test
        public void theFirstObjectiveOfTheOrderDecides() {
            Assertions.assertTrue(valueOf(9.0, 1.0).isBetter(valueOf(0.0, 2.0)));
        }

        @Test
        public void theNextObjectiveDecidesOnEquality() {
            Assertions.assertTrue(valueOf(1.0, 2.0).isBetter(valueOf(3.0, 2.0)));
            Assertions.assertTrue(valueOf(1.0, 2.0).isEqual(valueOf(1.0, 2.0)));
        }

        @Test
        public void theStatisticsShowTheObjectivesInTheOrder() {
            Assertions.assertEquals(List.of(2.0, 1.0), valueOf(1.0, 2.0).toStatistics());
        }

        @Test
        public void theDistanceSumsTheComparedComponents() {
            Assertions.assertEquals(5.0, valueOf(1.0, 2.0).distanceFrom(valueOf(3.0, -1.0)));
        }
    }

    @Nested
    @DisplayName("given the hierarchical comparator configured with an order")
    class ConfiguredHierarchical {
        private final FitnessLayout layout = FitnessLayout.of(new Goals(List.of(new Goal.Minimise(a), new Goal.Minimise(b))));

        /**
         * The data of the configuration: other features than those of the optimisation space,
         *   with the names of its objectives and one more.
         */
        private final Space data = space("a", "b", "c");

        private HierarchicalComparator comparator(final String... order) throws Exception {
            final EClass type = EcoreFactory.eINSTANCE.createEClass();
            type.setName("hierarchical-comparator");
            final EAttribute orderAttribute = EcoreFactory.eINSTANCE.createEAttribute();
            orderAttribute.setName("order");
            orderAttribute.setEType(EcorePackage.Literals.ESTRUCTURAL_FEATURE);
            orderAttribute.setUpperBound(EStructuralFeature.UNBOUNDED_MULTIPLICITY);
            orderAttribute.setUnique(false);
            type.getEStructuralFeatures().add(orderAttribute);
            EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(type);

            final EObject configuration = EcoreUtil.create(type);
            @SuppressWarnings("unchecked")
            final List<Object> values = (List<Object>) configuration.eGet(orderAttribute);
            for(final String name : order) {
                values.add(data.getEClass().getEStructuralFeature(name));
            }

            final AttributeHelper attributes = new AttributeHelper();
            inject(AttributeHelper.class, attributes, "evaluator", new AttributeEvaluator());
            final HierarchicalComparator comparator = new HierarchicalComparator();
            inject(HierarchicalComparator.class, comparator, "attributes", attributes);
            inject(HierarchicalComparator.class, comparator, "optimisationSpace", space);

            return comparator.init(configuration);
        }

        private static void inject(final Class<?> type, final Object target, final String fieldName, final Object value)
                throws Exception {
            final Field field = type.getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        }

        @Test
        public void anObjectiveWithoutFitnessComponentIsRejectedWhenTheComparatorIsBound() throws Exception {
            // given
            final HierarchicalComparator comparator = comparator("b", "a");
            final List<Goal> goalsOfA = List.of(new Goal.Minimise(a));
            final Goals goals = new Goals(goalsOfA);
            final FitnessLayout layoutOfA = FitnessLayout.of(goals);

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

            // when, then
            Assertions.assertThrows(IllegalStateException.class, () -> comparator.toValue(objectives, fitness));
        }

        @Test
        public void theObjectivesAreComparedInTheConfiguredOrder() throws Exception {
            final HierarchicalComparator comparator = comparator("b", "a");
            comparator.bind(layout);
            final FitnessValue better = comparator.toValue(objectives(9.0, 1.0), new Fitness(layout, new double[] {9.0, 1.0}));
            final FitnessValue worse = comparator.toValue(objectives(0.0, 2.0), new Fitness(layout, new double[] {0.0, 2.0}));

            Assertions.assertTrue(better.isBetter(worse));
            Assertions.assertEquals(List.of(1.0, 9.0), better.toStatistics());
        }

        @Test
        public void dataThatIsNotOptimisationDataIsRejected() {
            final InitializationException e = Assertions.assertThrows(InitializationException.class, () -> comparator("b", "c"));
            Assertions.assertTrue(e.getMessage().contains("'c'"), e.getMessage());
        }
    }
}
