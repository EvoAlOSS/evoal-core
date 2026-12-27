package de.evoal.surrogate.adaption.density.ea.surrogate.gof;

import java.util.Arrays;
import java.util.DoubleSummaryStatistics;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import smile.stat.distribution.GaussianDistribution;

import de.evoal.core.api.utils.Requirements;

import de.evoal.surrogate.adaption.density.model.GaussianDensityData;

/**
 * Fits a normal distribution to the training values of each input and output feature of the
 *   surrogate, with the sample mean and the sample standard deviation (denominator n − 1),
 *   and stores μ, σ and the minimum and the maximum of the training values with the model (DL
 *   function {@code 'gaussian-density-estimation'}). The density adaption takes the range of the
 *   training values from the minimum and the maximum.
 */
@Dependent
@Named("de.evoal.surrogate.adaption.density.ml.gaussian-density-estimation")
public class GaussianDensityEstimation extends AbstractDensityEstimation {

    /**
     * Creates the estimation that stores a normal distribution per input and output feature.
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
        final GaussianDistribution distribution = GaussianDistribution.fit(values);
        final DoubleSummaryStatistics statistics = Arrays.stream(values)
                                                         .summaryStatistics();
        final double minimum = statistics.getMin();
        final double maximum = statistics.getMax();

        return new GaussianDensityData(distribution, minimum, maximum);
    }
}
