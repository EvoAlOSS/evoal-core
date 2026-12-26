package de.evoal.pipeline.impl.components.benchmarks;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The chained Rosenbrock function.
 */
public class RosenbrockTest {
    @Nested
    @DisplayName("given at least two variables")
    class GivenAtLeastTwoVariables {
        @Test
        public void theOnesAreTheGlobalMinimumZero() {
            // when
            final double value = OneValueRows.evaluate(new Rosenbrock(), 1.0, 1.0, 1.0);

            // then
            Assertions.assertEquals(0.0, value);
        }

        @Test
        public void aPointAwayFromTheMinimumHasItsKnownValue() {
            // when
            final double value = OneValueRows.evaluate(new Rosenbrock(), -1.0, 2.0, 0.0);

            // then: f(-1, 2, 0) = (100 + 4) + (1600 + 1) = 1705
            Assertions.assertEquals(1705.0, value, 1e-12);
        }

        @Test
        public void theBenchmarkWithTwoVariablesAndOneValueStarts() {
            // given
            final Rosenbrock rosenbrock = new Rosenbrock();
            new OneValueRows(2).bind(rosenbrock);

            // when, then
            Assertions.assertDoesNotThrow(() -> rosenbrock.init(OneValueRows.configuration("rosenbrock")));
        }

        @Test
        public void theBenchmarkIsThreadSafe() {
            // when, then
            Assertions.assertTrue(new Rosenbrock().isThreadSafe());
        }
    }

    @Nested
    @DisplayName("given a step built in Java with one variable, which evoal-lang reports before the run")
    class GivenAStepBuiltInJava {
        @Test
        public void theBenchmarkIsRejectedAtItsStart() {
            // when
            final String message = OneValueRows.rejection(new Rosenbrock(), 1, "rosenbrock");

            // then
            Assertions.assertEquals("'rosenbrock' reads at least 2 data and writes 1 data, but it reads 1 and writes "
                                    + "1.", message);
        }
    }
}
