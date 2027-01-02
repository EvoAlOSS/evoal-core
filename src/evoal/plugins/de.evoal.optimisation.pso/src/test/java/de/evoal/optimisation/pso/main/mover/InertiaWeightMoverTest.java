package de.evoal.optimisation.pso.main.mover;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import de.evoal.models.v202704.optimisation.execution.OptimisationValue;

import de.evoal.optimisation.pso.api.optimiser.MoveInfluences;
import de.evoal.optimisation.pso.api.swarm.Particle;
import de.evoal.optimisation.pso.api.swarm.State;
import de.evoal.optimisation.pso.main.topology.Topologies;
import de.evoal.optimisation.pso.main.topology.VonNeumannTopology;

public class InertiaWeightMoverTest {
    private static final double DELTA = 1e-12;

    private final MoverFixture fixture = new MoverFixture();

    /**
     * @return A mover with the inertia weight from {@code start} to {@code end} within
     *   {@code iterations} moves and the coefficients 1.
     */
    private InertiaWeightMover mover(final String boundaryHandling,
                                     final double maximumVelocityFraction,
                                     final double start,
                                     final double end,
                                     final int iterations) {
        final Map<String, Object> values = MoverFixture.configuration(boundaryHandling, maximumVelocityFraction);
        final Map<String, Object> inertiaWeightValues = Map.of("inertia-start", start,
                                                               "inertia-end", end,
                                                               "inertia-iterations", iterations,
                                                               "c1", 1.0,
                                                               "c2", 1.0);
        values.putAll(inertiaWeightValues);

        return Movers.inertiaWeightMover(fixture.boundaries, fixture.space, values);
    }

    @Nested
    @DisplayName("given the inertia weight 1 and the coefficients 1")
    class ConstantWeight {
        private final InertiaWeightMover mover = mover("wrap", 1.0, 1.0, 1.0, 1);

        @Test
        public void theVelocityAddsTheThreeTermsFromLeftToRight() {
            // given
            final State current = fixture.state(0.0, 0.0, 0.1, 0.0);
            final State personalBest = fixture.state(0.4, 0.0, 0.0, 0.0);
            final Particle neighbour = fixture.particleAt(0.6, 0.0, mover);
            final FixedRandom random = new FixedRandom(0.5, 0.5, 0.0, 0.0);

            // when
            final Particle[] neighbours = {neighbour};
            final MoveInfluences influences = mover.moveParticle(current, personalBest, neighbours, 1, random);

            // then: (w v + c1 r1 (p - x)) + c2 r2 (g - x) = (0.1 + 0.2) + 0.3
            final double velocityOfX = current.getVelocity()[0];
            final double positionOfX = current.getPosition().eGetAsDouble(fixture.x);
            final MoveInfluences expectedInfluences = MoveInfluences.personalAndNeighbourhoodBest(neighbour);
            Assertions.assertEquals((0.1 + 0.2) + 0.3, velocityOfX);
            Assertions.assertEquals(0.6000000000000001, positionOfX);
            Assertions.assertEquals(expectedInfluences, influences);
        }

        @Test
        public void everyVariableDrawsTwoNumbersThePersonalBestFirst() {
            // given
            final State current = fixture.state(0.0, 0.0, 0.0, 0.0);
            final State personalBest = fixture.state(1.0, 2.0, 0.0, 0.0);
            final Particle neighbour = fixture.particleAt(3.0, -4.0, mover);
            final FixedRandom random = new FixedRandom(0.0, 0.0, 0.5, 0.0);

            // when
            mover.moveParticle(current, personalBest, new Particle[] {neighbour}, 1, random);

            // then: only r1 of y is not 0, so only the personal best of y attracts
            final double[] velocity = current.getVelocity();
            final boolean everyDrawUsed = random.left().isEmpty();
            Assertions.assertArrayEquals(new double[] {0.0, 1.0}, velocity);
            Assertions.assertTrue(everyDrawUsed);
        }
    }

    @Nested
    @DisplayName("given a particle whose velocity leaves the range of [-10, 10]")
    class FastParticle {
        private final State personalBest = fixture.state(-8.0, 0.0, 0.0, 0.0);

