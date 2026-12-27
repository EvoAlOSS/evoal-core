package de.evoal.optimisation.pso.main.topology;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

public class WheelTopologyTest {
    @Nested
    @DisplayName("given a swarm of 5 particles")
    class FiveParticles {
        private final WheelTopology topology = new WheelTopology();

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
}
