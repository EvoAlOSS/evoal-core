package de.evoal.pipeline.impl.components.distributions;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The quantile function Φ⁻¹ of {@link StandardNormal} (AS 241), checked against known
 *   values and against Φ, which Commons Math computes independently.
 */
public class StandardNormalTest {
    @Nested
    @DisplayName("given probabilities with known quantiles")
    class KnownQuantiles {
        @Test
        public void theBoundsMapToInfinity() {
            // when
            final double lower = StandardNormal.quantile(0.0);
            final double upper = StandardNormal.quantile(1.0);

            // then
            Assertions.assertEquals(Double.NEGATIVE_INFINITY, lower);
            Assertions.assertEquals(Double.POSITIVE_INFINITY, upper);
        }

        @Test
        public void theCentralQuantilesHaveTheirKnownValues() {
            // when
            final double median = StandardNormal.quantile(0.5);
            final double upper = StandardNormal.quantile(0.975);
            final double lower = StandardNormal.quantile(0.025);

            // then
            Assertions.assertEquals(0.0, median);
            Assertions.assertEquals(1.959963984540054, upper, 1e-15);
            Assertions.assertEquals(-1.959963984540054, lower, 1e-15);
        }
    }

    @Nested
    @DisplayName("given probabilities in the tails")
    class Tails {
        @Test
        public void smallProbabilitiesKeepTheirRelativePrecision() {
            for(final double p : new double[] {1e-3, 1e-10, 1e-16, 1e-50, 1e-300}) {
                // when
                final double z = StandardNormal.quantile(p);

                // then
                Assertions.assertEquals(1.0, StandardNormal.cdf(z) / p, 1e-12, "p = " + p);
            }
        }

        @Test
        public void theQuantileIsSymmetric() {
            for(final double p : new double[] {1e-6, 0.01, 0.2, 0.4}) {
                // when
                final double lower = StandardNormal.quantile(p);
                final double upper = StandardNormal.quantile(1.0 - p);

                // then
                Assertions.assertEquals(-lower, upper, 1e-9);
            }
        }
    }
}
