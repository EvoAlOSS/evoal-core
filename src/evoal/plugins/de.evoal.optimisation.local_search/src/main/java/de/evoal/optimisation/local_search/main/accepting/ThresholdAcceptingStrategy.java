package de.evoal.optimisation.local_search.main.accepting;

import de.evoal.core.api.cdi.ConfigurationValue;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;
import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;
import de.evoal.optimisation.local_search.api.accepting.AcceptingStrategy;
import de.evoal.optimisation.local_search.api.cooling.DecreasingFunction;
import lombok.extern.slf4j.Slf4j;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import org.eclipse.emf.ecore.EObject;

@Named("de.evoal.optimisation.local_search.optimisation.threshold-accepting")
@Dependent
@Slf4j
public class ThresholdAcceptingStrategy implements AcceptingStrategy {

    @Inject
    @ConfigurationValue(entry = OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION,
                        access = "algorithm.accepting-strategy.initial-threshold")
    private double initialThreshold;

    private double threshold;

    @Inject
    @Named("decreasing-function")
    private DecreasingFunction decreasingFunction;

    @Override
    public AcceptingStrategy init(final EObject configuration) {
        threshold = initialThreshold;

        return this;
    }

    @Override
    public boolean acceptCandidate(final OptimisationValue candidateValue, final OptimisationValue currentValue) {
        if (candidateValue.isBetter(currentValue)) {
            log.debug("Neighbour value better, accepting.");
            return true;
        }

        final double deterioration = deteriorationOf(candidateValue, currentValue);
        log.debug("The neighbour is worse by {}, the threshold is {}.", deterioration, threshold);

        // the deterioration is not negative, so equal neighbours are accepted until the threshold is 0
        return deterioration < threshold;
    }

    /**
     * @return By how much the neighbour is worse, 0 for an equal one. Two infinite values are equal,
     *   but have no distance.
     */
    private static double deteriorationOf(final OptimisationValue candidateValue,
                                          final OptimisationValue currentValue) {
        final boolean isWorse = currentValue.isBetter(candidateValue);

        return isWorse ? ValueDistance.between(candidateValue, currentValue) : 0.0;
    }

    @Override
    public void setIteration(final int iteration) {
        threshold = decreasingFunction.decrease(threshold, this.initialThreshold, iteration);
    }
}
