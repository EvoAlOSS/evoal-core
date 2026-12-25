package de.evoal.pipeline.impl.components.split;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The distance of Mahalanobis ({@link MahalanobisDistance}).
 */
public class MahalanobisDistanceTest {
    private static final List<String> FEATURES = List.of("x", "y");

    @Nested
    @DisplayName("given correlated features")
    public class GivenCorrelatedFeatures {
        /**
         * Rows with the covariance matrix S = [[2/3, 2/3], [2/3, 4/3]], whose inverse is [[3, -1.5], [-1.5, 1.5]].
         */
        private final double[][] rows = {{0, 0}, {2, 2}, {1, 0}, {1, 2}};

        @Test
        public void theDistanceUsesTheInverseOfTheCovarianceMatrix() {
            // given
            final MahalanobisDistance distance = new MahalanobisDistance();
            distance.fit(rows, FEATURES);

            // when
            final double diagonal = distance.distance(rows[0], rows[1]);
            final double vertical = distance.distance(rows[2], rows[3]);

            // then: (2, 2) S⁻¹ (2, 2)ᵀ = 12 - 12 + 6 and (0, 2) S⁻¹ (0, 2)ᵀ = 6
            Assertions.assertEquals(Math.sqrt(6), diagonal, 1e-12);
            Assertions.assertEquals(Math.sqrt(6), vertical, 1e-12);
        }
    }

    @Nested
    @DisplayName("given a covariance matrix without an inverse")
    public class GivenNoInverse {
        @Test
        public void collinearFeaturesStopTheRun() {
            // given
            final double[][] rows = {{0, 1}, {1, 3}, {2, 5}};
            final MahalanobisDistance distance = new MahalanobisDistance();

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> distance.fit(rows, FEATURES));

            // then
            Assertions.assertEquals("The covariance matrix of the data 'x' and 'y' of 'mahalanobis-distance' has no "
                                    + "inverse: the data are collinear, one is a linear combination of others.",
                                    e.getMessage());
        }

        @Test
        public void aConstantFeatureStopsTheRun() {
            // given
            final double[][] rows = {{0, 5}, {1, 5}, {3, 5}};
            final MahalanobisDistance distance = new MahalanobisDistance();

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> distance.fit(rows, FEATURES));

            // then
            Assertions.assertEquals("The covariance matrix of the data 'x' and 'y' of 'mahalanobis-distance' has no "
                                    + "inverse: 'y' is constant.",
                                    e.getMessage());
        }

        @Test
        public void noMoreRowsThanFeaturesStopTheRun() {
            // given
            final double[][] rows = {{0, 1}, {1, 3}};
            final MahalanobisDistance distance = new MahalanobisDistance();

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> distance.fit(rows, FEATURES));

            // then
            Assertions.assertEquals("The covariance matrix of the data 'x' and 'y' of 'mahalanobis-distance' has no "
                                    + "inverse: there are too few rows, 2 rows for 2 features, but it needs at least "
                                    + "3.",
                                    e.getMessage());
        }
    }

    @Nested
    @DisplayName("given finite values whose statistics overflow")
    public class GivenOverflow {
        @Test
        public void aMeanThatIsNotFiniteStopsTheRun() {
            // given: the sum of the values of 'x' is larger than the largest double
            final double[][] rows = {{Double.MAX_VALUE, 0}, {Double.MAX_VALUE, 1}, {0, 3}};
            final MahalanobisDistance distance = new MahalanobisDistance();

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> distance.fit(rows, FEATURES));

            // then
            Assertions.assertEquals("The mean of the data 'x' of 'mahalanobis-distance' is Infinity, but it has to be "
                                    + "finite: the values of the data are too large.",
                                    e.getMessage());
        }

        @Test
        public void aStandardDeviationThatIsNotFiniteStopsTheRun() {
            // given: the mean of 'y' is 0, but the squares of the differences are larger than the largest double
            final double[][] rows = {{0, -1e200}, {1, 0}, {3, 1e200}};
            final MahalanobisDistance distance = new MahalanobisDistance();

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> distance.fit(rows, FEATURES));

            // then
            Assertions.assertEquals("The standard deviation of the data 'y' of 'mahalanobis-distance' is Infinity, but "
                                    + "it has to be finite: the values of the data are too large or too far apart.",
                                    e.getMessage());
        }
    }
}
