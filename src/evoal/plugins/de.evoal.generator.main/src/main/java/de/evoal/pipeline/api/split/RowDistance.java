package de.evoal.pipeline.api.split;

import java.util.List;

import lombok.NonNull;

import de.evoal.models.core.cdi.EvoalComponent;

/**
 * The distance between two rows over some features, a distance of the DL type {@code 'row-distance'} of
 *   {@code de.evoal.pipeline.split}, e.g. {@code 'standardised-euclidean-distance'}. It fits its statistics once on
 *   all rows ({@link #fit}) and then gives the distance of any two of them ({@link #distance}). It computes every
 *   distance from the differences of the raw values, so that two pairs with the same differences have the same
 *   distance, bit for bit.
 * <p>
 * A distance is the component of its DL type: its CDI name is the qualified name of the type, e.g.
 *   {@code de.evoal.pipeline.split.euclidean-distance}, and {@code BeanFactory.createComponent} creates it from its
 *   configuration. So a plugin adds a distance with a DL type that extends {@code 'row-distance'} and a bean of that
 *   name.
 */
public interface RowDistance extends EvoalComponent<RowDistance> {
    /**
     * Gives the distance of two rows. It is called only after {@link #fit} and may be called from several threads at
     *   once.
     *
     * @param first The values of the features of the first row, in the order of {@link #fit}.
     * @param second The values of the features of the second row.
     * @return The distance d, not its square, at least 0.
     */
    double distance(double @NonNull [] first, double @NonNull [] second);

    /**
     * Fits the statistics of the distance, e.g. the standard deviations of the features, to the rows.
     *
     * @param rows The values of the features of every row (first index the row, second the feature), all finite.
     *   There are at least two rows.
     * @param features The names of the features, in the order of the values, for messages.
     * @throws IllegalArgumentException if the rows give no distance, e.g. a covariance matrix without an inverse.
     *   The message names the features.
     */
    void fit(double @NonNull [][] rows, @NonNull List<String> features);
}
