package de.evoal.optimisation.cma_es.main.distribution;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Tests {@link TerminationCriteria}, the termination criteria of appendix B.3 of the tutorial.
 */
public class TerminationCriteriaTest {
    private static final int DIMENSION = 2;

    /**
     * A mean whose second coordinate absorbs every step below 8: the spacing of doubles at
     *   1e17 is 16.
     */
    private static final double[] COARSE_SECOND_COORDINATE = {1.0, 1.0e17};

    private static Distribution distribution(final double stepSize) {
        return distribution(CovarianceModel.full(DIMENSION, 1), new double[] {1.0, 1.0}, stepSize);
    }

    private static Distribution distribution(final CovarianceModel covariance, final double[] mean,
                                             final double stepSize) {
        final StrategyParameters parameters = StrategyParameters.defaults(DIMENSION, 6, 3);

        return new Distribution(parameters, covariance, mean, stepSize);
    }

    /**
     * @return Criteria that check only the given ones of the criteria with a switch, with
     *   the other tolerances turned off or out of reach.
     */
    private static TerminationCriteria only(final boolean noEffectAxis, final boolean noEffectCoord,
                                            final boolean stagnation) {
        return new TerminationCriteria(0.0, 0.0, 1.0e300, 1.0e14, false, noEffectAxis, noEffectCoord, false,
                                       stagnation);
    }

    /**
     * Updates the distribution once with mu candidates at its mean, which leaves the mean as
     *   it is and counts a generation.
     */
    private static void updateAtTheMean(final Distribution distribution) {
        final double[] mean = distribution.mean();
        final int parents = distribution.parameters().parentNumber();
        final List<double[]> ranked = Collections.nCopies(parents, mean);

        distribution.update(ranked);
    }

    private static RunHistory history(final int iterations, final double value) {
        final RunHistory history = new RunHistory();
        for(int i = 0; i < iterations; ++i) {
            history.record(new double[] {value, value + 1.0e-14, value + 2.0e-14});
        }

        return history;
    }

    @Nested
    @DisplayName("given a fresh distribution")
    class FreshDistribution {
        @Test
        public void noCriterionHolds() {
            // given
            final Distribution distribution = distribution(0.5);
            final RunHistory history = new RunHistory();

            // when
            final Optional<String> criterion = TerminationCriteria.DEFAULTS.check(distribution, history, 0.5);

            // then
            Assertions.assertEquals(Optional.empty(), criterion);
        }
    }

    @Nested
    @DisplayName("given a step size below the numerical resolution of the mean")
    class TinyStepSize {
        @Test
        public void noEffectAxisHolds() {
            // given
            final Distribution distribution = distribution(1.0e-20);
            final RunHistory history = new RunHistory();

            // when
            final Optional<String> criterion = TerminationCriteria.DEFAULTS.check(distribution, history, 0.5);

            // then
            Assertions.assertEquals(Optional.of("no-effect-axis"), criterion);
        }
    }

    @Nested
    @DisplayName("given a step size that grew by more than 1e4")
    class GrowingStepSize {
        @Test
        public void tolXUpHolds() {
            // given
            final Distribution distribution = distribution(2.0e4);
            final RunHistory history = new RunHistory();

            // when
            final Optional<String> criterion = TerminationCriteria.DEFAULTS.check(distribution, history, 1.0);

            // then
            Assertions.assertEquals(Optional.of("tol-x-up"), criterion);
        }
    }

    @Nested
    @DisplayName("given values that no longer change")
    class FlatValues {
        @Test
        public void tolFunHoldsAfterTheHistoryLength() {
            // given: L = 10 + ceil(30 * 2 / 6) = 20
            final TerminationCriteria criteria = new TerminationCriteria(1.0e-12, 0.0, 1.0e4, 1.0e14, false, false,
                                                                         false, false, false);

            // when
            final Optional<String> early = criteria.check(distribution(0.5), history(19, 3.0), 0.5);
            final Optional<String> late = criteria.check(distribution(0.5), history(20, 3.0), 0.5);

            // then
            Assertions.assertEquals(Optional.empty(), early);
            Assertions.assertEquals(Optional.of("tol-fun"), late);
        }

