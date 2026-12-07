package de.evoal.optimisation.local_search.api.neighbour;

import java.util.Optional;
import java.util.stream.Stream;

import de.evoal.models.core.cdi.EvoalComponent;
import de.evoal.models.core.ecore.TypedEObject;

/**
 * Creates the neighbours of a candidate.
 */
public interface NeighbourChoosingStrategy extends EvoalComponent<NeighbourChoosingStrategy> {
    /**
     * @return The neighbours of the candidate, in the order the strategy is configured for.
     */
    Stream<TypedEObject> neighbours(final TypedEObject candidate);

    /**
     * @return A neighbour of the candidate, chosen uniformly at random from all its neighbours,
     *   independent of the configured order, or nothing if it has no neighbours.
     */
    Optional<TypedEObject> randomNeighbour(final TypedEObject candidate);
}
