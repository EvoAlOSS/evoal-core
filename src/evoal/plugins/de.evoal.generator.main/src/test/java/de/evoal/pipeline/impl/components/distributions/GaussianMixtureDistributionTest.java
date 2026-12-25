package de.evoal.pipeline.impl.components.distributions;

import java.util.random.RandomGenerator;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.random.RandomService;

/**
 * The Gaussian mixture. The expected quantiles come from a bisection in Python with
 *   Φ(x) = erfc(−x/√2)/2, independent of Commons Math.
 */
public class GaussianMixtureDistributionTest {
    private static RandomGenerator seeded(final long seed) {
        return RandomStreams.of(RandomService.withSeed(seed)).forNewInstance("test");
    }

    @Nested
    @DisplayName("given the mixture 0.3·N(0, 1) + 0.7·N(5, 2²)")
    class TwoComponents {
        private final GaussianMixtureDistribution mixture =
                new GaussianMixtureDistribution(new double[] {0.3, 0.7}, new double[] {0.0, 5.0},
                                                new double[] {1.0, 2.0}, seeded(1));

        @Test
        public void theBoundsMapToInfinity() {
            // when
            final double lower = mixture.quantile(0.0);
            final double upper = mixture.quantile(1.0);

            // then
            Assertions.assertEquals(Double.NEGATIVE_INFINITY, lower);
            Assertions.assertEquals(Double.POSITIVE_INFINITY, upper);
        }

        @Test
        public void theQuantileInvertsTheDistributionFunction() {
            // when, then
            Assertions.assertEquals(0.810306400283141, mixture.quantile(0.25), 1e-10);
            Assertions.assertEquals(3.8682405726997566, mixture.quantile(0.5), 1e-10);
            Assertions.assertEquals(7.13514104775812, mixture.quantile(0.9), 1e-10);
        }

        @Test
        public void theSamplesHaveTheMixtureMean() {
            // given
            final GaussianMixtureDistribution distribution =
                    new GaussianMixtureDistribution(new double[] {0.3, 0.7}, new double[] {0.0, 5.0},
                                                    new double[] {1.0, 2.0}, seeded(9));

            // when
            double sum = 0.0;
            for(int i = 0; i < 20000; ++i) {
                sum += distribution.sample()[0];
            }

            // then
            Assertions.assertEquals(3.5, sum / 20000, 0.05);
        }

        @Test
        public void theTailsKeepTheirPrecision() {
            // when, then
            Assertions.assertEquals(-8.969155214299983, mixture.quantile(1e-12), 1e-9);
            Assertions.assertEquals(16.879204673457615, mixture.quantile(1.0 - 1e-9), 1e-6);
        }
    }

    @Nested
    @DisplayName("given a mixture of one component")
    class OneComponent {
        @Test
        public void itIsTheNormalDistribution() {
            // given
            final GaussianMixtureDistribution single =
                    new GaussianMixtureDistribution(new double[] {1.0}, new double[] {2.0}, new double[] {3.0},
                                                    seeded(1));
            final NormalDistribution normal = new NormalDistribution(2.0, 3.0, seeded(1));

            for(final double p : new double[] {1e-6, 0.1, 0.5, 0.8, 0.999}) {
                // when
                final double expected = normal.quantile(p);
                final double quantile = single.quantile(p);

                // then
                Assertions.assertEquals(expected, quantile, 1e-9, "p = " + p);
            }
        }
    }

    @Nested
    @DisplayName("given invalid components")
    class InvalidComponents {
        @Test
        public void theyAreRejected() {
            // when, then
            Assertions.assertThrows(IllegalArgumentException.class, () -> new GaussianMixtureDistribution(
                    new double[] {0.5, 0.5}, new double[] {0.0}, new double[] {1.0, 1.0}, seeded(1)));
            Assertions.assertThrows(IllegalArgumentException.class, () -> new GaussianMixtureDistribution(
                    new double[] {0.5, 0.4}, new double[] {0.0, 1.0}, new double[] {1.0, 1.0}, seeded(1)));
            Assertions.assertThrows(IllegalArgumentException.class, () -> new GaussianMixtureDistribution(
                    new double[] {1.5, -0.5}, new double[] {0.0, 1.0}, new double[] {1.0, 1.0}, seeded(1)));
            Assertions.assertThrows(IllegalArgumentException.class, () -> new GaussianMixtureDistribution(
                    new double[] {0.5, 0.5}, new double[] {0.0, 1.0}, new double[] {1.0, 0.0}, seeded(1)));
        }
    }
}
