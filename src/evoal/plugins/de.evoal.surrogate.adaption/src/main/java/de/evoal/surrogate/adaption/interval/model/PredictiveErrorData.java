package de.evoal.surrogate.adaption.interval.model;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.eclipse.emf.ecore.EStructuralFeature;

import smile.tensor.DenseMatrix;

import de.evoal.core.api.math.EvoalMath;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.function.PredictionPipeline;
import de.evoal.surrogate.api.io.ModelReader;
import de.evoal.surrogate.api.io.ModelWriter;
import de.evoal.surrogate.api.io.pson.Parameter;
import de.evoal.surrogate.smile.api.KernelBasedSVRFunction;

/**
 * The prediction error data of an {@code 'epsilon-svr'}, calculated during training by {@code 'predictive-error'} and
 *   stored with the model as information of its output. It gives the width of the approximate prediction interval of
 *   De Brabanter et al. (2011, eq. 16) for least-squares SVR, which Plump et al. (2021) use for an SVR surrogate with
 *   the soft margin C as the regularisation γ: {@code 2 · z · sqrt(σ̂²(x) + Σ_i L_i(x)² σ̂²(x_i))}.
 * <p>
 * The smoother vector of a candidate is {@code L(x) = Ω(x) · W + o} (De Brabanter et al. eq. 7) with the kernel values
 *   {@code Ω(x)} between the prepared candidate and the prepared training inputs, the smoother weights
 *   {@code W = Z⁻¹ − Z⁻¹JZ⁻¹/c} and the smoother offset {@code o = 1ᵀZ⁻¹/c}, with {@code Z = Ω + I/C} and
 *   {@code c = 1ᵀZ⁻¹1}. The noise variance at the candidate is {@code σ̂²(x) = Σ_l L_l(x) ε_l² / (1 + Σ_l L_l(x) δ_l)}
 *   (eq. 10) with the residuals {@code ε} of the SVR and {@code δ = diag(LLᵀ − L − Lᵀ)} of the smoother matrix on the
 *   training inputs. Eq. (10) smooths the squared residuals with a smoother {@code S} of its own, which only has to
 *   preserve constant vectors (Theorem 3). EvoAl takes the smoother {@code L} of the SVR as {@code S}, whose weights
 *   sum to 1 (Lemma 1). The variance of the estimator is {@code Σ_i L_i(x)² σ̂²(x_i)} (eq. 11) with the noise variances
 *   {@code σ̂²(x_i)} at the training inputs. Plump et al. 2021 square {@code σ̂²(x_i)} once more in eq. (15) and
 *   Alg. 2, read here as a slip in the notation. The numerator of eq. (10) is clipped at 0, as LS-SVMlab does, and a
 *   denominator that is not positive stops the run.
 * <p>
 * The smoother weights are n × n numbers for n training rows, so the model file grows with n², as in Alg. 1 of Plump
 *   et al. 2021. The names smoother weights and smoother offset are not from the papers.
 */
public final class PredictiveErrorData {
    /**
     * The namespace of the keys of the stored information.
     */
    private static final String NAMESPACE = "de.evoal.surrogate.adaption.interval";

    /**
     * The key of {@code δ = diag(LLᵀ − L − Lᵀ)}, one value per training row.
     */
    private static final String DELTA = NAMESPACE + ".prediction-error-delta";

    /**
     * The key of the residuals {@code ε_i = y_i − ŷ_i} of the SVR at the training rows, in the original unit of the
     *   output. The epsilon of the key is the residual of De Brabanter et al., not the ε of the SVR.
     */
    private static final String EPSILON = NAMESPACE + ".prediction-error-epsilon";

    /**
     * The key of the smoother weights {@code W = Z⁻¹ − Z⁻¹JZ⁻¹/c}, an n × n matrix.
     */
    private static final String ISM = NAMESPACE + ".prediction-error-ism";

    /**
     * The key of the smoother offset {@code o = 1ᵀZ⁻¹/c}, a 1 × n matrix.
     */
    private static final String ISV = NAMESPACE + ".prediction-error-isv";

    /**
     * The key of the noise variances {@code σ̂²(x_i)} at the training rows (eq. 10). The key says sigma, but the values
     *   are variances.
     */
    private static final String SIGMA = NAMESPACE + ".prediction-error-sigma";

