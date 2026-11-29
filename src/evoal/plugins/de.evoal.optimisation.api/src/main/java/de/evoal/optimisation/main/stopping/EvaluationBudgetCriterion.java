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

import de.evoal.optimisation.api.evaluation.EvaluationCount;
import de.evoal.optimisation.api.evaluation.EvaluationService;
import de.evoal.optimisation.api.evaluation.EvaluationSource;
import de.evoal.optimisation.api.evaluation.ExhaustionPolicy;

/**
 * Stops when the number of counted evaluations reaches the budget. The setting
 *   {@code 'counted-evaluations'} says which evaluations count: those of the real
 *   optimisation function (metric {@code evaluations.real}), the predictions of a surrogate
 *   model ({@code evaluations.surrogate}) or both together. The criterion passes its budget
 *   to the {@link EvaluationService} ({@link EvaluationService#limit}), which records it as
 *   the execution metric {@code evaluations.<source>.budget} ({@code evaluations.all.budget})
 *   and, with the policy {@link ExhaustionPolicy#CUT_OFF}, never exceeds it.
 */
@Dependent
@Named("de.evoal.optimisation.core.evaluation-budget")
@Slf4j
public class EvaluationBudgetCriterion extends TerminationCriterionImpl {
    @Inject
    private EvaluationService evaluationService;

    @Inject
    private AttributeEvaluator evaluator;

    @Inject
    private AttributeHelper helper;

    /**
     * The maximum number of counted evaluations.
     */
    private long maximumEvaluations;

    /**
     * The evaluations that use the budget.
     */
    private EvaluationCount counted;

    @Override
    public TerminationCriterion init(final EObject configuration) {
        maximumEvaluations = evaluator.attributeToInteger(configuration, "maximum-evaluations");

        counted = toEvaluationCount(helper.lookup(configuration, "counted-evaluations"));

        final EEnumLiteral exhaustionLiteral = helper.lookup(configuration, "exhaustion");
        final ExhaustionPolicy policy = toExhaustionPolicy(exhaustionLiteral);

        evaluationService.limit(counted, maximumEvaluations, policy);

        return this;
    }

    @Override
    public boolean shouldTerminate(final Iteration iteration) {
        final long numberOfEvaluations = counted.count(source -> numberOfEvaluations(iteration, source));

        log.info("Check termination '{}' {} >= {}.", counted.getName(), numberOfEvaluations, maximumEvaluations);

        return numberOfEvaluations >= maximumEvaluations;
    }

    /**
     * @return The value of the counter metric of the source in the iteration.
     * @throws IllegalStateException if the iteration has no value for the metric.
     */
    private static long numberOfEvaluations(final Iteration iteration, final EvaluationSource source) {
        final String metricName = source.getMetricName();
        final Number numberOfEvaluations = iteration.getMetrics().get(metricName);

        if(numberOfEvaluations == null) {
            throw new IllegalStateException("Iteration " + iteration.getNumber() + " has no value for the metric '"
                                            + metricName + "'.");
        }

        return numberOfEvaluations.longValue();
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
