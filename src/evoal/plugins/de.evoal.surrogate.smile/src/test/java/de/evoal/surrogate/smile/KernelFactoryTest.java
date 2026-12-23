package de.evoal.surrogate.smile;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import smile.math.kernel.MercerKernel;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * The kernels that {@link KernelFactory} builds from a kernel configuration: every kernel is
 *   built from a parameter map like the one of its DL type and evaluated on two points against
 *   its formula.
 */
public class KernelFactoryTest {
    private static final double TOLERANCE = 1e-12;

    private static final double[] U = {1.0, 2.0};
    private static final double[] V = {0.5, 0.5};

    /**
     * uᵀv = 0.5 + 1.0
     */
    private static final double DOT = 1.5;

    /**
     * ‖u − v‖² = 0.25 + 2.25
     */
    private static final double SQUARED_DISTANCE = 2.5;

    private static final double DISTANCE = Math.sqrt(SQUARED_DISTANCE);

    /**
     * The first point of the gradient checks, positive for the Hellinger kernel and close enough to the second for a
     *   kernel value far from 0 at σ = 0.2.
     */
    private static final double[] GRADIENT_U = {0.3, 0.7};

    /**
     * The second point of the gradient checks.
     */
    private static final double[] GRADIENT_V = {0.5, 0.4};

    /**
     * The relative step of the central differences.
     */
    private static final double GRADIENT_STEP = 1e-6;

    /**
     * The tolerance of a derivative against its central difference, relative to the derivative if it exceeds 1.
     */
    private static final double GRADIENT_TOLERANCE = 1e-6;

    @Nested
    @DisplayName("given a 'matérn' kernel configuration")
    class Matern {
        @Test
        public void aMaternKernelWithLengthScaleAndSmoothnessIsBuilt() {
            // when
            final MercerKernel<double[]> kernel = KernelFactory.toKernel(matern(0.3, 2.5));

            // then
            final MaternKernel matern = Assertions.assertInstanceOf(MaternKernel.class, kernel);
            Assertions.assertEquals(0.3, matern.scale());
            Assertions.assertEquals(2.5, matern.smoothness());
        }

        @Test
        public void theKernelFollowsItsFormula() {
            // given: (1 + √3 d / σ) exp(−√3 d / σ) for ν = 1.5
            final double r = Math.sqrt(3.0) * DISTANCE / 2.0;

            // when / then
            assertValue((1.0 + r) * Math.exp(-r), KernelFactory.toKernel(matern(2.0, 1.5)));
        }
    }

    @Nested
    @DisplayName("given a 'pearson' kernel configuration")
    class Pearson {
        @Test
        public void theWidthAndTheTailingFactorAreNotSwapped() {
            // given: 1 / (1 + 4 ‖u − v‖² (2^(1/ω) − 1) / σ²)^ω with σ = 2 and ω = 0.5
            final double sigma = 2.0;
            final double omega = 0.5;
            final double c = 4.0 * (Math.pow(2.0, 1.0 / omega) - 1.0) / (sigma * sigma);
            final double expected = Math.pow(1.0 + c * SQUARED_DISTANCE, -omega);
            final Map<String, Object> configuration = kernel("pearson", "σ", sigma, "ω", omega);

            // when / then
            assertValue(expected, KernelFactory.toKernel(configuration));
        }
    }

    @Nested
    @DisplayName("given a 'polynomial' kernel configuration")
    class Polynomial {
        @Test
        public void theKernelIsBuiltWithoutALengthScale() {
            // given: (γ uᵀv + λ)^d with d = 2, γ = 0.5, λ = 1
            final Map<String, Object> configuration = kernel("polynomial", "degree", 2, "scale", 0.5, "offset", 1.0);

            // when / then
            assertValue(Math.pow(0.5 * DOT + 1.0, 2), KernelFactory.toKernel(configuration));
        }
    }

    @Nested
    @DisplayName("given another kernel configuration")
    class Others {
        @Test
        public void theLinearKernelIsTheDotProduct() {
            // when / then
            assertValue(DOT, KernelFactory.toKernel(kernel("linear")));
        }

        @Test
        public void theGaussianKernelFollowsItsFormula() {
            // given: exp(−‖u − v‖² / (2σ²))
            final Map<String, Object> configuration = kernel("gaussian", "σ", 2.0);

            // when / then
            assertValue(Math.exp(-SQUARED_DISTANCE / (2.0 * 4.0)), KernelFactory.toKernel(configuration));
        }

        @Test
        public void theLaplacianKernelFollowsItsFormula() {
            // when / then: exp(−‖u − v‖ / σ)
            assertValue(Math.exp(-DISTANCE / 2.0), KernelFactory.toKernel(kernel("laplacian", "σ", 2.0)));
        }

