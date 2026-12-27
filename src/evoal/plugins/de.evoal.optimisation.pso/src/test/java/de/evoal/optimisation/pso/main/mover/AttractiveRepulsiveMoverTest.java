package de.evoal.optimisation.pso.main.mover;

import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.optimisation.pso.api.swarm.Particle;
import de.evoal.optimisation.pso.api.swarm.State;

public class AttractiveRepulsiveMoverTest {
    private final MoverFixture fixture = new MoverFixture();

    private final AttractiveRepulsiveMover mover = mover();

    private AttractiveRepulsiveMover mover() {
        final Map<String, Object> values = MoverFixture.configuration("wrap", 1.0);
        final Map<String, Object> inertiaWeightValues = Map.of("inertia-start", 0.5,
                                                               "inertia-end", 0.5,
                                                               "inertia-iterations", 1,
                                                               "c1", 1.0,
                                                               "c2", 1.0);
        values.putAll(inertiaWeightValues);

        return Movers.attractiveRepulsiveMover(fixture.boundaries, fixture.space, values);
    }

    /**
     * Moves a particle at 0 with the velocity v, the personal best p and the neighbourhood best g
     *   in x and the draws r1 = r2 = 0.5.
     *
     * @return The velocity of x after the move.
     */
    private double velocityAfterTheMove(final double velocity,
                                        final double personalBest,
                                        final double neighbourhoodBest) {
        final State current = fixture.state(0.0, 0.0, velocity, 0.0);
        final State best = fixture.state(personalBest, 0.0, 0.0, 0.0);
        final Particle neighbour = fixture.particleAt(neighbourhoodBest, 0.0, mover);

        mover.moveParticle(current, best, new Particle[] {neighbour}, 1, new FixedRandom(0.5, 0.5, 0.0, 0.0));

        return current.getVelocity()[0];
    }

    @Nested
    @DisplayName("given the direction 1")
    class Attraction {
        @Test
        public void theBestsAttractAsOneSum() {
            // when
            final double velocity = velocityAfterTheMove(0.2, 0.4, 0.6);

            // then: w v + d (c1 r1 (p - x) + c2 r2 (g - x)) = 0.1 + (0.2 + 0.3)
            Assertions.assertEquals(0.1 + (0.2 + 0.3), velocity);
            Assertions.assertEquals(0.6, velocity);
        }
    }

    @Nested
    @DisplayName("given the direction -1")
    class Repulsion {
        @Test
        public void theBestsRepelButTheInertiaStays() {
            // given
            mover.setDirection(-1);

            // when
            final double velocity = velocityAfterTheMove(2.0, 2.0, 1.0);

            // then: 0.5 * 2 - (0.5 * 2 + 0.5 * 1)
            Assertions.assertEquals(-0.5, velocity);
        }
    }
}
