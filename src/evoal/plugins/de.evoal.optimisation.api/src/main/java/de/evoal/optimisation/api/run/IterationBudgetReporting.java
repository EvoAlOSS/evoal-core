package de.evoal.optimisation.api.run;

import java.util.OptionalLong;

import de.evoal.models.v202704.optimisation.memory.MemoryFactory;
import de.evoal.models.v202704.optimisation.memory.MetricDefinition;
import de.evoal.models.v202704.optimisation.memory.MetricKind;
import de.evoal.models.v202704.optimisation.memory.MetricScope;
import de.evoal.models.v202704.optimisation.memory.MetricValueType;

/**
 * A stopping criterion that reports the largest iteration number the run can reach under it, e.g.
 *   {@code 'iteration-count'} or a combination that contains one. The termination criterion of the run
 *   records the maximum as the execution metric {@value #METRIC_NAME} before the run starts
 *   ({@link de.evoal.optimisation.api.cdi.TerminationCriterionProducer}), so a reader of the memory model
 *   learns the planned number of iterations without interpreting the configuration of the criteria.
 * <p>
 * The contract: a criterion that reports n is satisfied in every iteration from n on, so it stops the run
 *   at the latest after iteration n whatever the other criteria of the run do, and {@code 'all-of'} can
 *   report the largest maximum of its criteria. Iteration 0 is the initial population, so the run records
 *   at most the iterations 0 to n, and 0 is a valid maximum. A criterion without a maximum, e.g.
 *   {@code 'stagnation'}, reports none, and so does a criterion that does not implement this interface.
 *   Because of the contract, {@code 'any-of'} reports the smallest maximum of its criteria that have one,
 *   and {@code 'all-of'} the largest, but only if every one of its criteria has a maximum. A plugin
 *   criterion with an iteration maximum implements the interface.
 * <p>
 * The interface is not related to {@link de.evoal.optimisation.api.evaluation.BudgetDeclaring}, which
 *   declares the evaluation budgets of a criterion to the evaluation service.
 */
public interface IterationBudgetReporting {
    /**
     * The name of the execution metric that holds the iteration maximum of the run.
     */
    String METRIC_NAME = "iterations.budget";

    /**
     * @return A new definition of the execution metric {@value #METRIC_NAME}, an integer measure with the
     *   scope of the execution, as the termination criterion of the run defines it.
     */
    static MetricDefinition budgetDefinition() {
        final String description = "The number of the last iteration the run can reach, the iteration maximum of "
                                   + "the 'stopping-criteria' ('iteration-count', combined by 'any-of' and "
                                   + "'all-of'). Iteration 0 is the initial population, so the run records at "
                                   + "most the iterations 0 to this value. An algorithm can stop earlier. No value "
                                   + "if no stopping criterion sets an iteration maximum.";

        final MetricDefinition definition = MemoryFactory.eINSTANCE.createMetricDefinition();
        definition.setName(METRIC_NAME);
        definition.setKind(MetricKind.MEASURE);
        definition.setValueType(MetricValueType.INTEGER);
        definition.setScope(MetricScope.EXECUTION);
        definition.setDescription(description);

        return definition;
    }

    /**
     * @return The number of the last iteration the run can reach under this criterion, or none if the
     *   criterion sets no maximum.
     */
    OptionalLong maximumIteration();
}
