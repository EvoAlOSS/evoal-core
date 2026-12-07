package de.evoal.optimisation.local_search.main.accepting;

import java.util.random.RandomGenerator;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.random.RandomService;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;

import de.evoal.optimisation.local_search.api.accepting.AcceptingStrategy;
import de.evoal.optimisation.local_search.api.cooling.DecreasingFunction;
import de.evoal.optimisation.local_search.api.probability.AcceptanceProbabilityFunction;

/**
 * Simulated annealing: accepts a neighbour with a probability that depends on the temperature,
 *   which falls after every iteration.
 */
@Dependent
@Named(SimulatedAnnealingStrategy.NAME)
public class SimulatedAnnealingStrategy implements AcceptingStrategy {
    /**
     * The CDI name of the strategy, also the start of the name of its random stream.
     */
    static final String NAME = "de.evoal.optimisation.local_search.optimisation.simulated-annealing";

    private AcceptanceProbabilityFunction acceptanceProbability;

    private DecreasingFunction decreasingFunction;

    @Inject
    private AttributeEvaluator evaluator;

    private double initialTemperature;

    private RandomGenerator random;

    @Inject
    private RandomService randomService;

    /**
     * The current temperature.
     */
    private double temperature;

    @Override
    public boolean acceptCandidate(final OptimisationValue candidateValue, final OptimisationValue currentValue) {
        final double probability = acceptanceProbability.apply(currentValue, candidateValue, temperature);

        // nextDouble() is in [0, 1), so a probability of 0 never accepts and 1 always does
        return random.nextDouble() < probability;
    }

    @Override
    public SimulatedAnnealingStrategy init(final EObject configuration) {
        acceptanceProbability = BeanFactory.createComponentForAttribute(AcceptanceProbabilityFunction.class,
                                                                        configuration,
                                                                        "acceptance-probability");
        decreasingFunction = BeanFactory.createComponentForAttribute(DecreasingFunction.class,
                                                                     configuration,
                                                                     "decreasing-function");
        initialTemperature = evaluator.attributeToDouble(configuration, "initial-temperature");
        temperature = initialTemperature;

        final String streamName = RandomService.streamName(NAME, configuration);
        random = randomService.random(streamName);

        return this;
    }

    /**
     * @return {@code false}: a rejection is random, a later iteration may accept a neighbour.
     */
    @Override
    public boolean rejectionIsFinal() {
        return false;
    }

    @Override
    public void setIteration(final int iteration) {
        temperature = decreasingFunction.decrease(temperature, initialTemperature, iteration);
    }

    /**
     * @return {@code true}: every iteration tests a single random neighbour, so a worse neighbour
     *   is accepted with exactly the acceptance probability.
     */
    @Override
    public boolean testsSingleNeighbour() {
        return true;
    }
}
