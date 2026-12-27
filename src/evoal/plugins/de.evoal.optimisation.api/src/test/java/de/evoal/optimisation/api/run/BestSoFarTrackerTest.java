package de.evoal.optimisation.api.run;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.eclipse.emf.ecore.impl.MinimalEObjectImpl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;
import de.evoal.models.v202704.optimisation.memory.Individual;
import de.evoal.models.v202704.optimisation.memory.IndividualRecord;

import de.evoal.optimisation.api.evaluation.BestSoFarRule;
import de.evoal.optimisation.api.evaluation.ConfiguredEvaluationStrategy;
import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.fitness.Evaluation;
import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessComponent;
import de.evoal.optimisation.api.fitness.FitnessLayout;
import de.evoal.optimisation.api.model.IndividualIDGenerator;
import de.evoal.optimisation.api.steps.EvaluateCandidates;
import de.evoal.optimisation.main.evaluation.BestCurrentEstimate;
import de.evoal.optimisation.main.evaluation.BestRecord;

/**
 * The best candidate so far ({@link BestSoFarTracker}) after an iteration that an exhausted budget
 *   interrupted, for new and for re-evaluated candidates.
 */
public class BestSoFarTrackerTest {
    /**
     * The execution of the recorded iterations.
     */
    private final Object execution = new Object();

    /**
     * Creates the ids of the individuals.
     */
    private final IndividualIDGenerator ids = new IndividualIDGenerator();

    /**
     * The members of the last recorded iteration, a = 1 (id 0) and b = 2 (id 1) after
     *   {@link #recordInitialPopulation}.
     */
    private List<Candidate> members = List.of();

    /**
     * The stubs of the members of the last recorded iteration.
     */
    private Map<Candidate, Individual> previous = new IdentityHashMap<>();

    /**
     * Accepts every property.
     */
    private final ExecutionRecorder recorder = Mockito.mock(ExecutionRecorder.class);

    private BestSoFarTracker tracker;

    /**
     * Records an iteration as the kernel does and lets its candidates compete.
     *
     * @param population The members of the iteration, in one rank.
     * @param interrupted Whether an exhausted budget interrupted the iteration.
     * @param steps The executed steps of the iteration.
     * @return The id of the best candidate so far afterwards, -1 for none.
     */
    private int bestAfter(final List<Candidate> population, final boolean interrupted, final ExecutedStep... steps) {
        final List<ExecutedStep> executed = List.of(steps);
        record(population, executed, interrupted);

        return bestId();
    }

    /**
     * @return The id of the best candidate so far, -1 for none.
     */
    private int bestId() {
        final IndividualRecord best = tracker.best();

        return best == null ? -1 : best.getId();
    }

    /**
     * @return An evaluated candidate whose fitness and optimisation value are {@code value}.
     */
    private static Candidate candidate(final double value, final Lineage lineage) {
        final TypedEObject input = Mockito.mock(TypedEObject.class);
        final Evaluation evaluation = evaluation(value);

        return Candidate.evaluated(input, evaluation, lineage);
    }

    /**
     * @return A step that evaluated the candidates.
     */
    private static ExecutedStep evaluate(final Candidate... candidates) {
        final List<Candidate> outputs = List.of(candidates);

        return new ExecutedStep("FitnessCalculation", "evaluate", outputs);
    }

    /**
     * @return An evaluation whose fitness and optimisation value are {@code value}.
     */
    private static Evaluation evaluation(final double value) {
        final TypedEObject output = Mockito.mock(TypedEObject.class);
        final FitnessComponent component = FitnessComponent.named("f");
        final List<FitnessComponent> components = List.of(component);
        final FitnessLayout layout = new FitnessLayout(components);
        final Fitness fitness = new Fitness(layout, new double[] {value});
        final Value optimisationValue = new Value(value);

        return new Evaluation(output, fitness, optimisationValue);
    }

    /**
     * @return A candidate that mutates the candidate and is evaluated to {@code value}.
     */
    private static Candidate mutationOf(final Candidate parent, final double value) {
        final Lineage mutation = Lineage.mutation(parent);

        return candidate(value, mutation);
    }

    /**
     * Records an iteration as the kernel does, without steps in the memory model, and lets its
     *   candidates compete.
     *
     * @param population The members of the iteration, in one rank.
     * @param steps The executed steps of the iteration.
     * @param interrupted Whether an exhausted budget interrupted the iteration.
     */
    private void record(final List<Candidate> population, final List<ExecutedStep> steps, final boolean interrupted) {
        final IterationRecording recording = new IterationRecording(ids, recorder, previous, execution);
        recording.numberSteps(steps);

        final List<IterationRecording.Occurrence> occurrences = recording.occurrencesOf(population);
        final int size = population.size();
        final List<Integer> indices = IntStream.range(0, size)
                                               .boxed()
                                               .toList();
        final List<List<Integer>> ranks = List.of(indices);
        recording.toRanks(occurrences, ranks);

        if(interrupted) {
            tracker.updateInterrupted(recording, steps, occurrences);
        } else {
            tracker.update(recording, steps, occurrences);
        }

        final Map<Candidate, Individual> stubs = new IdentityHashMap<>();
        for(final IterationRecording.Occurrence occurrence : occurrences) {
            final IndividualRecord individual = recording.inRanks(occurrence);
            final Individual stub = OptimisationRun.stubOf(individual, 0);
            final Candidate candidate = occurrence.candidate();
            stubs.put(candidate, stub);
        }
        occurrences.forEach(occurrence -> occurrence.candidate().forgetPredecessors());

        previous = stubs;
        members = population;
    }

