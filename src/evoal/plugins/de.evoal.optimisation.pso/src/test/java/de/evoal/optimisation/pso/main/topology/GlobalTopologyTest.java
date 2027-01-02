package de.evoal.optimisation.pso.main.topology;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

public class GlobalTopologyTest {
    @Nested
    @DisplayName("given a swarm of 5 particles")
    class FiveParticles {
        private final GlobalTopology topology = Topologies.global(true);

        @Test
        public void everyParticleLearnsFromTheWholeSwarmItselfIncluded() {
            for(int particle = 0; particle < 5; ++particle) {
                // when
                final int[] neighbours = topology.neighboursOf(particle, 5);

                // then
                Assertions.assertArrayEquals(new int[] {0, 1, 2, 3, 4}, neighbours);
            }
        }
    }

    @Nested
    @DisplayName("given a topology without the particle itself")
    class WithoutItself {
        private final GlobalTopology topology = Topologies.global(false);

        @Test
        public void everyParticleLearnsFromAllOthersInTheOrderOfTheSwarm() {
            // when
            final int[] ofTheFirst = topology.neighboursOf(0, 5);
            final int[] ofTheThird = topology.neighboursOf(2, 5);

            // then
            Assertions.assertArrayEquals(new int[] {1, 2, 3, 4}, ofTheFirst);
            Assertions.assertArrayEquals(new int[] {0, 1, 3, 4}, ofTheThird);
        }

        @Test
        public void theTwoParticlesOfASwarmOfTwoLearnFromEachOther() {
            // when
            final int[] ofTheFirst = topology.neighboursOf(0, 2);
            final int[] ofTheSecond = topology.neighboursOf(1, 2);

            // then
            Assertions.assertArrayEquals(new int[] {1}, ofTheFirst);
            Assertions.assertArrayEquals(new int[] {0}, ofTheSecond);
        }
    }
}
