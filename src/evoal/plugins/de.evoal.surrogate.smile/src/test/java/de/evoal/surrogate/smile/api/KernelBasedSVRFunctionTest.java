package de.evoal.surrogate.smile.api;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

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

import de.evoal.core.api.ecore.misc.ConcurrentEClassAccess;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.surrogate.smile.HellingerKernel;

/**
 * An ε-SVR model: it predicts with the kernel machine on the input as it is, several threads can use it (#293), and
 *   a Hellinger kernel names a negative input.
 */
public class KernelBasedSVRFunctionTest {
    private final EAttribute x = attribute("x:0");

    private final EAttribute y = attribute("y:0");

    private final Space data = space(x, y);

    private final Space input = data.subSpace(List.of(x));

    private final Space output = data.subSpace(List.of(y));

    /**
     * A kernel machine with three support vectors.
     */
    private final KernelMachine<double[]> machine = new KernelMachine<>(new GaussianKernel(0.5),
                                                                        new double[][] {{-1.0}, {0.0}, {1.0}},
                                                                        new double[] {0.5, -1.0, 2.0}, 0.25);

    private final KernelBasedSVRFunction function = new KernelBasedSVRFunction(input, output, Map.of(), machine, 2.0);

    @Nested
    @DisplayName("given an input")
    class Prediction {
        @Test
        public void thePredictionIsTheKernelMachineOnTheInputAsItIs() {
            // given
            final double[] point = {0.3};
            final double expected = machine.predict(point);
            final TypedEObject candidate = at(0.3);

            // when
            final double prediction = predict(function, candidate);

            // then
            Assertions.assertEquals(expected, prediction);
        }

        @Test
        public void thePredictionIsTheSumOfTheWeightedKernelValuesAndTheIntercept() {
            // given: Σ wᵢ exp(−(x − svᵢ)² / (2 σ²)) + b at x = 0.5
            final double expected = 0.5 * Math.exp(-2.25 / 0.5) - 1.0 * Math.exp(-0.25 / 0.5)
                                    + 2.0 * Math.exp(-0.25 / 0.5) + 0.25;
            final TypedEObject candidate = at(0.5);

            // when
            final double prediction = predict(function, candidate);

            // then
            Assertions.assertEquals(expected, prediction, 1e-12);
        }
    }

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
    @DisplayName("given a Hellinger kernel and a negative input")
    class NegativeHellingerInput {
        private final KernelMachine<double[]> hellinger = new KernelMachine<>(new HellingerKernel(),
                                                                              new double[][] {{1.0}, {4.0}},
                                                                              new double[] {1.0, -0.5}, 0.0);

        private final KernelBasedSVRFunction svr = new KernelBasedSVRFunction(input, output, Map.of(), hellinger,
                                                                              2.0);

        @Test
        public void thePredictionNamesTheInput() {
            // given
            final TypedEObject negative = at(-0.5);

            // when
            final IllegalArgumentException error = Assertions.assertThrows(IllegalArgumentException.class,
                                                                           () -> predict(svr, negative));

            // then
            Assertions.assertEquals("The Hellinger kernel of the SVR needs non-negative inputs, but the input 'x:0' "
                                    + "is -0.5 after the preparation steps. The search space must keep the prepared "
                                    + "inputs non-negative.", error.getMessage());
        }

        @Test
        public void aNonNegativeInputIsPredicted() {
            // given: √(1 · 2.25) − 0.5 √(4 · 2.25)
            final double expected = 1.5 - 0.5 * 3.0;
            final TypedEObject positive = at(2.25);

            // when
            final double prediction = predict(svr, positive);

            // then
            Assertions.assertEquals(expected, prediction, 1e-12);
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
