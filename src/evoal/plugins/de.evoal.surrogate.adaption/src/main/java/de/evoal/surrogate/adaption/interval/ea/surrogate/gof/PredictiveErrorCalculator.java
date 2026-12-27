package de.evoal.surrogate.adaption.interval.ea.surrogate.gof;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EStructuralFeature;

import smile.math.kernel.MercerKernel;
import smile.tensor.DenseMatrix;
import smile.tensor.ScalarType;

import de.evoal.core.api.ecore.EObjectPair;
import de.evoal.core.api.ecore.stream.EObjectPairStreamFactory;
import de.evoal.core.api.ecore.stream.EObjectPairStreamSupplier;
import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.core.api.reproducibility.ReproducibilityProtocol;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.io.ModelWriter;
import de.evoal.surrogate.api.training.SurrogateInformationCalculator;
import de.evoal.surrogate.smile.api.KernelBasedSVRFunction;

import de.evoal.surrogate.adaption.interval.model.PredictiveErrorData;

/**
 * Calculates the prediction error data of an {@code 'epsilon-svr'} during training (DL function
 *   {@code 'predictive-error'}) and stores it with the model, see {@link PredictiveErrorData}. As Plump et al. (2021,
 *   Alg. 1), it builds the smoother of the least-squares SVR of De Brabanter et al. (2011, eq. 7) with the kernel of
 *   the SVR and its soft margin C as γ, and takes the residuals of the SVR in the original unit of the output.
 * <p>
 * The inverse of the regularised kernel matrix {@code Z = Ω + I/C} and the matrix products use native BLAS and LAPACK,
 *   so the training reports the native libraries.
 */
@Dependent
@Named("de.evoal.surrogate.adaption.interval.ml.predictive-error")
public class PredictiveErrorCalculator extends SurrogateInformationCalculator {
    /**
     * The parameter of the SVR with the configuration of its kernel, as surrogate.smile stores it.
     */
    private static final String KERNEL_PARAMETER = "kernel";

    /**
     * The entry of the configuration of a kernel with its DL type, as surrogate.smile stores it.
     */
    private static final String KERNEL_TYPE = "_type";

    @Inject
    private ReproducibilityProtocol reproducibility;

    /**
     * @throws IllegalStateException if the model is no {@code 'epsilon-svr'}, e.g. a {@code 'multi-model'} with an SVR
     *   part, if the regularised kernel matrix is singular or if the noise variance at a training row fails.
     */
    @Override
    public Optional<Object> calculate(final InterpreterState context, final Object[] arguments) {
        final ModelFunction function = functionData.function();
        final KernelBasedSVRFunction svr = requireSvr(function);

        reproducibility.reportNativeLibraries("predictive-error");

        final Space inputs = svr.getInput();
        final Space outputs = svr.getOutput();
        final EObjectPairStreamSupplier rows = assessedData();
        final List<EObjectPair> training = new ArrayList<>();
        EObjectPairStreamFactory.createFromList(inputs, outputs, rows)
                                .get()
                                .forEach(training::add);

        final EStructuralFeature output = outputs.getFirst();
        final double[][] trainingInputs = preparedInputsOf(training, inputs);
        final double[] residuals = residualsOf(training, outputs, output);
        final PredictiveErrorData errorData = errorDataOf(svr, trainingInputs, residuals);
        final ModelWriter writer = functionData.writer()
                                               .orElseThrow(() -> new IllegalStateException("The model has no writer"
                                                                                            + " for its information."));

        errorData.attachTo(writer, output);

        return Optional.empty();
    }

    /**
     * {@code δ = diag(LLᵀ − L − Lᵀ)} of the smoother matrix on the training inputs (De Brabanter et al., eq. 10 and
     *   Appendix III), entry by entry: {@code δ_i = Σ_j L_ij L_ij − L_ii − L_ii}.
     *
     * @param smootherRows The smoother matrix {@code L}, by row.
     * @return One value per training row.
     */
    static double[] deltaOf(final double[][] smootherRows) {
        final double[] delta = new double[smootherRows.length];
        for(int i = 0; i < smootherRows.length; ++i) {
            final double[] row = smootherRows[i];

            double rowTimesRow = 0.0;
            for(final double value : row) {
                rowTimesRow += value * value;
            }

            delta[i] = rowTimesRow - row[i] - row[i];
        }

        return delta;
    }