    /**
     * The key of the training inputs as the preparation steps of the model leave them.
     */
    private static final String TRAINING = NAMESPACE + ".prediction-error-training";

    /**
     * The keys that the prediction interval needs.
     */
    private static final List<String> NEEDED_KEYS = List.of(SIGMA, EPSILON, TRAINING, DELTA, ISV, ISM);

    /**
     * {@code δ = diag(LLᵀ − L − Lᵀ)}, one value per training row.
     */
    private final double[] delta;

    /**
     * The residuals {@code ε_i = y_i − ŷ_i} of the SVR, in the original unit of the output.
     */
    private final double[] residuals;

    /**
     * The noise variances {@code σ̂²(x_i)} at the training inputs.
     */
    private final double[] sigmaSquared;

    /**
     * The smoother offset {@code o = 1ᵀZ⁻¹/c}.
     */
    private final double[] smootherOffset;

    /**
     * The smoother weights {@code W = Z⁻¹ − Z⁻¹JZ⁻¹/c}, by row.
     */
    private final double[][] smootherWeights;

    /**
     * The training inputs as the preparation steps of the model leave them, by row.
     */
    private final double[][] trainingInputs;

    /**
     * @param trainingInputs The prepared training inputs, by row.
     * @param residuals The residuals of the SVR, in the original unit of the output.
     * @param delta {@code diag(LLᵀ − L − Lᵀ)}.
     * @param sigmaSquared The noise variances at the training inputs.
     * @param smootherWeights The smoother weights {@code Z⁻¹ − Z⁻¹JZ⁻¹/c}, by row.
     * @param smootherOffset The smoother offset {@code 1ᵀZ⁻¹/c}.
     */
    public PredictiveErrorData(final double[][] trainingInputs,
                               final double[] residuals,
                               final double[] delta,
                               final double[] sigmaSquared,
                               final double[][] smootherWeights,
                               final double[] smootherOffset) {
        this.trainingInputs = trainingInputs;
        this.residuals = residuals;
        this.delta = delta;
        this.sigmaSquared = sigmaSquared;
        this.smootherWeights = smootherWeights;
        this.smootherOffset = smootherOffset;
    }

    private static void attach(final ModelWriter writer, final EStructuralFeature feature, final String name,
                               final Object value) {
        final Parameter parameter = Parameter.builder()
                                             .name(name)
                                             .value(value)
                                             .build();

        writer.addOutputFeatureInformation(feature, parameter);
    }

    /**
     * Stores the data as information of the output feature, with the keys and the value types of earlier versions of
     *   EvoAl.
     *
     * @param writer The writer of the model.
     * @param feature The output of the model.
     */
    public void attachTo(final ModelWriter writer, final EStructuralFeature feature) {
        final DenseMatrix weights = DenseMatrix.of(smootherWeights);
        final double[][] offsetRow = {smootherOffset};
        final DenseMatrix offset = DenseMatrix.of(offsetRow);

        attach(writer, feature, SIGMA, sigmaSquared);
        attach(writer, feature, EPSILON, residuals);
        attach(writer, feature, TRAINING, trainingInputs);
        attach(writer, feature, DELTA, delta);
        attach(writer, feature, ISV, offset);
        attach(writer, feature, ISM, weights);
    }

    /**
     * Reads the data stored with a model. A model file of an earlier version of EvoAl may also store
     *   {@code prediction-error-calculated}, which is ignored.
     *
     * @param reader The reader of the model.
     * @return The data of the output of the model.
     * @throws IllegalStateException naming the output, the stored keys and {@code 'predictive-error'} if a key is
     *   missing, and naming the output and asking to train the model again if a stored noise variance is negative or
     *   not finite.
     */
    public static PredictiveErrorData from(final ModelReader<?, ?> reader) {
        final EStructuralFeature output = reader.getOutput()
                                                .iterator()
                                                .next();
        final Collection<Parameter> information = reader.getOutputFeatureInformation(output);

        return from(information, output);
    }

