package de.evoal.optimisation.main.fitness;

import java.util.List;
import java.util.Map;
import java.util.Optional;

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
 * The weighted sum ({@link WeightedSumStep}) of the components a and b, with and without normalised weights.
 */
public class WeightedSumStepTest {
    private static final FitnessComponent A = FitnessComponent.named("a");

    private static final FitnessComponent B = FitnessComponent.named("b");

    private static final FitnessLayout LAYOUT = new FitnessLayout(List.of(A, B));

    private static final Map<String, Double> UNIT_WEIGHTS = Map.of("a", 1.0, "b", 1.0);

    private static double sumOf(final WeightedSumStep step, final double a, final double b) {
        final Fitness fitness = new Fitness(LAYOUT, new double[] {a, b});

        return step.apply(null, fitness).value(0);
    }

    @Nested
    @DisplayName("given any weighted sum")
    class Layout {
        @Test
        public void theFitnessHasOneComponentWithoutGoal() {
            // given
            final WeightedSumStep step = new WeightedSumStep(UNIT_WEIGHTS, true);

            // when
            final FitnessLayout layout = step.layout(LAYOUT);

            // then
            final int size = layout.size();
            final FitnessComponent component = layout.component(0);
            final String name = component.name();
            final Optional<Goal> goal = component.goal();
            final boolean withoutGoal = goal.isEmpty();

            Assertions.assertEquals(1, size);
            Assertions.assertEquals(WeightedSumStep.COMPONENT_NAME, name);
            Assertions.assertTrue(withoutGoal);
        }

        @Test
        public void theResultHasTheDeclaredLayout() {
            // given
            final WeightedSumStep step = new WeightedSumStep(UNIT_WEIGHTS, true);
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
    @DisplayName("given the same weight for every component")
    class EqualWeights {
        @Test
        public void theNormalisedSumIsTheMean() {
            // given
            final WeightedSumStep step = new WeightedSumStep(UNIT_WEIGHTS, true);

            // when
            final double sum = sumOf(step, 1.0, 3.0);

            // then
            Assertions.assertEquals(2.0, sum);
        }

        @Test
        public void theSumWithoutNormalisationIsThePlainSum() {
            // given
            final WeightedSumStep step = new WeightedSumStep(UNIT_WEIGHTS, false);

            // when
            final double sum = sumOf(step, 1.0, 3.0);

            // then
            Assertions.assertEquals(4.0, sum);
        }
    }

    @Nested
    @DisplayName("given a weight for every component")
    class GivenWeights {
        private final Map<String, Double> weights = Map.of("a", 3.0, "b", 1.0);

        @Test
        public void aWeightOfZeroIgnoresTheComponent() {
            // given
            final Map<String, Double> zeroForA = Map.of("a", 0.0, "b", 2.0);
            final WeightedSumStep step = new WeightedSumStep(zeroForA, false);

            // when
            final double sum = sumOf(step, 100.0, 4.0);

            // then
            Assertions.assertEquals(8.0, sum);
        }

        @Test
        public void normalisationKeepsTheOrderOfTheCandidates() {
            // given
            final WeightedSumStep normalised = new WeightedSumStep(weights, true);
            final WeightedSumStep plain = new WeightedSumStep(weights, false);

            // when
            final double firstNormalised = sumOf(normalised, 1.0, 5.0);
            final double secondNormalised = sumOf(normalised, 2.0, 1.0);
            final double firstPlain = sumOf(plain, 1.0, 5.0);
            final double secondPlain = sumOf(plain, 2.0, 1.0);

            // then
            final int byNormalised = Double.compare(firstNormalised, secondNormalised);
            final int byPlain = Double.compare(firstPlain, secondPlain);

            Assertions.assertEquals(byPlain, byNormalised);
        }

        @Test
        public void normalisedWeightsSumToOne() {
            // given
            final WeightedSumStep step = new WeightedSumStep(weights, true);

            // when
            final double sum = sumOf(step, 2.0, 4.0);

            // then
            Assertions.assertEquals(0.75 * 2.0 + 0.25 * 4.0, sum);
        }

        @Test
        public void weightsWithoutNormalisationAreUsedAsGiven() {
            // given
            final WeightedSumStep step = new WeightedSumStep(weights, false);

            // when
            final double sum = sumOf(step, 2.0, 4.0);

            // then
            Assertions.assertEquals(3.0 * 2.0 + 1.0 * 4.0, sum);
        }
    }

    @Nested
    @DisplayName("given invalid weights")
    class InvalidWeights {
        @Test
        public void aNegativeWeightIsRejected() {
            // given
            final Map<String, Double> weights = Map.of("a", 1.0, "b", -1.0);

            // when
            final Executable creation = () -> new WeightedSumStep(weights, true);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }

        @Test
        public void anUndefinedWeightIsRejected() {
            // given
            final Map<String, Double> weights = Map.of("a", 1.0, "b", Double.NaN);

            // when
            final Executable creation = () -> new WeightedSumStep(weights, true);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }

        @Test
        public void aWeightForAnUnknownComponentIsRejected() {
            // given
            final Map<String, Double> weights = Map.of("a", 1.0, "b", 1.0, "c", 1.0);
            final WeightedSumStep step = new WeightedSumStep(weights, true);

            // when
            final Executable layout = () -> step.layout(LAYOUT);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, layout);
        }

        @Test
        public void onlyZeroWeightsAreRejected() {
            // given
            final Map<String, Double> weights = Map.of("a", 0.0, "b", 0.0);

            // when
            final Executable creation = () -> new WeightedSumStep(weights, false);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }

        @Test
        public void weightsAreRequired() {
            // given: no equal weights for an empty list (#311)
            final Map<String, Double> weights = Map.of();

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> new WeightedSumStep(weights, true));

            // then
            final String message = e.getMessage();
            final boolean namesTheWeights = message.contains("needs a weight for every component");

            Assertions.assertTrue(namesTheWeights, message);
        }

        @Test
        public void weightsForSomeComponentsOnlyAreRejected() {
            // given
            final Map<String, Double> weights = Map.of("a", 1.0);
            final WeightedSumStep step = new WeightedSumStep(weights, true);

            // when
            final Executable layout = () -> step.layout(LAYOUT);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, layout);
        }
    }
}
