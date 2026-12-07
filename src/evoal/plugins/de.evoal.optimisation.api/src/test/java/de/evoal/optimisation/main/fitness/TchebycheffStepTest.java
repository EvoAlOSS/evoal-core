package de.evoal.optimisation.main.fitness;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.ToDoubleFunction;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessComponent;
import de.evoal.optimisation.api.fitness.FitnessLayout;
import de.evoal.optimisation.api.fitness.Goal;

/**
 * The Tchebycheff scalarisation ({@link TchebycheffStep}) and its augmented form
 *   ({@link AugmentedTchebycheffStep}) on the components a and b.
 */
public class TchebycheffStepTest {
    private static final FitnessComponent A = FitnessComponent.named("a");

    private static final FitnessComponent B = FitnessComponent.named("b");

    private static final FitnessLayout LAYOUT = new FitnessLayout(List.of(A, B));

    private static final Map<String, Double> ORIGIN = Map.of("a", 0.0, "b", 0.0);

    private static final Map<String, Double> UNIT_WEIGHTS = Map.of("a", 1.0, "b", 1.0);

    /**
     * @return The index of the point with the smallest value.
     */
    private static int best(final double[][] points, final ToDoubleFunction<double[]> value) {
        final Comparator<Integer> byValue = Comparator.comparingDouble(index -> value.applyAsDouble(points[index]));

        return IntStream.range(0, points.length)
                        .boxed()
                        .min(byValue)
                        .orElseThrow();
    }

    private static double sumOf(final WeightedSumStep step, final double a, final double b) {
        final Fitness fitness = new Fitness(LAYOUT, new double[] {a, b});

        return step.apply(null, fitness).value(0);
    }

    private static double valueOf(final TchebycheffStep step, final double a, final double b) {
        final Fitness fitness = new Fitness(LAYOUT, new double[] {a, b});

        return step.apply(null, fitness).value(0);
    }

    @Nested
    @DisplayName("given any Tchebycheff scalarisation")
    class Layout {
        @Test
        public void theAugmentedStepNamesItsComponent() {
            // given
            final TchebycheffStep step = new AugmentedTchebycheffStep(UNIT_WEIGHTS, ORIGIN, 0.01);

            // when
            final FitnessLayout layout = step.layout(LAYOUT);

            // then
            final FitnessComponent component = layout.component(0);
            final String name = component.name();

            Assertions.assertEquals(AugmentedTchebycheffStep.COMPONENT_NAME, name);
        }

        @Test
        public void theFitnessHasOneComponentWithoutGoal() {
            // given
            final TchebycheffStep step = new TchebycheffStep(UNIT_WEIGHTS, ORIGIN);

            // when
            final FitnessLayout layout = step.layout(LAYOUT);

            // then
            final int size = layout.size();
            final FitnessComponent component = layout.component(0);
            final String name = component.name();
            final Optional<Goal> goal = component.goal();
            final boolean withoutGoal = goal.isEmpty();

            Assertions.assertEquals(1, size);
            Assertions.assertEquals(TchebycheffStep.COMPONENT_NAME, name);
            Assertions.assertTrue(withoutGoal);
        }

        @Test
        public void theResultHasTheDeclaredLayout() {
            // given
            final TchebycheffStep step = new AugmentedTchebycheffStep(UNIT_WEIGHTS, ORIGIN, 0.01);
            final FitnessLayout declared = step.layout(LAYOUT);
            final Fitness fitness = new Fitness(LAYOUT, new double[] {1.0, 2.0});

            // when
            final Fitness result = step.apply(null, fitness);

            // then
            final FitnessLayout layout = result.layout();

            Assertions.assertEquals(declared, layout);
        }
    }

    @Nested
    @DisplayName("given weights and a reference point")
    class Values {
        private final Map<String, Double> referencePoint = Map.of("a", 1.0, "b", -2.0);

        private final Map<String, Double> weights = Map.of("a", 3.0, "b", 1.0);

        @Test
        public void aFitnessBetterThanTheReferencePointHasANegativeValue() {
            // given
            final TchebycheffStep step = new TchebycheffStep(weights, referencePoint);

            // when
            final double value = valueOf(step, 0.0, -3.0);

            // then: max(3 * (0 - 1), 1 * (-3 + 2)) = max(-3, -1)
            Assertions.assertEquals(-1.0, value);
        }

        @Test
        public void theAugmentationAddsTheUnweightedSumOfTheDifferences() {
            // given
            final TchebycheffStep step = new AugmentedTchebycheffStep(weights, referencePoint, 0.5);

            // when
            final double value = valueOf(step, 2.0, 4.0);

            // then: max(3, 6) + 0.5 * (1 + 6)
            Assertions.assertEquals(6.0 + 0.5 * 7.0, value);
        }

        @Test
        public void theValueIsTheLargestWeightedDifference() {
            // given
            final TchebycheffStep step = new TchebycheffStep(weights, referencePoint);

            // when
            final double bLarger = valueOf(step, 2.0, 4.0);
            final double aLarger = valueOf(step, 3.0, 1.0);

            // then
            // max(3 * (2 - 1), 1 * (4 + 2)) = max(3, 6)
            Assertions.assertEquals(6.0, bLarger);
            // max(3 * (3 - 1), 1 * (1 + 2)) = max(6, 3)
            Assertions.assertEquals(6.0, aLarger);
        }
    }

    @Nested
    @DisplayName("given the front (0, 1), (0.6, 0.6), (1, 0), which is not convex at (0.6, 0.6)")
    class NonConvexFront {
        private final double[][] front = {{0.0, 1.0}, {0.6, 0.6}, {1.0, 0.0}};

