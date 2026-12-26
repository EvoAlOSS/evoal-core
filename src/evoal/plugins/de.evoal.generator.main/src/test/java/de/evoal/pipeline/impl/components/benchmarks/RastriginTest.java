package de.evoal.pipeline.impl.components.benchmarks;

import java.lang.reflect.Field;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The Rastrigin function with its usual parameter a = 10.
 */
public class RastriginTest {
    private static Rastrigin withTypicalA() throws ReflectiveOperationException {
        final Rastrigin rastrigin = new Rastrigin();
        final Field a = Rastrigin.class.getDeclaredField("a");
        a.setAccessible(true);
        a.set(rastrigin, 10.0);

        return rastrigin;
    }

    @Nested
    @DisplayName("given a = 10")
    class GivenTheTypicalA {
        @Test
        public void theOriginIsTheGlobalMinimumZero() throws ReflectiveOperationException {
            // when
            final double value = OneValueRows.evaluate(withTypicalA(), 0.0, 0.0, 0.0);

            // then
            Assertions.assertEquals(0.0, value, 1e-12);
        }

        @Test
        public void aPointAwayFromTheOriginHasItsKnownValue() throws ReflectiveOperationException {
            // when
            final double value = OneValueRows.evaluate(withTypicalA(), 0.5, -1.0);

            // then: f(0.5, -1) = 20 + (0.25 + 10) + (1 - 10) = 21.25
            Assertions.assertEquals(21.25, value, 1e-12);
        }

        @Test
        public void theBenchmarkIsThreadSafe() {
            // when, then
            Assertions.assertTrue(new Rastrigin().isThreadSafe());
        }
    }

    @Nested
    @DisplayName("given a step built in Java without variables, which evoal-lang reports before the run")
    class GivenAStepBuiltInJava {
        @Test
        public void theBenchmarkIsRejectedAtItsStart() {
            // when
            final String message = OneValueRows.rejection(new Rastrigin(), 0, "rastrigin");

            // then
            Assertions.assertEquals("'rastrigin' reads at least 1 data and writes 1 data, but it reads 0 and writes "
                                    + "1.", message);
        }
    }
}
