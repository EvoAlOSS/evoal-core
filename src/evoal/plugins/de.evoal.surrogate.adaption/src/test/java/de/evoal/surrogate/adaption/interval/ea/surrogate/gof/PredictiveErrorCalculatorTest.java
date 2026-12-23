package de.evoal.surrogate.adaption.interval.ea.surrogate.gof;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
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

import smile.base.svm.SVR;
import smile.math.kernel.GaussianKernel;
import smile.regression.KernelMachine;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.smile.api.KernelBasedSVRFunction;

/**
 * The kernel values of {@link PredictiveErrorCalculator}, from which it computes the predictive error during the
 *   training, are the ones of the SVR: the calculator compares the training inputs as the preparation steps leave
 *   them, and the SVR learns on the same inputs.
 */
public class PredictiveErrorCalculatorTest {
    private static final int ROWS = 11;

    private final EAttribute x = attribute("x:0");

    private final EAttribute y = attribute("y:0");

    private final Space data = space(x, y);

    private final Space input = data.subSpace(List.of(x));

    private final Space output = data.subSpace(List.of(y));

    private static EAttribute attribute(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);

        return attribute;
    }

    /**
     * Learns the SVR on the prepared inputs and the z-scored outputs, as the SVR learner does.
     */
    private KernelBasedSVRFunction learn(final double[][] preparedInputs, final double[] rawOutputs) {
        final double[] outputStatistics = statisticsOf(rawOutputs);
        final double[] preparedOutputs = Arrays.stream(rawOutputs)
                                               .map(v -> zScore(v, outputStatistics))
                                               .toArray();
        final GaussianKernel kernel = new GaussianKernel(0.5);
        final SVR<double[]> svr = new SVR<>(kernel, 0.1, 10.0, 0.001);
        final KernelMachine<double[]> machine = svr.fit(preparedInputs, preparedOutputs);

        return new KernelBasedSVRFunction(input, output, Map.of(), machine, 10.0);
    }

    private double predict(final KernelBasedSVRFunction function, final TypedEObject prepared) {
        final TypedEObject predicted = data.newEObject();
        function.apply(prepared, predicted);

        return predicted.eGetAsDouble(y);
    }

    private static Space space(final EAttribute... attributes) {
        final EClass type = EcoreFactory.eINSTANCE.createEClass();
        type.setName("data");
        type.getEStructuralFeatures().addAll(List.of(attributes));

        final EPackage pkg = EcoreFactory.eINSTANCE.createEPackage();
        pkg.setName("test");
        pkg.setNsURI("http://www.evoal.de/test/predictive-error-calculator");
        pkg.getEClassifiers().add(type);

        return new Space(type);
    }

    /**
     * @return The mean and the standard deviation (divided by n) of the values, as {@code 'z-score-normalisation'}
     *   computes them.
     */
    private static double[] statisticsOf(final double[] values) {
        final double mean = Arrays.stream(values).average().orElseThrow();
        final double variance = Arrays.stream(values)
                                      .map(v -> (v - mean) * (v - mean))
                                      .average()
                                      .orElseThrow();

        return new double[] {mean, Math.sqrt(variance)};
    }

    /**
     * Σ wᵢ k(candidate, svᵢ) + b with the kernel value of the training input that equals the support vector svᵢ.
     */
    private static double weightedSum(final KernelMachine<double[]> machine, final double[][] trainingInputs,
                                      final double[] kernelValues) {
        final double[][] vectors = machine.vectors();
        final double[] weights = machine.weights();
        final List<double[]> inputs = List.of(trainingInputs);

        double sum = machine.intercept();
        for(int i = 0; i < vectors.length; ++i) {
            final double[] vector = vectors[i];
            final int row = IntStream.range(0, inputs.size())
                                     .filter(index -> Arrays.equals(inputs.get(index), vector))
                                     .findFirst()
                                     .orElseThrow();
            sum += weights[i] * kernelValues[row];
        }

        return sum;
    }

    private static double zScore(final double value, final double[] statistics) {
        return (value - statistics[0]) / statistics[1];
    }

    @Nested
    @DisplayName("given an SVR with 'z-score-normalisation' of its input and its output")
    class ZScoredSVR {
        /**
         * x:0 = 0, 1, ..., 10 and y:0 = 10 sin(x:0 / 2) + 5.
         */
        private final double[] rawInputs = IntStream.range(0, ROWS).mapToDouble(i -> i).toArray();

        private final double[] rawOutputs = Arrays.stream(rawInputs).map(v -> 10.0 * Math.sin(v / 2.0) + 5.0).toArray();

        private final double[] inputStatistics = statisticsOf(rawInputs);

        private final double[][] preparedInputs = Arrays.stream(rawInputs)
                                                        .map(v -> zScore(v, inputStatistics))
                                                        .mapToObj(v -> new double[] {v})
                                                        .toArray(double[][]::new);

        private final KernelBasedSVRFunction function = learn(preparedInputs, rawOutputs);

        @Test
        public void theWeightedKernelValuesOfTheCalculatorGiveThePredictionBeforeTheInverseStep() {
            // given
            final double preparedValue = zScore(3.7, inputStatistics);
            final TypedEObject prepared = data.newEObject();
            prepared.eSet(x, preparedValue);
            final double prediction = predict(function, prepared);

            // when
            final double[] kernelValues = Arrays.stream(preparedInputs)
                                                .mapToDouble(row -> kernelValue(prepared, row[0]))
                                                .toArray();

            // then
            final double sum = weightedSum(function.getRegression(), preparedInputs, kernelValues);
            Assertions.assertEquals(prediction, sum, 1e-12);
        }

        @Test
        public void theKernelValueOfAnInputWithItselfIsOne() {
            // given
            final TypedEObject prepared = data.newEObject();
            prepared.eSet(x, preparedInputs[4][0]);

            // when
            final double kernelValue = kernelValue(prepared, preparedInputs[4][0]);

            // then
            Assertions.assertEquals(1.0, kernelValue);
        }

        /**
         * The kernel value of the calculator between the prepared candidate and a prepared training input.
         */
        private double kernelValue(final TypedEObject prepared, final double trainingInput) {
            final TypedEObject training = data.newEObject();
            training.eSet(x, trainingInput);

            return PredictiveErrorCalculator.kernelValue(function, input, prepared, training);
        }
    }
}
