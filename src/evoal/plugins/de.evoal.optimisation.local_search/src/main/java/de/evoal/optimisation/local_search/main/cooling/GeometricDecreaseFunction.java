package de.evoal.optimisation.local_search.main.cooling;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.languages.AttributeEvaluator;

import de.evoal.optimisation.local_search.api.cooling.DecreasingFunction;

/**
 * Multiplies the value by the same factor in every iteration: T(k) = T(k-1) * 'decrease-rate'.
 */
@Slf4j
@Dependent
@Named("de.evoal.optimisation.local_search.optimisation.geometric-decrease")
public class GeometricDecreaseFunction implements DecreasingFunction {
    @Inject
    private AttributeEvaluator evaluator;

    /**
     * The factor per iteration, from 0 to 1.
     */
    private double rate;

    @Override
    public double decrease(final double currentValue, final double initialValue, final int iteration) {
        final double value = currentValue * rate;
        log.debug("The value decreases to {}.", value);

        return value;
    }

    @Override
    public GeometricDecreaseFunction init(final EObject configuration) {
        rate = evaluator.attributeToDouble(configuration, "decrease-rate");

        return this;
    }
}
