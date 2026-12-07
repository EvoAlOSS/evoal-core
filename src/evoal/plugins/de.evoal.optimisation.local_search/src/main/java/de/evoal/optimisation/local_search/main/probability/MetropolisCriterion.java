package de.evoal.optimisation.local_search.main.probability;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.math.EvoalMath;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;

import de.evoal.optimisation.local_search.api.probability.AcceptanceProbabilityFunction;
import de.evoal.optimisation.local_search.main.accepting.ValueDistance;

/**
 * The Metropolis criterion: a neighbour s' that is not worse than the current candidate s is
 *   always accepted, a worse one with the probability exp(-|f(s') - f(s)| / T). The probability
 *   falls with the deterioration and with the temperature. At a temperature of 0, no worse
 *   neighbour is accepted.
 */
@Slf4j
@Dependent
@Named("de.evoal.optimisation.local_search.optimisation.metropolis-criterion")
public class MetropolisCriterion implements AcceptanceProbabilityFunction {
    @Override
    public double apply(final OptimisationValue currentValue,
                        final OptimisationValue neighbourValue,
                        final double temperature) {
        if(!currentValue.isBetter(neighbourValue)) {
            return 1.0;
        }

        if(temperature <= 0.0) {
            return 0.0;
        }

        final double deterioration = ValueDistance.between(neighbourValue, currentValue);
        final double probability = EvoalMath.exp(-deterioration / temperature);
        log.debug("A neighbour that is worse by {} is accepted with the probability {}.", deterioration, probability);

        return probability;
    }

    /**
     * That the fitness has one component is checked when the run builds its fitness pipeline
     *   ({@code @RequiresFitnessComponents} of {@code 'metropolis-criterion'}).
     */
    @Override
    public MetropolisCriterion init(final EObject configuration) {
        return this;
    }
}
