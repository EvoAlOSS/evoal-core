package de.evoal.surrogate.main.gof;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

public class AssessedValuesTest {
    @Nested
    @DisplayName("given equal values")
    class EqualValues {
        @Test
        public void aRoundedMeanDoesNotHideThatTheyAreEqual() {
            // when
            final boolean areAllEqual = AssessedValues.areAllEqual(new double[] {0.1, 0.1, 0.1});

            // then
            Assertions.assertTrue(areAllEqual);
        }

        @Test
        public void aSingleValueCountsAsEqual() {
            // when
            final boolean areAllEqual = AssessedValues.areAllEqual(new double[] {0.1});

            // then
            Assertions.assertTrue(areAllEqual);
        }

        @Test
        public void noValuesCountAsEqual() {
            // when
            final boolean areAllEqual = AssessedValues.areAllEqual(new double[0]);

            // then
            Assertions.assertTrue(areAllEqual);
        }
    }

    @Nested
    @DisplayName("given values that differ in the last digit")
    class DifferentValues {
        @Test
        public void theyAreNotEqual() {
            // given
            final double next = Math.nextUp(0.1);

            // when
            final boolean areAllEqual = AssessedValues.areAllEqual(new double[] {0.1, next, 0.1});

            // then
            Assertions.assertFalse(areAllEqual);
        }
    }

    @Nested
    @DisplayName("given values and their references")
    class References {
        @Test
        public void aRoundedReferenceCountsAsEqual() {
            // when
            final boolean areAllEqual = AssessedValues.areAllEqualTo(new double[] {0.15, 3.0},
                                                                     new double[] {(0.1 + 0.2) / 2.0, 3.0});

            // then
            Assertions.assertTrue(areAllEqual);
        }

        @Test
        public void aSmallDistanceRelativeToTheLargestMagnitudeCountsAsRounding() {
            // given: 1e-14 is below 1e-12 times 1000
            final double[] values = {1000.0, 1e-14};

            // when
            final boolean areAllEqual = AssessedValues.areAllEqualTo(values, new double[] {1000.0, 0.0});

            // then
            Assertions.assertTrue(areAllEqual);
        }

        @Test
        public void oneValueAwayFromItsReferenceIsNotEqual() {
            // when
            final boolean areAllEqual = AssessedValues.areAllEqualTo(new double[] {3.0, 1.0}, new double[] {3.0, 3.5});

            // then
            Assertions.assertFalse(areAllEqual);
        }

        @Test
        public void valuesThatDifferInTheTwelfthDigitAreNotEqual() {
            // when
            final boolean areAllEqual = AssessedValues.areAllEqualTo(new double[] {1.0}, new double[] {1.0 + 1e-11});

            // then
            Assertions.assertFalse(areAllEqual);
        }

        @Test
        public void arraysOfDifferentLengthAreRejected() {
            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> AssessedValues.areAllEqualTo(new double[] {1.0}, new double[0]));

            // then
            Assertions.assertEquals("Got 1 values but 0 references.", e.getMessage());
        }
    }
}
