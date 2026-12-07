package de.evoal.optimisation.local_search.main.cooling;

import de.evoal.optimisation.local_search.api.cooling.DecreasingFunction;
import de.evoal.core.api.languages.AttributeEvaluator;
import lombok.extern.slf4j.Slf4j;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import org.eclipse.emf.ecore.EObject;

/**
 * Geometric cooling schedule determines new temperature according to formula:
 * T(k) = T(k-1) * 'decrease-rate'
 */
@Slf4j
@Dependent
@Named("de.evoal.optimisation.local_search.optimisation.geometric-decrease")
public class GeometricDecreaseFunction implements DecreasingFunction {


    @Inject
    private AttributeEvaluator evaluator;

    /**
     * The factor per iteration, from 0 to 1 (checked by the DL bounds).
     */
    private double rate;

    @Override
    public double decrease(double currentTemp, double initialTemp, int iteration) {
        double newTemp = currentTemp * rate;
        log.info("reducing temperature to {}", newTemp);
        return Math.max(newTemp, 0);
    }

    @Override
    public GeometricDecreaseFunction init(final EObject config) {
        this.rate = evaluator.attributeToDouble(config, "decrease-rate");
        log.info("Setting decrease rate to {}", this.rate);
        return this;
    }
}