    /**
     * Reads the data stored for the output. A model file written before EvoAl 2027.4.0 can store a noise variance
     *   {@code σ̂²(x_i)} that is negative or not finite, since the training neither clipped the numerator of eq. (10)
     *   nor checked its denominator then. Such a model has to be trained again.
     *
     * @param information The information stored for the output, possibly {@code null}.
     * @param output The output of the model.
     * @return The data of the output.
     * @throws IllegalStateException naming the output, the stored keys and {@code 'predictive-error'} if a key is
     *   missing, and naming the output and asking to train the model again if a stored noise variance is negative or
     *   not finite.
     */
    static PredictiveErrorData from(final Collection<Parameter> information, final EStructuralFeature output) {
        final Map<String, Object> values = require(information, output);

        final double[][] trainingInputs = (double[][]) values.get(TRAINING);
        final double[] residuals = (double[]) values.get(EPSILON);
        final double[] delta = (double[]) values.get(DELTA);
        final double[] sigmaSquared = (double[]) values.get(SIGMA);
        requireNoiseVariances(sigmaSquared, output);
        final DenseMatrix weights = (DenseMatrix) values.get(ISM);
        final DenseMatrix offset = (DenseMatrix) values.get(ISV);
        final double[][] weightRows = weights.toArray(new double[0][0]);
        final double[][] offsetRows = offset.toArray(new double[0][0]);

        return new PredictiveErrorData(trainingInputs, residuals, delta, sigmaSquared, weightRows, offsetRows[0]);
    }

    /**
     * The kernel values of the SVR between a prepared candidate and the prepared training inputs, the values that the
     *   SVR itself computes for the candidate.
     *
     * @param function The SVR of the model.
     * @param prepared The candidate after the preparation steps of the model.
     * @return One kernel value per training input, in the order of the training inputs.
     */
    double[] kernelValues(final KernelBasedSVRFunction function, final TypedEObject prepared) {
        final Space inputSpace = function.getInput();
        final double[] candidate = new double[inputSpace.size()];

        int j = 0;
        for(final EStructuralFeature feature : inputSpace) {
            candidate[j] = prepared.eGetAsDouble(feature);
            j++;
        }

        final double[] result = new double[trainingInputs.length];
        for(int i = 0; i < trainingInputs.length; ++i) {
            result[i] = function.getRegression()
                                .kernel()
                                .k(candidate, trainingInputs[i]);
        }

        return result;
    }

    /**
     * The noise variance of De Brabanter et al. eq. (10) at a point with the given smoother vector, with the numerator
     *   clipped at 0 as LS-SVMlab does.
     *
     * @param smootherVector The smoother vector {@code L(x)} of the point.
     * @param residuals The residuals {@code ε} of the SVR at the training rows.
     * @param delta {@code diag(LLᵀ − L − Lᵀ)}.
     * @param place Describes the point for the message of a denominator that is not positive, e.g. "at the training
     *   row 3".
     * @return {@code max(0, Σ_l L_l ε_l²) / (1 + Σ_l L_l δ_l)}.
     * @throws IllegalStateException if the denominator is not positive.
     */
    public static double noiseVariance(final double[] smootherVector,
                                       final double[] residuals,
                                       final double[] delta,
                                       final Supplier<String> place) {
        double numerator = 0.0;
        double denominator = 1.0;
        for(int l = 0; l < smootherVector.length; ++l) {
            numerator += smootherVector[l] * EvoalMath.square(residuals[l]);
            denominator += smootherVector[l] * delta[l];
        }

        if(!(denominator > 0.0)) {
            throw new IllegalStateException("The noise variance of 'predictive-error' " + place.get() + " has the "
                                            + "denominator " + denominator + " in eq. (10) of De Brabanter et al. "
                                            + "(2011), which has to be positive.");
        }

        return Math.max(0.0, numerator) / denominator;
    }

    /**
     * Checks that the stored information has every key that the prediction interval needs.
     *
     * @return The stored information by name.
     * @throws IllegalStateException naming the output, the stored keys and {@code 'predictive-error'} if a key is
     *   missing.
     */
    private static Map<String, Object> require(final Collection<Parameter> information,
                                               final EStructuralFeature output) {
        final Map<String, Object> values = new LinkedHashMap<>();
        if(information != null) {
            information.forEach(parameter -> values.put(parameter.getName(), parameter.getValue()));
        }

        final List<String> missing = NEEDED_KEYS.stream()
                                                .filter(key -> !values.containsKey(key))
                                                .toList();
        if(!missing.isEmpty()) {
            final Object stored = values.isEmpty() ? "nothing" : values.keySet();
            throw new IllegalStateException("The surrogate model has no prediction error data for "
                                            + "'prediction-interval' for the output '" + output.getName()
                                            + "' (it stores " + stored + ", and " + missing + " are missing). "
                                            + "Calculate it during training with 'predictive-error' in specify gof.");
        }

        return values;
    }

