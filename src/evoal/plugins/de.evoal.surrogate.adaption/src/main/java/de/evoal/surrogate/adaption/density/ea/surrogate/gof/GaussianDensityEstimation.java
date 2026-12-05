package de.evoal.surrogate.adaption.density.ea.surrogate.gof;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import smile.stat.distribution.GaussianDistribution;

import de.evoal.core.api.utils.Requirements;
import de.evoal.surrogate.adaption.density.model.GaussianDensityData;

/**
 * Fits a normal distribution to the training values of each input and output feature of the
 *   surrogate, with the sample mean and the sample standard deviation (denominator n − 1),
 *   and stores μ and σ with the model (DL function {@code 'gaussian-density-estimation'}).
 */
@Dependent
@Named("de.evoal.surrogate.adaption.density.ml.gaussian-density-estimation")
public class GaussianDensityEstimation extends AbstractDensityEstimation {

    /**
     * Creates the estimation that stores a normal distribution per input feature.
     */
    public GaussianDensityEstimation() {
        super("gaussian-density-estimation");
    }

    @Override
    protected void readArguments(final Object[] arguments) {
        Requirements.requireSize(arguments, 0);
    }

    @Override
    protected GaussianDensityData calculateDensityData(final double[] values) {
        return new GaussianDensityData(GaussianDistribution.fit(values));
    }
}
