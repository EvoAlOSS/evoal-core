package de.evoal.optimisation.main.fitness;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.impl.OptimisationFunctionImpl;

/**
 * The optimisation function of a problem whose real function is unknown (DL type
 *   {@code 'unknown-function'}). It is a placeholder for a surrogate, which replaces it in a
 *   search with a surrogate, and cannot evaluate a candidate itself.
 */
@Dependent
@Named("de.evoal.optimisation.core.unknown-function")
public class UnknownOptimisationFunction extends OptimisationFunctionImpl {
    /**
     * @throws IllegalStateException always: the function is a placeholder for a surrogate.
     */
    @Override
    public TypedEObject evaluate(final TypedEObject candidate) {
        throw new IllegalStateException("The optimisation function 'unknown-function' is a placeholder for a surrogate"
                                        + " and cannot evaluate a candidate. Search with a surrogate or specify the"
                                        + " function of the problem.");
    }
}
