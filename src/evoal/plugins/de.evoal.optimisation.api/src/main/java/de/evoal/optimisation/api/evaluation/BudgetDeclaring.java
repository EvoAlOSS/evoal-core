package de.evoal.optimisation.api.evaluation;

/**
 * A stopping criterion that declares evaluation budgets to the run, e.g.
 *   {@code 'evaluation-budget'} or a combination that contains one. Creating a criterion only
 *   reads its configuration. Only the termination criterion of the run declares its budgets
 *   ({@link de.evoal.optimisation.api.cdi.TerminationCriterionProducer}), so a criterion that a
 *   statistics writer creates only observes the run.
 * <p>
 * The interface is not related to {@link de.evoal.optimisation.api.run.IterationBudgetReporting}, which a
 *   criterion with an iteration maximum implements.
 */
public interface BudgetDeclaring {
    /**
     * Declares the budgets of the criterion ({@link EvaluationService#limit}).
     *
     * @param service The evaluation service of the run.
     * @throws IllegalArgumentException if a budget counts the same evaluations as a budget
     *   declared before.
     */
    void declareBudget(EvaluationService service);
}
