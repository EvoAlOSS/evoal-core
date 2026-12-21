package de.evoal.surrogate.simple.polynomial;

import java.util.List;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.NonNull;

import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.io.pson.AbstractPSONWriter;
import de.evoal.surrogate.api.io.pson.Parameter;
import de.evoal.surrogate.api.io.pson.SurrogateConfiguration;

/**
 * Writes the degree and the coefficients of the model {@code 'polynomial-regression'} into a PSON model file. The
 *   coefficients are those of 1, x, …, x^d, where x is the input as the model gets it, after the preparation steps.
 */
@Dependent
@Named("de.evoal.surrogate.simple.ml.polynomial-regression-writer-pson")
public class PolynomialFunctionPSONWriter extends AbstractPSONWriter {
    /**
     * The entry of the coefficients.
     */
    static final String COEFFICIENTS_PARAMETER_NAME = "coefficients";

    /**
     * The entry of the degree.
     */
    static final String DEGREE_PARAMETER_NAME = "degree";

    @Override
    protected void toConfiguration(final @NonNull ModelFunction function,
                                   final @NonNull SurrogateConfiguration configuration) {
        final PolynomialFunction polynomial = (PolynomialFunction) function;
        final int degree = polynomial.getDegree();
        final double[] coefficients = polynomial.getCoefficients();
        final List<Parameter> state = List.of(new Parameter(DEGREE_PARAMETER_NAME, degree),
                                              new Parameter(COEFFICIENTS_PARAMETER_NAME, coefficients));

        configuration.getState()
                     .addAll(state);
    }
}
