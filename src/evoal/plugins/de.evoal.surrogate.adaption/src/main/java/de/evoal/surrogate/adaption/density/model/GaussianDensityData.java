package de.evoal.surrogate.adaption.density.model;

import java.util.Collection;
import java.util.Map;
import java.util.function.Consumer;

import org.eclipse.emf.ecore.EStructuralFeature;

import smile.stat.distribution.GaussianDistribution;

import de.evoal.surrogate.api.io.pson.Parameter;

/**
 * A normal distribution per feature with the sample mean μ and the sample standard deviation
 *   σ (denominator n − 1) of the training values, as {@code 'gaussian-density-estimation'}
 *   fits it. The probability is the normal probability density function at the value. A
 *   constant feature (σ = 0) has the density 1 at μ and 0 elsewhere.
 */
public class GaussianDensityData implements DensityData {
    /**
     * The key of μ in the information of a feature.
     */
    public static final String MU = "density-mu";

    /**
     * The key of σ in the information of a feature.
     */
    public static final String SIGMA = "density-sigma";

    private final GaussianDistribution distribution;

    /**
     * @param distribution The normal distribution fitted to the training values.
     */
    public GaussianDensityData(final GaussianDistribution distribution) {
        this.distribution = distribution;
    }

    /**
     * Restores the density from the information stored with a surrogate model.
     *
     * @param feature The feature.
     * @param information The stored information of the feature.
     * @return The density.
     * @throws IllegalStateException naming the feature if μ or σ is missing.
     */
    public static GaussianDensityData restore(final EStructuralFeature feature,
                                              final Collection<Parameter> information) {
        final Map<String, Object> values = DensityData.require(information, feature, "gaussian-density",
                                                               "gaussian-density-estimation", MU, SIGMA);

        final double mu = (double) values.get(MU);
        final double sigma = (double) values.get(SIGMA);

        return new GaussianDensityData(new GaussianDistribution(mu, sigma));
    }

    @Override
    public void attachTo(final Consumer<Parameter> appender) {
        DensityData.attach(appender, MU, distribution.mu);
        DensityData.attach(appender, SIGMA, distribution.sigma);
    }

    @Override
    public double probability(final double value) {
        return distribution.p(value);
    }
}
