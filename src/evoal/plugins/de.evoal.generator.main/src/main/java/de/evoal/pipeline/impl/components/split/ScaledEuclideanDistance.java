package de.evoal.pipeline.impl.components.split;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;

import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.api.split.RowDistance;

/**
 * A Euclidean distance of values divided by a scale of their feature: d² = Σₖ Δₖ² / cₖ², with the difference Δₖ of
 *   the values and the scale cₖ of feature k. The scales are fitted on all rows. A feature whose scale is 0 is left
 *   out, with an info, and a scale that is not finite stops the run.
 */
@Slf4j
abstract class ScaledEuclideanDistance implements RowDistance {
    /**
     * The features that the distance uses, by their position in a row.
     */
    private int[] used = new int[0];

    /**
     * 1 / cₖ² of every used feature, in the order of {@link #used}.
     */
    private double[] weights = new double[0];

    /**
     * @param rows The values of the features of every row.
     * @param feature The position of the feature in a row.
     * @return The values of the feature in all rows.
     */
    static double[] columnOf(final double[][] rows, final int feature) {
        return IntStream.range(0, rows.length)
                        .mapToDouble(row -> rows[row][feature])
                        .toArray();
    }

    @Override
    public double distance(final double @NonNull [] first, final double @NonNull [] second) {
        double sum = 0;
        for(int position = 0; position < used.length; ++position) {
            final int feature = used[position];
            final double difference = first[feature] - second[feature];
            sum += difference * difference * weights[position];
        }

        return Math.sqrt(sum);
    }

    @Override
    public void fit(final double @NonNull [][] rows, final @NonNull List<String> features) {
        final List<Integer> kept = new ArrayList<>();
        final List<Double> keptWeights = new ArrayList<>();
        final List<String> constant = new ArrayList<>();
        for(int feature = 0; feature < features.size(); ++feature) {
            final String name = features.get(feature);
            final double scale = scaleOf(rows, feature);
            requireFiniteScale(scale, name);
            if(scale == 0) {
                constant.add(name);
                continue;
            }

            final double weight = 1.0 / (scale * scale);
            kept.add(feature);
            keptWeights.add(weight);
        }

        if(!constant.isEmpty()) {
            final String names = SplitData.listOf(constant);
            log.info("'{}' leaves out the constant data {}.", typeName(), names);
        }

        used = kept.stream()
                   .mapToInt(Integer::intValue)
                   .toArray();
        weights = keptWeights.stream()
                             .mapToDouble(Double::doubleValue)
                             .toArray();
    }

    @Override
    public RowDistance init(final EObject configuration) throws InitializationException {
        return this;
    }

    /**
     * @param scale The scale of the feature.
     * @param feature The name of the feature.
     * @throws IllegalArgumentException if the scale is not finite, e.g. since the values are so far apart that it
     *   overflows.
     */
    private void requireFiniteScale(final double scale, final String feature) {
        if(Double.isFinite(scale)) {
            return;
        }

        throw new IllegalArgumentException("The scale of the data '" + feature + "' of '" + typeName() + "' is "
                                           + scale + ", but it has to be finite: the values of the data are too "
                                           + "large or too far apart.");
    }

    /**
     * @param rows The values of the features of every row, at least two rows.
     * @param feature The position of the feature in a row.
     * @return The scale cₖ of the feature, 0 for a constant feature.
     */
    protected abstract double scaleOf(double[][] rows, int feature);

    /**
     * @return The name of the DL type of the distance, for messages, e.g. {@code euclidean-distance}.
     */
    protected abstract String typeName();
}
