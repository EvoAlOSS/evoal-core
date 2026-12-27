package de.evoal.surrogate.adaption.interval.ea.surrogate.gof;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import lombok.NonNull;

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
import smile.tensor.DenseMatrix;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.PredictionPipeline;
import de.evoal.surrogate.smile.api.KernelBasedSVRFunction;

import de.evoal.surrogate.adaption.interval.model.PredictiveErrorData;

/**
 * The prediction error data that {@link PredictiveErrorCalculator} computes during the training: the kernel values,
 *   which are the ones of the SVR, the smoother of the least-squares SVR, δ, the noise variances at the training rows,
 *   the width in the unit of the output and the errors for a singular kernel matrix and a model that is no SVR.
 */
public class PredictiveErrorCalculatorTest {
    /**
     * The quantile Φ⁻¹(0.975) of the standard normal distribution.
     */
    private static final double QUANTILE = 1.9599639845400534;

    private static final int ROWS = 11;

    /**
     * The soft margin C of the SVR.
     */
    private static final double SOFT_MARGIN = 10.0;

    private final EAttribute x = attribute("x:0");

    private final EAttribute y = attribute("y:0");

    private final Space data = space(x, y);

    private final Space input = data.subSpace(List.of(x));

    private final Space output = data.subSpace(List.of(y));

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

    private static EAttribute attribute(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);

