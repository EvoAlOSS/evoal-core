package de.evoal.surrogate.smile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import de.evoal.core.api.languages.paths.PathEvaluator;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.base.expressions.PathExpression;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import smile.math.kernel.MercerKernel;

/**
 * EvoAl's {@link HellingerKernel}: its values on non-negative vectors, the error on a negative
 *   product, its hyperparameters, and the {@code @Requires} of {@code 'hellinger'} in
 *   {@code ml.dl} that allows it in a {@code 'gaussian-process'} only.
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

    @Nested
    @DisplayName("given an MLL file with a 'hellinger' kernel")
    class Placement {
        /**
         * @return What the path of the {@code @Requires} of {@code 'hellinger'} selects for each
         *   Hellinger kernel of the file, as the constraint validator evaluates it.
         */
        private List<List<Object>> selections(final String file) {
            final EObject module = LanguageHelper.loadFromClasspath("de/evoal/surrogate/smile/kernels/" + file);
            final List<Instance> hellingers = streamOf(module).filter(Instance.class::isInstance)
                                                               .map(Instance.class::cast)
                                                               .filter(instance -> isNamed(instance, "hellinger"))
                                                               .toList();
            Assertions.assertFalse(hellingers.isEmpty(), "no hellinger kernel in " + file);

            return hellingers.stream()
                             .map(hellinger -> PathEvaluator.evaluate(requiredPath(hellinger), hellinger))
                             .toList();
        }

        private static boolean isNamed(final Instance instance, final String name) {
            return name.equals(instance.getDefinition().getName());
        }

        private static String requiredPath(final Instance hellinger) {
            final Instance requires = hellinger.getDefinition()
                                               .getConstraints()
                                               .stream()
                                               .filter(Instance.class::isInstance)
                                               .map(Instance.class::cast)
                                               .filter(constraint -> isNamed(constraint, "Requires"))
                                               .findFirst()
                                               .orElseThrow(() -> new AssertionError("'hellinger' has no @Requires"));

            final EObject value = requires.findAttribute("selection").getValue();

            return Stream.concat(Stream.of(value), streamOf(value))
                         .filter(PathExpression.class::isInstance)
                         .map(PathExpression.class::cast)
                         .findFirst()
                         .orElseThrow(() -> new AssertionError("the @Requires of 'hellinger' has no path"))
                         .getPath();
        }

        private static Stream<EObject> streamOf(final EObject root) {
            final List<EObject> contents = new ArrayList<>();
            EcoreUtil.<EObject>getAllContents(root, true).forEachRemaining(contents::add);

            return contents.stream();
        }

        @ParameterizedTest
        @ValueSource(strings = {"gp-hellinger.mll", "gp-product-hellinger.mll"})
        public void aGaussianProcessAllowsIt(final String file) {
            // when / then
            selections(file).forEach(selected -> Assertions.assertFalse(selected.isEmpty(), file));
        }

        @ParameterizedTest
        @ValueSource(strings = {"svr-hellinger.mll", "svr-sum-hellinger.mll"})
        public void anEpsilonSvrRejectsIt(final String file) {
            // when / then
            selections(file).forEach(selected -> Assertions.assertTrue(selected.isEmpty(), file + ": " + selected));
        }
    }
}
