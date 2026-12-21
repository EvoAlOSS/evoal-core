package de.evoal.surrogate.simple.polynomial;

import java.util.Arrays;
import java.util.function.DoubleUnaryOperator;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.simple.RegressionData;
import de.evoal.surrogate.simple.linear.LinearFunction;
import de.evoal.surrogate.simple.linear.LinearFunctionLearner;

/**
 * The learner of the model {@code 'polynomial-regression'}.
 */
public class PolynomialFunctionLearnerTest {
    private final RegressionData data = new RegressionData();

    /**
     * @return {@code count} values from {@code first} to {@code last} with the same distance.
     */
    private static double[] grid(final double first, final double last, final int count) {
        final double distance = (last - first) / (count - 1);

        return IntStream.range(0, count)
                        .mapToDouble(index -> first + index * distance)
                        .toArray();
    }

    private ModelFunction learn(final int degree, final DoubleUnaryOperator function, final double... values) {
        final PolynomialFunctionLearner learner = new PolynomialFunctionLearner(degree);

        return data.learn(learner, function, values);
    }

    @Nested
    @DisplayName("given rows on the parabola (x - 1)²")
    class RowsOnAParabola {
        private final DoubleUnaryOperator parabola = x -> (x - 1.0) * (x - 1.0);

        private void assertLearned(final ModelFunction function) {
            final double[] coefficients = ((PolynomialFunction) function).getCoefficients();
            final double atVertex = data.predict(function, 1.0);
            Assertions.assertArrayEquals(new double[] {1.0, -2.0, 1.0}, coefficients, 1e-13);
            Assertions.assertEquals(0.0, atVertex, 1e-13);
        }

        @Test
        public void thePolynomialOfDegreeTwoHasItsVertexAtOne() {
            // given
            final double[] values = grid(-5.0, 5.0, 11);

            // when
            final ModelFunction function = learn(2, parabola, values);

            // then
            assertLearned(function);
        }

        @Test
        public void threeRowsAreEnough() {
            // when
            final ModelFunction function = learn(2, parabola, -1.0, 0.0, 3.0);

            // then
            assertLearned(function);
        }

        @Test
        public void thePolynomialOfDegreeOneIsTheLine() {
            // given
            final double[] values = {-5.0, -2.0, 0.0, 1.0, 5.0};

            // when
            final PolynomialFunction polynomial = (PolynomialFunction) learn(1, parabola, values);
            final LinearFunction line = (LinearFunction) data.learn(new LinearFunctionLearner(), parabola, values);

            // then
            final double[] expected = {line.getIntercept(), line.getSlope()};
            final double[] coefficients = polynomial.getCoefficients();
            Assertions.assertArrayEquals(expected, coefficients, 1e-13);
        }
    }

    @Nested
    @DisplayName("given rows on a polynomial of degree 5 with inputs in [1000, 1010]")
    class InputsFarFromZero {
        // T₅ of Chebyshev on [1000, 1010], so its values are in [-1, 1]
        private final DoubleUnaryOperator polynomial = x -> {
            final double t = (x - 1005.0) / 5.0;
            return ((16.0 * t * t - 20.0) * t * t + 5.0) * t;
        };

        private final double[] values = grid(1000.0, 1010.0, 100);

        /**
         * @return The largest error between the rows.
         */
        private double largestError(final DoubleUnaryOperator model) {
            final double[] points = grid(1000.0, 1010.0, 201);

            return Arrays.stream(points)
                         .map(x -> Math.abs(model.applyAsDouble(x) - polynomial.applyAsDouble(x)))
                         .max()
                         .orElseThrow();
        }

        @Test
        public void theModelIsAccurateWithNormalisedInputs() {
            // given: the inputs as 'z-score-normalisation' prepares them
            final double mean = Arrays.stream(values)
                                      .average()
                                      .orElseThrow();
            final double variance = Arrays.stream(values)
                                          .map(x -> (x - mean) * (x - mean))
                                          .average()
                                          .orElseThrow();
            final double deviation = Math.sqrt(variance);
            final double[] prepared = Arrays.stream(values)
                                            .map(x -> (x - mean) / deviation)
                                            .toArray();

            // when
            final ModelFunction function = learn(5, z -> polynomial.applyAsDouble(z * deviation + mean), prepared);

            // then
            final double error = largestError(x -> data.predict(function, (x - mean) / deviation));
            Assertions.assertTrue(error < 1e-10, "error " + error);
        }

        @Test
        public void theModelLosesDigitsWithoutThePreparation() {
            // when
            final ModelFunction function = learn(5, polynomial, values);

            // then
            final double error = largestError(x -> data.predict(function, x));
            Assertions.assertTrue(error > 1e-6, "error " + error);
        }
    }

    @Nested
    @DisplayName("given too few different values of the input")
    class TooFewValues {
        @Test
        public void theyAreRejected() {
            // when: four rows, but the degree 2 needs three different values
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> learn(2, x -> x * x, 1.0, 1.0, 2.0, 2.0));

            // then
            Assertions.assertEquals("The model 'polynomial-regression' needs at least 3 different values of the input "
                                    + "'x:0', but the training data has 2.", e.getMessage());
        }
    }

    @Nested
    @DisplayName("given powers that the calculation cannot tell apart")
    class DependentPowers {
        private void assertRejected(final int degree, final String reason, final double... values) {
            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> learn(degree, x -> x, values));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The model 'polynomial-regression' cannot be calculated from the values of the "
                                    + "input 'x:0': " + reason + ". Add 'z-score-normalisation' of 'x:0' to 'specify "
                                    + "preparation steps [...]'.", message);
        }

        @Test
        public void dependentPowersAreRejected() {
            // the squares and cubes are 0 in double precision
            assertRejected(3, "its powers up to 3 are linearly dependent", 0.0, 1e-200, 2e-200, 3e-200);
        }
    }

    @Nested
    @DisplayName("given values that are too large for the calculation")
    class NoFiniteCoefficients {
        private void assertRejected(final DoubleUnaryOperator function, final double... values) {
            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> learn(2, function, values));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The model 'polynomial-regression' cannot be calculated from the values of the "
                                    + "input 'x:0' and the output 'y:0': a coefficient is not a finite number. Scale "
                                    + "the feature with very large or very close values, e.g. with "
                                    + "'z-score-normalisation' in 'specify preparation steps [...]'.", message);
        }

        @Test
        public void inputsThatAreTooLargeAreRejected() {
            // the squares are infinite
            assertRejected(x -> x, 1e200, 2e200, 3e200, 4e200);
        }

        @Test
        public void outputsThatAreTooLargeAreRejected() {
            // the inputs alone are harmless
            assertRejected(x -> 1.5e308 * x, -1.0, 0.0, 1.0);
        }
    }
}
