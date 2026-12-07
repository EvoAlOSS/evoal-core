package de.evoal.optimisation.api.producer;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Named;

import lombok.Setter;

import de.evoal.models.core.ecore.Space;

/**
 * Produces the search space and the optimisation space of the problem. The set-up of the
 *   search sets them when it loads the configuration.
 */
@ApplicationScoped
public class SpaceProducer {
    @Setter
    private Space optimisationSpace;

    @Setter
    private Space searchSpace;

    /**
     * @return The optimisation space of the problem, {@code null} before the set-up.
     */
    @Produces @Dependent @Named("optimisation-space")
    public Space optimisationSpace() {
        return optimisationSpace;
    }

    /**
     * @return The search space of the problem, {@code null} before the set-up.
     */
    @Produces @Dependent @Named("search-space")
    public Space searchSpace() {
        return searchSpace;
    }
}