        /**
         * Moves a particle at -8 with the velocity and no attraction.
         *
         * @return The state after the move.
         */
        private State move(final InertiaWeightMover mover, final double velocity) {
            final State current = fixture.state(-8.0, 0.0, velocity, 0.0);
            final Particle neighbour = fixture.particleAt(-8.0, 0.0, mover);
            final FixedRandom random = new FixedRandom(0.0, 0.0, 0.0, 0.0);

            mover.moveParticle(current, personalBest, new Particle[] {neighbour}, 1, random);

            return current;
        }

        @Test
        public void theFullRangeLimitsTheVelocity() {
            // given
            final InertiaWeightMover mover = mover("wrap", 1.0, 1.0, 1.0, 1);

            // when
            final State moved = move(mover, 15.0);

            // then
            final double velocityOfX = moved.getVelocity()[0];
            final double positionOfX = moved.getPosition().eGetAsDouble(fixture.x);
            Assertions.assertEquals(15.0, velocityOfX);
            Assertions.assertEquals(7.0, positionOfX);
        }

        @Test
        public void halfTheRangeLimitsTheVelocityToHalf() {
            // given
            final InertiaWeightMover mover = mover("wrap", 0.5, 1.0, 1.0, 1);

            // when
            final State moved = move(mover, 15.0);

            // then
            final double velocityOfX = moved.getVelocity()[0];
            final double positionOfX = moved.getPosition().eGetAsDouble(fixture.x);
            Assertions.assertEquals(10.0, velocityOfX);
            Assertions.assertEquals(2.0, positionOfX);
        }

        @Test
        public void theBoundaryHandlingMovesTheClampedVelocity() {
            // given
            final InertiaWeightMover mover = mover("bounce", 1.0, 1.0, 1.0, 1);

            // when
            final State moved = move(mover, 25.0);

            // then: clamped to 20, so to 12, and reflected at 10
            final double velocityOfX = moved.getVelocity()[0];
            final double positionOfX = moved.getPosition().eGetAsDouble(fixture.x);
            Assertions.assertEquals(-20.0, velocityOfX);
            Assertions.assertEquals(8.0, positionOfX);
        }
    }

    @Nested
    @DisplayName("given two movers whose configurations name different boundary handlings")
    class TwoConfigurations {
        private final InertiaWeightMover sticking = mover("stick", 1.0, 1.0, 1.0, 1);

        private final InertiaWeightMover bouncing = mover("bounce", 1.0, 1.0, 1.0, 1);

        /**
         * Moves a particle at 8 with the velocity 3, so towards 11, beyond the upper boundary 10.
         *
         * @return The state after the move.
         */
        private State moveBeyondTheUpperBoundary(final InertiaWeightMover mover) {
            final State current = fixture.state(8.0, 0.0, 3.0, 0.0);
            final State personalBest = fixture.state(8.0, 0.0, 0.0, 0.0);
            final Particle neighbour = fixture.particleAt(8.0, 0.0, mover);
            final FixedRandom random = new FixedRandom(0.0, 0.0, 0.0, 0.0);

            mover.moveParticle(current, personalBest, new Particle[] {neighbour}, 1, random);

            return current;
        }

        @Test
        public void everyMoverKeepsTheBoundaryHandlingOfItsOwnConfiguration() {
            // when
            final State stuck = moveBeyondTheUpperBoundary(sticking);
            final State bounced = moveBeyondTheUpperBoundary(bouncing);

            // then
            final double stuckPositionOfX = stuck.getPosition().eGetAsDouble(fixture.x);
            final double stuckVelocityOfX = stuck.getVelocity()[0];
            final double bouncedPositionOfX = bounced.getPosition().eGetAsDouble(fixture.x);
            final double bouncedVelocityOfX = bounced.getVelocity()[0];
            Assertions.assertEquals(10.0, stuckPositionOfX);
            Assertions.assertEquals(0.0, stuckVelocityOfX);
            Assertions.assertEquals(9.0, bouncedPositionOfX);
            Assertions.assertEquals(-3.0, bouncedVelocityOfX);
        }
    }

