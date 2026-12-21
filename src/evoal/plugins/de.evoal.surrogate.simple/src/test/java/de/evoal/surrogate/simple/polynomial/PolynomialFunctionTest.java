package de.evoal.surrogate.simple.polynomial;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.surrogate.api.io.pson.Parameter;
import de.evoal.surrogate.simple.RegressionData;

/**
 * The model {@code 'polynomial-regression'} and its model file.
 */
public class PolynomialFunctionTest {
    private final RegressionData data = new RegressionData();

    // 1 - 2 x + 0.5 x³
    private final PolynomialFunction function =
            new PolynomialFunction(data.oneInput(), data.oneOutput(), new double[] {1.0, -2.0, 0.0, 0.5});

    @Nested
    @DisplayName("given the polynomial 1 - 2 x + 0.5 x³")
    class Polynomial {
        @Test
        public void itPredictsThePolynomial() {
            // when
            final double atZero = data.predict(function, 0.0);
            final double atTwo = data.predict(function, 2.0);
            final double atMinusTwo = data.predict(function, -2.0);
            final double atThree = data.predict(function, 3.0);

            // then
            Assertions.assertEquals(1.0, atZero);
            Assertions.assertEquals(1.0, atTwo);
            Assertions.assertEquals(1.0, atMinusTwo);
            Assertions.assertEquals(8.5, atThree);
        }

        @Test
        public void itIsThreadSafe() {
            // when
            final boolean threadSafe = function.isThreadSafe();

            // then
            Assertions.assertTrue(threadSafe);
        }

        @Test
        public void anInputThatIsNotFiniteIsRejected() {
            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> data.predict(function, Double.NaN));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The input 'x:0' of the model 'polynomial-regression' is NaN, but the model needs "
                                    + "a finite number.", message);
        }
    }

    @Nested
    @DisplayName("given a model written and read again")
    class RoundTrip {
        @Test
        public void theDegreeAndTheCoefficientsAreKept() {
            // when
            final List<Parameter> state = data.write(new PolynomialFunctionPSONWriter(), function);
            final PolynomialFunction restored =
                    (PolynomialFunction) data.read(new PolynomialFunctionPSONReader(), state);

            // then
            final List<String> names = state.stream()
                                            .map(Parameter::getName)
                                            .toList();
            final List<String> expectedNames = List.of("degree", "coefficients");
            final int degree = restored.getDegree();
            final double[] expectedCoefficients = function.getCoefficients();
            final double[] coefficients = restored.getCoefficients();
            Assertions.assertEquals(expectedNames, names);
            Assertions.assertEquals(3, degree);
            Assertions.assertArrayEquals(expectedCoefficients, coefficients);
        }
    }

    @Nested
    @DisplayName("given a model with a broken state")
    class BrokenState {
        private void assertRejected(final List<Parameter> state, final String expectedMessage) {
            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> data.read(new PolynomialFunctionPSONReader(), state));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals(expectedMessage, message);
        }

        @Test
        public void missingCoefficientsAreRejected() {
            // given
            final List<Parameter> state = List.of(new Parameter("degree", 1));

            assertRejected(state, "The model in memory has no entry 'coefficients' in its state. Train the model "
                                  + "again.");
        }

        @Test
        public void aDegreeBelowOneIsRejected() {
            // given
            final Parameter degree = new Parameter("degree", 0);
            final Parameter coefficients = new Parameter("coefficients", new double[] {1.0});
            final List<Parameter> state = List.of(degree, coefficients);

            assertRejected(state, "The model in memory has the 'degree' 0, but a polynomial regression needs at "
                                  + "least 1.");
        }

        @Test
        public void aWrongNumberOfCoefficientsIsRejected() {
            // given
            final Parameter degree = new Parameter("degree", 2);
            final Parameter coefficients = new Parameter("coefficients", new double[] {1.0, 2.0});
            final List<Parameter> state = List.of(degree, coefficients);

            assertRejected(state, "The model in memory has 2 'coefficients', but a polynomial of the degree 2 has 3.");
        }
    }
}
