package de.evoal.surrogate.simple.linear;

import java.util.List;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.NonNull;

import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.io.pson.AbstractPSONWriter;
import de.evoal.surrogate.api.io.pson.Parameter;
import de.evoal.surrogate.api.io.pson.SurrogateConfiguration;

/**
 * Writes the slope and the intercept of the model {@code 'linear-regression'} into a PSON model file.
 */
@Dependent
@Named("de.evoal.surrogate.simple.ml.linear-regression-writer-pson")
public class LinearFunctionPSONWriter extends AbstractPSONWriter {
    /**
     * The entry of the intercept.
     */
    static final String INTERCEPT_PARAMETER_NAME = "intercept";

    /**
     * The entry of the slope.
     */
    static final String SLOPE_PARAMETER_NAME = "slope";

    @Override
    protected void toConfiguration(final @NonNull ModelFunction function,
                                   final @NonNull SurrogateConfiguration configuration) {
        final LinearFunction linearFunction = (LinearFunction) function;
        final double slope = linearFunction.getSlope();
        final double intercept = linearFunction.getIntercept();
        final List<Parameter> state = List.of(new Parameter(SLOPE_PARAMETER_NAME, slope),
                                              new Parameter(INTERCEPT_PARAMETER_NAME, intercept));

        configuration.getState()
                     .addAll(state);
    }
}
