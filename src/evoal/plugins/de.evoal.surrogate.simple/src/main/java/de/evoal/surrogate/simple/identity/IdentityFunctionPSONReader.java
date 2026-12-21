package de.evoal.surrogate.simple.identity;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import de.evoal.models.core.ecore.Space;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.io.pson.AbstractPSONReader;

/**
 * Reads the model {@code identity} from a PSON model file.
 */
@Dependent
@Named("de.evoal.surrogate.simple.ml.identity-reader-pson")
@SuppressWarnings("rawtypes")
public class IdentityFunctionPSONReader extends AbstractPSONReader {
    @Override
    public ModelFunction load() {
        storage.load();

        final Space input = getInput();
        final Space output = getOutput();

        return new IdentityFunction(input, output);
    }
}
