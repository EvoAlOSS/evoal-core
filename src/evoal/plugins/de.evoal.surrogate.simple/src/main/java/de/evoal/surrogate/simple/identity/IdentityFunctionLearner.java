package de.evoal.surrogate.simple.identity;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.NonNull;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.training.AbstractModelLearner;

/**
 * Learns the model {@code identity}: nothing to learn, the learner only checks that the inputs
 *   can be mapped to the outputs position by position.
 */
@Dependent
@Named("de.evoal.surrogate.simple.ml.identity-learner")
public class IdentityFunctionLearner extends AbstractModelLearner {
    @Override
    public void add(final TypedEObject features) {
    }

    @Override
    public void learn() {
    }

    /**
     * {@inheritDoc}
     *
     * @throws IllegalArgumentException if the inputs cannot be mapped to the outputs, see
     *   {@link IdentityFunction#requireMappable}.
     */
    @Override
    public void setFeatureSpaces(final Space inputFeatures, final Space outputFeatures) {
        super.setFeatureSpaces(inputFeatures, outputFeatures);

        IdentityFunction.requireMappable(inputFeatures, outputFeatures);
    }

    @Override
    public @NonNull ModelFunction toFunction() {
        return new IdentityFunction(super.inputFeatures, super.outputFeatures);
    }
}
