package de.evoal.surrogate.smile.api;

import java.util.Map;

import lombok.Getter;
import lombok.NonNull;

import org.eclipse.emf.ecore.EStructuralFeature;

import smile.regression.KernelMachine;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.function.ModelFunction;

import de.evoal.surrogate.smile.HellingerKernel;

/**
 * An ε-SVR model: the kernel machine predicts from the inputs as the preparation steps of the model leave them,
 *   without a standardisation of its own, and its prediction is the output before the preparation steps are undone.
 */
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
     * Creates the model.
     *
     * @param input The input features.
     * @param output The single output feature.
     * @param parameters The parameters of the learner as the model file stores them.
     * @param regression The kernel machine, learned on the prepared training rows.
     * @param softMargin The soft margin C of the SVR.
     */
    public KernelBasedSVRFunction(final Space input,
                                  final Space output,
                                  final Map<String, Object> parameters,
                                  final KernelMachine<double[]> regression,
                                  final double softMargin) {
        super("de.evoal.surrogate.smile.ml.epsilon-svr", input, output);

        this.parameters = parameters;
        this.regression = regression;
        this.softMargin = softMargin;
    }

    /**
     * {@inheritDoc}
     *
     * @throws IllegalArgumentException naming the input if the SVR uses the Hellinger kernel and a prepared input is
     *   negative.
     */
    @Override
    public void apply(final @NonNull TypedEObject input, final @NonNull TypedEObject output) {
        final double[] point = toArray(input);
        final double predictedValue;
        try {
            predictedValue = regression.predict(point);
        } catch(final HellingerKernel.NegativeInputException e) {
            throw e.toPredictionError("the SVR", this.input, point);
        }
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

    private double[] toArray(final TypedEObject input) {
        final double[] inputData = new double[this.input.size()];

        int index = 0;
        for(final EStructuralFeature feature : this.input) {
            inputData[index] = input.eGetAsDouble(feature);
            index += 1;
        }

        return inputData;
    }
}
