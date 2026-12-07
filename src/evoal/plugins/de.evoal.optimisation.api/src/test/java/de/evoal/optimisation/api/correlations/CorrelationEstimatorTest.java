package de.evoal.optimisation.api.correlations;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import de.evoal.languages.v202704.base.definitions.ScaleType;

/**
 * The estimates of the {@link CorrelationEstimator}. The reference values of the confidence
 *   intervals were computed independently from the formulas (Python, statistics.NormalDist).
 *   For the Pearson correlation it is the interval of R's cor.test.
 */
public class CorrelationEstimatorTest {
    private static final double[] LINEAR_X = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10};

    private static final double[] LINEAR_Y = {2.1, 3.9, 6.2, 7.8, 9.9, 12.5, 13.1, 16.4, 17.2, 21.0};

    private static final double[] RANK_X = {1, 2, 3, 4, 5, 6, 7, 8};

    private static final double[] RANK_Y = {2, 1, 4, 3, 6, 5, 8, 8};

    @Nested
    @DisplayName("given a few pairs of values")
    class FewPairs {
        @Test
        public void equalValuesGetTheAverageOfTheirRanks() {
            // given
            final double[] values = {0.1, 7.0, 7.0, 9.0};

            // when
            final double[] ranks = CorrelationEstimator.ranks(values);

            // then
            final double[] expected = {1.0, 2.5, 2.5, 4.0};
            Assertions.assertArrayEquals(expected, ranks);
        }

        @Test
        public void pearsonIsOneForAnIncreasingLinearRelation() {
            // given
            final double[] first = {1, 2, 3};
            final double[] increasing = {2, 4, 6};
            final double[] decreasing = {3, 2, 1};

            // when
            final double increasingCoefficient = CorrelationEstimator.pearson(first, increasing);
            final double decreasingCoefficient = CorrelationEstimator.pearson(first, decreasing);

            // then
            Assertions.assertEquals(1.0, increasingCoefficient, 1e-12);
            Assertions.assertEquals(-1.0, decreasingCoefficient, 1e-12);
        }

        @Test
        public void pearsonIsUndefinedForAConstantFeatureOrOneValue() {
            // given
            final double[] first = {1, 2, 3};
            final double[] constant = {5, 5, 5};
            final double[] oneFirst = {1};
            final double[] oneSecond = {2};

            // when
            final Double constantCoefficient = CorrelationEstimator.pearson(first, constant);
            final Double oneValueCoefficient = CorrelationEstimator.pearson(oneFirst, oneSecond);

            // then
            Assertions.assertNull(constantCoefficient);
            Assertions.assertNull(oneValueCoefficient);
        }
    }

    @Nested
    @DisplayName("given ten pairs of an almost linear relation")
    class LinearRelation {
        @Test
        public void aConstantFeatureHasNoCoefficient() {
            // given
            final double[] constant = {5, 5, 5, 5, 5, 5, 5, 5, 5, 5};

            // when
            final CorrelationEstimate estimate = CorrelationEstimator.estimate(CorrelationKind.LINEAR, LINEAR_X,
                                                                               constant, 0.95,
                                                                               RankStandardError.BONETT_WRIGHT);

            // then
            final Double coefficient = estimate.coefficient();
            final Double lower = estimate.confidenceLower();
            Assertions.assertNull(coefficient);
            Assertions.assertNull(lower);
        }

        @Test
        public void aPerfectCorrelationHasAPointInterval() {
            // when
            final CorrelationEstimate estimate = CorrelationEstimator.estimate(CorrelationKind.LINEAR, LINEAR_X,
                                                                               LINEAR_X, 0.95,
                                                                               RankStandardError.BONETT_WRIGHT);

            // then
            final Double lower = estimate.confidenceLower();
            final Double upper = estimate.confidenceUpper();
            Assertions.assertEquals(1.0, lower, 1e-12);
            Assertions.assertEquals(1.0, upper, 1e-12);
        }

        @Test
        public void nominalKindsAndInvalidLevelsAreRejected() {
            // when
            final Executable nominal = () -> CorrelationEstimator.estimate(CorrelationKind.NOMINAL, LINEAR_X,
                                                                           LINEAR_Y, 0.95,
                                                                           RankStandardError.BONETT_WRIGHT);
            final Executable levelOfOne = () -> CorrelationEstimator.estimate(CorrelationKind.LINEAR, LINEAR_X,
                                                                              LINEAR_Y, 1.0,
                                                                              RankStandardError.BONETT_WRIGHT);
            final Executable differentLengths = () -> CorrelationEstimator.estimate(CorrelationKind.LINEAR, LINEAR_X,
                                                                                    RANK_Y, 0.95,
                                                                                    RankStandardError.BONETT_WRIGHT);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, nominal);
            Assertions.assertThrows(IllegalArgumentException.class, levelOfOne);
            Assertions.assertThrows(IllegalArgumentException.class, differentLengths);
        }

        @Test
        public void thePearsonIntervalUsesFishersVariance() {
            // when
            final CorrelationEstimate estimate = CorrelationEstimator.estimate(CorrelationKind.LINEAR, LINEAR_X,
                                                                               LINEAR_Y, 0.95,
                                                                               RankStandardError.BONETT_WRIGHT);

            // then
            final int n = estimate.n();
            final Double coefficient = estimate.coefficient();
            final Double lower = estimate.confidenceLower();
            final Double upper = estimate.confidenceUpper();
            Assertions.assertEquals(10, n);
            Assertions.assertEquals(0.9956358982969217, coefficient, 1e-12);
            Assertions.assertEquals(0.9809395711258976, lower, 1e-9);
            Assertions.assertEquals(0.9990064725507297, upper, 1e-9);
        }
    }

    @Nested
    @DisplayName("given eight ranked pairs with a tie")
    class RankedPairs {
        @Test
        public void theSpearmanIntervalUsesTheChosenVariance() {
            // when
            final CorrelationEstimate bonettWright = CorrelationEstimator.estimate(CorrelationKind.RANK, RANK_X,
                                                                                   RANK_Y, 0.9,
                                                                                   RankStandardError.BONETT_WRIGHT);
            final RankStandardError fiellerHartleyPearson = RankStandardError.FIELLER_HARTLEY_PEARSON;
            final CorrelationEstimate fieller = CorrelationEstimator.estimate(CorrelationKind.RANK, RANK_X, RANK_Y,
                                                                              0.9, fiellerHartleyPearson);

            // then
            final Double bonettWrightCoefficient = bonettWright.coefficient();
            final Double bonettWrightLower = bonettWright.confidenceLower();
            final Double bonettWrightUpper = bonettWright.confidenceUpper();
            final Double fiellerCoefficient = fieller.coefficient();
            final Double fiellerLower = fieller.confidenceLower();
            final Double fiellerUpper = fieller.confidenceUpper();

            Assertions.assertEquals(0.9221722216732094, bonettWrightCoefficient, 1e-12);
            Assertions.assertEquals(0.6201094960730793, bonettWrightLower, 1e-9);
            Assertions.assertEquals(0.9861140757363143, bonettWrightUpper, 1e-9);
            Assertions.assertEquals(bonettWrightCoefficient, fiellerCoefficient);
            Assertions.assertEquals(0.6889786735986791, fiellerLower, 1e-9);
            Assertions.assertEquals(0.9823518409874497, fiellerUpper, 1e-9);
        }
    }

    @Nested
    @DisplayName("given three pairs")
    class ThreePairs {
        @Test
        public void atMostThreePairsHaveNoInterval() {
            // given
            final double[] first = {1, 2, 3};
            final double[] second = {1, 3, 2};

            // when
            final CorrelationEstimate estimate = CorrelationEstimator.estimate(CorrelationKind.LINEAR, first, second,
                                                                               0.95,
                                                                               RankStandardError.BONETT_WRIGHT);

            // then
            final int n = estimate.n();
            final Double coefficient = estimate.coefficient();
            final Double lower = estimate.confidenceLower();
            final Double upper = estimate.confidenceUpper();

            Assertions.assertEquals(3, n);
            Assertions.assertNotNull(coefficient);
            Assertions.assertNull(lower);
            Assertions.assertNull(upper);
        }
    }

    @Nested
    @DisplayName("given the scales of two features")
    class Scales {
        @Test
        public void theKindFollowsFromTheScales() {
            // when
            final CorrelationKind quotientAndCardinal = CorrelationKind.of(ScaleType.QUOTIENT, ScaleType.CARDINAL);
            final CorrelationKind unknownAndNone = CorrelationKind.of(ScaleType.UNKNOWN, null);
            final CorrelationKind ordinalAndQuotient = CorrelationKind.of(ScaleType.ORDINAL, ScaleType.QUOTIENT);
            final CorrelationKind ordinalAndNominal = CorrelationKind.of(ScaleType.ORDINAL, ScaleType.NOMINAL);

            // then
            Assertions.assertEquals(CorrelationKind.LINEAR, quotientAndCardinal);
            Assertions.assertEquals(CorrelationKind.LINEAR, unknownAndNone);
            Assertions.assertEquals(CorrelationKind.RANK, ordinalAndQuotient);
            Assertions.assertEquals(CorrelationKind.NOMINAL, ordinalAndNominal);
        }
    }

    @Nested
    @DisplayName("given the type names of the standard errors of rank correlations")
    class TypeNames {
        @Test
        public void methodsAreFoundByTheirTypeName() {
            // when
            final RankStandardError bonettWright = RankStandardError.ofTypeName("bonett-wright");
            final RankStandardError fieller = RankStandardError.ofTypeName("fieller-hartley-pearson");
            final Executable unknown = () -> RankStandardError.ofTypeName("fisher");

            // then
            Assertions.assertEquals(RankStandardError.BONETT_WRIGHT, bonettWright);
            Assertions.assertEquals(RankStandardError.FIELLER_HARTLEY_PEARSON, fieller);
            Assertions.assertThrows(IllegalArgumentException.class, unknown);
        }
    }
}
