package de.evoal.optimisation.api.steps;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;

import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.api.constraints.PartialViolationRecord;
import de.evoal.optimisation.api.fitness.BatchEvaluation;
import de.evoal.optimisation.api.fitness.Evaluation;
import de.evoal.optimisation.api.fitness.Evaluator;
import de.evoal.optimisation.api.run.Candidate;

/**
 * Evaluates candidates in one of two modes:
 * <ul>
 *   <li><em>batch</em> ({@link #EvaluateCandidates(Evaluator)}): the current candidates
 *     that are not evaluated yet are evaluated together, in parallel if the optimisation
 *     function allows it ({@link Evaluator#evaluateAll(List)}). Evaluated candidates are not
 *     evaluated again.</li>
 *   <li><em>until accepted</em> ({@link #untilAccepted}): the offered candidates
 *     ({@link SearchState#getOffered()}) are evaluated one after the other until the first
 *     acceptable one. Every evaluated candidate is tested exactly once, so randomised tests
 *     (e.g. simulated annealing) are not repeated. The evaluated candidates become the
 *     current candidates, the acceptable one the accepted candidate
 *     ({@link SearchState#getAccepted()}). No further candidate is created or evaluated.</li>
 * </ul>
 * The {@link Evaluator} computes the objectives, the violation record, the fitness and the
 *   optimisation value of each candidate. Constraints that a check measured before
 *   ({@link Candidate#measuredViolations()}) are not measured again.
 */
public final class EvaluateCandidates implements FitnessCalculation {
    /**
     * Tests whether an evaluated candidate is acceptable, {@code null} in batch mode.
     */
    private final BiPredicate<SearchState, Candidate> acceptable;

    /**
     * The candidates the last execution evaluated or is about to evaluate, in their order.
     */
    private List<Candidate> evaluated = List.of();

    /**
     * Evaluates the candidates.
     */
    private final Evaluator evaluator;

    /**
     * Creates an evaluation in batch mode.
     *
     * @param evaluator Evaluates the candidates.
     */
    public EvaluateCandidates(final Evaluator evaluator) {
        this(evaluator, null);
    }

    private EvaluateCandidates(final Evaluator evaluator, final BiPredicate<SearchState, Candidate> acceptable) {
        this.evaluator = evaluator;
        this.acceptable = acceptable;
    }

    @Override
    public String description() {
        return acceptable == null ? "evaluate the candidates" : "evaluate the offered candidates until one is accepted";
    }

    private void evaluate(final Candidate candidate) {
        final TypedEObject input = candidate.input();
        final PartialViolationRecord known = candidate.measuredViolations();
        final Evaluation evaluation = evaluator.evaluate(input, known);
        candidate.evaluate(evaluation);
    }

    /**
     * If the budget runs out, the first unevaluated candidates that it covers keep their
     *   evaluation, as in a sequential evaluation.
     */
    private void evaluateBatch(final SearchState state) {
        final List<Candidate> unevaluated = state.getCandidates()
                                                 .stream()
                                                 .filter(candidate -> !candidate.isEvaluated())
                                                 .toList();
        evaluated = unevaluated;

        final List<TypedEObject> inputs = unevaluated.stream()
                                                     .map(Candidate::input)
                                                     .toList();

        final List<PartialViolationRecord> known = unevaluated.stream()
                                                              .map(Candidate::measuredViolations)
                                                              .toList();

        final BatchEvaluation batch = evaluator.evaluateAll(inputs, known);
        final List<Evaluation> evaluations = batch.evaluations();
        for(int i = 0; i < evaluations.size(); ++i) {
            final Candidate candidate = unevaluated.get(i);
            final Evaluation evaluation = evaluations.get(i);
            candidate.evaluate(evaluation);
        }

        batch.rethrowExhaustion();
    }

    /**
     * Consumes the offered stream with {@code findFirst()}, so that every candidate is only
     *   created when the previous one was rejected.
     */
    private void evaluateUntilAccepted(final SearchState state) {
        final List<Candidate> tested = new ArrayList<>();
        evaluated = tested;

        state.getOffered()
             .filter(candidate -> {
                 evaluate(candidate);

                 tested.add(candidate);
                 state.setCandidates(tested);

                 return acceptable.test(state, candidate);
             })
             .findFirst()
             .ifPresent(state::setAccepted);
    }

    /**
     * @throws de.evoal.optimisation.api.evaluation.EvaluationBudgetExhaustedException if the
     *   budget runs out. The candidates evaluated before keep their evaluation (and are the
     *   current candidates in the mode "until accepted").
     */
    @Override
    public void execute(final SearchState state) {
        if(acceptable == null) {
            evaluateBatch(state);
        } else {
            evaluateUntilAccepted(state);
        }
    }

    /**
     * @return The candidates this execution evaluated, in their order: in batch mode the ones
     *   that were not evaluated before, until accepted the evaluated offered ones. If the budget
     *   ran out, only the ones evaluated before.
     */
    @Override
    public List<Candidate> outputs(final SearchState state) {
        return evaluated.stream()
                        .filter(Candidate::isEvaluated)
                        .toList();
    }

    /**
     * Creates an evaluation of the offered candidates until one is acceptable.
     *
     * @param evaluator Evaluates the candidates.
     * @param acceptable Tests whether an evaluated candidate is acceptable. It is called once
     *   per evaluated candidate.
     * @return The evaluation.
     */
    public static EvaluateCandidates untilAccepted(final Evaluator evaluator,
                                                   final BiPredicate<SearchState, Candidate> acceptable) {
        return new EvaluateCandidates(evaluator, acceptable);
    }
}
