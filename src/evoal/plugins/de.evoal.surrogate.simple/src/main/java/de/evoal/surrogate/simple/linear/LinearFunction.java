package de.evoal.surrogate.simple.linear;

import lombok.Getter;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import de.evoal.models.core.ecore.Space;
import de.evoal.surrogate.simple.regression.SimpleRegressionFunction;

/**
 * The model {@code 'linear-regression'}: the line ŷ = β₀ + β₁·x.
 */
@Slf4j
public class LinearFunction extends SimpleRegressionFunction {
    /**
     * The DL type of the model without its module.
     */
    public static final String TYPE = "linear-regression";

    /**
     * β₀.
     */
    @Getter
    private final double intercept;

    /**
     * β₁.
     */
    @Getter
    private final double slope;

    /**
     * @param input The inputs of the model.
     * @param output The outputs of the model.
     * @param slope β₁.
     * @param intercept β₀.
     * @throws IllegalArgumentException if there is not exactly one input and one output.
     */
    public LinearFunction(final @NonNull Space input, final @NonNull Space output, final double slope,
                          final double intercept) {
        super(TYPE, input, output);

        this.slope = slope;
        this.intercept = intercept;

        log.info("Using linear regression f(x) = {} * x + {}.", slope, intercept);
    }

    @Override
    protected double predict(final double input) {
        return intercept + slope * input;
    }
}