    /**
     * The prediction error data of the SVR.
     *
     * @param function The SVR.
     * @param trainingInputs The prepared training inputs, by row.
     * @param residuals The residuals of the SVR at the training rows, in the original unit of the output.
     * @return The data that the prediction interval needs.
     * @throws IllegalStateException if the regularised kernel matrix is singular or if the noise variance at a
     *   training row fails.
     */
    static PredictiveErrorData errorDataOf(final KernelBasedSVRFunction function,
                                           final double[][] trainingInputs,
                                           final double[] residuals) {
        final String kernel = kernelNameOf(function);
        final DenseMatrix kernelMatrix = kernelMatrixOf(function, trainingInputs);
        final double softMargin = function.getSoftMargin();
        final Smoother smoother = smootherOf(kernelMatrix, softMargin, kernel);

        final double[][] smootherRows = smoother.matrix()
                                                .toArray(new double[0][0]);
        final double[] delta = deltaOf(smootherRows);
        final double[] sigmaSquared = sigmaSquaredOf(smootherRows, residuals, delta);
        final double[][] smootherWeights = smoother.weights()
                                                   .toArray(new double[0][0]);
        final double[][] smootherOffset = smoother.offset()
                                                  .toArray(new double[0][0]);

        return new PredictiveErrorData(trainingInputs, residuals, delta, sigmaSquared, smootherWeights,
                                       smootherOffset[0]);
    }

    /**
     * @param regularisedKernelMatrix The regularised kernel matrix {@code Z = Ω + I/C}.
     * @param kernel The name of the kernel of the SVR, for the message.
     * @return {@code Z⁻¹}.
     * @throws IllegalStateException naming the kernel if the matrix is singular.
     */
    static DenseMatrix inverseOf(final DenseMatrix regularisedKernelMatrix, final String kernel) {
        try {
            return regularisedKernelMatrix.inverse();
        } catch(final ArithmeticException e) {
            throw new IllegalStateException("The regularised kernel matrix Ω + I/C of 'predictive-error' with the "
                                            + "kernel " + kernel + " is singular. 'predictive-error' needs a positive "
                                            + "definite kernel matrix, which every positive semi-definite kernel "
                                            + "gives.", e);
        }
    }

    /**
     * @param function The SVR.
     * @param trainingInputs The prepared training inputs, by row.
     * @return The kernel matrix {@code Ω} of the SVR on the training inputs, the kernel values that the SVR uses.
     */
    static DenseMatrix kernelMatrixOf(final KernelBasedSVRFunction function, final double[][] trainingInputs) {
        final int rows = trainingInputs.length;
        final DenseMatrix kernelMatrix = DenseMatrix.zeros(ScalarType.Float64, rows, rows);
        for(int i = 0; i < rows; ++i) {
            for(int j = 0; j < rows; ++j) {
                final double kernelValue = function.getRegression()
                                                   .kernel()
                                                   .k(trainingInputs[i], trainingInputs[j]);
                kernelMatrix.set(i, j, kernelValue);
            }
        }

        return kernelMatrix;
    }

    /**
     * @return The DL type of the kernel of the SVR in quotes, e.g. {@code 'gaussian'}, or the description of Smile if
     *   the SVR does not store the configuration of its kernel.
     */
    private static String kernelNameOf(final KernelBasedSVRFunction function) {
        final Object kernel = function.getParameters()
                                      .get(KERNEL_PARAMETER);
        if(kernel instanceof Map<?, ?> configuration && configuration.get(KERNEL_TYPE) instanceof String type) {
            final String name = type.substring(type.lastIndexOf('.') + 1);

            return "'" + name + "'";
        }

        final MercerKernel<double[]> smileKernel = function.getRegression()
                                                           .kernel();

        return String.valueOf(smileKernel);
    }

    /**
     * @return The inputs of the training rows after the preparation steps of the model, by row, in the order of the
     *   input features. The kernel compares the inputs that the model sees.
     */
    private double[][] preparedInputsOf(final List<EObjectPair> training, final Space inputs) {
        final double[][] result = new double[training.size()][];
        for(int row = 0; row < result.length; ++row) {
            final TypedEObject source = training.get(row)
                                                .getFirst();
            final TypedEObject prepared = functionData.pipeline()
                                                      .prepare(source);

            result[row] = new double[inputs.size()];
            int column = 0;
            for(final EStructuralFeature feature : inputs) {
                result[row][column] = prepared.eGetAsDouble(feature);
                column++;
            }
        }

        return result;
    }

    /**
     * @param function The model.
     * @return The model as an SVR.
     * @throws IllegalStateException if the model is no plain {@code 'epsilon-svr'}.
     */
    static KernelBasedSVRFunction requireSvr(final ModelFunction function) {
        if(function instanceof KernelBasedSVRFunction svr) {
            return svr;
        }

        final String modelName = function.getModelName();
        final String type = modelName.substring(modelName.lastIndexOf('.') + 1);
        throw new IllegalStateException("'predictive-error' needs an 'epsilon-svr' as model, but the model is '" + type
                                        + "'. The prediction interval exists only for a plain 'epsilon-svr', not for a "
                                        + "part of a 'multi-model'.");
    }

