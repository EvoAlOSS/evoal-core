package de.evoal.optimisation.local_search.main.cooling;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.languages.AttributeEvaluator;

import de.evoal.optimisation.local_search.api.cooling.DecreasingFunction;

/**
 * Decreases the value by the same amount in every iteration until it is 0:
 *   T(k) = max(T(k-1) - rate, 0).
 */
@Slf4j
@Dependent
@Named("de.evoal.optimisation.local_search.optimisation.arithmetic-decrease")
public class ArithmeticDecreaseFunction implements DecreasingFunction {
    @Inject
    private AttributeEvaluator evaluator;

    /**
     * The amount per iteration, not negative.
     */
    private double rate;

    @Override
    public double decrease(final double currentValue, final double initialValue, final int iteration) {
        final double value = Math.max(currentValue - rate, 0.0);
        log.debug("The value decreases to {}.", value);

        return value;
    }

    @Override
    public ArithmeticDecreaseFunction init(final EObject configuration) {
        rate = evaluator.attributeToDouble(configuration, "rate");

        return this;
    }
}
