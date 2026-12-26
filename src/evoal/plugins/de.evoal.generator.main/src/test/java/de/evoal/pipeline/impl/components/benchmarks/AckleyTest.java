package de.evoal.pipeline.impl.components.benchmarks;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The Ackley function with its usual parameters a = 20, b = 0.2 and c = 2 pi.
 */
public class AckleyTest {
    @Nested
    @DisplayName("given the usual parameters")
    class GivenTheUsualParameters {
        @Test
        public void theOriginIsTheGlobalMinimumZero() {
            // when
            final double value = OneValueRows.evaluate(new Ackley(), 0.0, 0.0, 0.0);

            // then
            Assertions.assertEquals(0.0, value, 1e-12);
        }

        @Test
        public void aPointAwayFromTheOriginHasItsKnownValue() {
            // when
            final double value = OneValueRows.evaluate(new Ackley(), 2.0, 0.0);

            // then: f(2, 0) = 20 - 20 exp(-0.2 sqrt(2)), with the squares of the coordinates in the root
            Assertions.assertEquals(20.0 - 20.0 * Math.exp(-0.2 * Math.sqrt(2.0)), value, 1e-12);
            Assertions.assertEquals(4.92723367, value, 1e-8);
        }

        @Test
        public void theBenchmarkIsThreadSafe() {
            // when, then
            Assertions.assertTrue(new Ackley().isThreadSafe());
        }
    }

    @Nested
    @DisplayName("given a step built in Java without variables, which evoal-lang reports before the run")
    class GivenAStepBuiltInJava {
        @Test
        public void theBenchmarkIsRejectedAtItsStart() {
            // when
            final String message = OneValueRows.rejection(new Ackley(), 0, "ackley");

            // then
            Assertions.assertEquals("'ackley' reads at least 1 data and writes 1 data, but it reads 0 and writes 1.",
                                    message);
        }
    }
}