        @Test
        public void equalFunValuesHoldsForEqualBestValues() {
            // given
            final TerminationCriteria criteria = new TerminationCriteria(0.0, 0.0, 1.0e4, 1.0e14, false, false, false,
                                                                         true, false);

            // when
            final Optional<String> criterion = criteria.check(distribution(0.5), history(20, 3.0), 0.5);

            // then
            Assertions.assertEquals(Optional.of("equal-fun-values"), criterion);
        }

        @Test
        public void stagnationHoldsWhenTheMediansDoNotImprove() {
            // given: at least 120 + 30 * 2 / 6 = 130 iterations
            final TerminationCriteria criteria = new TerminationCriteria(0.0, 0.0, 1.0e4, 1.0e14, false, false, false,
                                                                         false, true);
            final RunHistory improving = new RunHistory();
            for(int i = 0; i < 130; ++i) {
                improving.record(new double[] {100.0 - i, 101.0 - i});
            }

            // when
            final Optional<String> stagnating = criteria.check(distribution(0.5), history(130, 3.0), 0.5);
            final Optional<String> progressing = criteria.check(distribution(0.5), improving, 0.5);

            // then
            Assertions.assertEquals(Optional.of("stagnation"), stagnating);
            Assertions.assertEquals(Optional.empty(), progressing);
        }
    }

    @Nested
    @DisplayName("given a mean whose second coordinate absorbs small steps")
    class CoarseCoordinate {
        @Test
        public void noEffectCoordHolds() {
            // given
            final Distribution distribution = distribution(CovarianceModel.full(DIMENSION, 1), COARSE_SECOND_COORDINATE,
                                                           0.5);

            // when
            final Optional<String> criterion = only(false, true, false).check(distribution, new RunHistory(), 0.5);

            // then
            Assertions.assertEquals(Optional.of("no-effect-coord"), criterion);
        }

        @Test
        public void noEffectAxisHoldsOnlyInTheIterationOfTheAxisWithTheFullModel() {
            // given
            final Distribution distribution = distribution(CovarianceModel.full(DIMENSION, 1), COARSE_SECOND_COORDINATE,
                                                           0.5);
            final TerminationCriteria criteria = only(true, false, false);

            // when
            final Optional<String> firstAxis = criteria.check(distribution, new RunHistory(), 0.5);
            updateAtTheMean(distribution);
            final Optional<String> secondAxis = criteria.check(distribution, new RunHistory(), 0.5);
            updateAtTheMean(distribution);
            final Optional<String> firstAxisAgain = criteria.check(distribution, new RunHistory(), 0.5);

            // then
            Assertions.assertEquals(Optional.empty(), firstAxis);
            Assertions.assertEquals(Optional.of("no-effect-axis"), secondAxis);
            Assertions.assertEquals(Optional.empty(), firstAxisAgain);
        }

        @Test
        public void noEffectAxisHoldsOnlyInTheIterationOfTheAxisWithTheDiagonalModel() {
            // given
            final CovarianceModel diagonal = CovarianceModel.diagonal(DIMENSION);
            final Distribution distribution = distribution(diagonal, COARSE_SECOND_COORDINATE, 0.5);
            final TerminationCriteria criteria = only(true, false, false);

            // when
            final Optional<String> firstAxis = criteria.check(distribution, new RunHistory(), 0.5);
            updateAtTheMean(distribution);
            final Optional<String> secondAxis = criteria.check(distribution, new RunHistory(), 0.5);

            // then
            Assertions.assertEquals(Optional.empty(), firstAxis);
            Assertions.assertEquals(Optional.of("no-effect-axis"), secondAxis);
        }

        @Test
        public void theFirstCriterionOfTheOrderIsReported() {
            // given: tol-x-up holds as well, sigma grew by 2e4
            final double[] mean = {1.0, 1.0e25};
            final Distribution distribution = distribution(CovarianceModel.full(DIMENSION, 1), mean, 2.0e4);
            final TerminationCriteria tolXUpOnly = new TerminationCriteria(0.0, 0.0, 1.0e4, 1.0e14, false, false,
                                                                           false, false, false);

            // when
            final Optional<String> criterion = TerminationCriteria.DEFAULTS.check(distribution, new RunHistory(), 1.0);
            final Optional<String> tolXUp = tolXUpOnly.check(distribution, new RunHistory(), 1.0);

            // then
            Assertions.assertEquals(Optional.of("no-effect-coord"), criterion);
            Assertions.assertEquals(Optional.of("tol-x-up"), tolXUp);
        }
    }

