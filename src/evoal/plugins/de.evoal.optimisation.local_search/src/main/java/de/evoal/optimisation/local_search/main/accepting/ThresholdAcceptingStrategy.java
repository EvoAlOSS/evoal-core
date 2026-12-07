package de.evoal.optimisation.local_search.main.accepting;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;

import de.evoal.optimisation.local_search.api.accepting.AcceptingStrategy;
import de.evoal.optimisation.local_search.api.cooling.DecreasingFunction;

/**
 * Threshold accepting: accepts a neighbour that is better, or worse by less than a threshold.
 *   The threshold falls after every iteration.
 */
@Slf4j
@Dependent
@Named("de.evoal.optimisation.local_search.optimisation.threshold-accepting")
public class ThresholdAcceptingStrategy implements AcceptingStrategy {
    private DecreasingFunction decreasingFunction;

    @Inject
    private AttributeEvaluator evaluator;

    private double initialThreshold;

    /**
     * The current threshold.
     */
    private double threshold;

    @Override
    public boolean acceptCandidate(final OptimisationValue candidateValue, final OptimisationValue currentValue) {
        if(candidateValue.isBetter(currentValue)) {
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
    public ThresholdAcceptingStrategy init(final EObject configuration) {
        decreasingFunction = BeanFactory.createComponentForAttribute(DecreasingFunction.class,
                                                                     configuration,
                                                                     "decreasing-function");
        initialThreshold = evaluator.attributeToDouble(configuration, "initial-threshold");
        threshold = initialThreshold;

        return this;
    }

    @Override
    public void setIteration(final int iteration) {
        threshold = decreasingFunction.decrease(threshold, initialThreshold, iteration);
    }
}
