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
    @DisplayName("given neighbours that the array lists several times")
    class RepeatedNeighbours {
        private final Particle self = Mockito.mock(Particle.class);

        private final Particle left = Mockito.mock(Particle.class);

        @Test
        public void everyNeighbourIsRecordedOnceInTheOrderOfItsFirstOccurrence() {
            // given
            final Particle[] neighbours = {self, left, self, left, self};

            // when
            final MoveInfluences influences = MoveInfluences.allNeighbours(neighbours);

            // then
            final List<Particle> distinctNeighbours = List.of(self, left);
            final Map<String, List<Particle>> expected = Map.of(MoveInfluences.NEIGHBOUR, distinctNeighbours);
            final Map<String, List<Particle>> recorded = influences.neighbours();
            final boolean usesPersonalBest = influences.usesPersonalBest();
            Assertions.assertEquals(expected, recorded);
            Assertions.assertFalse(usesPersonalBest);
        }
    }

    @Nested
    @DisplayName("given a role without particles")
    class EmptyRole {
        @Test
        public void theRoleIsRejected() {
            // given
            final List<Particle> noParticles = List.of();
            final Map<String, List<Particle>> neighbours = Map.of(MoveInfluences.NEIGHBOUR, noParticles);

            // when, then
            Assertions.assertThrows(IllegalArgumentException.class, () -> new MoveInfluences(false, neighbours));
        }
    }
}
