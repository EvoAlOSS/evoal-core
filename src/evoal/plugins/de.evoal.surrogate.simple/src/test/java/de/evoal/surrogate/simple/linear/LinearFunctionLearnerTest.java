package de.evoal.surrogate.simple.linear;

import java.util.function.DoubleUnaryOperator;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.simple.RegressionData;

/**
 * The learner of the model {@code 'linear-regression'}.
 */
public class LinearFunctionLearnerTest {
    private static final DoubleUnaryOperator LINE = x -> 3.0 * x + 7.0;

    private final RegressionData data = new RegressionData();
    private final LinearFunctionLearner learner = new LinearFunctionLearner();

    @Nested
    @DisplayName("given rows on a line")
    class RowsOnALine {
        @Test
        public void theLineIsLearned() {
            // when
            final LinearFunction function = (LinearFunction) data.learn(learner, LINE, -5.0, -1.0, 0.0, 2.0, 5.0);

            // then
            final double slope = function.getSlope();
            final double intercept = function.getIntercept();
            Assertions.assertEquals(3.0, slope, 1e-14);
            Assertions.assertEquals(7.0, intercept, 1e-14);
        }

        @Test
        public void twoRowsAreEnough() {
            // when
            final LinearFunction function = (LinearFunction) data.learn(learner, LINE, 1.0, 2.0);

            // then
            final double slope = function.getSlope();
            final double intercept = function.getIntercept();
            Assertions.assertEquals(3.0, slope, 1e-14);
            Assertions.assertEquals(7.0, intercept, 1e-14);
        }
    }

    @Nested
    @DisplayName("given rows with one value of the input")
    class OneValueOfTheInput {
        private void assertRejected(final double... values) {
            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> data.learn(learner, LINE, values));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The model 'linear-regression' needs at least 2 different values of the input "
                                    + "'x:0', but the training data has 1.", message);
        }

        @Test
        public void oneRowIsRejected() {
            assertRejected(3.0);
        }

        @Test
        public void severalRowsAreRejected() {
            assertRejected(0.1, 0.1, 0.1);
        }

        @Test
        public void theTwoZerosAreOneValue() {
            assertRejected(0.0, -0.0);
        }
    }

    @Nested
    @DisplayName("given values that are too close or too large for the calculation")
    class NoFiniteCoefficients {
        private void assertRejected(final DoubleUnaryOperator function, final double... values) {
            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> data.learn(learner, function, values));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The model 'linear-regression' cannot be calculated from the values of the input "
                                    + "'x:0' and the output 'y:0': a coefficient is not a finite number. Scale the "
                                    + "feature with very large or very close values, e.g. with "
                                    + "'z-score-normalisation' in 'specify preparation steps [...]'.", message);
        }

        @Test
        public void inputsThatAreTooCloseAreRejected() {
            // the square of the distance is 0 in double precision
            assertRejected(LINE, 0.0, 1e-170);
        }

        @Test
        public void outputsThatAreTooLargeAreRejected() {
            // the difference of the outputs is infinite, the inputs alone are harmless
            assertRejected(x -> 1.5e308 * x, -1.0, 1.0);
        }
    }

    @Nested
    @DisplayName("given a row without a finite number")
    class NoFiniteNumber {
        @BeforeEach
        public void setUp() {
            learner.setFeatureSpaces(data.oneInput(), data.oneOutput());
        }

        private void assertRejected(final Double input, final Double output, final String expectedMessage) {
            // given
            final TypedEObject row = data.row(input, output);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> learner.add(row));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals(expectedMessage, message);
        }

        @Test
        public void anInputWithoutAValueIsRejected() {
            assertRejected(null, 1.0, "The input 'x:0' of the model 'linear-regression' has no value.");
        }

        @Test
        public void anOutputWithoutAValueIsRejected() {
            assertRejected(1.0, null, "The output 'y:0' of the model 'linear-regression' has no value.");
        }

        @ParameterizedTest
        @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
        public void aValueThatIsNotFiniteIsRejected(final double value) {
            assertRejected(value, 1.0, "The input 'x:0' of the model 'linear-regression' is " + value
                                       + ", but the model needs a finite number.");
            assertRejected(1.0, value, "The output 'y:0' of the model 'linear-regression' is " + value
                                       + ", but the model needs a finite number.");
        }
    }

    @Nested
    @DisplayName("given a row that changes after it was added")
    class ChangedRow {
        @Test
        public void theModelLearnsFromTheOldValues() {
            // given
            learner.setFeatureSpaces(data.oneInput(), data.oneOutput());
            final TypedEObject first = data.row(1.0, 10.0);
            final TypedEObject second = data.row(2.0, 13.0);
            learner.add(first);
            learner.add(second);

            // when
            data.oneInput()
                .forEach(feature -> first.eSet(feature, 100.0));
            learner.learn();

            // then
            final LinearFunction function = (LinearFunction) learner.toFunction();
            final double slope = function.getSlope();
            Assertions.assertEquals(3.0, slope, 1e-14);
        }
    }

    @Nested
    @DisplayName("given several inputs or outputs")
    class SeveralFeatures {
        private void assertRejected(final Space input, final Space output, final String expectedMessage) {
            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> learner.setFeatureSpaces(input, output));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals(expectedMessage, message);
        }

        @Test
        public void twoInputsAreRejected() {
            assertRejected(data.twoInputs(), data.oneOutput(),
                           "The model 'linear-regression' needs exactly one input, but has the inputs [x:0, x:1].");
        }

        @Test
        public void twoOutputsAreRejected() {
            assertRejected(data.oneInput(), data.twoOutputs(),
                           "The model 'linear-regression' needs exactly one output, but has the outputs [y:0, y:1].");
        }
    }

    @Nested
    @DisplayName("given a learner that has not learned")
    class NotLearnt {
        @Test
        public void thereIsNoModel() {
            // when / then
            Assertions.assertThrows(IllegalStateException.class, learner::toFunction);
        }
    }
}
