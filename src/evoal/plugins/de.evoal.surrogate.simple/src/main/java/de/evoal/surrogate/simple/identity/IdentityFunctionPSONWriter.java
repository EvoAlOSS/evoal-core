package de.evoal.surrogate.simple.identity;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.NonNull;

import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.io.pson.AbstractPSONWriter;
import de.evoal.surrogate.api.io.pson.SurrogateConfiguration;

/**
 * Writes the model {@code identity} into a PSON model file. The model has no state of its own.
 */
@Dependent
@Named("de.evoal.surrogate.simple.ml.identity-writer-pson")
public class IdentityFunctionPSONWriter extends AbstractPSONWriter {
    @Override
    protected void toConfiguration(final @NonNull ModelFunction function,
                                   final @NonNull SurrogateConfiguration configuration) {
    }
}