    /**
     * @return The residuals {@code y − ŷ} of the model at the training rows, in the original unit of the output.
     */
    private double[] residualsOf(final List<EObjectPair> training, final Space outputs,
                                 final EStructuralFeature output) {
        final double[] residuals = new double[training.size()];
        for(int row = 0; row < residuals.length; ++row) {
            final TypedEObject source = training.get(row)
                                                .getFirst();
            final TypedEObject calculated = training.get(row)
                                                    .getSecond();
            final TypedEObject predicted = outputs.newEObject();
            functionData.predict(source, predicted);

            residuals[row] = calculated.eGetAsDouble(output) - predicted.eGetAsDouble(output);
        }

        return residuals;
    }

    /**
     * The noise variances {@code σ̂²(x_i)} at the training inputs (De Brabanter et al., eq. 10), with the numerator
     *   clipped at 0.
     *
     * @param smootherRows The smoother matrix {@code L}, by row.
     * @param residuals The residuals of the SVR at the training rows.
     * @param delta {@code diag(LLᵀ − L − Lᵀ)}.
     * @return One value per training row.
     * @throws IllegalStateException naming the training row if a denominator is not positive.
     */
    static double[] sigmaSquaredOf(final double[][] smootherRows, final double[] residuals, final double[] delta) {
        final double[] sigmaSquared = new double[smootherRows.length];
        for(int row = 0; row < smootherRows.length; ++row) {
            final int trainingRow = row;
            final Supplier<String> place = () -> "at the training row " + trainingRow;

            sigmaSquared[row] = PredictiveErrorData.noiseVariance(smootherRows[row], residuals, delta, place);
        }

        return sigmaSquared;
    }

    /**
     * The smoother of De Brabanter et al. (2011, eq. 7) on the training inputs, with the soft margin C as γ.
     *
     * @param kernelMatrix The kernel matrix {@code Ω}.
     * @param softMargin The soft margin C of the SVR.
     * @param kernel The name of the kernel, for the message of a singular matrix.
     * @return The smoother weights {@code W = Z⁻¹ − Z⁻¹JZ⁻¹/c}, the smoother offset {@code o = 1ᵀZ⁻¹/c} and the
     *   smoother matrix {@code L = Ω W + 1 o} on the training inputs, with {@code Z = Ω + I/C} and the sum
     *   {@code c = 1ᵀZ⁻¹1} of all entries of {@code Z⁻¹} ({@code inverseSum}).
     * @throws IllegalStateException naming the kernel if {@code Z} is singular.
     */
    static Smoother smootherOf(final DenseMatrix kernelMatrix, final double softMargin, final String kernel) {
        final int rows = kernelMatrix.nrow();
        final DenseMatrix regularisedKernelMatrix = kernelMatrix.copy();
        for(int i = 0; i < rows; ++i) {
            final double regularised = kernelMatrix.get(i, i) + 1.0 / softMargin;
            regularisedKernelMatrix.set(i, i, regularised);
        }

        final DenseMatrix inverse = inverseOf(regularisedKernelMatrix, kernel);
        final double inverseSum = inverse.colSums()
                                         .sum();

        final DenseMatrix onesOverC = DenseMatrix.zeros(ScalarType.Float64, rows, rows);
        onesOverC.fill(1.0 / inverseSum);
        final DenseMatrix rowOfOnesOverC = DenseMatrix.zeros(ScalarType.Float64, 1, rows);
        rowOfOnesOverC.fill(1.0 / inverseSum);

        final DenseMatrix correction = inverse.mm(onesOverC)
                                              .mm(inverse);
        final DenseMatrix weights = inverse.copy()
                                           .sub(correction);
        final DenseMatrix offset = rowOfOnesOverC.mm(inverse);
        final DenseMatrix matrix = kernelMatrix.mm(weights);
        for(int i = 0; i < rows; ++i) {
            for(int j = 0; j < rows; ++j) {
                final double entry = matrix.get(i, j) + offset.get(0, j);
                matrix.set(i, j, entry);
            }
        }

        return new Smoother(weights, offset, matrix);
    }

    @Override
    public String toString() {
        return "prediction error";
    }

    /**
     * The smoother of the least-squares SVR on the training inputs. The names weights and offset are not from the
     *   paper.
     *
     * @param weights The smoother weights {@code Z⁻¹ − Z⁻¹JZ⁻¹/c}, n × n.
     * @param offset The smoother offset {@code 1ᵀZ⁻¹/c}, 1 × n.
     * @param matrix The smoother matrix {@code L} on the training inputs, n × n.
     */
    record Smoother(DenseMatrix weights, DenseMatrix offset, DenseMatrix matrix) {
    }
}
