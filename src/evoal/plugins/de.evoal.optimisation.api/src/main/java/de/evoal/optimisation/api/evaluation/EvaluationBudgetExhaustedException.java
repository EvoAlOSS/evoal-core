package de.evoal.optimisation.api.evaluation;

import lombok.Getter;

/**
 * Thrown by the {@link EvaluationService} instead of an evaluation that would exceed a
 *   budget with the policy {@link ExhaustionPolicy#CUT_OFF}. The algorithm records the
 *   partial iteration and stops.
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
