package de.evoal.optimisation.api.evaluation;

/**
 * What happens if an evaluation budget runs out in the middle of an iteration.
 */
public enum ExhaustionPolicy {
    /**
     * The iteration is finished, so a run can use more evaluations than the budget.
     *   The run stops after the iteration.
     */
    FINISH_ITERATION,

    /**
     * A run never uses more evaluations than the budget. The run stops immediately and
     *   records the interrupted iteration with the population as it was before. The candidates
     *   that the iteration evaluated within the budget compete for the best candidate so far,
     *   and the steps version of the memory model holds all of them. The iteration has the
     *   metric {@value EvaluationService#INTERRUPTED_METRIC}.
     */
    CUT_OFF
}
