package de.evoal.optimisation.local_search.api.probability;

import de.evoal.models.core.cdi.EvoalComponent;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;

/**
 * Decides with which probability simulated annealing accepts a neighbour.
 */
public interface AcceptanceProbabilityFunction extends EvoalComponent<AcceptanceProbabilityFunction> {
    /**
     * @param currentValue The value of the current candidate.
     * @param neighbourValue The value of the neighbour.
     * @param temperature The current temperature, not negative.
     * @return The probability of accepting the neighbour, from 0 to 1.
     */
    double apply(final OptimisationValue currentValue,
                 final OptimisationValue neighbourValue,
                 final double temperature);
}
