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
}
