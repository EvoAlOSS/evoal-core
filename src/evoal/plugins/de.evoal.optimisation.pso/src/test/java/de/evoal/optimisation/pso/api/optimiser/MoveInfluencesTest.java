package de.evoal.optimisation.pso.api.optimiser;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import de.evoal.optimisation.pso.api.swarm.Particle;

public class MoveInfluencesTest {
    @Nested
    @DisplayName("given neighbours that a topology lists several times")
    class RepeatedNeighbours {
        private final Particle self = Mockito.mock(Particle.class);

        private final Particle left = Mockito.mock(Particle.class);

        @Test
        public void everyNeighbourIsRecordedOnceInTheOrderOfItsFirstOccurrence() {
            // given: the square topology of a swarm of five particles
            final Particle[] neighbours = {self, left, self, left, self};

            // when
            final MoveInfluences influences = MoveInfluences.allNeighbours(neighbours);

            // then
            Assertions.assertEquals(Map.of(MoveInfluences.NEIGHBOUR, List.of(self, left)), influences.neighbours());
            Assertions.assertFalse(influences.usesPersonalBest());
        }
    }

    @Nested
    @DisplayName("given a role without particles")
    class EmptyRole {
        @Test
        public void theRoleIsRejected() {
            // given
            final Map<String, List<Particle>> neighbours = Map.of(MoveInfluences.NEIGHBOUR, List.of());

            // when, then
            Assertions.assertThrows(IllegalArgumentException.class, () -> new MoveInfluences(false, neighbours));
        }
    }
}
