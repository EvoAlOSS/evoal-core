package de.evoal.surrogate.adaption.interval.model;

import java.util.ArrayList;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import smile.base.svm.SVR;
import smile.math.kernel.GaussianKernel;
import smile.regression.KernelMachine;
import smile.tensor.DenseMatrix;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.function.PredictionPipeline;
import de.evoal.surrogate.api.io.pson.Parameter;
import de.evoal.surrogate.smile.api.KernelBasedSVRFunction;

/**
 * The prediction interval of {@link PredictiveErrorData}: its width after De Brabanter et al. (2011, eq. 10, 11 and
 *   16), the noise variance with its clipped numerator and its denominator, the stored keys and the kernel values,
 *   which are the ones of the SVR.
 */
public class PredictiveErrorDataTest {
    /**
     * The kernel values (0.5, 0.25) of a candidate of the error data of two training points.
     */
    private static final double[] KERNEL_VALUES = {0.5, 0.25};

    /**
     * The namespace of the stored keys.
     */
    private static final String NAMESPACE = "de.evoal.surrogate.adaption.interval.";

    /**
     * The quantile Φ⁻¹(0.975) of the standard normal distribution.
     */
    private static final double QUANTILE = 1.9599639845400534;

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
     * @return Every key of the error data of one training row, with W = [[0.5]] and o = (0.25).
     */
    private static List<Parameter> information() {
        final double[][] weights = {{0.5}};
        final double[][] offset = {{0.25}};
        final DenseMatrix weightMatrix = DenseMatrix.of(weights);
        final DenseMatrix offsetMatrix = DenseMatrix.of(offset);

        final List<Parameter> information = new ArrayList<>();
        information.add(parameter("prediction-error-sigma", new double[] {1.0}));
        information.add(parameter("prediction-error-epsilon", new double[] {1.0}));
        information.add(parameter("prediction-error-training", new double[][] {{0.0}}));
        information.add(parameter("prediction-error-delta", new double[] {-0.5}));
        information.add(parameter("prediction-error-isv", offsetMatrix));
        information.add(parameter("prediction-error-ism", weightMatrix));

        return information;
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

    private static Parameter parameter(final String name, final Object value) {
        return Parameter.builder()
                        .name(NAMESPACE + name)
                        .value(value)
                        .build();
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
        pkg.setNsURI("http://www.evoal.de/test/predictive-error-data");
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
     * Error data of two training points with the smoother weights W = [[1, 0], [0, 2]], the residuals (1, 2),
     *   δ = (−0.5, −0.5) and the noise variances (2, 3), so that L(x) = (0.5, 0.5) + o for {@link #KERNEL_VALUES}.
     *
     * @param offset The smoother offset o.
     */
    private static PredictiveErrorData twoPoints(final double[] offset) {
        final double[][] trainingInputs = {{0.0}, {1.0}};
        final double[] residuals = {1.0, 2.0};
        final double[] delta = {-0.5, -0.5};
        final double[] sigmaSquared = {2.0, 3.0};
        final double[][] weights = {{1.0, 0.0}, {0.0, 2.0}};

        return new PredictiveErrorData(trainingInputs, residuals, delta, sigmaSquared, weights, offset);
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

        /**
         * Error data of the training inputs with zero smoother weights, so that L(x) = o.
         *
         * @param offset The smoother offset o.
         * @param delta δ of every training row.
         */
        private PredictiveErrorData errorData(final double[] offset, final double delta) {
            final double[] residuals = new double[ROWS];
            Arrays.fill(residuals, 1.0);
            final double[] deltas = new double[ROWS];
            Arrays.fill(deltas, delta);
            final double[] sigmaSquared = new double[ROWS];
            Arrays.fill(sigmaSquared, 1.0);
            final double[][] weights = new double[ROWS][ROWS];

            return new PredictiveErrorData(preparedInputs, residuals, deltas, sigmaSquared, weights, offset);
        }

        @Test
        public void theWeightedKernelValuesOfTheAdaptionGiveThePredictionBeforeTheInverseStep() {
            // given
            final PredictiveErrorData errorData = errorData(new double[ROWS], 0.0);
            final double preparedValue = zScore(3.7, inputStatistics);
            final TypedEObject prepared = data.newEObject();
            prepared.eSet(x, preparedValue);
            final double prediction = predict(function, prepared);

            // when
            final double[] kernelValues = errorData.kernelValues(function, prepared);

            // then
            final double sum = weightedSum(function.getRegression(), preparedInputs, kernelValues);
            Assertions.assertEquals(prediction, sum, 1e-12);
        }

        @Test
        public void theKernelValuesHaveOneEntryPerTrainingInput() {
            // given
            final PredictiveErrorData errorData = errorData(new double[ROWS], 0.0);
            final TypedEObject prepared = data.newEObject();
            prepared.eSet(x, 0.0);

            // when
            final double[] kernelValues = errorData.kernelValues(function, prepared);

            // then
            Assertions.assertEquals(ROWS, kernelValues.length);
        }

        @Test
        public void aDenominatorThatIsNotPositiveStopsTheWidthWithAnErrorNamingTheObjective() {
            // given: L(x) = o = 1/11 for every row and δ = −11, so the denominator of eq. (10) is 1 − 11 = −10
            final double[] offset = new double[ROWS];
            Arrays.fill(offset, 1.0 / ROWS);
            final PredictiveErrorData errorData = errorData(offset, -11.0);
            final TypedEObject candidate = data.newEObject();
            candidate.eSet(x, 0.5);
            final PredictionPipeline pipeline = PredictionPipeline.implicit(function);

            // when
            final IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                                                                        () -> errorData.width(candidate, "y:0",
                                                                                              function, pipeline,
                                                                                              QUANTILE));

            // then
            final String message = error.getMessage();
            Assertions.assertTrue(message.contains("of the objective 'y:0' at the candidate [x:0=0.5"), message);
            Assertions.assertTrue(message.contains("of the model 'de.evoal.surrogate.smile.ml.epsilon-svr'"), message);
            Assertions.assertTrue(message.contains("has the denominator -"), message);
        }
    }

    @Nested
    @DisplayName("given stored error data of two training points with known smoother weights")
    class TwoPoints {
        /**
         * o = (0.1, 0.2), so L(x) = (0.6, 0.7).
         */
        private final PredictiveErrorData errorData = twoPoints(new double[] {0.1, 0.2});

        @Test
        public void theSmootherVectorIsTheKernelValuesTimesTheWeightsPlusTheOffset() {
            // when
            final double[] smootherVector = errorData.smootherVector(KERNEL_VALUES);

            // then
            Assertions.assertArrayEquals(new double[] {0.6, 0.7}, smootherVector, 1e-15);
        }

        @Test
        public void theWidthIsTwiceTheQuantileTimesTheRootOfBothVariances() {
            // when
            final double width = errorData.width(KERNEL_VALUES, QUANTILE, () -> "at the test candidate");

            // then: σ̂²(x) = (0.6 · 1² + 0.7 · 2²) / (1 + 0.6 · (−0.5) + 0.7 · (−0.5)) = 3.4 / 0.35,
            // Σ L_i² σ̂²(x_i) = 0.36 · 2 + 0.49 · 3 = 2.19, width = 2 · 1.95996 · sqrt(3.4 / 0.35 + 2.19)
            Assertions.assertEquals(13.524765929391293, width, 1e-12);
        }
    }

    @Nested
    @DisplayName("given error data whose numerator of eq. (10) is negative at a candidate")
    class NegativeNumerator {
        /**
         * o = (0.1, −1.2), so L(x) = (0.6, −0.7), the numerator of eq. (10) is 0.6 · 1² − 0.7 · 2² = −2.2 and its
         *   denominator 1 − 0.3 + 0.35 = 1.05.
         */
        private final PredictiveErrorData errorData = twoPoints(new double[] {0.1, -1.2});

        @Test
        public void theNoiseVarianceIsClippedAtZero() {
            // given
            final double[] smootherVector = errorData.smootherVector(KERNEL_VALUES);
            final double[] residuals = {1.0, 2.0};
            final double[] delta = {-0.5, -0.5};

            // when
            final double noiseVariance = PredictiveErrorData.noiseVariance(smootherVector, residuals, delta,
                                                                           () -> "at the test candidate");

            // then
            Assertions.assertEquals(0.0, noiseVariance);
        }

        @Test
        public void theWidthHasOnlyTheVarianceOfTheEstimator() {
            // when
            final double width = errorData.width(KERNEL_VALUES, QUANTILE, () -> "at the test candidate");

            // then: 2 · 1.95996 · sqrt(0.36 · 2 + 0.49 · 3)
            Assertions.assertEquals(5.800963650056818, width, 1e-12);
        }
    }

    @Nested
    @DisplayName("given a model file without one key")
    class MissingKey {
        @Test
        public void theReaderNamesTheMissingKeysAndTheCalculator() {
            // given
            final List<Parameter> information = information();
            information.removeIf(parameter -> parameter.getName().endsWith("prediction-error-delta"));

            // when
            final IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                                                                        () -> PredictiveErrorData.from(information, y));

            // then
            final String message = error.getMessage();
            Assertions.assertTrue(message.contains("for the output 'y:0'"), message);
            Assertions.assertTrue(message.contains("[" + NAMESPACE + "prediction-error-delta] are missing"), message);
            Assertions.assertTrue(message.contains("with 'predictive-error' in specify gof"), message);
        }
    }

    @Nested
    @DisplayName("given a model file of an earlier version with a noise variance that is negative or not finite")
    class InvalidNoiseVariance {
        @ParameterizedTest
        @ValueSource(doubles = {-0.5, Double.POSITIVE_INFINITY, Double.NaN})
        public void theReaderNamesTheOutputAndAsksToTrainAgain(final double variance) {
            // given
            final List<Parameter> information = information();
            information.removeIf(parameter -> parameter.getName().endsWith("prediction-error-sigma"));
            information.add(parameter("prediction-error-sigma", new double[] {variance}));

            // when
            final IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                                                                        () -> PredictiveErrorData.from(information, y));

            // then
            final String message = error.getMessage();
            final String stored = "the noise variance " + variance + " at the training row 0";
            Assertions.assertTrue(message.contains(stored), message);
            Assertions.assertTrue(message.contains("of the output 'y:0'"), message);
            Assertions.assertTrue(message.contains("Train the model again with 'predictive-error' in specify gof"),
                                  message);
        }
    }

    @Nested
    @DisplayName("given a model file of an earlier version with the observed outputs")
    class EarlierVersion {
        @Test
        public void theObservedOutputsAreIgnored() {
            // given
            final List<Parameter> information = information();
            information.add(parameter("prediction-error-calculated", new double[] {3.0}));
            final double[] kernelValues = {2.0};

            // when
            final PredictiveErrorData errorData = PredictiveErrorData.from(information, y);

            // then: L(x) = 2 · 0.5 + 0.25
            final double[] smootherVector = errorData.smootherVector(kernelValues);
            Assertions.assertArrayEquals(new double[] {1.25}, smootherVector);
        }
    }
}
