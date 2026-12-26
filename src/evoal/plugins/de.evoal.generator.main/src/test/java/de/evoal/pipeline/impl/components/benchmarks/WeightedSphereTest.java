package de.evoal.pipeline.impl.components.benchmarks;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The weighted sphere, the sum of i times the square of the i-th variable.
 */
public class WeightedSphereTest {
    @Nested
    @DisplayName("given three variables")
    class GivenThreeVariables {
        @Test
        public void theOriginIsTheGlobalMinimumZero() {
            // when
            final double value = OneValueRows.evaluate(new WeightedSphere(), 0.0, 0.0, 0.0);

            // then
            Assertions.assertEquals(0.0, value);
        }

        @Test
        public void aPointAwayFromTheOriginHasItsKnownValue() {
            // when
            final double value = OneValueRows.evaluate(new WeightedSphere(), 1.0, -2.0, 3.0);

            // then: f(1, -2, 3) = 1 + 2 * 4 + 3 * 9 = 36
            Assertions.assertEquals(36.0, value, 1e-12);
        }

        @Test
        public void theBenchmarkIsThreadSafe() {
            // when, then
            Assertions.assertTrue(new WeightedSphere().isThreadSafe());
        }
    }

    @Nested
    @DisplayName("given a step built in Java without variables, which evoal-lang reports before the run")
    class GivenAStepBuiltInJava {
        @Test
        public void theBenchmarkIsRejectedAtItsStart() {
            // when
            final String message = OneValueRows.rejection(new WeightedSphere(), 0, "weighted-sphere");

            // then
            Assertions.assertEquals("'weighted-sphere' reads at least 1 data and writes 1 data, but it reads 0 and "
                                    + "writes 1.", message);
        }
    }
}
