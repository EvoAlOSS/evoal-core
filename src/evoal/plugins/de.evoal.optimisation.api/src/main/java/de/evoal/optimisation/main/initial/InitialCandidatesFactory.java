package de.evoal.optimisation.main.initial;

import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.cdi.ConfigurationValue;
import de.evoal.models.v202704.core.Configuration;

import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;
import de.evoal.optimisation.api.model.InitialCandidatesProvider;

/**
 * Produces the provider of the initial candidates ({@code @Named("initial")}) from the
 *   {@code initialisation} of the algorithm configuration.
 */
@Dependent
public class InitialCandidatesFactory {
    /**
     * The configuration of the initial candidates of the algorithm.
     */
    @Inject
    @ConfigurationValue(entry = OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION,
                        access = "algorithm.initialisation")
    private Configuration initialisation;

    /**
     * Creates an initial generation based on the heuristic configuration.
     *
     * Blackboard slots used:
     * <ul>
     *   <li>{@link OptimisationBlackboardEntries#OPTIMISATION_CONFIGURATION}.</li>
     * </ul>
     */
    @Produces @Dependent @Named("initial")
    public InitialCandidatesProvider create() {
        return BeanFactory.createComponent(InitialCandidatesProvider.class, initialisation);
    }
}
