package de.evoal.optimisation.main.stopping;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.v202704.optimisation.execution.TerminationCriterion;
import de.evoal.models.v202704.optimisation.execution.impl.TerminationCriterionImpl;
import de.evoal.models.v202704.optimisation.memory.Iteration;

import de.evoal.optimisation.api.evaluation.BudgetDeclaring;
import de.evoal.optimisation.api.evaluation.EvaluationCount;
import de.evoal.optimisation.api.evaluation.EvaluationService;
import de.evoal.optimisation.api.evaluation.EvaluationSource;
import de.evoal.optimisation.api.evaluation.ExhaustionPolicy;

/**
 * Stops when the number of counted evaluations reaches the budget. The setting
 *   {@code 'counted-evaluations'} says which evaluations count: those of the real
 *   optimisation function (metric {@code evaluations.real}), the predictions of a surrogate
 *   model ({@code evaluations.surrogate}) or both together.
 * <p>
 * {@link #init(EObject)} only reads the configuration, so a criterion that a statistics
 *   writer creates only observes the run. The termination criterion of the run declares the
 *   budget ({@link #declareBudget(EvaluationService)}): the {@link EvaluationService} records
 *   it as the execution metric {@code evaluations.<source>.budget}
 *   ({@code evaluations.all.budget}), which the termination criterion defines in every run, and,
 *   with the policy {@link ExhaustionPolicy#CUT_OFF}, never exceeds it. The budget is recorded
 *   before the run starts, so {@code execution-information.json} of the memory model has it. It
 *   sets no iteration maximum.
 */
@Dependent
@Named("de.evoal.optimisation.core.evaluation-budget")
@Slf4j
public class EvaluationBudgetCriterion extends TerminationCriterionImpl implements BudgetDeclaring {
    /**
     * The evaluations that use the budget.
     */
    private EvaluationCount counted;

    /**
     * Evaluates the attributes of the configuration.
     */
    @Inject
    private AttributeEvaluator evaluator;

    /**
     * Looks up the enumeration literals of the configuration.
     */
    @Inject
    private AttributeHelper helper;

    /**
     * The maximum number of counted evaluations.
     */
    private long maximumEvaluations;

    /**
     * What happens if the budget runs out in the middle of an iteration.
     */
    private ExhaustionPolicy policy;

    /**
     * Limits the counted evaluations of the run to the budget.
     *
     * @throws IllegalArgumentException if another budget counts the same evaluations.
     */
    @Override
    public void declareBudget(final EvaluationService service) {
        service.limit(counted, maximumEvaluations, policy);
    }

    /**
     * Reads the budget, the counted evaluations and the exhaustion policy.
     *
     * @throws IllegalArgumentException if the counted evaluations or the exhaustion policy is
     *   unknown.
     */
    @Override
    public TerminationCriterion init(final EObject configuration) {
        maximumEvaluations = evaluator.attributeToInteger(configuration, "maximum-evaluations");

        final EEnumLiteral countedLiteral = helper.lookup(configuration, "counted-evaluations");
        counted = toEvaluationCount(countedLiteral);

        final EEnumLiteral exhaustionLiteral = helper.lookup(configuration, "exhaustion");
        policy = toExhaustionPolicy(exhaustionLiteral);

        return this;
    }

    /**
     * @return The value of the counter metric of the source in the iteration.
     * @throws IllegalStateException if the iteration has no value for the metric.
     */
    private static long numberOfEvaluations(final Iteration iteration, final EvaluationSource source) {
        final String metricName = source.getMetricName();
        final Number numberOfEvaluations = iteration.getMetrics().get(metricName);

        if(numberOfEvaluations == null) {
            final int number = iteration.getNumber();

            throw new IllegalStateException("Iteration " + number + " has no value for the metric '" + metricName
                                            + "'.");
        }

        return numberOfEvaluations.longValue();
    }

    /**
     * @return Whether the counted evaluations of the iteration reached the budget.
     * @throws IllegalStateException if the iteration has no value for a counted metric.
     */
    @Override
    public boolean shouldTerminate(final Iteration iteration) {
        final long numberOfEvaluations = counted.count(source -> numberOfEvaluations(iteration, source));
        final String countName = counted.getName();

        log.debug("Check termination '{}' {} >= {}.", countName, numberOfEvaluations, maximumEvaluations);

        return numberOfEvaluations >= maximumEvaluations;
    }

    /**
     * @param literal A literal of the DL enumeration {@code 'evaluation-count'}.
     * @return The corresponding count.
     */
    private static EvaluationCount toEvaluationCount(final EEnumLiteral literal) {
        final String name = literal.getName();

        return switch(name) {
            case "real" -> EvaluationCount.REAL;
            case "surrogate" -> EvaluationCount.SURROGATE;
            case "all" -> EvaluationCount.ALL;
            default -> throw new IllegalArgumentException("Unknown evaluation count '" + name + "'.");
        };
    }

    /**
     * @param literal A literal of the DL enumeration {@code 'budget-exhaustion'}.
     * @return The corresponding policy.
     */
    private static ExhaustionPolicy toExhaustionPolicy(final EEnumLiteral literal) {
        final String name = literal.getName();

        return switch(name) {
            case "finish-iteration" -> ExhaustionPolicy.FINISH_ITERATION;
            case "cut-off" -> ExhaustionPolicy.CUT_OFF;
            default -> throw new IllegalArgumentException("Unknown budget exhaustion '" + name + "'.");
        };
    }
}
