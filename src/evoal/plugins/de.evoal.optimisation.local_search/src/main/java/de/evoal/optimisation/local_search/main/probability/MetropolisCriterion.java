package de.evoal.optimisation.local_search.main.probability;

import de.evoal.core.api.math.EvoalMath;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;
import de.evoal.models.v202704.optimisation.execution.OptimisationValueWithDistance;
import de.evoal.optimisation.local_search.api.probability.AcceptanceProbabilityFunction;
import de.evoal.core.api.languages.AttributeEvaluator;
import lombok.extern.slf4j.Slf4j;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import org.eclipse.emf.ecore.EObject;

/**
 * The Metropolis criterion: a neighbour s' that is not worse than the current candidate s is always
 *   accepted, a worse one with the probability exp(-|f(s') - f(s)| / T). The probability falls
 *   with the deterioration and with the temperature. At a temperature of 0, no worse neighbour
 *   is accepted.
 */
@Slf4j
@Dependent
@Named("de.evoal.optimisation.local_search.optimisation.metropolis-criterion")
public class MetropolisCriterion implements AcceptanceProbabilityFunction {
    @Inject
    private AttributeEvaluator evaluator;

    @Override
    public double apply(final OptimisationValue currentFitness, final OptimisationValue neighbourFitness, double temperature) {
        log.info("current value is {}, neighbour value is {}", currentFitness, neighbourFitness);
        log.info("  temp passed to acceptance function is {}", temperature);

        if(!currentFitness.isBetter(neighbourFitness)) {
            log.info("The neighbour is not worse than the current candidate.");
            return 1.0;
        }

        if (temperature <= 0.0) {
            log.info("temperature is 0.0. No changes possible");
            return 0.0;
        }

        // delta is the (non-negative) distance of the fitness values
        final double delta = distanceBetween(neighbourFitness, currentFitness);
        final double probability = EvoalMath.exp(-delta / temperature);
        log.info("Acceptance probability is {}", probability);

        return probability;
    }

    /**
     * @return The distance between the two optimisation values.
     * @throws IllegalArgumentException if the comparator's values have no distance.
     */
    private static double distanceBetween(final OptimisationValue neighbourValue, final OptimisationValue currentValue) {
        if(!(neighbourValue instanceof OptimisationValueWithDistance withDistance)) {
            throw new IllegalArgumentException("The optimisation value " + neighbourValue + " has no distance.");
        }

        return withDistance.distanceFrom(currentValue);
    }

    /**
     * That the fitness has one component is checked when the run builds its fitness pipeline
     * ({@code @RequiresFitnessComponents} of {@code 'metropolis-criterion'}).
     */
    @Override
    public MetropolisCriterion init(final EObject config) {
        return this;
    }
}