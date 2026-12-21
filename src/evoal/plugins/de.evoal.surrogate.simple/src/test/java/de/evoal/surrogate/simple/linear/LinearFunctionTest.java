package de.evoal.surrogate.simple.linear;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.io.pson.Parameter;
import de.evoal.surrogate.simple.RegressionData;

/**
 * The model {@code 'linear-regression'} and its model file.
 */
public class LinearFunctionTest {
    private final RegressionData data = new RegressionData();
    private final LinearFunction function = new LinearFunction(data.oneInput(), data.oneOutput(), 3.0, 7.0);

    @Nested
    @DisplayName("given the line 3 x + 7")
    class Line {
        @Test
        public void itPredictsTheLine() {
            // when
            final double atZero = data.predict(function, 0.0);
            final double atMinusThree = data.predict(function, -3.0);

            // then
            Assertions.assertEquals(7.0, atZero);
            Assertions.assertEquals(-2.0, atMinusThree);
        }

        @Test
        public void itIsThreadSafe() {
            // when
            final boolean threadSafe = function.isThreadSafe();

            // then
            Assertions.assertTrue(threadSafe);
        }

        @Test
        public void anInputWithoutAValueIsRejected() {
            // given
            final TypedEObject row = data.row(null, null);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> function.apply(row, row));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The input 'x:0' of the model 'linear-regression' has no value.", message);
        }

        @ParameterizedTest
        @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
        public void anInputThatIsNotFiniteIsRejected(final double value) {
            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> data.predict(function, value));

            // then
            final String message = e.getMessage();
            final boolean namesTheValue = message.contains("is " + value);
            Assertions.assertTrue(namesTheValue, message);
        }
    }

    @Nested
    @DisplayName("given a model written and read again")
    class RoundTrip {
        @Test
        public void theSlopeAndTheInterceptAreKept() {
            // when
            final List<Parameter> state = data.write(new LinearFunctionPSONWriter(), function);
            final LinearFunction restored = (LinearFunction) data.read(new LinearFunctionPSONReader(), state);

            // then
            final List<Parameter> expected = List.of(new Parameter("slope", 3.0), new Parameter("intercept", 7.0));
            final double slope = restored.getSlope();
            final double intercept = restored.getIntercept();
            Assertions.assertEquals(expected, state);
            Assertions.assertEquals(3.0, slope);
            Assertions.assertEquals(7.0, intercept);
        }
    }

    @Nested
    @DisplayName("given a model without a slope")
    class NoSlope {
        @Test
        public void theModelIsRejected() {
            // given
            final List<Parameter> state = List.of(new Parameter("intercept", 7.0));

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> data.read(new LinearFunctionPSONReader(), state));

            // then
            final String message = e.getMessage();
            final boolean namesTheSlope = message.contains("'slope'");
            Assertions.assertTrue(namesTheSlope, message);
        }
    }
}
