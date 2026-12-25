package de.evoal.pipeline.impl.components.split;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

/**
 * The Euclidean distance of the raw values (DL type {@code 'euclidean-distance'}): d² = Σₖ Δₖ².
 */
@Dependent
@Named(EuclideanDistance.NAME)
public class EuclideanDistance extends ScaledEuclideanDistance {
    /**
     * The CDI name of the distance.
     */
    static final String NAME = "de.evoal.pipeline.split.euclidean-distance";

    @Override
    protected double scaleOf(final double[][] rows, final int feature) {
        return 1.0;
    }

    @Override
    protected String typeName() {
        return "euclidean-distance";
    }
}
