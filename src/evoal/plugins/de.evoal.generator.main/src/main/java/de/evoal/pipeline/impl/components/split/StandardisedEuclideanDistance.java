package de.evoal.pipeline.impl.components.split;

import java.util.Arrays;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

/**
 * The Euclidean distance of the values divided by the standard deviations of their features (DL type
 *   {@code 'standardised-euclidean-distance'}): d² = Σₖ Δₖ² / sₖ², with the standard deviation sₖ of feature k over
 *   all rows, divisor n − 1. A constant feature is left out.
 */
@Dependent
@Named(StandardisedEuclideanDistance.NAME)
public class StandardisedEuclideanDistance extends ScaledEuclideanDistance {
    /**
     * The CDI name of the distance.
     */
    static final String NAME = "de.evoal.pipeline.split.standardised-euclidean-distance";

    @Override
    protected double scaleOf(final double[][] rows, final int feature) {
        final double[] values = columnOf(rows, feature);

        return standardDeviationOf(values);
    }

    /**
     * @param values At least two values.
     * @return The standard deviation of the values with the divisor n − 1, exactly 0 if all values are the same.
     */
    static double standardDeviationOf(final double[] values) {
        final double smallest = Arrays.stream(values)
                                      .min()
                                      .orElseThrow();
        final double largest = Arrays.stream(values)
                                     .max()
                                     .orElseThrow();
        // the mean of equal values can differ from them in the last bit, which would give a tiny deviation
        if(smallest == largest) {
            return 0;
        }

        final double mean = Arrays.stream(values)
                                  .average()
                                  .orElseThrow();
        final double sumOfSquares = Arrays.stream(values)
                                          .map(value -> (value - mean) * (value - mean))
                                          .sum();

        return Math.sqrt(sumOfSquares / (values.length - 1));
    }

    @Override
    protected String typeName() {
        return "standardised-euclidean-distance";
    }
}
