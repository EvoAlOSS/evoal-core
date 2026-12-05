package de.evoal.surrogate.adaption.density.ea.surrogate.gof;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import de.evoal.core.api.utils.Requirements;
import de.evoal.surrogate.adaption.density.model.KernelDensityData;

/**
 * Estimates the density of each input and output feature of the surrogate by a kernel density
 *   estimate with a Gaussian kernel whose standard deviation is the configured bandwidth, and
 *   stores the bandwidth and the training values with the model (DL function
 *   {@code 'kernel-density-estimation'}).
 */
@Dependent
@Named("de.evoal.surrogate.adaption.density.ml.kernel-density-estimation")
public class KernelDensityEstimation extends AbstractDensityEstimation {
    /**
     * The bandwidth h of the call.
     */
    private double bandwidth;

    /**
     * Creates the estimation that stores a Gaussian kernel density per input feature.
     */
    public KernelDensityEstimation() {
        super("kernel-density-estimation");
    }

    @Override
    protected void readArguments(final Object[] arguments) {
        Requirements.requireSize(arguments, 1);

        bandwidth = (Double) arguments[0];
    }

    @Override
    protected KernelDensityData calculateDensityData(final double[] values) {
        return new KernelDensityData(bandwidth, values);
    }
}
