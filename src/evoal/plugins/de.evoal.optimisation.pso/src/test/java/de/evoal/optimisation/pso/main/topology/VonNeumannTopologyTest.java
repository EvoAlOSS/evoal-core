package de.evoal.optimisation.pso.main.topology;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

public class VonNeumannTopologyTest {
    private final VonNeumannTopology topology = Topologies.vonNeumann(true);

    @Nested
    @DisplayName("given a swarm of 9 particles on a grid of 3 x 3")
    class ThreeByThree {
        @Test
        public void aParticleLearnsFromItselfAndItsFourNeighbours() {
            // when
            final int[] ofTheCentre = topology.neighboursOf(4, 9);

            // then: itself, left, right, up, down
            Assertions.assertArrayEquals(new int[] {4, 3, 5, 1, 7}, ofTheCentre);
        }

        @Test
        public void theGridWrapsAroundAtItsEdges() {
            // when
            final int[] ofTheFirst = topology.neighboursOf(0, 9);
            final int[] ofTheLast = topology.neighboursOf(8, 9);

            // then
            Assertions.assertArrayEquals(new int[] {0, 2, 1, 6, 3}, ofTheFirst);
            Assertions.assertArrayEquals(new int[] {8, 7, 6, 5, 2}, ofTheLast);
        }
    }

    @Nested
    @DisplayName("given a swarm of 6 particles on a grid of 2 rows of 3")
    class TwoRows {
        @Test
        public void theNeighbourAboveAndBelowIsListedOnce() {
            // when
            final int[] ofTheFirst = topology.neighboursOf(0, 6);
            final int[] ofTheLast = topology.neighboursOf(5, 6);

            // then
            Assertions.assertArrayEquals(new int[] {0, 2, 1, 3}, ofTheFirst);
            Assertions.assertArrayEquals(new int[] {5, 4, 3, 2}, ofTheLast);
        }
    }

    @Nested
    @DisplayName("given a swarm of 7 particles, a prime size")
    class PrimeSize {
        @Test
        public void theGridHasOneRowAndAParticleLearnsFromItsTwoNeighboursInTheRow() {
            // when
            final int[] neighbours = topology.neighboursOf(3, 7);
            final int[] ofTheFirst = topology.neighboursOf(0, 7);

            // then
            Assertions.assertArrayEquals(new int[] {3, 2, 4}, neighbours);
            Assertions.assertArrayEquals(new int[] {0, 6, 1}, ofTheFirst);
        }
    }

    @Nested
    @DisplayName("given a swarm of 20 particles on a grid of 4 rows of 5, as in Mendes, Kennedy and Neves 2004")
    class FourByFive {
        @Test
        public void aParticleLearnsFromItselfAndItsFourNeighbours() {
            // when
            final int[] neighbours = topology.neighboursOf(6, 20);
            final int[] ofTheFirst = topology.neighboursOf(0, 20);
            final int[] ofTheLast = topology.neighboursOf(19, 20);

            // then
            Assertions.assertArrayEquals(new int[] {6, 5, 7, 1, 11}, neighbours);
            Assertions.assertArrayEquals(new int[] {0, 4, 1, 15, 5}, ofTheFirst);
            Assertions.assertArrayEquals(new int[] {19, 18, 15, 14, 4}, ofTheLast);
        }
    }

    @Nested
    @DisplayName("given a topology without the particle itself")
    class WithoutItself {
        private final VonNeumannTopology withoutItself = Topologies.vonNeumann(false);

        @Test
        public void aParticleLearnsFromItsFourNeighbours() {
            // when
            final int[] ofTheCentre = withoutItself.neighboursOf(4, 9);

            // then: left, right, up, down
            Assertions.assertArrayEquals(new int[] {3, 5, 1, 7}, ofTheCentre);
        }

        @Test
        public void aRepeatedNeighbourOfTwoRowsIsListedOnce() {
            // when
            final int[] ofTheFirst = withoutItself.neighboursOf(0, 6);

            // then
            Assertions.assertArrayEquals(new int[] {2, 1, 3}, ofTheFirst);
        }

        @Test
        public void theParticleAboveAndBelowInOneRowIsTheParticleItselfAndNoNeighbour() {
            // when
            final int[] ofSeven = withoutItself.neighboursOf(3, 7);
            final int[] ofTwo = withoutItself.neighboursOf(0, 2);

            // then
            Assertions.assertArrayEquals(new int[] {2, 4}, ofSeven);
            Assertions.assertArrayEquals(new int[] {1}, ofTwo);
        }
    }
}
