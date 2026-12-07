package de.evoal.optimisation.local_search.main.accepting;

import lombok.NonNull;

import de.evoal.models.v202704.optimisation.execution.OptimisationValue;
import de.evoal.models.v202704.optimisation.execution.OptimisationValueWithDistance;

/**
 * The distance of two optimisation values, which tells the strategies by how much a neighbour is
 *   worse than the current candidate.
 */
public final class ValueDistance {
    private ValueDistance() {
    }

    /**
     * @return The (non-negative) distance of the neighbour's value from the current one.
     * @throws IllegalArgumentException if the values of the comparator have no distance.
     */
    public static double between(final @NonNull OptimisationValue neighbourValue,
                                 final @NonNull OptimisationValue currentValue) {
        if(!(neighbourValue instanceof OptimisationValueWithDistance valueWithDistance)) {
            throw new IllegalArgumentException("The optimisation value " + neighbourValue + " has no distance.");
        }

        return valueWithDistance.distanceFrom(currentValue);
    }
}
