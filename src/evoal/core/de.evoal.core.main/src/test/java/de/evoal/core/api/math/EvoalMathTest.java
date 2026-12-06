package de.evoal.core.api.math;

import java.util.SplittableRandom;
import java.util.function.DoubleUnaryOperator;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

public class EvoalMathTest {
    private static final double[] SPECIAL_VALUES = {
        Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 0.0, -0.0, 1.0, -1.0
    };

    /**
     * @return the largest difference between {@code actual} and
     *   {@code expected} for 100,000 values in [low, high), in ulp of the
     *   expected value.
     */
    private static double maximalUlpError(final DoubleUnaryOperator actual,
                                          final DoubleUnaryOperator expected,
                                          final double low,
                                          final double high) {
        final SplittableRandom random = new SplittableRandom(42);

        double maximum = 0;
        for(int i = 0; i < 100_000; i++) {
            final double x = random.nextDouble(low, high);
            final double expectedValue = expected.applyAsDouble(x);
            maximum = Math.max(maximum, Math.abs(actual.applyAsDouble(x) - expectedValue) / Math.ulp(expectedValue));
        }

        return maximum;
    }

    @Nested
    @DisplayName("given random arguments of a seeded generator")
    public class GivenRandomArguments {
        @Test
        public void theCosineIsAccurate() {
            // given
            final SplittableRandom random = new SplittableRandom(42);

            for(int i = 0; i < 100_000; i++) {
                final double x = random.nextDouble(-1000, 1000);

                // when
                final double cosine = EvoalMath.cos(x);

                // then
                Assertions.assertEquals(StrictMath.cos(x), cosine, 1e-15);
            }
        }

        @Test
        public void theExponentialIsAccurate() {
            // when
            final double error = maximalUlpError(EvoalMath::exp, StrictMath::exp, -700, 700);

            // then
            Assertions.assertTrue(error <= 4);
        }

        @Test
        public void theLogarithmIsAccurate() {
            // when
            final double error = maximalUlpError(EvoalMath::log, StrictMath::log, 1e-300, 1e300);

            // then
            Assertions.assertTrue(error <= 1);
        }
    }

    @Nested
    @DisplayName("given random and extreme numbers")
    public class GivenNumbers {
        @Test
        public void theSquareIsTheProduct() {
            // given
            final SplittableRandom random = new SplittableRandom(42);

            // when and then
            for(int i = 0; i < 100_000; i++) {
                final double x = random.nextDouble(-1e10, 1e10);
                Assertions.assertEquals(x * x, EvoalMath.square(x));
            }

            Assertions.assertEquals(400.0, EvoalMath.square(-20));
            Assertions.assertEquals(0.0, EvoalMath.square(-0.0));
            Assertions.assertEquals(Double.POSITIVE_INFINITY, EvoalMath.square(Double.NEGATIVE_INFINITY));
            Assertions.assertEquals(Double.POSITIVE_INFINITY, EvoalMath.square(1e200));
            Assertions.assertTrue(Double.isNaN(EvoalMath.square(Double.NaN)));
        }
    }

    @Nested
    @DisplayName("given integer bases from -20 to 20 and exponents from 0 to 10")
    public class GivenIntegerBasesAndExponents {
        @Test
        public void thePowerIsExact() {
            for(int base = -20; base <= 20; base++) {
                for(int exponent = 0; exponent <= 10; exponent++) {
                    // given
                    double expected = 1;
                    for(int i = 0; i < exponent; i++) {
                        expected *= base;
                    }

                    // when
                    final double power = EvoalMath.pow(base, exponent);

                    // then
                    Assertions.assertEquals(expected, power, "pow(" + base + ", " + exponent + ")");
                }
            }
        }
    }

    @Nested
    @DisplayName("given the special values NaN, infinities, zeros and one")
    public class GivenSpecialValues {
        @Test
        public void theFunctionsBehaveLikeStrictMath() {
            for(final double x : SPECIAL_VALUES) {
                Assertions.assertEquals(StrictMath.sin(x), EvoalMath.sin(x), "sin(" + x + ")");
                Assertions.assertEquals(StrictMath.cos(x), EvoalMath.cos(x), "cos(" + x + ")");
                Assertions.assertEquals(StrictMath.exp(x), EvoalMath.exp(x), "exp(" + x + ")");
                Assertions.assertEquals(StrictMath.log(x), EvoalMath.log(x), "log(" + x + ")");
                Assertions.assertEquals(StrictMath.pow(x, 0.5), EvoalMath.pow(x, 0.5), "pow(" + x + ", 0.5)");
            }
        }
    }
}
