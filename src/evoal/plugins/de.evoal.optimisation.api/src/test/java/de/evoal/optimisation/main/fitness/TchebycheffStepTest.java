package de.evoal.optimisation.main.fitness;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessComponent;
import de.evoal.optimisation.api.fitness.FitnessLayout;

public class TchebycheffStepTest {
    private static final FitnessLayout LAYOUT = new FitnessLayout(List.of(FitnessComponent.named("a"),
                                                                          FitnessComponent.named("b")));

    private static final Map<String, Double> ORIGIN = Map.of("a", 0.0, "b", 0.0);

    private static double valueOf(final TchebycheffStep step, final double a, final double b) {
        final Fitness fitness = new Fitness(LAYOUT, new double[] {a, b});

        return step.apply(null, fitness).value(0);
    }

    private static double sumOf(final WeightedSumStep step, final double a, final double b) {
        final Fitness fitness = new Fitness(LAYOUT, new double[] {a, b});

        return step.apply(null, fitness).value(0);
    }

    /**
     * @return The index of the point with the smallest value.
     */
    private static int best(final double[][] points, final ToDoubleFunction<double[]> value) {
        return IntStream.range(0, points.length)
                        .boxed()
                        .min(Comparator.comparingDouble(index -> value.applyAsDouble(points[index])))
                        .orElseThrow();
    }

    @Nested
    @DisplayName("given any Tchebycheff scalarisation")
    class Layout {
        @Test
        public void theFitnessHasOneComponentWithoutGoal() {
            // given
            final TchebycheffStep step = new TchebycheffStep(Map.of("a", 1.0, "b", 1.0), ORIGIN);

            // when
            final FitnessLayout layout = step.layout(LAYOUT);

            // then
            Assertions.assertEquals(1, layout.size());
            Assertions.assertEquals(TchebycheffStep.COMPONENT_NAME, layout.component(0).name());
            Assertions.assertTrue(layout.component(0).goal().isEmpty());
        }

        @Test
        public void theAugmentedStepNamesItsComponent() {
            // given
            final TchebycheffStep step = new AugmentedTchebycheffStep(Map.of("a", 1.0, "b", 1.0), ORIGIN, 0.01);

            // when
            final FitnessLayout layout = step.layout(LAYOUT);

            // then
            Assertions.assertEquals(AugmentedTchebycheffStep.COMPONENT_NAME, layout.component(0).name());
        }

        @Test
        public void theResultHasTheDeclaredLayout() {
            // given
            final TchebycheffStep step = new AugmentedTchebycheffStep(Map.of("a", 1.0, "b", 1.0), ORIGIN, 0.01);
            final FitnessLayout declared = step.layout(LAYOUT);
            final Fitness fitness = new Fitness(LAYOUT, new double[] {1.0, 2.0});

            // when
            final Fitness result = step.apply(null, fitness);

            // then
            Assertions.assertEquals(declared, result.layout());
        }
    }

    @Nested
    @DisplayName("given weights and a reference point")
    class Values {
        private final Map<String, Double> weights = Map.of("a", 3.0, "b", 1.0);

        private final Map<String, Double> referencePoint = Map.of("a", 1.0, "b", -2.0);

        @Test
        public void theValueIsTheLargestWeightedDifference() {
            final TchebycheffStep step = new TchebycheffStep(weights, referencePoint);

            // max(3 * (2 - 1), 1 * (4 + 2)) = max(3, 6)
            Assertions.assertEquals(6.0, valueOf(step, 2.0, 4.0));
            // max(3 * (3 - 1), 1 * (1 + 2)) = max(6, 3)
            Assertions.assertEquals(6.0, valueOf(step, 3.0, 1.0));
        }

        @Test
        public void theAugmentationAddsTheUnweightedSumOfTheDifferences() {
            final TchebycheffStep step = new AugmentedTchebycheffStep(weights, referencePoint, 0.5);

            // max(3, 6) + 0.5 * (1 + 6)
            Assertions.assertEquals(6.0 + 0.5 * 7.0, valueOf(step, 2.0, 4.0));
        }

        @Test
        public void aFitnessBetterThanTheReferencePointHasANegativeValue() {
            final TchebycheffStep step = new TchebycheffStep(weights, referencePoint);

            // max(3 * (0 - 1), 1 * (-3 + 2)) = max(-3, -1)
            Assertions.assertEquals(-1.0, valueOf(step, 0.0, -3.0));
        }
    }

    @Nested
    @DisplayName("given the front (0, 1), (0.6, 0.6), (1, 0), which is not convex at (0.6, 0.6)")
    class NonConvexFront {
        private final double[][] front = {{0.0, 1.0}, {0.6, 0.6}, {1.0, 0.0}};

