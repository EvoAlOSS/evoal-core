package de.evoal.surrogate.simple.regression;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.training.AbstractModelLearner;

/**
 * Base class of the learners of the DL type {@code 'simple-regression'}. It collects the numbers of the rows, checks
 *   that they determine the coefficients and leaves the calculation of the coefficients to the subclass.
 */
@Slf4j
public abstract class SimpleRegressionLearner extends AbstractModelLearner {
    private ModelFunction function;

    private RegressionVariable input;

    /**
     * The numbers of the rows in the order of the rows. The row objects are not kept, because a later step may change
     *   them.
     */
    private final List<Observation> observations = new ArrayList<>();

    private RegressionVariable output;

    /**
     * The DL type of the model without its module.
     */
    private final String type;

    /**
     * @param type The DL type of the model without its module.
     */
    protected SimpleRegressionLearner(final @NonNull String type) {
        this.type = type;
    }

    /**
     * {@inheritDoc}
     *
     * @throws IllegalArgumentException if the input or the output has no value, or one that is not a finite number.
     */
    @Override
    public void add(final @NonNull TypedEObject row) {
        final double inputValue = input.valueOf(row);
        final double outputValue = output.valueOf(row);
        final Observation observation = new Observation(inputValue, outputValue);

        observations.add(observation);
    }

    /**
     * @param coefficients The coefficients of {@link #estimate(List)}.
     * @return The model with the coefficients.
     */
    protected abstract ModelFunction createFunction(double[] coefficients);

    /**
     * Calculates the coefficients that minimise the sum of the squared errors.
     *
     * @param observations The numbers of the rows, with at least {@link #numberOfCoefficients()} different inputs.
     * @return The coefficients of 1, x, x², and so on.
     * @throws IllegalStateException if the calculation finds no solution.
     */
    protected abstract double[] estimate(List<Observation> observations);

    /**
     * {@inheritDoc}
     *
     * @throws IllegalStateException if the rows have fewer different values of the input than the model has
     *   coefficients, since infinitely many coefficients then fit equally well, or if the calculation finds no finite
     *   coefficients.
     */
    @Override
    public void learn() {
        requireDifferentInputs();

        final double[] coefficients = estimate(observations);
        final boolean allFinite = Arrays.stream(coefficients)
                                        .allMatch(Double::isFinite);
        if(!allFinite) {
            throw withoutFiniteCoefficients();
        }

        function = createFunction(coefficients);
    }

    /**
     * @return The number of coefficients of the model, which is the number of different inputs that it needs.
     */
    protected abstract int numberOfCoefficients();

    private void requireDifferentInputs() {
        // adding 0.0 turns -0.0 into 0.0, which are different for distinct()
        final long differentInputs = observations.stream()
                                                 .mapToDouble(observation -> observation.input() + 0.0)
                                                 .distinct()
                                                 .count();
        final int neededInputs = numberOfCoefficients();
        if(differentInputs < neededInputs) {
            throw new IllegalStateException("The model '" + type + "' needs at least " + neededInputs
                                            + " different values of the input '" + input.name()
                                            + "', but the training data has " + differentInputs + ".");
        }
    }

    /**
     * {@inheritDoc}
     *
     * @throws IllegalArgumentException if there is not exactly one input and one output.
     */
    @Override
    public void setFeatureSpaces(final @NonNull Space inputFeatures, final @NonNull Space outputFeatures) {
        super.setFeatureSpaces(inputFeatures, outputFeatures);

        input = RegressionVariable.of(type, "input", inputFeatures);
        output = RegressionVariable.of(type, "output", outputFeatures);

        final String inputName = input.name();
        final String outputName = output.name();
        log.info("Mapping '{}' to '{}'.", inputName, outputName);
    }

    /**
     * @return The model of {@link #learn()}.
     * @throws IllegalStateException if {@link #learn()} was not called.
     */
    @Override
    public @NonNull ModelFunction toFunction() {
        if(function == null) {
            throw new IllegalStateException("The model '" + type + "' is not learnt yet.");
        }

        return function;
    }

    /**
     * Coefficients that are not finite come from values that are too large for double precision, of the input or of
     *   the output, or from values of the input that are too close together.
     *
     * @return The exception for coefficients that are not finite, which names both features.
     */
    private IllegalStateException withoutFiniteCoefficients() {
        return new IllegalStateException("The model '" + type + "' cannot be calculated from the values of the input '"
                                         + input.name() + "' and the output '" + output.name() + "': a coefficient "
                                         + "is not a finite number. Scale the feature with very large or very close "
                                         + "values, e.g. with 'z-score-normalisation' in 'specify preparation steps "
                                         + "[...]'.");
    }

    /**
     * @param reason Why the calculation finds no solution, without a full stop.
     * @param cause The exception of the calculation, or {@code null}.
     * @return The exception for a calculation without a solution that depends on the values of the input only, which
     *   names the preparation step that helps.
     */
    protected IllegalStateException withoutSolution(final @NonNull String reason, final Throwable cause) {
        return new IllegalStateException("The model '" + type + "' cannot be calculated from the values of the input '"
                                         + input.name() + "': " + reason + ". Add 'z-score-normalisation' of '"
                                         + input.name() + "' to 'specify preparation steps [...]'.", cause);
    }
}
