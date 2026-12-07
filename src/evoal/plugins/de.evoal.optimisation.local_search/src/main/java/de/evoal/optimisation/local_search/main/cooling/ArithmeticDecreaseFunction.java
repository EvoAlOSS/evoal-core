package de.evoal.optimisation.local_search.main.cooling;

import de.evoal.optimisation.local_search.api.cooling.DecreasingFunction;
import de.evoal.core.api.languages.AttributeEvaluator;
import lombok.extern.slf4j.Slf4j;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import org.eclipse.emf.ecore.EObject;

/**
 * Decreases the value (temperature or threshold) by the same amount in every iteration until it
 *   is 0: T(k) = max(T(k-1) - rate, 0).
 */
@Slf4j
@Dependent
@Named("de.evoal.optimisation.local_search.optimisation.arithmetic-decrease")
public class ArithmeticDecreaseFunction implements DecreasingFunction {

    @Inject
    private AttributeEvaluator evaluator;

    private double rate;

    @Override
    public double decrease(double currentTemp, double initialTemp, int iteration) {
        double newTemp = currentTemp - this.rate;
        log.info("reducing temperature to {}", newTemp);
        return Math.max(newTemp, 0);
    }

    @Override
    public ArithmeticDecreaseFunction init(final EObject config) {
        this.rate = evaluator.attributeToDouble(config, "rate");
        log.info("Setting arithmetic rate to {}", this.rate);
        return this;
    }
}