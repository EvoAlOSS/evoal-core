package de.evoal.optimisation.main.fitness;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 * The relative distance ({@link RelativeDistance}) of a value from its target.
 */
public class RelativeDistanceTest {
    @Nested
    @DisplayName("given a relative distance with scale 1")
    class UnitScale {
        private final RelativeDistance distance = new RelativeDistance(1.0);

        @Test
        public void aLargeTargetGivesTheRelativeDeviation() {
            // when
            final double positive = distance.distance(11.0, 10.0);
            final double negative = distance.distance(-11.0, -10.0);

            // then
            Assertions.assertEquals(0.1, positive, 1e-12);
            Assertions.assertEquals(0.1, negative, 1e-12);
        }

        @Test
        public void aSmallTargetIsMeasuredInUnitsOfTheScale() {
            // when
            final double deviation = distance.distance(1.0, 0.25);

            // then
            Assertions.assertEquals(0.75, deviation);
        }

        @Test
        public void aTargetOfZeroGivesTheAbsoluteDeviation() {
            // when
            final double below = distance.distance(-2.5, 0.0);
            final double above = distance.distance(2.5, 0.0);

            // then
            Assertions.assertEquals(2.5, below);
            Assertions.assertEquals(2.5, above);
        }

        @Test
        public void theDistanceIsZeroExactlyAtTheTarget() {
            // when
            final double atZero = distance.distance(0.0, 0.0);
            final double atNegativeTarget = distance.distance(-3.0, -3.0);
            final double nextToTarget = distance.distance(3.0 + 1e-9, 3.0);

            // then
            Assertions.assertEquals(0.0, atZero);
            Assertions.assertEquals(0.0, atNegativeTarget);
            Assertions.assertTrue(nextToTarget > 0.0);
        }
    }

    @Nested
    @DisplayName("given a scale that is not greater than 0")
    class InvalidScale {
        @Test
        public void aNegativeScaleIsRejected() {
            // when
            final Executable creation = () -> new RelativeDistance(-1.0);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }

        @Test
        public void anUndefinedScaleIsRejected() {
            // when
            final Executable creation = () -> new RelativeDistance(Double.NaN);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }

        @Test
        public void aScaleOfZeroIsRejected() {
            // when
            final Executable creation = () -> new RelativeDistance(0.0);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }
    }
}
