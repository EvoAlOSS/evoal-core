package de.evoal.pipeline.impl.components.split;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.pipeline.api.split.RowDistance;

/**
 * The Euclidean distances of raw and scaled values ({@link EuclideanDistance},
 *   {@link StandardisedEuclideanDistance} and {@link RangeScaledEuclideanDistance}).
 */
public class ScaledEuclideanDistanceTest {
    /**
     * Rows whose features have the standard deviations 2 and √3 and the ranges 4 and 3.
     */
    private static final double[][] ROWS = {{0, 0}, {2, 0}, {4, 3}};

    private static final List<String> FEATURES = List.of("x", "y");

    private static RowDistance fitted(final RowDistance distance, final double[][] rows, final List<String> features) {
        distance.fit(rows, features);

        return distance;
    }

    @Nested
    @DisplayName("given rows of two features")
    public class GivenTwoFeatures {
        @Test
        public void theEuclideanDistanceIsThatOfTheRawValues() {
            // given
            final RowDistance distance = fitted(new EuclideanDistance(), ROWS, FEATURES);

            // when
            final double result = distance.distance(ROWS[0], ROWS[2]);

            // then: √(16 + 9)
            Assertions.assertEquals(5.0, result, 1e-12);
        }

        @Test
        public void theStandardisedDistanceDividesByTheStandardDeviations() {
            // given
            final RowDistance distance = fitted(new StandardisedEuclideanDistance(), ROWS, FEATURES);

            // when
            final double result = distance.distance(ROWS[0], ROWS[2]);

            // then: √(16 / 4 + 9 / 3)
            Assertions.assertEquals(Math.sqrt(7), result, 1e-12);
        }

        @Test
        public void theRangeScaledDistanceDividesByTheRanges() {
            // given
            final RowDistance distance = fitted(new RangeScaledEuclideanDistance(), ROWS, FEATURES);

            // when
            final double result = distance.distance(ROWS[0], ROWS[2]);

            // then: √(16 / 16 + 9 / 9)
            Assertions.assertEquals(Math.sqrt(2), result, 1e-12);
        }

        @Test
        public void equalRawDifferencesGiveEqualDistances() {
            // given: the differences (-1, -3) of the first and of the second pair, which are not equal after a
            //   division by the standard deviations
            final double[][] rows = {{0.5, 10}, {1.5, 13}, {2.5, 7}, {3.5, 10}, {0.1, 0.7}};
            final List<RowDistance> distances = List.of(new EuclideanDistance(), new StandardisedEuclideanDistance(),
                                                        new RangeScaledEuclideanDistance(),
                                                        new MahalanobisDistance());

            for(final RowDistance distance : distances) {
                // when
                distance.fit(rows, FEATURES);
                final double first = distance.distance(rows[0], rows[1]);
                final double second = distance.distance(rows[2], rows[3]);

                // then
                Assertions.assertEquals(first, second, 0.0, distance.getClass().getSimpleName());
            }
        }
    }

    @Nested
    @DisplayName("given a constant feature")
    public class GivenAConstantFeature {
        private final double[][] rows = {{0, 5}, {3, 5}, {6, 5}};

        @Test
        public void theStandardisedDistanceLeavesItOut() {
            // given
            final RowDistance distance = fitted(new StandardisedEuclideanDistance(), rows, FEATURES);

            // when
            final double result = distance.distance(rows[0], rows[1]);

            // then: 3 / 3
            Assertions.assertEquals(1.0, result, 1e-12);
        }

        @Test
        public void theRangeScaledDistanceLeavesItOut() {
            // given
            final RowDistance distance = fitted(new RangeScaledEuclideanDistance(), rows, FEATURES);

            // when
            final double result = distance.distance(rows[0], rows[1]);

            // then: 3 / 6
            Assertions.assertEquals(0.5, result, 1e-12);
        }

        @Test
        public void equalValuesWhoseMeanIsNotExactAreConstant() {
            // given: the mean of three times 0.1 is 0.10000000000000002 as a double
            final double[] values = {0.1, 0.1, 0.1};

            // when
            final double deviation = StandardisedEuclideanDistance.standardDeviationOf(values);

            // then
            Assertions.assertEquals(0.0, deviation);
        }
    }

    @Nested
    @DisplayName("given finite values whose scale overflows")
    public class GivenOverflow {
        /**
         * Rows whose values of 'x' are so far apart that their range and their standard deviation are larger than the
         *   largest double.
         */
        private final double[][] rows = {{-Double.MAX_VALUE, 0}, {0, 1}, {Double.MAX_VALUE, 3}};

        @Test
        public void aRangeThatIsNotFiniteStopsTheRun() {
            // given
            final RowDistance distance = new RangeScaledEuclideanDistance();

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> distance.fit(rows, FEATURES));

            // then
            Assertions.assertEquals("The scale of the data 'x' of 'range-scaled-euclidean-distance' is Infinity, but "
                                    + "it has to be finite: the values of the data are too large or too far apart.",
                                    e.getMessage());
        }

        @Test
        public void aStandardDeviationThatIsNotFiniteStopsTheRun() {
            // given
            final RowDistance distance = new StandardisedEuclideanDistance();

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> distance.fit(rows, FEATURES));

            // then
            Assertions.assertEquals("The scale of the data 'x' of 'standardised-euclidean-distance' is Infinity, but "
                                    + "it has to be finite: the values of the data are too large or too far apart.",
                                    e.getMessage());
        }
    }
}
