package de.evoal.surrogate.simple.polynomial;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import de.evoal.models.core.ecore.Space;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.io.pson.AbstractPSONReader;

/**
 * Reads the model {@code 'polynomial-regression'} from a PSON model file.
 */
@Dependent
@Named("de.evoal.surrogate.simple.ml.polynomial-regression-reader-pson")
@SuppressWarnings("rawtypes")
public class PolynomialFunctionPSONReader extends AbstractPSONReader {
    /**
     * @throws IllegalStateException if the degree or the coefficients are missing or have the wrong type, if the degree
     *   is less than 1, or if the number of coefficients does not fit the degree.
     */
    @Override
    protected ModelFunction read(final int revision) {
        final int degree = readStateEntry(storage, PolynomialFunctionPSONWriter.DEGREE_PARAMETER_NAME, Integer.class);
        final double[] coefficients = readStateEntry(storage, PolynomialFunctionPSONWriter.COEFFICIENTS_PARAMETER_NAME,
                                                     double[].class);

        if(degree < 1) {
            final String model = describe(storage);
            throw new IllegalStateException("The " + model + " has the '"
                                            + PolynomialFunctionPSONWriter.DEGREE_PARAMETER_NAME + "' " + degree
                                            + ", but a polynomial regression needs at least 1.");
        }

        final int neededCoefficients = degree + 1;
        if(coefficients.length != neededCoefficients) {
            final String model = describe(storage);
            throw new IllegalStateException("The " + model + " has " + coefficients.length + " '"
                                            + PolynomialFunctionPSONWriter.COEFFICIENTS_PARAMETER_NAME
                                            + "', but a polynomial of the degree " + degree + " has "
                                            + neededCoefficients + ".");
        }

        final Space input = getInput();
        final Space output = getOutput();

        return new PolynomialFunction(input, output, coefficients);
    }
}