        @Test
        public void theHyperbolicTangentKernelIsBuiltWithoutALengthScale() {
            // given: tanh(γ uᵀv + λ)
            final Map<String, Object> configuration = kernel("hyperbolic-tangent", "scale", 0.5, "offset", 1.0);

            // when / then
            assertValue(Math.tanh(0.5 * DOT + 1.0), KernelFactory.toKernel(configuration));
        }

        @Test
        public void theHellingerKernelIsBuiltWithoutParameters() {
            // when / then: Σ √(u_i v_i)
            assertValue(Math.sqrt(0.5) + Math.sqrt(1.0), KernelFactory.toKernel(kernel("hellinger")));
        }

        @Test
        public void theHellingerKernelIsEvoAlsOwn() {
            // when / then
            Assertions.assertInstanceOf(HellingerKernel.class, KernelFactory.toKernel(kernel("hellinger")));
        }

        @Test
        public void theSumKernelAddsItsKernels() {
            // given
            final Map<String, Object> configuration = kernel("sum", "kernel-1", kernel("linear"),
                                                             "kernel-2", kernel("gaussian", "σ", 2.0));

            // when / then
            assertValue(DOT + Math.exp(-SQUARED_DISTANCE / 8.0), KernelFactory.toKernel(configuration));
        }

        @Test
        public void theProductKernelMultipliesItsKernels() {
            // given
            final Map<String, Object> configuration = kernel("product", "kernel-1", kernel("linear"),
                                                             "kernel-2", kernel("gaussian", "σ", 2.0));

            // when / then
            assertValue(DOT * Math.exp(-SQUARED_DISTANCE / 8.0), KernelFactory.toKernel(configuration));
        }
    }

    @Nested
    @DisplayName("given every kernel type of ml.dl")
    class EveryKernel {
        @Test
        public void everyKernelTypeHasATestConfiguration() {
            // when / then
            Assertions.assertEquals(KernelConfigurations.kernelTypesOfTheDl().stream().sorted().toList(),
                                    KernelConfigurations.EVERY_KERNEL.keySet().stream().sorted().toList());
        }

        @ParameterizedTest
        @MethodSource("de.evoal.surrogate.smile.KernelFactoryTest#kernelTypes")
        public void theKernelOfAPointWithItselfIsFinite(final String type) {
            // given
            final MercerKernel<double[]> kernel = KernelFactory.toKernel(KernelConfigurations.EVERY_KERNEL.get(type));

            // when / then
            for(final double[] x : List.of(U, V, new double[] {0.0, 0.0})) {
                final double value = kernel.k(x, x);
                Assertions.assertTrue(Double.isFinite(value), type + " at " + Arrays.toString(x) + ": " + value);
            }
        }
    }

    @Nested
    @DisplayName("given a kernel whose hyperparameters a Gaussian process fits")
    class Gradients {
        @ParameterizedTest(name = "{0}")
        @MethodSource("de.evoal.surrogate.smile.KernelFactoryTest#gradientKernels")
        public void theFirstEntryOfTheGradientIsTheKernelValue(final String name,
                                                                final Map<String, Object> configuration) {
            // given
            final MercerKernel<double[]> kernel = KernelFactory.toKernel(configuration);

            // when
            final double[] gradient = kernel.kg(GRADIENT_U, GRADIENT_V);

            // then
            final double expected = kernel.k(GRADIENT_U, GRADIENT_V);
            Assertions.assertEquals(expected, gradient[0], TOLERANCE, name);
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("de.evoal.surrogate.smile.KernelFactoryTest#gradientKernels")
        public void theDerivativesMatchCentralDifferences(final String name,
                                                          final Map<String, Object> configuration) {
            // given
            final MercerKernel<double[]> kernel = KernelFactory.toKernel(configuration);
            final double[] hyperparameters = kernel.hyperparameters();

            // when
            final double[] gradient = kernel.kg(GRADIENT_U, GRADIENT_V);

            // then
            Assertions.assertEquals(hyperparameters.length + 1, gradient.length, name);
            for(int i = 0; i < hyperparameters.length; ++i) {
                final double numeric = centralDifference(kernel, hyperparameters, i);
                final double tolerance = GRADIENT_TOLERANCE * Math.max(1.0, Math.abs(numeric));
                Assertions.assertEquals(numeric, gradient[i + 1], tolerance, name + ", hyperparameter " + i);
            }
        }
    }

    @Nested
    @DisplayName("given a kernel type that was removed")
    class RemovedKernel {
        @Test
        public void theThinPlateSplineIsNotSupported() {
            // when
            final Map<String, Object> configuration = kernel("thin-plate-spline", "σ", 0.5);
            final IllegalArgumentException thrown = Assertions.assertThrows(
                    IllegalArgumentException.class, () -> KernelFactory.toKernel(configuration));

            // then
            Assertions.assertTrue(thrown.getMessage().contains("thin-plate-spline"), thrown.getMessage());
        }
    }

