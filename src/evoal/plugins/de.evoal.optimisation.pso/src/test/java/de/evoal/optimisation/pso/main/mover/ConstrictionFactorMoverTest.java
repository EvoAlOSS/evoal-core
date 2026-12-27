package de.evoal.optimisation.pso.main.mover;

import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.optimisation.pso.api.optimiser.MoveInfluences;
import de.evoal.optimisation.pso.api.swarm.Particle;
import de.evoal.optimisation.pso.api.swarm.State;

public class ConstrictionFactorMoverTest {
    private final MoverFixture fixture = new MoverFixture();

    @Nested
    @DisplayName("given phi = 4.1")
    class UsualPhi {
        @Test
        public void theConstrictionFactorIsTheOneOfTheLiterature() {
            // when
            final double constriction = ConstrictionFactorMover.constriction(4.1);

            // then
            Assertions.assertEquals(0.7298437881283576, constriction);
        }
    }

    @Nested
    @DisplayName("given c1 = c2 = 2.05")
    class UsualCoefficients {
        private final ConstrictionFactorMover mover = mover();

        private ConstrictionFactorMover mover() {
            final Map<String, Object> values = MoverFixture.configuration("wrap", 1.0);
            final Map<String, Object> coefficients = Map.of("c1", 2.05, "c2", 2.05);
            values.putAll(coefficients);

            return Movers.constrictionFactorMover(fixture.boundaries, fixture.space, values);
        }

        @Test
        public void theFactorConstrictsTheWholeVelocity() {
            // given
            final State current = fixture.state(0.0, 0.0, 1.0, 0.0);
            final State personalBest = fixture.state(1.0, 0.0, 0.0, 0.0);
            final Particle neighbour = fixture.particleAt(-1.0, 0.0, mover);
            final FixedRandom random = new FixedRandom(0.5, 0.25, 0.0, 0.0);

            // when
            final Particle[] neighbours = {neighbour};
            final MoveInfluences influences = mover.moveParticle(current, personalBest, neighbours, 1, random);

            // then: χ (v + c1 r1 (p - x) + c2 r2 (g - x))
            final double expected = 0.7298437881283576 * (1.0 + 2.05 * 0.5 * 1.0 + 2.05 * 0.25 * -1.0);
            final double[] velocity = current.getVelocity();
            final boolean everyDrawUsed = random.left().isEmpty();
            final MoveInfluences expectedInfluences = MoveInfluences.personalAndNeighbourhoodBest(neighbour);
            Assertions.assertEquals(expected, velocity[0]);
            Assertions.assertEquals(0.0, velocity[1]);
            Assertions.assertTrue(everyDrawUsed);
            Assertions.assertEquals(expectedInfluences, influences);
        }
    }
}
