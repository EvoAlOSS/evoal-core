package de.evoal.optimisation.api.steps;

import java.util.ArrayList;
import java.util.List;
import java.util.Spliterator;
import java.util.function.BiPredicate;

import lombok.extern.slf4j.Slf4j;

import de.evoal.core.api.utils.Requirements;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.memory.PropertyScope;
import de.evoal.models.v202704.optimisation.memory.PropertyValueType;

import de.evoal.optimisation.api.constraints.PartialViolationRecord;
import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.fitness.BatchEvaluation;
import de.evoal.optimisation.api.fitness.Evaluation;
import de.evoal.optimisation.api.fitness.Evaluator;
import de.evoal.optimisation.api.run.Candidate;

/**
 * Evaluates candidates in one of three modes:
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
 *   <li><em>in blocks</em> ({@link #inBlocks}): the offered candidates are created in blocks
 *     of a given size, and every block is evaluated together, in parallel if the optimisation
 *     function allows it. The candidates of a block are tested in offered order until the
 *     first acceptable one, each exactly once. The candidates of the block after it are
 *     evaluated but not tested: they are discarded and get the property {@value #DISCARDED}.
 *     The evaluated candidates become the current candidates, the acceptable one the
 *     accepted candidate. No candidate of a later block is created or evaluated.</li>
 * </ul>
 * The {@link Evaluator} computes the objectives, the violation record, the fitness and the
 *   optimisation value of each candidate. Constraints that a check measured before
 *   ({@link Candidate#measuredViolations()}) are not measured again.
 */
@Slf4j
public final class EvaluateCandidates implements FitnessCalculation {
    /**
     * The property of an individual that a block evaluated after the accepted candidate, so
     *   that the acceptance never tested it ({@link #inBlocks}).
     */
    public static final String DISCARDED = "discarded";

    /**
     * Tests whether an evaluated candidate is acceptable, {@code null} in batch mode.
     */
    private final BiPredicate<SearchState, Candidate> acceptable;

    /**
     * The largest number of offered candidates evaluated together, 0 unless in blocks.
     */
    private final int blockSize;

    /**
     * The candidates the last execution evaluated or is about to evaluate, in their order.
     */
    private List<Candidate> evaluated = List.of();

    /**
     * Evaluates the candidates.
     */
    private final Evaluator evaluator;

    /**
     * Whether the evaluation in blocks has been reported, which happens on the first
     *   execution.
     */
    private boolean reportedBlocks;

    /**
     * Creates an evaluation in batch mode.
     *
     * @param evaluator Evaluates the candidates.
     */
    public EvaluateCandidates(final Evaluator evaluator) {
        this(evaluator, null, 0);
    }

    private EvaluateCandidates(final Evaluator evaluator,
                               final BiPredicate<SearchState, Candidate> acceptable,
                               final int blockSize) {
        this.evaluator = evaluator;
        this.acceptable = acceptable;
        this.blockSize = blockSize;
    }

    /**
     * Defines the property {@value #DISCARDED} of the individuals. Who creates a step in
     *   blocks ({@link #inBlocks}) calls it while the algorithm is created.
     *
     * @param recorder The recorder of the run, in its definition phase.
     */
    public static void defineDiscarded(final ExecutionRecorder recorder) {
        recorder.defineProperty(DISCARDED, PropertyScope.INDIVIDUAL, PropertyValueType.BOOLEAN, false,
                                "The candidate was evaluated in a block after the accepted candidate, and the"
                                + " acceptance never tested it.");
    }

    @Override
    public String description() {
        if(acceptable == null) {
            return "evaluate the candidates";
        }

        if(blockSize > 0) {
            return "evaluate the offered candidates in blocks until one is accepted";
        }

        return "evaluate the offered candidates until one is accepted";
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

        final BatchEvaluation batch = evaluateTogether(unevaluated);
        batch.rethrowExhaustion();
    }

    /**
     * Evaluates the offered candidates block by block. One spliterator takes the candidates
     *   of all blocks from the offered stream one at a time, so a candidate is created only
     *   when its block is taken, in offered order and on the calling thread.
     */
    private void evaluateInBlocks(final SearchState state) {
        reportBlocksOnce();

        final List<Candidate> tested = new ArrayList<>();
        evaluated = tested;

        final Spliterator<Candidate> offered = state.getOffered()
                                                    .spliterator();
        List<Candidate> block = nextBlock(offered);
        while(!block.isEmpty()) {
            final BatchEvaluation batch = evaluateTogether(block);
            final int numberOfEvaluated = batch.evaluations()
                                               .size();
            final List<Candidate> evaluatedOfBlock = block.subList(0, numberOfEvaluated);
            tested.addAll(evaluatedOfBlock);
            state.setCandidates(tested);

            final int acceptedIndex = indexOfFirstAcceptable(state, evaluatedOfBlock);
            if(acceptedIndex >= 0) {
                final Candidate accepted = evaluatedOfBlock.get(acceptedIndex);
                final int firstDiscarded = acceptedIndex + 1;
                markDiscarded(evaluatedOfBlock, firstDiscarded);
                state.setAccepted(accepted);

                return;
            }

            batch.rethrowExhaustion();
            block = nextBlock(offered);
        }
    }

