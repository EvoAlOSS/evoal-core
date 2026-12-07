package de.evoal.optimisation.api.model;

import java.util.stream.Stream;

import de.evoal.models.core.cdi.EvoalComponent;
import de.evoal.models.core.ecore.TypedEObject;

/**
 * Base for all initial candidates providers. Each provider can implement a
 *   custom strategy, such as, random or based on known candidates.
 */
public interface InitialCandidatesProvider extends EvoalComponent<InitialCandidatesProvider> {
    /**
     * @return An unlimited stream of search-space candidates.
     */
    Stream<TypedEObject> create();
}
