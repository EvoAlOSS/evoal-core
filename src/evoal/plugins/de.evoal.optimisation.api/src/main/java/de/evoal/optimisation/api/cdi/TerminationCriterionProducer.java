package de.evoal.optimisation.api.cdi;

import java.util.Arrays;
import java.util.List;
import java.util.OptionalLong;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.optimisation.execution.TerminationCriterion;
import de.evoal.models.v202704.optimisation.memory.MetricDefinition;

import de.evoal.optimisation.api.evaluation.BudgetDeclaring;
import de.evoal.optimisation.api.evaluation.EvaluationCount;
import de.evoal.optimisation.api.evaluation.EvaluationService;
import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.run.IterationBudgetReporting;
import de.evoal.optimisation.main.stopping.AnyOfCriterion;

/**
 * Creates the termination criterion of an algorithm: the criteria of its
 *   {@code 'stopping-criteria'}, of which at least one has to be satisfied. It is the only
 *   place that declares the evaluation budgets of criteria ({@link BudgetDeclaring}), so the
 *   criteria that statistics writers create only observe the run.
 * <p>
 * It also states the plan of the run in the memory model: in the definition phase it defines the
 *   execution metrics {@value IterationBudgetReporting#METRIC_NAME}, {@code evaluations.real.budget},
 *   {@code evaluations.surrogate.budget} and {@code evaluations.all.budget}, in this order and in every
 *   run, and records a value for each maximum that the criteria set ({@link IterationBudgetReporting}
 *   and {@link BudgetDeclaring}). A defined plan metric without a value means that no criterion sets
 *   this maximum. The values are recorded before the run starts, so {@code execution-information.json}
 *   already has them.
 */
@ApplicationScoped
public class TerminationCriterionProducer {
    /**
     * The evaluation service of the current run, which gets the budgets.
     */
    @Inject
    private EvaluationService evaluationService;

    @Inject
    private AttributeHelper helper;

    /**
     * The recorder of the current run, which gets the plan metrics.
     */
    @Inject
    private ExecutionRecorder recorder;

    /**
     * Defines the plan metrics, creates the termination criterion, declares its evaluation budgets
     *   and records its iteration maximum.
     *
     * @param algorithm The configuration of the algorithm.
     * @return A criterion that is satisfied when at least one of the configured criteria is.
     * @throws IllegalArgumentException if the algorithm has no stopping criterion, two
     *   evaluation budgets count the same evaluations, or the plan metrics are already defined
     *   in the run, e.g. by a second call.
     * @throws IllegalStateException if the run is not in its definition phase.
     */
    public TerminationCriterion create(final EObject algorithm) {
        definePlanMetrics();

        final List<Configuration> configurations = helper.lookup(algorithm, "stopping-criteria");

        final List<TerminationCriterion> criteria = configurations.stream()
                                                                  .map(this::createCriterion)
                                                                  .toList();
        final AnyOfCriterion criterion = new AnyOfCriterion(criteria);

        criterion.declareBudget(evaluationService);
        recordIterationBudget(criterion);

        return criterion;
    }

    /**
     * @return The criterion of the configuration, which only read its configuration.
     */
    private TerminationCriterion createCriterion(final Configuration configuration) {
        return BeanFactory.createComponent(TerminationCriterion.class, configuration);
    }

    /**
     * Defines the iteration maximum and then the evaluation budgets, in the order of
     *   {@link EvaluationCount}, as execution metrics.
     */
    private void definePlanMetrics() {
        final MetricDefinition iterationBudget = IterationBudgetReporting.budgetDefinition();
        recorder.define(iterationBudget);

        Arrays.stream(EvaluationCount.values())
              .map(EvaluationCount::toBudgetDefinition)
              .forEach(recorder::define);
    }

    /**
     * Records the iteration maximum of the criterion, if it has one.
     */
    private void recordIterationBudget(final IterationBudgetReporting criterion) {
        final OptionalLong maximum = criterion.maximumIteration();

        maximum.ifPresent(value -> recorder.recordExecutionMetric(IterationBudgetReporting.METRIC_NAME, value));
    }
}
