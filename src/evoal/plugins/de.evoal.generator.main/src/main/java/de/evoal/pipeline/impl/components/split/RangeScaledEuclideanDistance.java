package de.evoal.pipeline.impl.components.split;

import java.util.Arrays;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

/**
 * The Euclidean distance of the values divided by the ranges of their features (DL type
 *   {@code 'range-scaled-euclidean-distance'}): d² = Σₖ Δₖ² / rₖ², with the difference rₖ of the largest and the
 *   smallest value of feature k over all rows. A constant feature is left out.
 */
@Dependent
@Named(RangeScaledEuclideanDistance.NAME)
public class RangeScaledEuclideanDistance extends ScaledEuclideanDistance {
    /**
     * The CDI name of the distance.
     */
    static final String NAME = "de.evoal.pipeline.split.range-scaled-euclidean-distance";

    @Override
    protected double scaleOf(final double[][] rows, final int feature) {
        final double[] values = columnOf(rows, feature);
        final double smallest = Arrays.stream(values)
                                      .min()
                                      .orElseThrow();
        final double largest = Arrays.stream(values)
                                     .max()
                                     .orElseThrow();

        return largest - smallest;
    }

    @Override
    protected String typeName() {
        return "range-scaled-euclidean-distance";
    }
}
