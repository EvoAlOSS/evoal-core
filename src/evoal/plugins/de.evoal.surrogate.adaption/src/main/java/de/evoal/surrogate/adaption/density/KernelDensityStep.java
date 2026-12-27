package de.evoal.surrogate.adaption.density;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

/**
 * Density adaption with the kernel density stored with the model (DL type
 *   {@code 'kernel-density'}).
 */
@Dependent
@Named("de.evoal.surrogate.adaption.density.optimisation.kernel-density")
public class KernelDensityStep extends DensityStep {
    /**
     * Creates the step that restores the kernel densities of the features.
     */
    public KernelDensityStep() {
        super(KernelDensityData::restore);
    }
}
