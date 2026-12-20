package de.evoal.surrogate.main.gof.rmse;

import java.util.OptionalDouble;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.surrogate.main.gof.rsquare.CoefficientOfDetermination;

public class RootRelativeSquaredErrorTest {
    private static final double[] ACTUAL = {1.0, 2.0, 3.0, 4.0};

    @Nested
    @DisplayName("given predictions that equal the actual values")
    class PerfectPredictions {
        @Test
        public void errorIsZero() {
            // when
            final OptionalDouble rrse = RootRelativeSquaredError.of(ACTUAL, ACTUAL.clone());

            // then
            Assertions.assertEquals(0.0, rrse.orElseThrow());
        }
    }

    @Nested
    @DisplayName("given predictions that equal the mean of the actual values")
    class MeanPredictions {
        @Test
        public void errorIsOne() {
            // when
            final OptionalDouble rrse = RootRelativeSquaredError.of(ACTUAL, new double[] {2.5, 2.5, 2.5, 2.5});

            // then
            Assertions.assertEquals(1.0, rrse.orElseThrow(), 1e-15);
        }
    }

    @Nested
    @DisplayName("given predictions with one error of 1")
    class OneError {
        private final double[] predicted = {1.0, 2.0, 3.0, 5.0};

        @Test
        public void errorIsTheRootOfTheModelErrorOverTheErrorOfTheMean() {
            // when
            final OptionalDouble rrse = RootRelativeSquaredError.of(ACTUAL, predicted);

            // then: squared error 1, squared error of the mean 5
            Assertions.assertEquals(Math.sqrt(1.0 / 5.0), rrse.orElseThrow(), 1e-15);
        }

        @Test
        public void errorAndCoefficientOfDeterminationAgree() {
            // when
            final double rrse = RootRelativeSquaredError.of(ACTUAL, predicted).orElseThrow();
            final double rSquare = CoefficientOfDetermination.of(ACTUAL, predicted).orElseThrow();

            // then
            Assertions.assertEquals(1.0 - rSquare, rrse * rrse, 1e-15);
        }
    }

    @Nested
    @DisplayName("given actual values that are all equal")
    class ConstantActualValues {
        @Test
        public void errorIsUndefined() {
            // when
            final OptionalDouble rrse = RootRelativeSquaredError.of(new double[] {2.0, 2.0, 2.0},
                                                                    new double[] {1.0, 2.0, 3.0});

            // then
            Assertions.assertTrue(rrse.isEmpty());
        }
    }

    @Nested
    @DisplayName("given actual values that are three times 0.1, whose mean is rounded")
    class ConstantActualValuesWithARoundedMean {
        private final double[] actual = {0.1, 0.1, 0.1};

        @Test
        public void errorIsUndefined() {
            // when
            final OptionalDouble rrse = RootRelativeSquaredError.of(actual, new double[] {0.1, 0.2, 0.3});

            // then
            Assertions.assertTrue(rrse.isEmpty());
        }
    }

    @Nested
    @DisplayName("given fewer predicted than actual values")
    class DifferentLengths {
        @Test
        public void callIsRejected() {
            // when, then
            Assertions.assertThrows(IllegalArgumentException.class,
                    () -> RootRelativeSquaredError.of(ACTUAL, new double[] {1.0}));
        }
    }

    @Nested
    @DisplayName("given a mean of the training rows per value")
    class TrainingMeans {
        @Test
        public void theErrorOfTheModelIsComparedWithThatOfTheMeans() {
            // given: model error 1, error of the means 1 + 0 + 1 + 4
            final double[] predicted = {1.0, 2.0, 3.0, 5.0};
            final double[] means = {2.0, 2.0, 2.0, 2.0};

            // when
            final OptionalDouble rrse = RootRelativeSquaredError.of(ACTUAL, predicted, means);

            // then
            Assertions.assertEquals(Math.sqrt(1.0 / 6.0), rrse.orElseThrow(), 1e-15);
        }

        @Test
        public void onTheTestDataItIsAtMostTheValueWithTheMeanOfTheActualValues() {
            // given
            final double[] predicted = {1.5, 2.0, 3.5, 3.0};
            final double[] means = {3.5, 3.5, 3.5, 3.5};

            // when
            final double training = RootRelativeSquaredError.of(ACTUAL, predicted, means).orElseThrow();
            final double assessment = RootRelativeSquaredError.of(ACTUAL, predicted).orElseThrow();

            // then
            Assertions.assertTrue(training < assessment, training + " < " + assessment);
        }

        @Test
        public void theMeanOfTheActualValuesGivesTheSameValueAsWithoutMeans() {
            // given
            final double[] predicted = {1.5, 2.0, 3.5, 3.0};
            final double[] means = {2.5, 2.5, 2.5, 2.5};

            // when
            final double withMeans = RootRelativeSquaredError.of(ACTUAL, predicted, means).orElseThrow();
            final double withoutMeans = RootRelativeSquaredError.of(ACTUAL, predicted).orElseThrow();

            // then
            Assertions.assertEquals(withoutMeans, withMeans, 1e-15);
        }

        @Test
        public void valuesThatEqualTheirMeansApartFromRoundingGiveNoValue() {
            // given: 0.15 and the rounded mean of 0.1 and 0.2
            final double[] actual = {0.15, 0.15};
            final double[] means = {(0.1 + 0.2) / 2.0, 0.15};

            // when
            final OptionalDouble rrse = RootRelativeSquaredError.of(actual, new double[] {0.1, 0.2}, means);

            // then
            Assertions.assertTrue(rrse.isEmpty());
        }

        @Test
        public void aSingleValueAwayFromItsMeanHasAValue() {
            // given: leave-one-out holds out 1 of 1, 2, 3, 4 and 5, the mean of the others is 3.5
            final double[] actual = {1.0};

            // when
            final OptionalDouble rrse = RootRelativeSquaredError.of(actual, new double[] {2.0}, new double[] {3.5});

            // then
            Assertions.assertEquals(1.0 / 2.5, rrse.orElseThrow(), 1e-15);
        }
    }
}