    @Nested
    @DisplayName("given a covariance matrix with a condition number of about 1e16")
    class IllConditioned {
        private final TerminationCriteria criteria = new TerminationCriteria(0.0, 0.0, 1.0e300, 1.0e14, true, false,
                                                                             false, false, false);

        @Test
        public void conditionCovHoldsForTheFullModel() {
            // given
            final double[][] matrix = {{1.0e16, 0.0}, {0.0, 1.0}};
            final CovarianceModel covariance = new FullCovariance(matrix, 1);

            // when
            final Optional<String> criterion = criteria.check(distribution(covariance, new double[] {1.0, 1.0}, 0.5),
                                                              new RunHistory(), 0.5);

            // then
            Assertions.assertEquals(Optional.of("condition-cov"), criterion);
        }

        @Test
        public void conditionCovHoldsForTheDiagonalModel() {
            // given: C_11 = 1 + (1e8)^2
            final CovarianceModel covariance = CovarianceModel.diagonal(DIMENSION);
            covariance.update(1.0, new double[] {1.0e8, 0.0}, 1.0, new double[0][], new double[0]);

            // when
            final Optional<String> criterion = criteria.check(distribution(covariance, new double[] {1.0, 1.0}, 0.5),
                                                              new RunHistory(), 0.5);

            // then
            Assertions.assertEquals(Optional.of("condition-cov"), criterion);
        }

        @Test
        public void conditionCovIsNotCheckedWhenItIsTurnedOff() {
            // given
            final TerminationCriteria withoutCheck = new TerminationCriteria(0.0, 0.0, 1.0e300, 1.0e14, false, false,
                                                                             false, false, false);
            final double[][] matrix = {{1.0e16, 0.0}, {0.0, 1.0}};
            final CovarianceModel covariance = new FullCovariance(matrix, 1);
            final Distribution distribution = distribution(covariance, new double[] {1.0, 1.0}, 0.5);
            final RunHistory history = new RunHistory();

            // when
            final Optional<String> criterion = withoutCheck.check(distribution, history, 0.5);

            // then
            Assertions.assertEquals(Optional.empty(), criterion);
        }
    }

    @Nested
    @DisplayName("given a step size far below the tolerance of tol-x")
    class ShrunkStepSize {
        @Test
        public void tolXHolds() {
            // given
            final TerminationCriteria criteria = new TerminationCriteria(0.0, 1.0e-12, 1.0e4, 1.0e14, false, false,
                                                                         false, false, false);

            // when
            final Optional<String> criterion = criteria.check(distribution(1.0e-14), new RunHistory(), 1.0);

            // then
            Assertions.assertEquals(Optional.of("tol-x"), criterion);
        }
    }

    @Nested
    @DisplayName("given 30 000 iterations, more than the history keeps")
    class LongRun {
        /**
         * @return A history of 30 000 iterations whose values fall by 1 per iteration until
         *   the given iteration and stay then.
         */
        private static RunHistory fallingUntil(final int lastImprovement) {
            final RunHistory history = new RunHistory();
            for(int i = 0; i < 30_000; ++i) {
                final double value = Math.max(0, lastImprovement - i);
                history.record(new double[] {value, value + 1.0});
            }

            return history;
        }

        @Test
        public void stagnationLooksAtTwentyPercentOfAllIterations() {
            // given: the window is 6 000 iterations, its first 1 800 still improve
            final RunHistory history = fallingUntil(26_000);

            // when
            final Optional<String> criterion = only(false, false, true).check(distribution(0.5), history, 0.5);

            // then
            Assertions.assertEquals(Optional.empty(), criterion);
        }

        @Test
        public void stagnationHoldsWhenTheWholeWindowIsFlat() {
            // given
            final RunHistory history = fallingUntil(23_000);

            // when
            final Optional<String> criterion = only(false, false, true).check(distribution(0.5), history, 0.5);

            // then
            Assertions.assertEquals(Optional.of("stagnation"), criterion);
        }
    }
}
