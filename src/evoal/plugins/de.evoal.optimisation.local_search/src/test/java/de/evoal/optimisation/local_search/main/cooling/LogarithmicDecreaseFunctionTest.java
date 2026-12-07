package de.evoal.optimisation.local_search.main.cooling;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

public class LogarithmicDecreaseFunctionTest {
    private final LogarithmicDecreaseFunction function = new LogarithmicDecreaseFunction();

    @Nested
    @DisplayName("given an initial value of 5.0")
    class InitialValueOfFive {
        @Test
        public void theValueStartsAtTheInitialValue() {
            // when
            final double value = function.decrease(5.0, 5.0, 0);

            // then
            Assertions.assertEquals(5.0, value, 1e-12);
        }

        @Test
        public void theValueIsDividedByTheLogarithmOfTheShiftedIteration() {
            // when
            final double value = function.decrease(4.0, 5.0, 100);

            // then: 5 / ln(100 + e)
            Assertions.assertEquals(1.0794496270, value, 1e-9);
        }

        @Test
        public void theValueFallsFromTheFirstIterationOn() {
            double previous = 5.0;
            for(int iteration = 1; iteration <= 100; iteration++) {
                // when
                final double value = function.decrease(previous, 5.0, iteration);

                // then
                Assertions.assertTrue(value < previous, "iteration " + iteration + ": " + value + " >= " + previous);
                previous = value;
            }
        }
    }
}