        @Test
        public void equalWeightsFromTheIdealPointPreferTheMiddlePoint() {
            // given
            final Map<String, Double> weights = Map.of("a", 0.5, "b", 0.5);
            final TchebycheffStep step = new TchebycheffStep(weights, ORIGIN);

            // when
            final int best = best(front, point -> valueOf(step, point[0], point[1]));

            // then
            Assertions.assertEquals(1, best);
        }

        @Test
        public void noWeightedSumPrefersTheMiddlePoint() {
            for(int percent = 0; percent <= 100; ++percent) {
                // given
                final double weight = percent / 100.0;
                final Map<String, Double> weights = Map.of("a", weight, "b", 1.0 - weight);
                final WeightedSumStep step = new WeightedSumStep(weights, false);

                // when
                final int best = best(front, point -> sumOf(step, point[0], point[1]));

                // then
                Assertions.assertNotEquals(1, best, "weight " + weight);
            }
        }
    }

    @Nested
    @DisplayName("given the weakly Pareto-optimal (0, 1) and the Pareto-optimal (0, 0.5) with weights (1, 0)")
    class WeakParetoOptimality {
        private final Map<String, Double> weights = Map.of("a", 1.0, "b", 0.0);

        @Test
        public void theAugmentationPrefersTheParetoOptimalPoint() {
            // given
            final TchebycheffStep step = new AugmentedTchebycheffStep(weights, ORIGIN, 0.001);

            // when
            final double paretoOptimal = valueOf(step, 0.0, 0.5);
            final double weaklyParetoOptimal = valueOf(step, 0.0, 1.0);

            // then
            Assertions.assertTrue(paretoOptimal < weaklyParetoOptimal);
        }

        @Test
        public void theTchebycheffScalarisationDoesNotSeparateThem() {
            // given
            final TchebycheffStep step = new TchebycheffStep(weights, ORIGIN);

            // when
            final double paretoOptimal = valueOf(step, 0.0, 0.5);
            final double weaklyParetoOptimal = valueOf(step, 0.0, 1.0);

            // then
            Assertions.assertEquals(paretoOptimal, weaklyParetoOptimal);
        }
    }

    @Nested
    @DisplayName("given an invalid configuration")
    class InvalidConfiguration {
        @Test
        public void aComponentWithoutReferenceValueIsRejected() {
            // given
            final Map<String, Double> referencePoint = Map.of("a", 0.0);
            final TchebycheffStep step = new TchebycheffStep(UNIT_WEIGHTS, referencePoint);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> step.layout(LAYOUT));

            // then
            final String message = e.getMessage();
            final boolean namesTheComponent = message.contains(
                    "needs a reference value for every component, but has none for [b]");

            Assertions.assertTrue(namesTheComponent, message);
        }

        @Test
        public void aComponentWithoutWeightIsRejected() {
            // given
            final Map<String, Double> weights = Map.of("a", 1.0);
            final TchebycheffStep step = new TchebycheffStep(weights, ORIGIN);

            // when
            final Executable layout = () -> step.layout(LAYOUT);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, layout);
        }

        @Test
        public void anAugmentationThatIsNotPositiveAndFiniteIsRejected() {
            for(final double augmentation : new double[] {0.0, -0.1, Double.NaN, Double.POSITIVE_INFINITY}) {
                // when
                final Executable creation = () -> new AugmentedTchebycheffStep(UNIT_WEIGHTS, ORIGIN, augmentation);

                // then
                Assertions.assertThrows(IllegalArgumentException.class, creation, "augmentation " + augmentation);
            }
        }

        @Test
        public void aNegativeWeightIsRejected() {
            // given
            final Map<String, Double> weights = Map.of("a", 1.0, "b", -1.0);

            // when
            final Executable creation = () -> new TchebycheffStep(weights, ORIGIN);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }

        @Test
        public void aReferenceValueForAnUnknownComponentIsRejected() {
            // given
            final Map<String, Double> referencePoint = Map.of("a", 0.0, "b", 0.0, "c", 0.0);
            final TchebycheffStep step = new TchebycheffStep(UNIT_WEIGHTS, referencePoint);

            // when
            final Executable layout = () -> step.layout(LAYOUT);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, layout);
        }

        @Test
        public void aReferenceValueThatIsNotFiniteIsRejected() {
            // given
            final Map<String, Double> infinite = Map.of("a", 0.0, "b", Double.NEGATIVE_INFINITY);
            final Map<String, Double> undefined = Map.of("a", 0.0, "b", Double.NaN);

            // when
            final Executable infiniteCreation = () -> new TchebycheffStep(UNIT_WEIGHTS, infinite);
            final Executable undefinedCreation = () -> new TchebycheffStep(UNIT_WEIGHTS, undefined);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, infiniteCreation);
            Assertions.assertThrows(IllegalArgumentException.class, undefinedCreation);
        }

        @Test
        public void onlyZeroWeightsAreRejected() {
            // given
            final Map<String, Double> weights = Map.of("a", 0.0, "b", 0.0);

            // when
            final Executable creation = () -> new TchebycheffStep(weights, ORIGIN);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }

        @Test
        public void weightsAreRequired() {
            // given
            final Map<String, Double> weights = Map.of();

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> new TchebycheffStep(weights, ORIGIN));

            // then
            final String message = e.getMessage();
            final boolean namesTheWeights = message.contains("'tchebycheff' needs a weight for every component");

            Assertions.assertTrue(namesTheWeights, message);
        }
    }
}
