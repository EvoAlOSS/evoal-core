package de.evoal.optimisation.pso.main.topology;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

public class WheelTopologyTest {
    @Nested
    @DisplayName("given a swarm of 5 particles")
    class FiveParticles {
        private final WheelTopology topology = Topologies.wheel(true);

        @Test
        public void theHubLearnsFromTheWholeSwarm() {
            // when
            final int[] neighbours = topology.neighboursOf(0, 5);

            // then
            Assertions.assertArrayEquals(new int[] {0, 1, 2, 3, 4}, neighbours);
        }

        @Test
        public void everyOtherParticleLearnsFromTheHubAndItself() {
            for(int particle = 1; particle < 5; ++particle) {
                // when
                final int[] neighbours = topology.neighboursOf(particle, 5);

                // then
                Assertions.assertArrayEquals(new int[] {0, particle}, neighbours);
            }
        }
    }

    @Nested
    @DisplayName("given a topology without the particle itself")
    class WithoutItself {
        private final WheelTopology topology = Topologies.wheel(false);

        @Test
        public void theHubLearnsFromAllOthersAndTheyLearnOnlyFromTheHub() {
            // when
            final int[] ofTheHub = topology.neighboursOf(0, 5);
            final int[] ofAnotherParticle = topology.neighboursOf(3, 5);

            // then
            Assertions.assertArrayEquals(new int[] {1, 2, 3, 4}, ofTheHub);
            Assertions.assertArrayEquals(new int[] {0}, ofAnotherParticle);
        }

        @Test
        public void theTwoParticlesOfASwarmOfTwoLearnFromEachOther() {
            // when
            final int[] ofTheHub = topology.neighboursOf(0, 2);
            final int[] ofTheOther = topology.neighboursOf(1, 2);

            // then
            Assertions.assertArrayEquals(new int[] {1}, ofTheHub);
            Assertions.assertArrayEquals(new int[] {0}, ofTheOther);
        }
    }
}
