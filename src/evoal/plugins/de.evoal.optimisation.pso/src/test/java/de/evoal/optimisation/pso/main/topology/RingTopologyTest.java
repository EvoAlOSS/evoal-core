package de.evoal.optimisation.pso.main.topology;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

public class RingTopologyTest {
    @Nested
    @DisplayName("given a ring of 2 neighbours in a swarm of 10")
    class TwoNeighbours {
        private final RingTopology topology = Topologies.ring(2);

        @Test
        public void aParticleLearnsFromItselfAndOneNeighbourOnEachSide() {
            // when
            final int[] neighbours = topology.neighboursOf(5, 10);

            // then
            Assertions.assertArrayEquals(new int[] {4, 5, 6}, neighbours);
        }

        @Test
        public void theRingWrapsAroundAtBothEnds() {
            // when
            final int[] ofTheFirst = topology.neighboursOf(0, 10);
            final int[] ofTheLast = topology.neighboursOf(9, 10);

            // then
            Assertions.assertArrayEquals(new int[] {9, 0, 1}, ofTheFirst);
            Assertions.assertArrayEquals(new int[] {8, 9, 0}, ofTheLast);
        }
    }

    @Nested
    @DisplayName("given a ring of 4 neighbours in a swarm of 10")
    class FourNeighbours {
        private final RingTopology topology = Topologies.ring(4);

        @Test
        public void aParticleLearnsFromItselfAndTwoNeighboursOnEachSide() {
            // when
            final int[] neighbours = topology.neighboursOf(5, 10);
            final int[] ofTheFirst = topology.neighboursOf(0, 10);

            // then
            Assertions.assertArrayEquals(new int[] {3, 4, 5, 6, 7}, neighbours);
            Assertions.assertArrayEquals(new int[] {8, 9, 0, 1, 2}, ofTheFirst);
        }
    }

    @Nested
    @DisplayName("given a ring of 8 neighbours in a swarm of 9")
    class LargestRing {
        private final RingTopology topology = Topologies.ring(8);

        @Test
        public void aParticleLearnsFromTheWholeSwarmEachParticleOnce() {
            // when
            final int[] neighbours = topology.neighboursOf(0, 9);

            // then
            Assertions.assertArrayEquals(new int[] {5, 6, 7, 8, 0, 1, 2, 3, 4}, neighbours);
        }

        @Test
        public void aSmallerSwarmSizeFromACallIsRejected() {
            // given: a swarm of 8, as a 'size-of-population' computed by a call gives it. evoal-lang
            // cannot evaluate a call, so the ring check of the DL leaves such a size to the run
            final int swarmSize = 8;

            // when, then
            Assertions.assertThrows(IllegalArgumentException.class, () -> topology.neighboursOf(0, swarmSize));
        }
    }

    @Nested
    @DisplayName("given a ring of 2 neighbours without the particle itself")
    class WithoutItself {
        private final RingTopology topology = Topologies.ring(2, false);

        @Test
        public void aParticleLearnsOnlyFromOneNeighbourOnEachSide() {
            // when
            final int[] neighbours = topology.neighboursOf(5, 10);
            final int[] ofTheFirst = topology.neighboursOf(0, 10);

            // then
            Assertions.assertArrayEquals(new int[] {4, 6}, neighbours);
            Assertions.assertArrayEquals(new int[] {9, 1}, ofTheFirst);
        }

        @Test
        public void inTheSmallestSwarmAParticleLearnsFromTheTwoOthers() {
            // when
            final int[] neighbours = topology.neighboursOf(1, 3);

            // then
            Assertions.assertArrayEquals(new int[] {0, 2}, neighbours);
        }
    }
}
