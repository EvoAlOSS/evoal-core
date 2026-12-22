package de.evoal.surrogate.simple.linear;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import de.evoal.models.core.ecore.Space;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.io.pson.AbstractPSONReader;

/**
 * Reads the model {@code 'linear-regression'} from a PSON model file.
 */
@Dependent
@Named("de.evoal.surrogate.simple.ml.linear-regression-reader-pson")
@SuppressWarnings("rawtypes")
public class LinearFunctionPSONReader extends AbstractPSONReader {
    /**
     * @throws IllegalStateException if the slope or the intercept is missing or is no number.
     */
    @Override
    protected ModelFunction read(final int revision) {
        final double slope = readStateEntry(storage, LinearFunctionPSONWriter.SLOPE_PARAMETER_NAME, Double.class);
        final double intercept = readStateEntry(storage, LinearFunctionPSONWriter.INTERCEPT_PARAMETER_NAME,
                                                Double.class);

        final Space input = getInput();
        final Space output = getOutput();

        return new LinearFunction(input, output, slope, intercept);
    }
}