    /**
     * Records iteration 0 with the members a = 1 (id 0) and b = 2 (id 1), so b is the best so
     *   far.
     */
    private void recordInitialPopulation(final BestSoFarRule rule) {
        tracker = new BestSoFarTracker(rule);

        final Candidate a = candidate(1, Lineage.NONE);
        final Candidate b = candidate(2, Lineage.NONE);
        final List<Candidate> initial = List.of(a, b);
        final List<ExecutedStep> noSteps = List.of();
        record(initial, noSteps, false);
    }

    /**
     * @return The survivors of the members of the last recorded iteration.
     */
    private List<Candidate> survivors() {
        return members.stream()
                      .map(Candidate::survivor)
                      .toList();
    }

    @Nested
    @DisplayName("given an iteration that an exhausted budget interrupted after it evaluated new candidates")
    class NewCandidates {
        @Test
        public void aBetterCandidateBecomesTheBest() {
            // given: c = 5 (id 2), the survivors (ids 3, 4)
            final List<Candidate> survivors = survivors();
            final Candidate survivorOfA = survivors.getFirst();
            final Candidate mutated = mutationOf(survivorOfA, 5);
            final ExecutedStep evaluation = evaluate(mutated);

            // when
            final int best = bestAfter(survivors, true, evaluation);

            // then
            Assertions.assertEquals(2, best);
        }

        @Test
        public void aBetterCandidateDoesNotCompeteAfterAnIterationThatRanToItsEnd() {
            // given
            final List<Candidate> survivors = survivors();
            final Candidate survivorOfA = survivors.getFirst();
            final Candidate mutated = mutationOf(survivorOfA, 5);
            final ExecutedStep evaluation = evaluate(mutated);

            // when
            final int best = bestAfter(survivors, false, evaluation);

            // then
            Assertions.assertEquals(1, best);
        }

        @Test
        public void aCandidateAsGoodAsTheBestMemberLeavesTheMemberTheBest() {
            // given: c = 2 (id 2), the survivors (ids 3, 4)
            final List<Candidate> survivors = survivors();
            final Candidate survivorOfA = survivors.getFirst();
            final Candidate mutated = mutationOf(survivorOfA, 2);
            final ExecutedStep evaluation = evaluate(mutated);

            // when
            final int best = bestAfter(survivors, true, evaluation);

            // then
            Assertions.assertEquals(1, best);
        }

        @Test
        public void aCandidateInSeveralStepsCompetesWithItsFirstIndividual() {
            // given: c = 5 occurs in two steps (id 2)
            final List<Candidate> survivors = survivors();
            final Candidate survivorOfA = survivors.getFirst();
            final Candidate mutated = mutationOf(survivorOfA, 5);
            final ExecutedStep evaluation = evaluate(mutated);
            final ExecutedStep repetition = evaluate(mutated);

            // when
            final int best = bestAfter(survivors, true, evaluation, repetition);

            // then
            Assertions.assertEquals(2, best);
        }

        @Test
        public void aDiscardedCandidateDoesNotCompete() {
            // given: a block evaluated c = 5 (id 2) after the accepted candidate
            final List<Candidate> survivors = survivors();
            final Candidate survivorOfA = survivors.getFirst();
            final Candidate discarded = mutationOf(survivorOfA, 5);
            discarded.setProperty(EvaluateCandidates.DISCARDED, true);
            final ExecutedStep evaluation = evaluate(discarded);

            // when
            final int best = bestAfter(survivors, true, evaluation);

            // then
            Assertions.assertEquals(1, best);
        }

        @Test
        public void anUnevaluatedCandidateDoesNotCompete() {
            // given
            final List<Candidate> survivors = survivors();
            final TypedEObject input = Mockito.mock(TypedEObject.class);
            final Candidate unevaluated = new Candidate(input, Lineage.NONE);
            final ExecutedStep evaluation = evaluate(unevaluated);

            // when
            final int best = bestAfter(survivors, true, evaluation);

            // then
            Assertions.assertEquals(1, best);
        }

        @Test
        public void aRejectedCandidateBeforeADiscardedOneCompetes() {
            // given: c = 5 (id 2) was rejected, d = 7 (id 3) discarded in the same block
            final List<Candidate> survivors = survivors();
            final Candidate survivorOfA = survivors.getFirst();
            final Candidate rejected = mutationOf(survivorOfA, 5);
            final Candidate discarded = mutationOf(survivorOfA, 7);
            discarded.setProperty(EvaluateCandidates.DISCARDED, true);
            final ExecutedStep evaluation = evaluate(rejected, discarded);

            // when
            final int best = bestAfter(survivors, true, evaluation);

            // then
            Assertions.assertEquals(2, best);
        }

