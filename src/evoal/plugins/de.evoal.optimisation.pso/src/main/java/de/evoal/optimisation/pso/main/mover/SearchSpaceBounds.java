package de.evoal.optimisation.pso.main.mover;

import lombok.NonNull;

import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.models.core.ecore.Space;

/**
 * The smallest and the largest valid position of each search variable, in the order of the search
 *   space: a bound if it is included, else the nearest {@code double} inside it. A mover reads them
 *   once when it is initialised on the loop thread, so the movers that run in parallel read no
 *   feature annotations.
 */
final class SearchSpaceBounds {
    /**
     * The smallest valid position of each search variable.
     */
    private final double[] lower;

    /**
     * The largest valid position of each search variable.
     */
    private final double[] upper;

    private SearchSpaceBounds(final double[] lower, final double[] upper) {
        this.lower = lower;
        this.upper = upper;
    }

    /**
     * @param index The index of the search variable.
     * @return Its smallest valid position.
     */
    double lower(final int index) {
        return lower[index];
    }

    /**
     * Reads the boundaries of the search variables.
     *
     * @param searchSpace The search space.
     * @param boundaries The boundaries of the features.
     * @return The boundaries in the order of the search space.
     */
    static SearchSpaceBounds of(final @NonNull Space searchSpace, final @NonNull FeatureBoundaries boundaries) {
        final double[] lower = searchSpace.stream()
                                          .map(boundaries::get)
                                          .mapToDouble(FeatureBoundaries.Boundaries::lowest)
                                          .toArray();
        final double[] upper = searchSpace.stream()
                                          .map(boundaries::get)
                                          .mapToDouble(FeatureBoundaries.Boundaries::highest)
                                          .toArray();

        return new SearchSpaceBounds(lower, upper);
    }

    /**
     * @param index The index of the search variable.
     * @return Its largest valid position.
     */
    double upper(final int index) {
        return upper[index];
    }
}
