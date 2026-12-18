package de.evoal.surrogate.smile;

import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import smile.math.kernel.MercerKernel;

/**
 * EvoAl's {@link HellingerKernel}: its values on non-negative vectors, the error on a negative
 *   product and its hyperparameters. {@code evoal-lang} checks the {@code @Requires} of
 *   {@code 'hellinger'}, which allows it in a {@code 'gaussian-process'} only.
 */
public class HellingerKernelTest {
    private final HellingerKernel kernel = new HellingerKernel();

    @Nested
    @DisplayName("given two non-negative vectors")
    class NonNegative {
        @Test
        public void theKernelIsTheSumOfTheRootsOfTheProducts() {
            // given
            final double[] u = {1.0, 2.0, 0.0};
            final double[] v = {0.5, 0.5, 3.0};

            // when
            final double value = kernel.k(u, v);

            // then
            Assertions.assertEquals(Math.sqrt(0.5) + Math.sqrt(1.0) + 0.0, value, 1e-12);
        }

        @Test
        public void theKernelOfAVectorWithItselfIsTheSumOfItsComponents() {
            // when / then
            Assertions.assertEquals(3.0, kernel.k(new double[] {1.0, 2.0}, new double[] {1.0, 2.0}), 1e-12);
        }
    }

    @Nested
    @DisplayName("given a negative product of two components")
    class NegativeProduct {
        @Test
        public void theKernelFailsNamingTheComponent() {
            // when
            final double[] u = {1.0, -2.0};
            final double[] v = {0.5, 0.5};
            final IllegalArgumentException thrown = Assertions.assertThrows(IllegalArgumentException.class,
                                                                            () -> kernel.k(u, v));

            // then
            Assertions.assertTrue(thrown.getMessage().contains("component 1"), thrown.getMessage());
            Assertions.assertTrue(thrown.getMessage().contains("non-negative"), thrown.getMessage());
        }

        @Test
        public void vectorsOfDifferentLengthAreRejected() {
            // given
            final double[] u = {1.0};
            final double[] v = {1.0, 2.0};

            // when / then
            Assertions.assertThrows(IllegalArgumentException.class, () -> kernel.k(u, v));
        }
    }

    @Nested
    @DisplayName("given hyperparameters set by Smile")
    class Hyperparameters {
        @Test
        public void theKernelHasNone() {
            // when / then
            Assertions.assertEquals(0, kernel.hyperparameters().length);
        }

        @Test
        public void ofReturnsTheKernelItself() {
            // when / then
            Assertions.assertSame(kernel, kernel.of(new double[0]));
        }

        @Test
        public void insideASumTheHellingerKernelIsKept() {
            // given: the sum of a Hellinger and a Gaussian kernel with σ = 2, as Smile's fit sets it
            final Map<String, Object> hellinger = KernelConfigurations.kernel("hellinger");
            final Map<String, Object> gaussian = KernelConfigurations.kernel("gaussian", "σ", 1.0);
            final Map<String, Object> configuration = KernelConfigurations.kernel("sum", "kernel-1", hellinger,
                                                                                  "kernel-2", gaussian);
            final MercerKernel<double[]> sum = KernelFactory.toKernel(configuration);

            // when
            final MercerKernel<double[]> fitted = sum.of(new double[] {2.0});

            // then: Σ √(u_i v_i) + exp(−‖u − v‖² / (2σ²)), not uᵀv + ...
            final double[] u = {1.0, 2.0};
            final double[] v = {0.5, 0.5};
            Assertions.assertEquals(Math.sqrt(0.5) + Math.sqrt(1.0) + Math.exp(-2.5 / 8.0), fitted.k(u, v), 1e-12);
        }

        @Test
        public void insideAProductTheHellingerKernelIsKept() {
            // given
            final Map<String, Object> gaussian = KernelConfigurations.kernel("gaussian", "σ", 1.0);
            final Map<String, Object> hellinger = KernelConfigurations.kernel("hellinger");
            final Map<String, Object> configuration = KernelConfigurations.kernel("product", "kernel-1", gaussian,
                                                                                  "kernel-2", hellinger);
            final MercerKernel<double[]> product = KernelFactory.toKernel(configuration);

            // when
            final MercerKernel<double[]> fitted = product.of(new double[] {2.0});

            // then
            final double[] u = {1.0, 2.0};
            final double[] v = {0.5, 0.5};
            Assertions.assertEquals(Math.exp(-2.5 / 8.0) * (Math.sqrt(0.5) + Math.sqrt(1.0)), fitted.k(u, v), 1e-12);
        }
    }
}
