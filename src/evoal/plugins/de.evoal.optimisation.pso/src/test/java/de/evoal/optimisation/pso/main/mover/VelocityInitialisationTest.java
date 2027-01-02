package de.evoal.optimisation.pso.main.mover;

import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.eclipse.emf.ecore.EEnumLiteral;

import de.evoal.models.core.ecore.TypedEObject;

public class VelocityInitialisationTest {
    /**
     * The largest number that {@code nextDouble} draws.
     */
    private static final double LARGEST_DRAW = Math.nextDown(1.0);

    @Nested
    @DisplayName("given the literals of the DL enumeration")
    class Literals {
        @Test
        public void everyLiteralIsFoundByItsName() {
            // given
            final EEnumLiteral zeroLiteral = Movers.velocityInitialisation("zero");
            final EEnumLiteral uniformLiteral = Movers.velocityInitialisation("uniform");
            final EEnumLiteral halfDiffLiteral = Movers.velocityInitialisation("half-diff");

            // when
            final VelocityInitialisation zero = VelocityInitialisation.of(zeroLiteral);
            final VelocityInitialisation uniform = VelocityInitialisation.of(uniformLiteral);
            final VelocityInitialisation halfDiff = VelocityInitialisation.of(halfDiffLiteral);

            // then
            Assertions.assertEquals(VelocityInitialisation.ZERO, zero);
            Assertions.assertEquals(VelocityInitialisation.UNIFORM, uniform);
            Assertions.assertEquals(VelocityInitialisation.HALF_DIFF, halfDiff);
        }

        @Test
        public void anUnknownLiteralIsRejectedWithItsName() {
            // given
            final EEnumLiteral unknown = Movers.velocityInitialisation("nearest");

            // when
            final IllegalArgumentException error =
                Assertions.assertThrows(IllegalArgumentException.class, () -> VelocityInitialisation.of(unknown));

            // then
            final String message = error.getMessage();
            Assertions.assertEquals("Unknown velocity initialisation 'nearest'.", message);
        }
    }

    @Nested
    @DisplayName("given a variable within [-10, 30] with the velocity limit 20 and a start position of 10")
    class OneVariable {
        private double velocity(final VelocityInitialisation initialisation, final FixedRandom random) {
            return initialisation.velocity(10.0, -10.0, 30.0, 20.0, random);
        }

        @Test
        public void zeroDrawsNoNumber() {
            // when: a draw from no numbers would fail
            final double velocity = velocity(VelocityInitialisation.ZERO, new FixedRandom());

            // then
            Assertions.assertEquals(0.0, velocity);
        }

        @Test
        public void uniformInterpolatesBetweenTheLimitsWithOneNumber() {
            // given
            final FixedRandom random = new FixedRandom(0.0, 0.25, 0.5, LARGEST_DRAW);

            // when
            final double smallest = velocity(VelocityInitialisation.UNIFORM, random);
            final double quarter = velocity(VelocityInitialisation.UNIFORM, random);
            final double middle = velocity(VelocityInitialisation.UNIFORM, random);
            final double largest = velocity(VelocityInitialisation.UNIFORM, random);

            // then
            final boolean withinTheLimit = largest <= 20.0;
            Assertions.assertEquals(-20.0, smallest);
            Assertions.assertEquals(-10.0, quarter);
            Assertions.assertEquals(0.0, middle);
            Assertions.assertEquals(20.0, largest, 1e-12);
            Assertions.assertTrue(withinTheLimit);
        }

        @Test
        public void halfDiffIsHalfTheWayToADrawnPosition() {
            // given
            final FixedRandom random = new FixedRandom(0.0, 0.25, 0.5, LARGEST_DRAW);

            // when
            final double towardsTheMinimum = velocity(VelocityInitialisation.HALF_DIFF, random);
            final double towardsZero = velocity(VelocityInitialisation.HALF_DIFF, random);
            final double towardsItself = velocity(VelocityInitialisation.HALF_DIFF, random);
            final double towardsTheMaximum = velocity(VelocityInitialisation.HALF_DIFF, random);

            // then: (z - 10) / 2 for the positions -10, 0, 10 and almost 30
            Assertions.assertEquals(-10.0, towardsTheMinimum);
            Assertions.assertEquals(-5.0, towardsZero);
            Assertions.assertEquals(0.0, towardsItself);
            Assertions.assertEquals(10.0, towardsTheMaximum, 1e-12);
        }
    }

    @Nested
    @DisplayName("given a variable whose lower and upper bound are 0.1")
    class SingleValue {
        @Test
        public void everySchemeGivesTheVelocityZero() {
            for(final VelocityInitialisation initialisation : VelocityInitialisation.values()) {
                for(final double draw : new double[] {0.0, 0.3, 0.7, LARGEST_DRAW}) {
                    // when
                    final FixedRandom random = new FixedRandom(draw);
                    final double velocity = initialisation.velocity(0.1, 0.1, 0.1, 0.0, random);

                    // then
                    Assertions.assertEquals(0.0, velocity, initialisation + " with " + draw);
                }
            }
        }
    }

    @Nested
    @DisplayName("given a mover with the variables x and y within [-10, 10]")
    class TwoVariables {
        private final MoverFixture fixture = new MoverFixture();

        private FIPSMover mover(final String initialisation, final double maximumVelocityFraction) {
            final Map<String, Object> values = MoverFixture.configuration("wrap", maximumVelocityFraction);
            final EEnumLiteral literal = Movers.velocityInitialisation(initialisation);
            values.put("velocity-initialisation", literal);
            values.put("phi", 4.1);

            return Movers.fipsMover(fixture.boundaries, fixture.space, values);
        }

        @Test
        public void zeroStartsEveryVariableAtRest() {
            // given
            final FIPSMover mover = mover("zero", 1.0);
            final TypedEObject position = fixture.state(6.0, -4.0, 0.0, 0.0).getPosition();

            // when
            final double[] velocity = mover.startVelocity(position, new FixedRandom());

            // then
            Assertions.assertArrayEquals(new double[] {0.0, 0.0}, velocity);
        }

        @Test
        public void uniformUsesTheMaximumVelocityFractionOfTheMover() {
            // given
            final FIPSMover mover = mover("uniform", 0.25);
            final TypedEObject position = fixture.state(6.0, -4.0, 0.0, 0.0).getPosition();
            final FixedRandom random = new FixedRandom(0.0, 0.75);

            // when
            final double[] velocity = mover.startVelocity(position, random);

            // then: the limit is 0.25 * 20 = 5
            final boolean everyDrawUsed = random.left().isEmpty();
            Assertions.assertArrayEquals(new double[] {-5.0, 2.5}, velocity);
            Assertions.assertTrue(everyDrawUsed);
        }

        @Test
        public void halfDiffUsesThePositionOfEveryVariableAndIsNotClamped() {
            // given
            final FIPSMover mover = mover("half-diff", 0.25);
            final TypedEObject position = fixture.state(6.0, -4.0, 0.0, 0.0).getPosition();
            final FixedRandom random = new FixedRandom(0.0, 0.5);

            // when
            final double[] velocity = mover.startVelocity(position, random);

            // then: (-10 - 6) / 2, beyond the limit 5, and (0 - -4) / 2
            final boolean everyDrawUsed = random.left().isEmpty();
            Assertions.assertArrayEquals(new double[] {-8.0, 2.0}, velocity);
            Assertions.assertTrue(everyDrawUsed);
        }
    }
}
