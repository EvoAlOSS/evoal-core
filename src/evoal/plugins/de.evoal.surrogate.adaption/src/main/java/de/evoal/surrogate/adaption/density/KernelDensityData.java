package de.evoal.surrogate.adaption.density;

import java.util.Arrays;
import java.util.Collection;
import java.util.DoubleSummaryStatistics;
import java.util.Map;
import java.util.function.Consumer;

import org.eclipse.emf.ecore.EStructuralFeature;

import smile.stat.distribution.KernelDensity;

import de.evoal.surrogate.api.io.pson.Parameter;

/**
 * A kernel density estimate of one feature with a Gaussian kernel whose standard deviation is
 *   the bandwidth h, as {@code 'kernel-density-estimation'} calculates it:
 *   f(x) = 1/n · Σ φ_h(x − x_i). Smile sums only the training values within x ± 5h. The range
 *   of the training values comes from the stored training values.
 */
public class KernelDensityData implements DensityData {
    /**
     * The key of the bandwidth in the information of a feature.
     */
    public static final String BANDWIDTH = "density-bandwidth";

    /**
     * The key of the training values in the information of a feature.
     */
    public static final String TRAINING = "density-training";

    private final double bandwidth;

    private final KernelDensity density;

    /**
     * The range {@code max − min} of the training values.
     */
    private final double range;

    private final double[] trainingData;

    /**
     * @param bandwidth The bandwidth h, greater than 0.
     * @param trainingData The training values, at least two. They are stored in the given
     *   order.
     */
    public KernelDensityData(final double bandwidth, final double[] trainingData) {
        this.bandwidth = bandwidth;
        this.trainingData = trainingData;
        // Smile sorts the values it is given
        this.density = new KernelDensity(trainingData.clone(), bandwidth);
        this.range = rangeOf(trainingData);
    }

    @Override
    public void attachTo(final Consumer<Parameter> appender) {
        DensityData.attach(appender, BANDWIDTH, bandwidth);
        DensityData.attach(appender, TRAINING, trainingData);
    }

    @Override
    public double probability(final double value) {
        return density.p(value);
    }

    @Override
    public double range() {
        return range;
    }

    /**
     * @return {@code max − min} of the values.
     */
    private static double rangeOf(final double[] values) {
        final DoubleSummaryStatistics statistics = Arrays.stream(values)
                                                         .summaryStatistics();

        return statistics.getMax() - statistics.getMin();
    }

    /**
     * Restores the density from the information stored with a surrogate model.
     *
     * @param feature The feature.
     * @param information The stored information of the feature.
     * @return The density.
     * @throws IllegalStateException naming the feature if the bandwidth or the training
     *   values are missing.
     */
    public static KernelDensityData restore(final EStructuralFeature feature, final Collection<Parameter> information) {
        final Map<String, Object> values = DensityData.require(information, feature, "kernel-density",
                                                               "kernel-density-estimation", BANDWIDTH, TRAINING);

        final double bandwidth = (double) values.get(BANDWIDTH);
        final double[] trainingData = (double[]) values.get(TRAINING);

        return new KernelDensityData(bandwidth, trainingData);
    }
}