    /**
     * Checks that every stored noise variance {@code σ̂²(x_i)} is finite and not negative.
     *
     * @param sigmaSquared The stored noise variances at the training rows.
     * @param output The output of the model.
     * @throws IllegalStateException naming the output, the training row and the value if a noise variance is negative
     *   or not finite, and asking to train the model again.
     */
    private static void requireNoiseVariances(final double[] sigmaSquared, final EStructuralFeature output) {
        for(int row = 0; row < sigmaSquared.length; ++row) {
            final double variance = sigmaSquared[row];
            final boolean isValid = variance >= 0.0 && Double.isFinite(variance);
            if(!isValid) {
                throw new IllegalStateException("The surrogate model stores the noise variance " + variance + " at the"
                                                + " training row " + row + " of the output '" + output.getName()
                                                + "' ('" + SIGMA + "'), which 'prediction-interval' needs finite and"
                                                + " not negative. Train the model again with 'predictive-error' in"
                                                + " specify gof.");
            }
        }
    }

    /**
     * The smoother vector {@code L(x) = Ω(x) · W + o} of a candidate, in plain Java with a fixed order of the sums:
     *   each entry adds the products of the kernel values and the weights in the order of the training rows, then the
     *   offset.
     *
     * @param kernelVector The kernel values {@code Ω(x)} of the candidate.
     * @return The smoother vector.
     */
    public double[] smootherVector(final double[] kernelVector) {
        final double[] result = new double[smootherOffset.length];
        for(int i = 0; i < kernelVector.length; ++i) {
            final double kernelValue = kernelVector[i];
            final double[] weights = smootherWeights[i];
            for(int j = 0; j < result.length; ++j) {
                result[j] += kernelValue * weights[j];
            }
        }

        for(int j = 0; j < result.length; ++j) {
            result[j] += smootherOffset[j];
        }

        return result;
    }

    /**
     * The width of the prediction interval at a candidate, in the original unit of the output. The kernel compares the
     *   prepared inputs, the inputs that the SVR sees.
     *
     * @param candidate The candidate, in the original unit.
     * @param objective The name of the output, for the message of a denominator that is not positive.
     * @param function The SVR of the model.
     * @param pipeline The prediction pipeline of the model.
     * @param quantile The quantile {@code z} of the standard normal distribution.
     * @return {@code 2 · z · sqrt(σ̂²(x) + Σ_i L_i(x)² σ̂²(x_i))}.
     * @throws IllegalStateException naming the objective, the candidate and the model if the denominator of eq. (10)
     *   is not positive.
     */
    public double width(final TypedEObject candidate,
                        final String objective,
                        final KernelBasedSVRFunction function,
                        final PredictionPipeline pipeline,
                        final double quantile) {
        final TypedEObject prepared = pipeline.prepare(candidate);
        final double[] kernelVector = kernelValues(function, prepared);

        final Supplier<String> place = () -> "of the objective '" + objective + "' at the candidate " + candidate
                                             + " of the model '" + function.getModelName() + "'";

        return width(kernelVector, quantile, place);
    }

    /**
     * @param kernelVector The kernel values {@code Ω(x)} of the candidate.
     * @param quantile The quantile {@code z} of the standard normal distribution.
     * @param place Describes the candidate for the message of a denominator that is not positive.
     * @return {@code 2 · z · sqrt(σ̂²(x) + Σ_i L_i(x)² σ̂²(x_i))}.
     * @throws IllegalStateException if the denominator of eq. (10) is not positive.
     */
    double width(final double[] kernelVector, final double quantile, final Supplier<String> place) {
        final double[] smootherVector = smootherVector(kernelVector);
        final double sigmaSquaredAtCandidate = noiseVariance(smootherVector, residuals, delta, place);

        double estimatorVariance = 0.0;
        for(int i = 0; i < smootherVector.length; ++i) {
            estimatorVariance += EvoalMath.square(smootherVector[i]) * sigmaSquared[i];
        }

        final double variance = sigmaSquaredAtCandidate + estimatorVariance;

        return 2.0 * quantile * Math.sqrt(variance);
    }
}
