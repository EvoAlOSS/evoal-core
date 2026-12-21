package de.evoal.surrogate.simple.regression;

import lombok.NonNull;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.function.ModelFunction;

/**
 * Base class of the models of the DL type {@code 'simple-regression'}: they predict one output from one input.
 */
public abstract class SimpleRegressionFunction extends ModelFunction {
    /**
     * The DL module of the models, with the dot before the name of a type.
     */
    private static final String MODULE = "de.evoal.surrogate.simple.ml.";

    private final RegressionVariable inputVariable;

    private final RegressionVariable outputVariable;

    /**
     * @param type The DL type of the model without its module.
     * @param input The inputs of the model.
     * @param output The outputs of the model.
     * @throws IllegalArgumentException if there is not exactly one input and one output.
     */
    protected SimpleRegressionFunction(final @NonNull String type, final @NonNull Space input,
                                       final @NonNull Space output) {
        super(MODULE + type, input, output);

        this.inputVariable = RegressionVariable.of(type, "input", input);
        this.outputVariable = RegressionVariable.of(type, "output", output);
    }

    /**
     * {@inheritDoc}
     *
     * @throws IllegalArgumentException if the input has no value, or one that is not a finite number.
     */
    @Override
    public void apply(final @NonNull TypedEObject input, final @NonNull TypedEObject output) {
        final double value = inputVariable.valueOf(input);
        final double prediction = predict(value);

        output.eSet(outputVariable.feature(), prediction);
    }

    /**
     * {@inheritDoc}
     * <p>
     * The prediction only reads the coefficients, which never change.
     */
    @Override
    public boolean isThreadSafe() {
        return true;
    }

    /**
     * @param input The value of the input.
     * @return The value that the model predicts for the output.
     */
    protected abstract double predict(double input);
}
