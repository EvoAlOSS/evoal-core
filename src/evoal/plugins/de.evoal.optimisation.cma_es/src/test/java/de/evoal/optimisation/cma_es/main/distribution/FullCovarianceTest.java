package de.evoal.optimisation.cma_es.main.distribution;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Tests the lazy decomposition of {@link FullCovariance}: with a gap of 3, C is decomposed
 *   after every third update. Each update is C = 0.5 C + 0.5 p p^T with p = (1, 1), so C has
 *   the eigenvalues 1.5 and 0.5 after the first update, 1.75 and 0.25 after the second and
 *   1.875 and 0.125 after the third.
 */
public class FullCovarianceTest {
    private static final double[][] NO_STEPS = new double[0][];

    private static final double[] NO_WEIGHTS = new double[0];

    private static final double[] PATH = {1.0, 1.0};

    private static final double TOLERANCE = 1.0e-12;

    /**
     * Updates C the given number of times and decomposes it after each update if it is due, as
     *   every iteration of CMA-ES does before it samples.
     */
    private static void update(final CovarianceModel covariance, final int updates) {
        for(int u = 0; u < updates; ++u) {
            covariance.update(0.5, PATH, 0.5, NO_STEPS, NO_WEIGHTS);
            covariance.decomposeIfDue();
        }
    }

    @Nested
    @DisplayName("given a full covariance matrix with the decomposition gap 3")
    class GapOfThree {
        private final CovarianceModel covariance = CovarianceModel.full(2, 3);

        @Test
        public void theDecompositionChangesAfterTheThirdUpdate() {
            // when
            update(covariance, 3);

            // then
            final double expectedAxis = Math.sqrt(1.875);
            Assertions.assertEquals(expectedAxis, covariance.largestAxis(), TOLERANCE);
            Assertions.assertEquals(15.0, covariance.conditionNumber(), 1.0e-10);
        }

        @Test
        public void twoUpdatesKeepTheDecompositionOfTheIdentity() {
            // when
            update(covariance, 2);

            // then
            Assertions.assertEquals(1.0, covariance.largestAxis());
            Assertions.assertEquals(1.0, covariance.conditionNumber());
            Assertions.assertEquals(0.75, covariance.correlation(0, 1), TOLERANCE);
        }
    }
}