    /**
     * Evaluates the candidates together. The first candidates that the budget covers keep
     *   their evaluation.
     *
     * @return The evaluation of the batch, with the exhaustion of the budget, if any.
     */
    private BatchEvaluation evaluateTogether(final List<Candidate> candidates) {
        final List<TypedEObject> inputs = candidates.stream()
                                                    .map(Candidate::input)
                                                    .toList();

        final List<PartialViolationRecord> known = candidates.stream()
                                                             .map(Candidate::measuredViolations)
                                                             .toList();

        final BatchEvaluation batch = evaluator.evaluateAll(inputs, known);
        final List<Evaluation> evaluations = batch.evaluations();
        for(int i = 0; i < evaluations.size(); ++i) {
            final Candidate candidate = candidates.get(i);
            final Evaluation evaluation = evaluations.get(i);
            candidate.evaluate(evaluation);
        }

        return batch;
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
     *   current candidates in the modes "until accepted" and "in blocks"). In blocks, the
     *   exhaustion is not thrown if a candidate that the budget covered is acceptable: the
     *   move is complete, and the next evaluation of the run ends it.
     */
    @Override
    public void execute(final SearchState state) {
        if(acceptable == null) {
            evaluateBatch(state);
        } else if(blockSize > 0) {
            evaluateInBlocks(state);
        } else {
            evaluateUntilAccepted(state);
        }
    }

    /**
     * Creates an evaluation of the offered candidates in blocks until one is acceptable. Its
     *   caller has to define the property {@value #DISCARDED} with
     *   {@link #defineDiscarded(ExecutionRecorder)} while the algorithm is created, otherwise
     *   the run fails when the first discarded candidate is recorded.
     * <p>
     * On its first execution the step logs the block size, and it warns if the block size is
     *   above 1 and the blocks are not evaluated in parallel
     *   ({@link Evaluator#evaluatesInParallel()}), since the blocks then only cost
     *   evaluations.
     *
     * @param evaluator Evaluates the candidates.
     * @param blockSize The largest number of offered candidates evaluated together. The last
     *   block of the offered candidates can be shorter.
     * @param acceptable Tests whether an evaluated candidate is acceptable. It is called once
     *   per candidate up to the first acceptable one, in offered order.
     * @return The evaluation.
     * @throws IllegalArgumentException if the block size is less than 1.
     */
    public static EvaluateCandidates inBlocks(final Evaluator evaluator,
                                              final int blockSize,
                                              final BiPredicate<SearchState, Candidate> acceptable) {
        Requirements.requireTrue(blockSize >= 1,
                                 () -> "The block size has to be at least 1, but is " + blockSize + ".");

        return new EvaluateCandidates(evaluator, acceptable, blockSize);
    }

    /**
     * Tests the candidates in their order until the first acceptable one.
     *
     * @return The index of the first acceptable candidate, -1 if none is acceptable.
     */
    private int indexOfFirstAcceptable(final SearchState state, final List<Candidate> candidates) {
        for(int i = 0; i < candidates.size(); ++i) {
            final Candidate candidate = candidates.get(i);
            if(acceptable.test(state, candidate)) {
                return i;
            }
        }

        return -1;
    }

    /**
     * Marks the candidates of a block from an index on as discarded.
     *
     * @param block The evaluated candidates of a block, in offered order.
     * @param firstDiscarded The index of the first candidate after the accepted one.
     */
    private static void markDiscarded(final List<Candidate> block, final int firstDiscarded) {
        block.subList(firstDiscarded, block.size())
             .forEach(candidate -> candidate.setProperty(DISCARDED, true));
    }

    /**
     * Takes the next block of offered candidates, one at a time.
     *
     * @return Up to {@link #blockSize} candidates, none at the end of the offered candidates.
     */
    private List<Candidate> nextBlock(final Spliterator<Candidate> offered) {
        final List<Candidate> block = new ArrayList<>(blockSize);
        boolean hasMore = true;
        while(hasMore && block.size() < blockSize) {
            hasMore = offered.tryAdvance(block::add);
        }

        return block;
    }

    /**
     * @return The candidates this execution evaluated, in their order: in batch mode the ones
     *   that were not evaluated before, until accepted and in blocks the evaluated offered
     *   ones, the discarded ones included. If the budget ran out, only the ones evaluated
     *   before.
     */
    @Override
    public List<Candidate> outputs(final SearchState state) {
        return evaluated.stream()
                        .filter(Candidate::isEvaluated)
                        .toList();
    }

    /**
     * Logs the block size on the first execution and warns if the blocks only cost
     *   evaluations, since they are not evaluated in parallel.
     */
    private void reportBlocksOnce() {
        if(reportedBlocks) {
            return;
        }
        reportedBlocks = true;

        log.info("Evaluating the offered candidates in blocks of {}.", blockSize);

        final boolean onlyCostsEvaluations = blockSize > 1 && !evaluator.evaluatesInParallel();
        if(onlyCostsEvaluations) {
            log.warn("The blocks of {} candidates are not evaluated in parallel, since the run has one thread or the "
                     + "optimisation function is not thread-safe. The blocks only cost evaluations.", blockSize);
        }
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
        return new EvaluateCandidates(evaluator, acceptable, 0);
    }
}
