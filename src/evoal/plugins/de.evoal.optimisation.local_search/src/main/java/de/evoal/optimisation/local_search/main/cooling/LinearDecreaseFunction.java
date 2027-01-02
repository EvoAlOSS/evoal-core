package de.evoal.optimisation.local_search.main.cooling;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.languages.AttributeEvaluator;

import de.evoal.optimisation.local_search.api.cooling.DecreasingFunction;

/**
 * Decreases the value linearly, so that it reaches 0 after the configured number of iterations
 *   ({@code iterations}) and stays 0: T(k) = T_0 - k * T_0 / iterations.
 */
@Slf4j
@Dependent
@Named("de.evoal.optimisation.local_search.optimisation.linear-decrease")
public class LinearDecreaseFunction implements DecreasingFunction {
    @Inject
    private AttributeEvaluator evaluator;

    /**
     * Number of iterations until the value reaches 0.
     */
    private int iterations;

    @Override
    public double decrease(final double currentValue, final double initialValue, final int iteration) {
        // the calculation below can leave a tiny rest because of rounding
        if(iteration >= iterations) {
            log.debug("The value is 0 from iteration {} on.", iterations);

            return 0.0;
        }

        final double decreasePerIteration = initialValue / iterations;
        final double value = Math.max(initialValue - iteration * decreasePerIteration, 0.0);
        log.debug("The value decreases to {}.", value);

        return value;
    }

    @Override
    public LinearDecreaseFunction init(final EObject configuration) {
        iterations = evaluator.attributeToInteger(configuration, "iterations");

        return this;
    }
}
