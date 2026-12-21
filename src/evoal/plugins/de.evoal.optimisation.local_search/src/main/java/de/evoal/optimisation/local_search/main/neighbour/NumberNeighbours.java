package de.evoal.optimisation.local_search.main.neighbour;

import java.util.List;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.models.core.cdi.EvoalComponent;

/**
 * Creates the values that an integer or a real feature has in the neighbours of a candidate (DL type
 *   {@code 'number-neighbours'}), for the {@link OneExchangeNeighbourhoodStrategy}.
 */
public interface NumberNeighbours extends EvoalComponent<NumberNeighbours> {
    /**
     * @param feature A numeric feature of the search space.
     * @param current The value of the feature in the candidate.
     * @return The values of the feature in the neighbours, in the type of the feature. They differ from the
     *   current value and are within the boundaries of the feature.
     */
    List<Object> valuesAround(EStructuralFeature feature, Object current);
}
