package de.evoal.optimisation.local_search.main.cooling;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.math.EvoalMath;

import de.evoal.optimisation.local_search.api.cooling.DecreasingFunction;

/**
 * Divides the initial value by the logarithm of the shifted iteration: T(k) = T_0 / ln(k + e).
 * <p>
 * The shift by e makes T(0) = T_0, and the value falls from the first iteration on. The classic
 *   T_0 / ln(k + 1) starts at 1.44 * T_0 for k = 1.
 */
@Slf4j
@Dependent
@Named("de.evoal.optimisation.local_search.optimisation.logarithmic-decrease")
public class LogarithmicDecreaseFunction implements DecreasingFunction {
    @Override
    public double decrease(final double currentValue, final double initialValue, final int iteration) {
        final double shiftedIteration = iteration + Math.E;
        final double value = initialValue / EvoalMath.log(shiftedIteration);
        log.debug("The value decreases to {}.", value);

        return value;
    }

    @Override
    public LogarithmicDecreaseFunction init(final EObject configuration) {
        return this;
    }
}
