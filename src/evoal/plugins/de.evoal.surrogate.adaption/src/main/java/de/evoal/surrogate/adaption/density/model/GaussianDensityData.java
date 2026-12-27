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
 *   fits it, and the minimum and the maximum of the training values. The probability is the
 *   normal probability density function at the value. A constant feature (σ = 0) has the
 *   density 1 at μ and 0 elsewhere.
 */
public class GaussianDensityData implements DensityData {
    /**
     * The key of the maximum of the training values in the information of a feature.
     */
    public static final String MAXIMUM = "density-maximum";

    /**
     * The key of the minimum of the training values in the information of a feature.
     */
    public static final String MINIMUM = "density-minimum";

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
     * The largest training value.
     */
    private final double maximum;

    /**
     * The smallest training value.
     */
    private final double minimum;

    /**
     * @param distribution The normal distribution fitted to the training values.
     * @param minimum The smallest training value.
     * @param maximum The largest training value.
     */
    public GaussianDensityData(final GaussianDistribution distribution, final double minimum, final double maximum) {
        this.distribution = distribution;
        this.minimum = minimum;
        this.maximum = maximum;
    }

    /**
     * Restores the density from the information stored with a surrogate model.
     *
     * @param feature The feature.
     * @param information The stored information of the feature.
     * @return The density.
     * @throws IllegalStateException naming the feature if μ, σ, the minimum or the maximum is
     *   missing. A model file with μ and σ but without the minimum and the maximum was written
     *   by an older EvoAl and has to be trained again.
     */
    public static GaussianDensityData restore(final EStructuralFeature feature,
                                              final Collection<Parameter> information) {
        final Map<String, Object> values = DensityData.require(information, feature, "gaussian-density",
                                                               "gaussian-density-estimation", MU, SIGMA);
        requireRange(values, feature);

        final double mu = (double) values.get(MU);
        final double sigma = (double) values.get(SIGMA);
        final double minimum = (double) values.get(MINIMUM);
        final double maximum = (double) values.get(MAXIMUM);
        final GaussianDistribution distribution = new GaussianDistribution(mu, sigma);

        return new GaussianDensityData(distribution, minimum, maximum);
    }

    @Override
    public void attachTo(final Consumer<Parameter> appender) {
        DensityData.attach(appender, MU, distribution.mu);
        DensityData.attach(appender, SIGMA, distribution.sigma);
        DensityData.attach(appender, MINIMUM, minimum);
        DensityData.attach(appender, MAXIMUM, maximum);
    }

    @Override
    public double probability(final double value) {
        return distribution.p(value);
    }

    @Override
    public double range() {
        return maximum - minimum;
    }

    /**
     * @throws IllegalStateException naming the feature and the estimation if the minimum or the maximum is missing.
     */
    private static void requireRange(final Map<String, Object> values, final EStructuralFeature feature) {
        final boolean hasRange = values.containsKey(MINIMUM) && values.containsKey(MAXIMUM);
        if(hasRange) {
            return;
        }

        throw new IllegalStateException("The surrogate model stores the Gaussian density of the feature '"
                                        + feature.getName() + "' without the minimum and the maximum of its training"
                                        + " values ('" + MINIMUM + "', '" + MAXIMUM + "'), which 'gaussian-density'"
                                        + " needs for the range in its probability. Train the model again with"
                                        + " 'gaussian-density-estimation' in specify gof.");
    }
}
