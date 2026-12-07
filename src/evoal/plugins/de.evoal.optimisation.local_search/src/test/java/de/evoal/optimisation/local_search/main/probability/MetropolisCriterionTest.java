package de.evoal.optimisation.local_search.main.probability;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import de.evoal.core.api.math.EvoalMath;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;
import de.evoal.models.v202704.optimisation.execution.OptimisationValueWithDistance;

public class MetropolisCriterionTest {
    private final MetropolisCriterion criterion = new MetropolisCriterion();

    /**
     * Two values of a minimisation, so the smaller fitness is better.
     */
    private record Values(OptimisationValue current, OptimisationValue neighbour) {
        private static Values of(final double currentFitness, final double neighbourFitness) {
            final OptimisationValueWithDistance current = Mockito.mock(OptimisationValueWithDistance.class);
            final OptimisationValueWithDistance neighbour = Mockito.mock(OptimisationValueWithDistance.class);
            final double distance = Math.abs(neighbourFitness - currentFitness);

            Mockito.when(current.isBetter(neighbour)).thenReturn(currentFitness < neighbourFitness);
            Mockito.when(neighbour.isBetter(current)).thenReturn(neighbourFitness < currentFitness);
            Mockito.when(neighbour.distanceFrom(current)).thenReturn(distance);

            return new Values(current, neighbour);
        }
    }

    private double probability(final double currentFitness, final double neighbourFitness, final double temperature) {
        final Values values = Values.of(currentFitness, neighbourFitness);

        return criterion.apply(values.current(), values.neighbour(), temperature);
    }

    @Nested
    @DisplayName("given a positive temperature")
    class PositiveTemperature {
        @Test
        public void aBetterNeighbourIsAlwaysAccepted() {
            // when
            final double probability = probability(10.0, 5.0, 1.0);

            // then
            Assertions.assertEquals(1.0, probability);
        }

        @Test
        public void anEqualNeighbourIsAlwaysAccepted() {
            // when
            final double probability = probability(10.0, 10.0, 1.0);

            // then
            Assertions.assertEquals(1.0, probability);
        }

        @Test
        public void anEqualNeighbourWithInfiniteFitnessIsAlwaysAccepted() {
            // when
            final double probability = probability(Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, 1.0);

            // then
            Assertions.assertEquals(1.0, probability);
        }

        @Test
        public void theProbabilityFallsWithTheDeterioration() {
            // when
            final double slightlyWorse = probability(10.0, 11.0, 2.0);
            final double muchWorse = probability(10.0, 20.0, 2.0);

            // then
            final double expectedForSlightlyWorse = EvoalMath.exp(-0.5);
            final double expectedForMuchWorse = EvoalMath.exp(-5.0);
            Assertions.assertEquals(expectedForSlightlyWorse, slightlyWorse, 1e-12);
            Assertions.assertEquals(expectedForMuchWorse, muchWorse, 1e-12);
        }

        @Test
        public void theProbabilityFallsWithTheTemperature() {
            // when
            final double cold = probability(10.0, 12.0, 0.5);
            final double hot = probability(10.0, 12.0, 5.0);

            // then
            Assertions.assertTrue(cold < hot);
        }

        @Test
        public void aNeighbourWithInfiniteFitnessIsNeverAcceptedInsteadOfAFiniteOne() {
            // when
            final double probability = probability(10.0, Double.POSITIVE_INFINITY, 5.0);

            // then
            Assertions.assertEquals(0.0, probability);
        }
    }

    @Nested
    @DisplayName("given a temperature of 0")
    class TemperatureOfZero {
        @Test
        public void aBetterNeighbourIsAlwaysAccepted() {
            // when
            final double probability = probability(10.0, 5.0, 0.0);

            // then
            Assertions.assertEquals(1.0, probability);
        }

        @Test
        public void anEqualNeighbourIsAlwaysAccepted() {
            // when
            final double probability = probability(10.0, 10.0, 0.0);

            // then
            Assertions.assertEquals(1.0, probability);
        }

        @Test
        public void aWorseNeighbourIsNeverAccepted() {
            // when
            final double probability = probability(10.0, 10.5, 0.0);

            // then
            Assertions.assertEquals(0.0, probability);
        }
    }
}
