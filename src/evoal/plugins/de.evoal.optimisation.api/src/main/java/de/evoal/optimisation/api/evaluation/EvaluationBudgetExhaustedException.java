package de.evoal.optimisation.api.evaluation;

import lombok.Getter;

/**
 * Thrown by the {@link EvaluationService} instead of an evaluation that would exceed a
 *   budget with the policy {@link ExhaustionPolicy#CUT_OFF}. The algorithm passes it on, and
 *   the kernel ({@link de.evoal.optimisation.api.run.OptimisationRun}) records the interrupted
 *   iteration and ends the run: the ranks hold the population as it was, the candidates that
 *   were evaluated within the budget compete for the best candidate so far, and the iteration
 *   has the metric {@value EvaluationService#INTERRUPTED_METRIC}.
 */
public class EvaluationBudgetExhaustedException extends RuntimeException {
    /**
     * The maximum number of evaluations.
     */
    @Getter
    private final long budget;

    /**
     * The evaluations whose budget is exhausted.
     */
    @Getter
    private final EvaluationCount counted;

    /**
     * @param counted The evaluations whose budget is exhausted.
     * @param budget The maximum number of evaluations.
     */
    public EvaluationBudgetExhaustedException(final EvaluationCount counted, final long budget) {
        super("The budget of " + budget + " for '" + counted.getName() + "' is exhausted.");

        this.counted = counted;
        this.budget = budget;
    }

    /**
     * @param source The source whose budget is exhausted.
     * @param budget The maximum number of evaluations.
     */
    public EvaluationBudgetExhaustedException(final EvaluationSource source, final long budget) {
        this(EvaluationCount.of(source), budget);
    }
}