        @Test
        public void ofTwoEqualCandidatesTheEarlierOneStaysTheBest() {
            // given: c = 5 (id 2) and d = 5 (id 3) in one step, e = 5 (id 4) in a later one
            final List<Candidate> survivors = survivors();
            final Candidate survivorOfA = survivors.getFirst();
            final Candidate survivorOfB = survivors.getLast();
            final Candidate first = mutationOf(survivorOfA, 5);
            final Candidate second = mutationOf(survivorOfB, 5);
            final Candidate third = candidate(5, Lineage.NONE);
            final ExecutedStep firstEvaluation = evaluate(first, second);
            final ExecutedStep secondEvaluation = evaluate(third);

            // when
            final int best = bestAfter(survivors, true, firstEvaluation, secondEvaluation);

            // then
            Assertions.assertEquals(2, best);
        }

        @BeforeEach
        public void recordIterationZero() {
            recordInitialPopulation(BestRecord.INSTANCE);
        }

        @Test
        public void theRecordOfTheBestRelatesItToThePreviousIteration() {
            // given: the child of a recombination of a and b (id 2)
            final List<Candidate> survivors = survivors();
            final Lineage recombination = Lineage.recombination(survivors);
            final Candidate child = candidate(5, recombination);
            final ExecutedStep evaluation = evaluate(child);

            // when
            bestAfter(survivors, true, evaluation);

            // then
            final List<Integer> targets = tracker.best()
                                                 .getRelationships()
                                                 .getFirst()
                                                 .getTarget()
                                                 .stream()
                                                 .map(Individual::getId)
                                                 .toList();
            final List<Integer> stubsOfAAndB = List.of(0, 1);
            Assertions.assertEquals(stubsOfAAndB, targets);
        }
    }

    @Nested
    @DisplayName("given an iteration that an exhausted budget interrupted after it re-evaluated a member")
    class ReEvaluatedMembers {
        /**
         * @return A copy of the first member of the last iteration, re-evaluated with the value.
         */
        private Candidate reEvaluatedCopy(final double value) {
            final Candidate copy = members.getFirst()
                                          .copy();
            final Evaluation evaluation = evaluation(value);

            return copy.reEvaluated(evaluation, ConfiguredEvaluationStrategy.RE_EVALUATED);
        }

        @Test
        public void underTheBestRecordACopyIsNoNewCandidate() {
            // given: the copy of a = 9 (id 2), the survivors (ids 3, 4)
            recordInitialPopulation(BestRecord.INSTANCE);
            final Candidate copy = reEvaluatedCopy(9);
            final ExecutedStep evaluation = evaluate(copy);
            final List<Candidate> survivors = survivors();

            // when
            final int best = bestAfter(survivors, true, evaluation);

            // then
            Assertions.assertEquals(1, best);
        }

        @Test
        public void underTheCurrentEstimateACopyIsNoNewCandidateWhileItsMemberStays() {
            // given: the copy of a = 9 (id 2), the survivors (ids 3, 4)
            final BestCurrentEstimate rule = new BestCurrentEstimate(1);
            recordInitialPopulation(rule);
            final Candidate copy = reEvaluatedCopy(9);
            final ExecutedStep evaluation = evaluate(copy);
            final List<Candidate> survivors = survivors();

            // when
            final int best = bestAfter(survivors, true, evaluation);

            // then
            Assertions.assertEquals(1, best);
        }

        @Test
        public void underTheCurrentEstimateACopyIsTheEstimateOfAMemberThatLeftThePopulation() {
            // given: the copy of a = 9 (id 2), only the survivor of b (id 3) stays
            final BestCurrentEstimate rule = new BestCurrentEstimate(1);
            recordInitialPopulation(rule);
            final Candidate copy = reEvaluatedCopy(9);
            final ExecutedStep evaluation = evaluate(copy);
            final Candidate survivorOfB = members.getLast()
                                                 .survivor();
            final List<Candidate> population = List.of(survivorOfB);

            // when
            final int best = bestAfter(population, true, evaluation);

            // then
            Assertions.assertEquals(2, best);
        }
    }

    /**
     * An optimisation value with a single number, greater values are better.
     */
    private static final class Value extends MinimalEObjectImpl.Container implements OptimisationValue {
        private final double value;

        private Value(final double value) {
            this.value = value;
        }

        @Override
        public int compareTo(final OptimisationValue other) {
            return Double.compare(value, ((Value) other).value);
        }

        @Override
        public boolean isBetter(final OptimisationValue other) {
            return compareTo(other) > 0;
        }

        @Override
        public boolean isEqual(final OptimisationValue other) {
            return compareTo(other) == 0;
        }

        @Override
        public boolean isWorse(final OptimisationValue other) {
            return compareTo(other) < 0;
        }

        @Override
        public TypedEObject toOptimisationSpace() {
            return null;
        }

        @Override
        public List<Object> toStatistics() {
            return List.of(value);
        }
    }
}