    @Nested
    @DisplayName("given a kernel configuration that may contain a Hellinger kernel")
    class UsesHellinger {
        @Test
        public void aHellingerKernelIsFound() {
            // when / then
            Assertions.assertTrue(KernelFactory.usesHellingerKernel(kernel("hellinger")));
        }

        @Test
        public void aHellingerKernelInsideASumOfAProductIsFound() {
            // given
            final Map<String, Object> product = kernel("product", "kernel-1", kernel("gaussian", "σ", 1.0),
                                                       "kernel-2", kernel("hellinger"));
            final Map<String, Object> sum = kernel("sum", "kernel-1", kernel("linear"), "kernel-2", product);

            // when / then
            Assertions.assertTrue(KernelFactory.usesHellingerKernel(sum));
        }

        @Test
        public void otherKernelsAreNotHellinger() {
            // given
            final Map<String, Object> sum = kernel("sum", "kernel-1", kernel("linear"),
                                                   "kernel-2", kernel("gaussian", "σ", 1.0));

            // when / then
            Assertions.assertFalse(KernelFactory.usesHellingerKernel(sum));
        }
    }

    static Stream<String> kernelTypes() {
        return KernelConfigurations.EVERY_KERNEL.keySet().stream();
    }

    /**
     * @return Every kernel of {@link KernelConfigurations#EVERY_KERNEL} and the kernels whose gradient Smile 5.0.1
     *   computes wrongly (Matérn ν 1.5 and 2.5, Pearson, polynomial and product), each with its name.
     */
    static Stream<Arguments> gradientKernels() {
        final Stream<Arguments> everyKernel = KernelConfigurations.EVERY_KERNEL.entrySet()
                                                                               .stream()
                                                                               .map(KernelFactoryTest::toArguments);
        final Map<String, Object> polynomial = kernel("polynomial", "degree", 3, "scale", 0.7, "offset", 0.5);
        final Map<String, Object> pearson = kernel("pearson", "σ", 0.8, "ω", 1.3);
        final Stream<Arguments> others = Stream.of(
                Arguments.of("matérn ν 0.5", matern(0.8, 0.5)),
                Arguments.of("matérn ν 1.5", matern(0.8, 1.5)),
                Arguments.of("matérn ν 2.5", matern(0.8, 2.5)),
                Arguments.of("pearson σ 0.8, ω 1.3", pearson),
                Arguments.of("polynomial degree 3", polynomial),
                Arguments.of("hyperbolic-tangent", kernel("hyperbolic-tangent", "scale", 0.7, "offset", 0.5)),
                Arguments.of("gaussian · laplacian", kernel("product", "kernel-1", kernel("gaussian", "σ", 0.8),
                                                            "kernel-2", kernel("laplacian", "σ", 0.6))),
                Arguments.of("matérn + polynomial", kernel("sum", "kernel-1", matern(0.8, 1.5),
                                                           "kernel-2", polynomial)),
                Arguments.of("pearson · polynomial", kernel("product", "kernel-1", pearson,
                                                            "kernel-2", polynomial)));

        return Stream.concat(everyKernel, others);
    }

    private static Arguments toArguments(final Map.Entry<String, Map<String, Object>> entry) {
        final String name = entry.getKey();
        final Map<String, Object> configuration = entry.getValue();

        return Arguments.of(name, configuration);
    }

    /**
     * @return The central difference of the kernel value at {@link #GRADIENT_U} and {@link #GRADIENT_V} in the
     *   hyperparameter with the index.
     */
    private static double centralDifference(final MercerKernel<double[]> kernel, final double[] hyperparameters,
                                            final int index) {
        final double step = GRADIENT_STEP * Math.max(1.0, Math.abs(hyperparameters[index]));
        final double[] up = hyperparameters.clone();
        final double[] down = hyperparameters.clone();
        up[index] += step;
        down[index] -= step;
        final MercerKernel<double[]> upper = kernel.of(up);
        final MercerKernel<double[]> lower = kernel.of(down);
        final double upperValue = upper.k(GRADIENT_U, GRADIENT_V);
        final double lowerValue = lower.k(GRADIENT_U, GRADIENT_V);

        return (upperValue - lowerValue) / (2.0 * step);
    }

    private static void assertValue(final double expected, final MercerKernel<double[]> kernel) {
        Assertions.assertEquals(expected, kernel.k(U, V), TOLERANCE);
    }

    private static Map<String, Object> matern(final double sigma, final double nu) {
        return kernel("matérn", KernelFactory.SIGMA_PARAMETER, sigma, "ν", nu);
    }

    private static Map<String, Object> kernel(final String type, final Object... namesAndValues) {
        return KernelConfigurations.kernel(type, namesAndValues);
    }
}
