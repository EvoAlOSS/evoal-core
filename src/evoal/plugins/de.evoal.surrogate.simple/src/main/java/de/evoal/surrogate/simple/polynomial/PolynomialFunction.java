package de.evoal.surrogate.simple.polynomial;

import java.util.Arrays;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import de.evoal.models.core.ecore.Space;
import de.evoal.surrogate.simple.regression.SimpleRegressionFunction;

/**
 * The model {@code 'polynomial-regression'}: the polynomial ŷ = β₀ + β₁·x + … + β_d·x^d.
 */
@Slf4j
public class PolynomialFunction extends SimpleRegressionFunction {
    /**
     * The DL type of the model without its module.
     */
    public static final String TYPE = "polynomial-regression";

    /**
     * β₀, β₁, …, β_d.
     */
    private final double[] coefficients;

    /**
     * @param input The inputs of the model.
     * @param output The outputs of the model.
     * @param coefficients The coefficients of 1, x, …, x^d.
     * @throws IllegalArgumentException if there is not exactly one input and one output.
     */
    public PolynomialFunction(final @NonNull Space input, final @NonNull Space output,
                              final double @NonNull [] coefficients) {
        super(TYPE, input, output);

        this.coefficients = coefficients.clone();

        final int degree = getDegree();
        final String values = Arrays.toString(coefficients);
        log.info("Using polynomial regression of degree {} with the coefficients {} of 1, x, x² and so on.", degree,
                 values);
    }

    /**
     * @return A copy of the coefficients of 1, x, …, x^d.
     */
    public double[] getCoefficients() {
        return coefficients.clone();
    }

    /**
     * @return The degree d.
     */
    public int getDegree() {
        return coefficients.length - 1;
    }

    /**
     * Evaluates the polynomial with Horner's method.
     */
    @Override
    protected double predict(final double input) {
        double value = 0.0;
        for(int i = coefficients.length - 1; i >= 0; --i) {
            value = value * input + coefficients[i];
        }

        return value;
    }
}