        return attribute;
    }

    /**
     * Learns the SVR on the prepared inputs and the z-scored outputs, as the SVR learner does.
     */
    private KernelBasedSVRFunction learn(final double[] outputs) {
        final double[] outputStatistics = statisticsOf(outputs);
        final double[] preparedOutputs = Arrays.stream(outputs)
                                               .map(v -> zScore(v, outputStatistics))
                                               .toArray();
        final GaussianKernel kernel = new GaussianKernel(0.5);
        final SVR<double[]> svr = new SVR<>(kernel, 0.1, SOFT_MARGIN, 0.001);
        final KernelMachine<double[]> machine = svr.fit(preparedInputs, preparedOutputs);

        return new KernelBasedSVRFunction(input, output, Map.of(), machine, SOFT_MARGIN);
    }

    private double predict(final KernelBasedSVRFunction function, final TypedEObject prepared) {
        final TypedEObject predicted = data.newEObject();
        function.apply(prepared, predicted);

        return predicted.eGetAsDouble(y);
    }

    /**
     * @return The candidate with the prepared value of x:0 = 3.7.
     */
    private TypedEObject preparedCandidate() {
        final double preparedValue = zScore(3.7, inputStatistics);
        final TypedEObject prepared = data.newEObject();
        prepared.eSet(x, preparedValue);

        return prepared;
    }

    /**
     * @return The residuals {@code y − ŷ} of the SVR in the unit of the raw outputs: the SVR predicts the z-scored
     *   output, which the inverse step restores.
     */
    private double[] residualsOf(final KernelBasedSVRFunction function, final double[] outputs) {
        final double[] outputStatistics = statisticsOf(outputs);
        final double[] residuals = new double[ROWS];
        for(int row = 0; row < ROWS; ++row) {
            final TypedEObject prepared = data.newEObject();
            prepared.eSet(x, preparedInputs[row][0]);
            final double prediction = predict(function, prepared);
            final double restored = prediction * outputStatistics[1] + outputStatistics[0];

            residuals[row] = outputs[row] - restored;
        }

        return residuals;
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
        private final KernelBasedSVRFunction function = learn(rawOutputs);

        @Test
        public void theWeightedKernelValuesOfTheCalculatorGiveThePredictionBeforeTheInverseStep() {
            // given
            final TypedEObject prepared = data.newEObject();
            prepared.eSet(x, preparedInputs[4][0]);
            final double prediction = predict(function, prepared);

            // when
            final DenseMatrix kernelMatrix = PredictiveErrorCalculator.kernelMatrixOf(function, preparedInputs);

            // then
            final double[] kernelValues = IntStream.range(0, ROWS)
                                                   .mapToDouble(column -> kernelMatrix.get(4, column))
                                                   .toArray();
            final double sum = weightedSum(function.getRegression(), preparedInputs, kernelValues);
            Assertions.assertEquals(prediction, sum, 1e-12);
        }

        @Test
        public void theKernelValueOfAnInputWithItselfIsOne() {
            // when
            final DenseMatrix kernelMatrix = PredictiveErrorCalculator.kernelMatrixOf(function, preparedInputs);

            // then
            Assertions.assertEquals(1.0, kernelMatrix.get(4, 4));
        }
    }

    @Nested
    @DisplayName("given the smoother matrix of a trained SVR")
    class TrainedSmoother {
        private final KernelBasedSVRFunction function = learn(rawOutputs);

        private final DenseMatrix kernelMatrix = PredictiveErrorCalculator.kernelMatrixOf(function, preparedInputs);

        private final PredictiveErrorCalculator.Smoother smoother = PredictiveErrorCalculator.smootherOf(kernelMatrix,
                                                                                                         SOFT_MARGIN,
                                                                                                         "'gaussian'");

        @Test
        public void deltaIsTheDiagonalOfLLTransposedMinusLMinusLTransposed() {
            // given
            final DenseMatrix matrix = smoother.matrix();
            final double[][] rows = matrix.toArray(new double[0][0]);

            // when
            final double[] delta = PredictiveErrorCalculator.deltaOf(rows);

            // then
            final DenseMatrix transposed = matrix.transpose();
            final DenseMatrix product = matrix.mm(transposed)
                                              .sub(matrix)
                                              .sub(transposed);
            final double[] expected = product.diagonal()
                                             .toArray(new double[0]);
            Assertions.assertArrayEquals(expected, delta, 1e-12);
        }

        @Test
        public void theSmootherMatrixIsSymmetric() {
            // given
            final DenseMatrix matrix = smoother.matrix();

            // when
            double largestDifference = 0.0;
            for(int i = 0; i < ROWS; ++i) {
                for(int j = 0; j < ROWS; ++j) {
                    final double difference = Math.abs(matrix.get(i, j) - matrix.get(j, i));
                    largestDifference = Math.max(largestDifference, difference);
                }
            }

            // then
            final double difference = largestDifference;
            Assertions.assertTrue(difference < 1e-8, () -> "|L − Lᵀ| is " + difference);
        }

        @Test
        public void theSmootherVectorOfThePlainLoopsEqualsTheMatrixProduct() {
            // given
            final double[] residuals = residualsOf(function, rawOutputs);
            final PredictiveErrorData errorData = PredictiveErrorCalculator.errorDataOf(function, preparedInputs,
                                                                                        residuals);
            final TypedEObject candidate = preparedCandidate();
            final double[] candidateInputs = {candidate.eGetAsDouble(x)};
            final double[] kernelVector = Arrays.stream(preparedInputs)
                                                .mapToDouble(row -> function.getRegression()
                                                                            .kernel()
                                                                            .k(candidateInputs, row))
                                                .toArray();

            // when
            final double[] smootherVector = errorData.smootherVector(kernelVector);

            // then
            final double[][] kernelRow = {kernelVector};
            final DenseMatrix product = DenseMatrix.of(kernelRow)
                                                   .mm(smoother.weights())
                                                   .add(smoother.offset());
            final double[] expected = IntStream.range(0, ROWS)
                                               .mapToDouble(column -> product.get(0, column))
                                               .toArray();
            Assertions.assertArrayEquals(expected, smootherVector, 1e-12);
        }
    }

    @Nested
    @DisplayName("given an SVR with 'z-score-normalisation' of its input and its output, trained on y and on 10 · y")
    class ScaledOutput {
        private final double[] scaledOutputs = Arrays.stream(rawOutputs)
                                                     .map(v -> 10.0 * v)
                                                     .toArray();

        @Test
        public void theWidthScalesWithTheUnitOfTheOutput() {
            // given
            final KernelBasedSVRFunction function = learn(rawOutputs);
            final KernelBasedSVRFunction scaledFunction = learn(scaledOutputs);
            final double[] residuals = residualsOf(function, rawOutputs);
            final double[] scaledResiduals = residualsOf(scaledFunction, scaledOutputs);
            final PredictiveErrorData errorData = PredictiveErrorCalculator.errorDataOf(function, preparedInputs,
                                                                                        residuals);
            final PredictiveErrorData scaledErrorData = PredictiveErrorCalculator.errorDataOf(scaledFunction,
                                                                                              preparedInputs,
                                                                                              scaledResiduals);
            final TypedEObject candidate = preparedCandidate();
            final PredictionPipeline pipeline = PredictionPipeline.implicit(function);
            final PredictionPipeline scaledPipeline = PredictionPipeline.implicit(scaledFunction);

            // when
            final double width = errorData.width(candidate, "y:0", function, pipeline, QUANTILE);
            final double scaledWidth = scaledErrorData.width(candidate, "y:0", scaledFunction, scaledPipeline,
                                                             QUANTILE);

            // then
            Assertions.assertEquals(10.0, scaledWidth / width, 1e-6);
        }
    }

    @Nested
    @DisplayName("given a smoother whose denominator of eq. (10) is not positive at a training row")
    class NotPositiveDenominator {
        @Test
        public void theStoredNoiseVarianceStopsTheTrainingNamingTheRow() {
            // given: row 1 has the denominator 1 + 1 · (−2) = −1
            final double[][] rows = {{1.0, 0.0}, {0.0, 1.0}};
            final double[] residuals = {1.0, 1.0};
            final double[] delta = {0.0, -2.0};

            // when
            final IllegalStateException error =
                    Assertions.assertThrows(IllegalStateException.class,
                                            () -> PredictiveErrorCalculator.sigmaSquaredOf(rows, residuals, delta));

            // then
            final String message = error.getMessage();
            Assertions.assertTrue(message.contains("at the training row 1 has the denominator -1.0"), message);
        }
    }

    @Nested
    @DisplayName("given a regularised kernel matrix that is singular")
    class SingularKernelMatrix {
        @Test
        public void theTrainingNamesTheKernel() {
            // given
            final double[][] values = {{1.0, 1.0}, {1.0, 1.0}};
            final DenseMatrix singular = DenseMatrix.of(values);

            // when
            final IllegalStateException error =
                    Assertions.assertThrows(IllegalStateException.class,
                                            () -> PredictiveErrorCalculator.inverseOf(singular, "'gaussian'"));

            // then
            final String message = error.getMessage();
            Assertions.assertTrue(message.contains("with the kernel 'gaussian' is singular"), message);
            Assertions.assertTrue(message.contains("needs a positive definite kernel matrix"), message);
        }
    }

    @Nested
    @DisplayName("given a model that is no SVR")
    class OtherModel {
        /**
         * A model with the name of a multi-model.
         */
        private final ModelFunction multiModel = new ModelFunction("de.evoal.surrogate.ml.multi-model", input, output) {
            @Override
            public void apply(final @NonNull TypedEObject candidate, final @NonNull TypedEObject prediction) {
            }
        };

        @Test
        public void theTrainingStopsAndSaysThatItNeedsAPlainSvr() {
            // when
            final IllegalStateException error =
                    Assertions.assertThrows(IllegalStateException.class,
                                            () -> PredictiveErrorCalculator.requireSvr(multiModel));

            // then
            Assertions.assertEquals("'predictive-error' needs an 'epsilon-svr' as model, but the model is "
                                    + "'multi-model'. The prediction interval exists only for a plain 'epsilon-svr', "
                                    + "not for a part of a 'multi-model'.", error.getMessage());
        }
    }
}