        @Test
        public void equalWeightsFromTheIdealPointPreferTheMiddlePoint() {
            final TchebycheffStep step = new TchebycheffStep(Map.of("a", 0.5, "b", 0.5), ORIGIN);

            Assertions.assertEquals(1, best(front, point -> valueOf(step, point[0], point[1])));
        }

        @Test
        public void noWeightedSumPrefersTheMiddlePoint() {
            for(int percent = 0; percent <= 100; ++percent) {
                final double weight = percent / 100.0;
                final WeightedSumStep step = new WeightedSumStep(Map.of("a", weight, "b", 1.0 - weight), false);

                Assertions.assertNotEquals(1, best(front, point -> sumOf(step, point[0], point[1])), "weight " + weight);
            }
        }
    }

    @Nested
    @DisplayName("given the weakly Pareto-optimal (0, 1) and the Pareto-optimal (0, 0.5) with weights (1, 0)")
    class WeakParetoOptimality {
        private final Map<String, Double> weights = Map.of("a", 1.0, "b", 0.0);

        @Test
        public void theTchebycheffScalarisationDoesNotSeparateThem() {
            final TchebycheffStep step = new TchebycheffStep(weights, ORIGIN);

            Assertions.assertEquals(valueOf(step, 0.0, 0.5), valueOf(step, 0.0, 1.0));
        }

        @Test
        public void theAugmentationPrefersTheParetoOptimalPoint() {
            final TchebycheffStep step = new AugmentedTchebycheffStep(weights, ORIGIN, 0.001);

            Assertions.assertTrue(valueOf(step, 0.0, 0.5) < valueOf(step, 0.0, 1.0));
        }
    }

    @Nested
    @DisplayName("given an invalid configuration")
    class InvalidConfiguration {
        @Test
        public void weightsAreRequired() {
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> new TchebycheffStep(Map.of(), ORIGIN));
            Assertions.assertTrue(e.getMessage().contains("'tchebycheff' needs a weight for every component"), e.getMessage());
        }

        @Test
        public void aNegativeWeightIsRejected() {
            final Map<String, Double> weights = Map.of("a", 1.0, "b", -1.0);

            Assertions.assertThrows(IllegalArgumentException.class, () -> new TchebycheffStep(weights, ORIGIN));
        }

        @Test
        public void onlyZeroWeightsAreRejected() {
            final Map<String, Double> weights = Map.of("a", 0.0, "b", 0.0);

            Assertions.assertThrows(IllegalArgumentException.class, () -> new TchebycheffStep(weights, ORIGIN));
        }

        @Test
        public void aComponentWithoutReferenceValueIsRejected() {
            final TchebycheffStep step = new TchebycheffStep(Map.of("a", 1.0, "b", 1.0), Map.of("a", 0.0));

            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class, () -> step.layout(LAYOUT));
            Assertions.assertTrue(e.getMessage().contains("needs a reference value for every component, but has none for [b]"),
                                  e.getMessage());
        }

        @Test
        public void aReferenceValueForAnUnknownComponentIsRejected() {
            final TchebycheffStep step = new TchebycheffStep(Map.of("a", 1.0, "b", 1.0), Map.of("a", 0.0, "b", 0.0, "c", 0.0));

            Assertions.assertThrows(IllegalArgumentException.class, () -> step.layout(LAYOUT));
        }

        @Test
        public void aComponentWithoutWeightIsRejected() {
            final TchebycheffStep step = new TchebycheffStep(Map.of("a", 1.0), ORIGIN);

            Assertions.assertThrows(IllegalArgumentException.class, () -> step.layout(LAYOUT));
        }

        @Test
        public void aReferenceValueThatIsNotFiniteIsRejected() {
            final Map<String, Double> weights = Map.of("a", 1.0, "b", 1.0);

            Assertions.assertThrows(IllegalArgumentException.class,
                                    () -> new TchebycheffStep(weights, Map.of("a", 0.0, "b", Double.NEGATIVE_INFINITY)));
            Assertions.assertThrows(IllegalArgumentException.class,
                                    () -> new TchebycheffStep(weights, Map.of("a", 0.0, "b", Double.NaN)));
        }

        @Test
        public void anAugmentationThatIsNotPositiveAndFiniteIsRejected() {
            final Map<String, Double> weights = Map.of("a", 1.0, "b", 1.0);

            for(final double augmentation : new double[] {0.0, -0.1, Double.NaN, Double.POSITIVE_INFINITY}) {
                Assertions.assertThrows(IllegalArgumentException.class,
                                        () -> new AugmentedTchebycheffStep(weights, ORIGIN, augmentation),
                                        "augmentation " + augmentation);
            }
        }
    }
}