    @Nested
    @DisplayName("given the inertia weight from 0.9 to 0.4 within 10 moves")
    class FallingWeight {
        private final InertiaWeightMover mover = mover("wrap", 1.0, 0.9, 0.4, 10);

        @Test
        public void theFirstMoveUsesTheWeightOneStepBelowTheStart() {
            // given
            final State current = fixture.state(0.0, 0.0, 1.0, 0.0);
            final State personalBest = fixture.state(0.0, 0.0, 0.0, 0.0);
            final Particle neighbour = fixture.particleAt(0.0, 0.0, mover);
            final FixedRandom random = new FixedRandom(0.0, 0.0, 0.0, 0.0);

            // when
            mover.moveParticle(current, personalBest, new Particle[] {neighbour}, 1, random);

            // then
            final double velocityOfX = current.getVelocity()[0];
            Assertions.assertEquals(0.85, velocityOfX, DELTA);
        }
    }

    @Nested
    @DisplayName("given the best particle 4 and the second best particle 5 in a von Neumann grid of 3 x 3")
    class BestParticleInAGrid {
        private final InertiaWeightMover mover = mover("wrap", 1.0, 1.0, 1.0, 1);

        private final Map<OptimisationValue, Integer> ranks = new HashMap<>();

        private final Particle[] swarm = IntStream.range(0, 9)
                                                  .mapToObj(this::particle)
                                                  .toArray(Particle[]::new);

        /**
         * @return The particle with the index, whose personal best is at (index, 0).
         */
        private Particle particle(final int index) {
            final int rank = switch(index) {
                case 4 -> 2;
                case 5 -> 1;
                default -> 0;
            };
            final Particle particle = fixture.particleAt(index, 0.0, mover);
            final OptimisationValue value = particle.getBestEvaluation().value();
            ranks.put(value, rank);
            Mockito.when(value.isBetter(ArgumentMatchers.any()))
                   .thenAnswer(invocation -> {
                       final OptimisationValue other = invocation.getArgument(0);
                       return rank > ranks.get(other);
                   });

            return particle;
        }

        /**
         * Moves the particle 4, whose personal best is at 4, from 0 with r1 = 0.5 and r2 = 0.25.
         *
         * @return The influences of the move.
         */
        private MoveInfluences moveTheBest(final boolean selfIncluded, final State current) {
            final VonNeumannTopology grid = Topologies.vonNeumann(selfIncluded);
            final Particle[] neighbours = IntStream.of(grid.neighboursOf(4, 9))
                                                   .mapToObj(index -> swarm[index])
                                                   .toArray(Particle[]::new);
            final State personalBest = fixture.state(4.0, 0.0, 0.0, 0.0);
            final FixedRandom random = new FixedRandom(0.5, 0.25, 0.0, 0.0);

            return mover.moveParticle(current, personalBest, neighbours, 1, random);
        }

        @Test
        public void withItselfTheParticleIsItsOwnNeighbourhoodBest() {
            // given
            final State current = fixture.state(0.0, 0.0, 0.0, 0.0);

            // when
            final MoveInfluences influences = moveTheBest(true, current);

            // then
            final double velocityOfX = current.getVelocity()[0];
            final MoveInfluences expectedInfluences = MoveInfluences.personalAndNeighbourhoodBest(swarm[4]);
            Assertions.assertEquals(0.5 * 4.0 + 0.25 * 4.0, velocityOfX);
            Assertions.assertEquals(expectedInfluences, influences);
        }

        @Test
        public void withoutItselfTheBestOfTheOthersIsTheNeighbourhoodBestAndThePersonalBestStays() {
            // given
            final State current = fixture.state(0.0, 0.0, 0.0, 0.0);

            // when
            final MoveInfluences influences = moveTheBest(false, current);

            // then
            final double velocityOfX = current.getVelocity()[0];
            final MoveInfluences expectedInfluences = MoveInfluences.personalAndNeighbourhoodBest(swarm[5]);
            Assertions.assertEquals(0.5 * 4.0 + 0.25 * 5.0, velocityOfX);
            Assertions.assertEquals(expectedInfluences, influences);
        }
    }
}
