package de.evoal.optimisation.pso.main.mover;

import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.optimisation.pso.api.optimiser.MoveInfluences;
import de.evoal.optimisation.pso.api.swarm.Particle;
import de.evoal.optimisation.pso.api.swarm.State;

public class FIPSMoverTest {
    private final MoverFixture fixture = new MoverFixture();

    @Nested
    @DisplayName("given phi = 4.1 and three neighbours")
    class ThreeNeighbours {
        private final FIPSMover mover = mover();

        private final Particle[] neighbours = {
            fixture.particleAt(3.0, 1.0, mover),
            fixture.particleAt(-6.0, 2.0, mover),
            fixture.particleAt(9.0, 6.0, mover)
        };

        private FIPSMover mover() {
            final Map<String, Object> values = MoverFixture.configuration("wrap", 1.0);
            values.put("phi", 4.1);

            return Movers.fipsMover(fixture.boundaries, fixture.space, values);
        }

        @Test
        public void everyNeighbourAttractsWithTheWeightPhiByK() {
            // given
            final State current = fixture.state(0.0, 0.0, 1.0, 0.0);
            final State personalBest = fixture.state(0.0, 0.0, 0.0, 0.0);
            final FixedRandom random = new FixedRandom(0.5, 0.5, 0.5, 0.5, 0.5, 0.5);

            // when
            final MoveInfluences influences = mover.moveParticle(current, personalBest, neighbours, 1, random);

            // then: χ (v + φ/K Σ r_k (p_k - x))
            final double attractionOfX = (0.5 * 3.0 + 0.5 * -6.0 + 0.5 * 9.0) * (4.1 / 3);
            final double attractionOfY = (0.5 * 1.0 + 0.5 * 2.0 + 0.5 * 6.0) * (4.1 / 3);
            final double[] velocity = current.getVelocity();
            final MoveInfluences expectedInfluences = MoveInfluences.allNeighbours(neighbours);
            Assertions.assertArrayEquals(new double[] {0.7298437881283576 * (1.0 + attractionOfX),
                                                       0.7298437881283576 * attractionOfY},
                                         velocity);
            Assertions.assertEquals(expectedInfluences, influences);
        }

        @Test
        public void everyVariableDrawsOneNumberPerNeighbourInTheirOrder() {
            // given
            final State current = fixture.state(0.0, 0.0, 0.0, 0.0);
            final State personalBest = fixture.state(0.0, 0.0, 0.0, 0.0);
            final FixedRandom random = new FixedRandom(0.0, 0.5, 0.0, 0.0, 0.0, 0.5);

            // when
            mover.moveParticle(current, personalBest, neighbours, 1, random);

            // then: the second neighbour attracts in x, the third in y
            final double[] velocity = current.getVelocity();
            final boolean everyDrawUsed = random.left().isEmpty();
            Assertions.assertArrayEquals(new double[] {0.7298437881283576 * ((0.5 * -6.0) * (4.1 / 3)),
                                                       0.7298437881283576 * ((0.5 * 6.0) * (4.1 / 3))},
                                         velocity);
            Assertions.assertTrue(everyDrawUsed);
        }
    }
}
