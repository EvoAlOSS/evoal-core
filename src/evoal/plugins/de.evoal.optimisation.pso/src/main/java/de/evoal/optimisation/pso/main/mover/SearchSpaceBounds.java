package de.evoal.optimisation.pso.main.mover;

import lombok.NonNull;

import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.models.core.ecore.Space;

/**
 * The lower and upper boundaries of the search variables, in the order of the search space. A
 *   mover reads them once when it is initialised on the loop thread, so the movers that run in
 *   parallel read no feature annotations.
 */
final class SearchSpaceBounds {
    /**
     * The lower boundary of each search variable.
     */
    private final double[] lower;

    /**
     * The upper boundary of each search variable.
     */
    private final double[] upper;

    private SearchSpaceBounds(final double[] lower, final double[] upper) {
        this.lower = lower;
        this.upper = upper;
    }

    /**
     * @param index The index of the search variable.
     * @return Its lower boundary.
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
                                          .mapToDouble(bounds -> bounds.lower().doubleValue())
                                          .toArray();
        final double[] upper = searchSpace.stream()
                                          .map(boundaries::get)
                                          .mapToDouble(bounds -> bounds.upper().doubleValue())
                                          .toArray();

        return new SearchSpaceBounds(lower, upper);
    }

    /**
     * @param index The index of the search variable.
     * @return Its upper boundary.
     */
    double upper(final int index) {
        return upper[index];
    }
}
