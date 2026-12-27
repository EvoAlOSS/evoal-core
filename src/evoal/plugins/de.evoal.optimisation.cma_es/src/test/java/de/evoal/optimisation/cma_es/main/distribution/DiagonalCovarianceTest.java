package de.evoal.optimisation.cma_es.main.distribution;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Tests {@link DiagonalCovariance}, the covariance matrix of sep-CMA-ES, and the floor that
 *   keeps its condition number at most 1e20.
 */
public class DiagonalCovarianceTest {
    private static final double[][] NO_STEPS = new double[0][];

    private static final double[] NO_WEIGHTS = new double[0];

    @Nested
    @DisplayName("given an update that leaves a variance far below the largest one")
    class FarBelow {
        private final CovarianceModel covariance = CovarianceModel.diagonal(2);

        @Test
        public void theVarianceIsRaisedToTheLargestOneDividedBy1e20() {
            // given
            final double[] path = {1.0e10, 0.0};

            // when
            covariance.update(1.0e-30, path, 1.0, NO_STEPS, NO_WEIGHTS);

            // then
            Assertions.assertEquals(1.0e20, covariance.variance(0));
            Assertions.assertEquals(1.0, covariance.variance(1));
            Assertions.assertEquals(1.0e20, covariance.conditionNumber());
        }
    }

    @Nested
    @DisplayName("given an update that keeps the variances within the condition number 1e20")
    class Within {
        private final CovarianceModel covariance = CovarianceModel.diagonal(2);

        @Test
        public void theVariancesAreThoseOfTheUpdate() {
            // given
            final double[] path = {2.0, 0.0};

            // when
            covariance.update(0.5, path, 1.0, NO_STEPS, NO_WEIGHTS);

            // then
            Assertions.assertEquals(4.5, covariance.variance(0));
            Assertions.assertEquals(0.5, covariance.variance(1));
            Assertions.assertEquals(9.0, covariance.conditionNumber());
        }
    }
}
