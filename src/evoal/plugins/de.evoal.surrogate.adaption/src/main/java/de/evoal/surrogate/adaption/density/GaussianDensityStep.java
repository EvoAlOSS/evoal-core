package de.evoal.surrogate.adaption.density;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

/**
 * Density adaption with the Gaussian density stored with the model (DL type
 *   {@code 'gaussian-density'}).
 */
@Dependent
@Named("de.evoal.surrogate.adaption.density.optimisation.gaussian-density")
public class GaussianDensityStep extends DensityStep {
    /**
     * Creates the step that restores the Gaussian densities of the features.
     */
    public GaussianDensityStep() {
        super(GaussianDensityData::restore);
    }
}
