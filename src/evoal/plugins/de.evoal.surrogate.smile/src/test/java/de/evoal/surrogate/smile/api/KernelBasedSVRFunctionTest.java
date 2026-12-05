package de.evoal.surrogate.smile.api;

import de.evoal.core.api.ecore.misc.ConcurrentEClassAccess;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import smile.math.kernel.GaussianKernel;
import smile.regression.KernelMachine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

/**
 * An ε-SVR model: its use by several threads (#293) and a stored standard deviation of 0.
 */
public class KernelBasedSVRFunctionTest {
    private final EAttribute x = attribute("x:0");

    private final EAttribute y = attribute("y:0");

    private final Space data = space(x, y);

    /**
     * A kernel machine with three support vectors and normalised inputs and outputs.
     */
    private final KernelBasedSVRFunction function = new KernelBasedSVRFunction(
            data.subSpace(List.of(x)),
            data.subSpace(List.of(y)),
            Map.of(),
            new KernelMachine<>(new GaussianKernel(0.5), new double[][] {{-1.0}, {0.0}, {1.0}}, new double[] {0.5, -1.0, 2.0}, 0.25),
            2.0,
            new double[] {5.0}, new double[] {2.0},
            new double[] {100.0}, new double[] {10.0});

    @Nested
    @DisplayName("given several threads")
    class SeveralThreads {
        @Test
        public void itIsThreadSafe() {
            // when / then
            Assertions.assertTrue(function.isThreadSafe());
        }

        @Test
        public void predictionsInParallelEqualTheSequentialOnes() throws Exception {
            // given
            final List<TypedEObject> inputs = IntStream.range(0, 1000)
                                                       .mapToObj(i -> at(i / 100.0))
                                                       .toList();
            final List<Double> sequential = inputs.stream().map(input -> predict(function, input)).toList();

            // when
            ConcurrentEClassAccess.prepare(data.getEClass());
            final List<Callable<Double>> tasks = inputs.stream()
                                                       .<Callable<Double>>map(input -> () -> predict(function, input))
                                                       .toList();
            final List<Double> parallel = new ArrayList<>();
            try(final ExecutorService threads = Executors.newFixedThreadPool(8)) {
                for(final Future<Double> future : threads.invokeAll(tasks)) {
                    parallel.add(future.get());
                }
            }

            // then
            Assertions.assertEquals(sequential, parallel);
        }
    }

    @Nested
    @DisplayName("given a model file that stores a standard deviation of 0")
    class StoredStandardDeviationOfZero {
        /**
         * The kernel machine of {@link #function}, with the input and output standard
         *   deviations 0, as a learner before EvoAl 2027.4.0 stored them for a constant
         *   feature.
         */
        private final KernelBasedSVRFunction stored = new KernelBasedSVRFunction(
                data.subSpace(List.of(x)),
                data.subSpace(List.of(y)),
                Map.of(),
                function.getRegression(),
                2.0,
                new double[] {5.0}, new double[] {0.0},
                new double[] {100.0}, new double[] {0.0});

        @Test
        public void theStandardDeviationsAreTakenAsOne() {
            // when / then
            Assertions.assertArrayEquals(new double[] {1.0}, stored.getSourceSDs());
            Assertions.assertArrayEquals(new double[] {1.0}, stored.getTargetSDs());
        }

        @Test
        public void thePredictionsAreFinite() {
            // when / then
            for(int i = 0; i < 100; ++i) {
                final double prediction = predict(stored, at(i / 10.0));
                Assertions.assertTrue(Double.isFinite(prediction), "not finite at " + (i / 10.0) + ": " + prediction);
            }
        }

        @Test
        public void thePredictionUsesOneAsTheStandardDeviation() {
            // given: (x − 5) / 1 = 0 is the support vector at 0, the output is (k · w + b) · 1 + 100
            final double expected = function.getRegression().predict(new double[] {0.0}) + 100.0;

            // when / then
            Assertions.assertEquals(expected, predict(stored, at(5.0)), 1e-12);
        }

        @Test
        public void theGivenArraysAreNotChanged() {
            // given
            final double[] sds = {0.0};

            final Space input = data.subSpace(List.of(x));
            final Space output = data.subSpace(List.of(y));
            final KernelMachine<double[]> regression = function.getRegression();

            // when
            new KernelBasedSVRFunction(input, output, Map.of(), regression, 2.0, new double[] {5.0}, sds,
                                       new double[] {100.0}, new double[] {10.0});

            // then
            Assertions.assertArrayEquals(new double[] {0.0}, sds);
        }
    }

    @Nested
    @DisplayName("given a standard deviation")
    class StandardDeviationOrOne {
        @Test
        public void zeroIsTakenAsOne() {
            // when / then
            Assertions.assertEquals(1.0, KernelBasedSVRFunction.standardDeviationOrOne(0.0));
        }

        @Test
        public void anyOtherIsKept() {
            // when / then
            Assertions.assertEquals(0.25, KernelBasedSVRFunction.standardDeviationOrOne(0.25));
        }
    }

    private double predict(final KernelBasedSVRFunction model, final TypedEObject input) {
        final TypedEObject output = data.newEObject();
        model.apply(input, output);

        return output.eGetAsDouble(y);
    }

    private TypedEObject at(final double value) {
        final TypedEObject input = data.newEObject();
        input.eSet(x, value);

        return input;
    }

    private static EAttribute attribute(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);

        return attribute;
    }

    private static Space space(final EAttribute... attributes) {
        final EClass type = EcoreFactory.eINSTANCE.createEClass();
        type.setName("data");
        type.getEStructuralFeatures().addAll(List.of(attributes));

        final EPackage pkg = EcoreFactory.eINSTANCE.createEPackage();
        pkg.setName("test");
        pkg.setNsURI("http://www.evoal.de/test/svr");
        pkg.getEClassifiers().add(type);

        return new Space(type);
    }
}
