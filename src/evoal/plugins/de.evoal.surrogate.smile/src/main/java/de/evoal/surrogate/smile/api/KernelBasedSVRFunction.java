package de.evoal.surrogate.smile.api;

import java.util.Iterator;
import java.util.Map;

import lombok.Getter;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EStructuralFeature;

import smile.regression.KernelMachine;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.function.ModelFunction;

/**
 * An ε-SVR model: the kernel machine works on standardised data. Each input is standardised with the mean and
 *   standard deviation of its training values before the kernel machine predicts, and the prediction is mapped back
 *   with the mean and standard deviation of the training output. A standard deviation of 0 (a constant feature or a
 *   single training row) is taken as 1, so the feature is only shifted (see {@link #standardDeviationOrOne(double)}).
 */
@Slf4j
public class KernelBasedSVRFunction extends ModelFunction {
    /**
     * The parameters of the learner, among them the kernel configuration, as the model file stores them.
     */
    @Getter
    private final Map<String, Object> parameters;

    /**
     * The kernel machine of the SVR.
     */
    @Getter
    private final KernelMachine<double[]> regression;

    /**
     * The soft margin C of the SVR: the weight of the training errors outside the ε-tube.
     */
    @Getter
    private final double softMargin;

    /**
     * The means of the training inputs.
     */
    @Getter
    private final double[] sourceMeans;

    /**
     * The standard deviations of the training inputs.
     */
    @Getter
    private final double[] sourceSDs;

    /**
     * The mean of the training output.
     */
    @Getter
    private final double[] targetMeans;

    /**
     * The standard deviation of the training output.
     */
    @Getter
    private final double[] targetSDs;

    /**
     * Creates the model. A standard deviation of 0, e.g. from a model file written before EvoAl 2027.4.0, is replaced
     *   by 1 with a warning naming the feature.
     *
     * @param input The input features.
     * @param output The single output feature.
     * @param parameters The parameters of the learner as the model file stores them.
     * @param regression The kernel machine.
     * @param softMargin The soft margin C of the SVR.
     * @param sourceMeans The means of the training inputs.
     * @param sourceSDs The standard deviations of the training inputs.
     * @param targetMeans The mean of the training output.
     * @param targetSDs The standard deviation of the training output.
     */
    public KernelBasedSVRFunction(final Space input,
                                  final Space output,
                                  final Map<String, Object> parameters,
                                  final KernelMachine<double[]> regression,
                                  final double softMargin,
                                  final double[] sourceMeans,
                                  final double[] sourceSDs,
                                  final double[] targetMeans,
                                  final double[] targetSDs) {
        super("de.evoal.surrogate.smile.ml.epsilon-svr", input, output);

        this.sourceMeans = sourceMeans;
        this.sourceSDs = standardDeviationsOrOne(sourceSDs, input);
        this.targetMeans = targetMeans;
        this.targetSDs = standardDeviationsOrOne(targetSDs, output);
        this.parameters = parameters;

        this.regression = regression;
        this.softMargin = softMargin;
    }

    @Override
    public void apply(final @NonNull TypedEObject input, final @NonNull TypedEObject output) {
        final double[] inputData = new double[this.input.size()];

        int index = 0;
        for(final EStructuralFeature feature : this.input) {
            inputData[index] = (input.eGetAsDouble(feature) - sourceMeans[index]) / sourceSDs[index];
            index += 1;
        }

        final double predictedValue = (regression.predict(inputData) * targetSDs[0]) + targetMeans[0];
        final EStructuralFeature oFeature = this.output.iterator().next();

        output.eSet(oFeature, predictedValue);
    }

    /**
     * {@inheritDoc}
     * <p>
     * Smile's kernel machine sums the kernel values of the final support vectors, and the kernels have final
     *   parameters only.
     */
    @Override
    public boolean isThreadSafe() {
        return true;
    }

    /**
     * The standard deviation by which a feature is divided when it is standardised. A standard deviation of 0, which a
     *   constant feature or a single training row gives, is replaced by 1, so the feature is only shifted, as
     *   {@code 'z-score-normalisation'} does.
     *
     * @param standardDeviation The standard deviation of the training values.
     * @return The standard deviation, or 1 if it is 0.
     */
    public static double standardDeviationOrOne(final double standardDeviation) {
        return standardDeviation == 0.0 ? 1.0 : standardDeviation;
    }

    private static double[] standardDeviationsOrOne(final double[] standardDeviations, final Space features) {
        final double[] result = standardDeviations.clone();
        final Iterator<EStructuralFeature> names = features.iterator();

        for(int index = 0; index < result.length; ++index) {
            final String name = names.hasNext() ? names.next().getName() : "#" + index;
            if(result[index] == 0.0) {
                log.warn("The SVR model stores a standard deviation of 0 for '{}', which is taken as 1, "
                         + "so the feature is only shifted.", name);
                result[index] = 1.0;
            }
        }

        return result;
    }
}
