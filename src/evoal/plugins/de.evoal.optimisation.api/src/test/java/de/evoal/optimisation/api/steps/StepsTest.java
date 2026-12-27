package de.evoal.optimisation.api.steps;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.OptionalLong;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.mockito.Mockito;

import org.slf4j.LoggerFactory;

import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;
import de.evoal.models.v202704.optimisation.memory.PropertyScope;
import de.evoal.models.v202704.optimisation.memory.PropertyValueType;

import de.evoal.optimisation.api.evaluation.EvaluationBudgetExhaustedException;
import de.evoal.optimisation.api.evaluation.EvaluationService;
import de.evoal.optimisation.api.evaluation.EvaluationSource;
import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.fitness.Evaluation;
import de.evoal.optimisation.api.fitness.Evaluator;
import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessLayout;
import de.evoal.optimisation.api.fitness.FitnessPipeline;
import de.evoal.optimisation.api.fitness.Goals;
import de.evoal.optimisation.api.model.InitialCandidatesProvider;
import de.evoal.optimisation.api.model.OptimisationValueComparator;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.Lineage;
import de.evoal.optimisation.api.run.Ranking;

/**
 * The basic steps of a search: evaluating ({@link EvaluateCandidates}) in batches, until accepted and in blocks,
 *   sampling ({@link SampleCandidates}) and replacing ({@link ReplacePopulation}), the ranking by value and the
 *   typed strategy state of the search state.
 */
public class StepsTest {
    /**
     * @return An evaluator whose fitness pipeline has no goals, so it accepts any output.
     */
    private static Evaluator evaluator(final EvaluationService evaluationService,
                                       final OptimisationValueComparator comparator) {
        final Goals goals = new Goals(List.of());
        final FitnessPipeline pipeline = new FitnessPipeline(goals, List.of());

        return new Evaluator(evaluationService, pipeline, comparator);
    }

    private static TypedEObject input() {
        return Mockito.mock(TypedEObject.class);
    }

    /**
     * @return A new unevaluated candidate without predecessors.
     */
    private static Candidate unevaluated() {
        final TypedEObject input = input();

        return new Candidate(input, Lineage.NONE);
    }

    @Nested
    @DisplayName("given a fitness calculation")
    class Batch {
        private final OptimisationValueComparator comparator = Mockito.mock(OptimisationValueComparator.class);

        private final EvaluationService evaluationService = Mockito.mock(EvaluationService.class);

        private final SearchState state = new SearchState();

        private final EvaluateCandidates step = new EvaluateCandidates(evaluator(evaluationService, comparator));

        @Test
        public void anExhaustedBudgetKeepsTheEvaluationsBeforeIt() {
            // given
            final Candidate first = unevaluated();
            final Candidate second = unevaluated();
            final List<Candidate> candidates = List.of(first, second);
            state.setCandidates(candidates);
            final TestValue value = new TestValue(2.0);
            final OptionalLong oneEvaluation = OptionalLong.of(1);
            final TypedEObject secondInput = second.input();
            final List<TypedEObject> uncoveredInputs = List.of(secondInput);
            Mockito.when(comparator.toValue(Mockito.any(), Mockito.any(), Mockito.any()))
                   .thenReturn(value);
            Mockito.when(evaluationService.remainingEvaluations()).thenReturn(oneEvaluation);
            Mockito.when(evaluationService.evaluateAll(uncoveredInputs))
                   .thenThrow(new EvaluationBudgetExhaustedException(EvaluationSource.REAL, 1));

            // when
            final Executable execution = () -> step.execute(state);

            // then
            Assertions.assertThrows(EvaluationBudgetExhaustedException.class, execution);

            final List<Candidate> stateCandidates = state.getCandidates();
            final boolean firstIsEvaluated = first.isEvaluated();
            final boolean secondIsEvaluated = second.isEvaluated();

            Assertions.assertEquals(candidates, stateCandidates);
            Assertions.assertTrue(firstIsEvaluated);
            Assertions.assertFalse(secondIsEvaluated);
        }

        @BeforeEach
        public void setUp() {
            final OptionalLong unlimited = OptionalLong.empty();
            Mockito.when(evaluationService.remainingEvaluations()).thenReturn(unlimited);
            Mockito.when(evaluationService.evaluateAll(Mockito.any())).thenAnswer(invocation -> {
                final List<TypedEObject> inputs = invocation.getArgument(0);

                return inputs.stream()
                             .map(i -> input())
                             .toList();
            });
        }

        @Test
        public void theUnevaluatedCandidatesAreEvaluatedInTheirOrder() {
            // given
            final TypedEObject first = input();
            final TypedEObject second = input();
            final TypedEObject doneInput = input();
            final TypedEObject doneOutput = input();
            final Fitness fitness = new Fitness(FitnessLayout.EMPTY, new double[0]);
            final Evaluation evaluation = new Evaluation(doneOutput, fitness, new TestValue(1.0));
            final Candidate done = Candidate.evaluated(doneInput, evaluation, Lineage.NONE);
            final List<Candidate> candidates = List.of(new Candidate(first, Lineage.NONE), done,
                                                       new Candidate(second, Lineage.NONE));
            state.setCandidates(candidates);
            final OptimisationValue value = new TestValue(2.0);
            Mockito.when(comparator.toValue(Mockito.any(), Mockito.any(), Mockito.any())).thenReturn(value);

            // when
            step.execute(state);

            // then
            final List<TypedEObject> evaluatedInputs = List.of(first, second);
            Mockito.verify(evaluationService).evaluateAll(evaluatedInputs);
            Mockito.verify(evaluationService, Mockito.never()).evaluate(Mockito.any());

            final List<Candidate> evaluated = state.getCandidates();
            final boolean allEvaluated = evaluated.stream()
                                                  .allMatch(Candidate::isEvaluated);
            final boolean allWithFitness = evaluated.stream()
                                                    .allMatch(candidate -> candidate.fitness() != null);
            final Candidate secondCandidate = evaluated.get(1);
            final Object doneValue = done.value()
                                         .toStatistics()
                                         .getFirst();

            Assertions.assertTrue(allEvaluated);
            Assertions.assertTrue(allWithFitness);
            Assertions.assertSame(done, secondCandidate);
            Assertions.assertEquals(1.0, doneValue);
        }
    }

    @Nested
    @DisplayName("given a fitness calculation until accepted")
    class UntilAccepted {
        private final OptimisationValueComparator comparator = Mockito.mock(OptimisationValueComparator.class);

        /**
         * The number of offered candidates that were created.
         */
        private int created;

        private final EvaluationService evaluationService = Mockito.mock(EvaluationService.class);

        private final SearchState state = new SearchState();

        /**
         * The candidates the acceptance test was called for, by value.
         */
        private final List<Double> tested = new ArrayList<>();

        /**
         * Whether the candidates the acceptance test was called for had a fitness.
         */
        private final List<Boolean> testedWithFitness = new ArrayList<>();

        /**
         * The values of the offered candidates, in their order.
         */
        private final List<Double> values = List.of(1.0, 5.0, 2.0, 7.0);

        private EvaluateCandidates acceptingAbove(final double threshold) {
            final Evaluator evaluator = evaluator(evaluationService, comparator);

            return EvaluateCandidates.untilAccepted(evaluator, (current, candidate) -> accepts(candidate, threshold));
        }

        /**
         * Records the tested candidate and accepts it if its value is above the threshold.
         */
        private boolean accepts(final Candidate candidate, final double threshold) {
            final double value = (Double) candidate.value()
                                                   .toStatistics()
                                                   .getFirst();
            final boolean hasFitness = candidate.fitness() != null;
            tested.add(value);
            testedWithFitness.add(hasFitness);

            return value > threshold;
        }

        /**
         * @return A new offered candidate, counted in {@link #created}.
         */
        private Candidate newOffered() {
            created += 1;

            return unevaluated();
        }

        @BeforeEach
        public void setUp() {
            Mockito.when(evaluationService.evaluate(Mockito.any())).thenAnswer(invocation -> input());

            final Iterator<Double> results = values.iterator();
            Mockito.when(comparator.toValue(Mockito.any(), Mockito.any(), Mockito.any()))
                   .thenAnswer(invocation -> new TestValue(results.next()));

            final int numberOfOffered = values.size();
            final Stream<Candidate> offered = Stream.generate(this::newOffered)
                                                    .limit(numberOfOffered);
            state.setOffered(offered);
        }

        @Test
        public void theCandidatesAreEvaluatedUntilTheFirstAcceptableOne() {
            // given
            final EvaluateCandidates step = acceptingAbove(4.0);

            // when
            step.execute(state);

            // then
            final List<Double> expectedTested = List.of(1.0, 5.0);
            final List<Candidate> candidates = state.getCandidates();
            final int numberOfCandidates = candidates.size();
            final Candidate secondCandidate = candidates.get(1);
            final Candidate accepted = state.getAccepted()
                                            .orElseThrow();

            Assertions.assertEquals(2, created);
            Assertions.assertEquals(expectedTested, tested);
            Assertions.assertEquals(2, numberOfCandidates);
            Assertions.assertSame(secondCandidate, accepted);
            Mockito.verify(evaluationService, Mockito.times(2)).evaluate(Mockito.any());
        }

        @Test
        public void theFitnessIsKnownBeforeTheAcceptanceTest() {
            // given
            final EvaluateCandidates step = acceptingAbove(4.0);

            // when
            step.execute(state);

            // then
            final List<Boolean> expected = List.of(true, true);

            Assertions.assertEquals(expected, testedWithFitness);
        }

        @Test
        public void withoutAnAcceptableCandidateAllAreEvaluatedAndNoneIsAccepted() {
            // given
            final EvaluateCandidates step = acceptingAbove(10.0);

            // when
            step.execute(state);

            // then
            final List<Double> expectedTested = List.of(1.0, 5.0, 2.0, 7.0);
            final int numberOfCandidates = state.getCandidates()
                                                .size();
            final boolean noneAccepted = state.getAccepted()
                                              .isEmpty();

            Assertions.assertEquals(expectedTested, tested);
            Assertions.assertEquals(4, numberOfCandidates);
            Assertions.assertTrue(noneAccepted);
        }
    }

    @Nested
    @DisplayName("given a fitness calculation in blocks over the values 1, 5, 2, 7 and 3")
    class InBlocks {
        private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

        private final OptimisationValueComparator comparator = Mockito.mock(OptimisationValueComparator.class);

        /**
         * The number of offered candidates that were created.
         */
        private int created;

        /**
         * The number of created offered candidates at every call of the evaluation service, in call order.
         */
        private final List<Integer> createdAtEvaluations = new ArrayList<>();

        private final EvaluationService evaluationService = Mockito.mock(EvaluationService.class);

        private Level levelBefore;

        private final Logger logger = (Logger) LoggerFactory.getLogger(EvaluateCandidates.class);

        /**
         * The offered candidates that were created, in their order.
         */
        private final List<Candidate> offered = new ArrayList<>();

        /**
         * The remaining evaluations of the budget.
         */
        private long remaining = Long.MAX_VALUE;

        private final SearchState state = new SearchState();

        /**
         * The candidates the acceptance test was called for, by value.
         */
        private final List<Double> tested = new ArrayList<>();

        /**
         * The values of the offered candidates, in their order.
         */
        private final List<Double> values = List.of(1.0, 5.0, 2.0, 7.0, 3.0);

        @Test
        public void aBlockSizeBelowOneIsRejected() {
            // given
            final Evaluator evaluator = evaluator(evaluationService, comparator);

            // when
            final Executable creation = () -> EvaluateCandidates.inBlocks(evaluator, 0, (current, candidate) -> true);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }

        @Test
        public void aCandidateAtTheEndOfABlockIsAcceptedWithoutDiscardedCandidates() {
            // given
            final EvaluateCandidates step = acceptingAbove(2, 4.0);

            // when
            step.execute(state);

            // then
            final Candidate accepted = state.getAccepted()
                                            .orElseThrow();
            final List<Integer> discarded = discardedIndices();

            Assertions.assertEquals(2, created);
            Assertions.assertEquals(List.of(1.0, 5.0), tested);
            Assertions.assertSame(offered.get(1), accepted);
            Assertions.assertEquals(List.of(), discarded);
        }

        @Test
        public void aCandidateAtTheStartOfABlockIsAcceptedAndTheRestOfTheBlockIsDiscarded() {
            // given
            final EvaluateCandidates step = acceptingAbove(3, 0.5);

            // when
            step.execute(state);

            // then
            final Candidate accepted = state.getAccepted()
                                            .orElseThrow();
            final List<Candidate> candidates = state.getCandidates();
            final List<Integer> discarded = discardedIndices();

            Assertions.assertEquals(3, created);
            Assertions.assertEquals(List.of(1.0), tested);
            Assertions.assertSame(offered.getFirst(), accepted);
            Assertions.assertEquals(offered, candidates);
            Assertions.assertEquals(List.of(1, 2), discarded);
        }

        @Test
        public void aCandidateInALaterBlockIsAcceptedAndTheOutputsAreInOfferedOrder() {
            // given
            final EvaluateCandidates step = acceptingAbove(3, 6.0);

            // when
            step.execute(state);

            // then
            final Candidate accepted = state.getAccepted()
                                            .orElseThrow();
            final List<Candidate> outputs = step.outputs(state);
            final List<Double> outputValues = valuesOf(outputs);
            final List<Integer> discarded = discardedIndices();
            final Object discardedValue = offered.get(4)
                                                 .properties()
                                                 .get(EvaluateCandidates.DISCARDED);

            Assertions.assertEquals(5, created);
            Assertions.assertEquals(List.of(3, 5), createdAtEvaluations);
            Assertions.assertEquals(List.of(1.0, 5.0, 2.0, 7.0), tested);
            Assertions.assertSame(offered.get(3), accepted);
            Assertions.assertEquals(offered, outputs);
            Assertions.assertEquals(values, outputValues);
            Assertions.assertEquals(List.of(4), discarded);
            Assertions.assertEquals(true, discardedValue);
        }

        @Test
        public void aCandidateInTheMiddleOfABlockIsAcceptedAndTheCandidatesAfterItAreDiscarded() {
            // given
            final EvaluateCandidates step = acceptingAbove(3, 4.0);

            // when
            step.execute(state);

            // then
            final Candidate accepted = state.getAccepted()
                                            .orElseThrow();
            final List<Integer> discarded = discardedIndices();

            Assertions.assertEquals(3, created);
            Assertions.assertEquals(List.of(1.0, 5.0), tested);
            Assertions.assertSame(offered.get(1), accepted);
            Assertions.assertEquals(List.of(2), discarded);
        }

        private EvaluateCandidates acceptingAbove(final int blockSize, final double threshold) {
            final Evaluator evaluator = evaluator(evaluationService, comparator);

            return EvaluateCandidates.inBlocks(evaluator, blockSize,
                                               (current, candidate) -> accepts(candidate, threshold));
        }

        /**
         * Records the tested candidate and accepts it if its value is above the threshold.
         */
        private boolean accepts(final Candidate candidate, final double threshold) {
            final double value = valueOf(candidate);
            tested.add(value);

            return value > threshold;
        }

        @Test
        public void aMoveWithinABlockThatTheBudgetCutThrowsNoExhaustion() {
            // given
            remaining = 2;
            final EvaluateCandidates step = acceptingAbove(3, 4.0);

            // when
            step.execute(state);

            // then
            final Candidate accepted = state.getAccepted()
                                            .orElseThrow();
            final List<Candidate> outputs = step.outputs(state);
            final Candidate beyondBudget = offered.get(2);
            final boolean beyondBudgetIsEvaluated = beyondBudget.isEvaluated();
            final List<Integer> discarded = discardedIndices();

            Assertions.assertSame(offered.get(1), accepted);
            Assertions.assertEquals(offered.subList(0, 2), outputs);
            Assertions.assertFalse(beyondBudgetIsEvaluated);
            Assertions.assertEquals(List.of(), discarded);
        }

        @Test
        public void anExecutionWithoutBudgetRethrowsTheExhaustionWithoutEvaluations() {
            // given
            remaining = 0;
            final EvaluateCandidates step = acceptingAbove(2, 4.0);

            // when
            final Executable execution = () -> step.execute(state);

            // then
            Assertions.assertThrows(EvaluationBudgetExhaustedException.class, execution);

            final List<Candidate> outputs = step.outputs(state);

            Assertions.assertEquals(List.of(), outputs);
            Assertions.assertEquals(List.of(), tested);
        }

        @Test
        public void blockSizeOneEvaluatesAndTestsLikeTheEvaluationUntilAccepted() {
            // given
            final EvaluateCandidates step = acceptingAbove(1, 4.0);

            // when
            step.execute(state);

            // then: as in "given a fitness calculation until accepted"
            final List<Candidate> candidates = state.getCandidates();
            final Candidate accepted = state.getAccepted()
                                            .orElseThrow();
            final List<Integer> discarded = discardedIndices();

            Assertions.assertEquals(2, created);
            Assertions.assertEquals(List.of(1, 2), createdAtEvaluations);
            Assertions.assertEquals(List.of(1.0, 5.0), tested);
            Assertions.assertEquals(offered, candidates);
            Assertions.assertSame(offered.get(1), accepted);
            Assertions.assertEquals(List.of(), discarded);
        }

        @Test
        public void blockSizeOneGivesNoWarning() {
            // given
            Mockito.when(evaluationService.evaluatesInParallel()).thenReturn(false);
            final EvaluateCandidates step = acceptingAbove(1, 4.0);

            // when
            step.execute(state);

            // then
            final List<String> warnings = warnings();

            Assertions.assertEquals(List.of(), warnings);
        }

        @Test
        public void blocksThatAreEvaluatedInParallelGiveNoWarning() {
            // given
            Mockito.when(evaluationService.evaluatesInParallel()).thenReturn(true);
            final EvaluateCandidates step = acceptingAbove(2, 4.0);

            // when
            step.execute(state);

            // then
            final List<String> warnings = warnings();

            Assertions.assertEquals(List.of(), warnings);
        }

        @Test
        public void blocksThatAreNotEvaluatedInParallelGiveOneWarningPerStep() {
            // given
            Mockito.when(evaluationService.evaluatesInParallel()).thenReturn(false);
            final EvaluateCandidates step = acceptingAbove(2, 4.0);

            // when
            step.execute(state);
            offerCandidates();
            step.execute(state);

            // then
            final List<String> expected = List.of("The blocks of 2 candidates are not evaluated in parallel, since "
                                                  + "the run has one thread or the optimisation function is not "
                                                  + "thread-safe. The blocks only cost evaluations.");
            final List<String> warnings = warnings();

            Assertions.assertEquals(expected, warnings);
        }

        @Test
        public void defineDiscardedDefinesABooleanPropertyOfTheIndividuals() {
            // given
            final ExecutionRecorder recorder = Mockito.mock(ExecutionRecorder.class);

            // when
            EvaluateCandidates.defineDiscarded(recorder);

            // then
            Mockito.verify(recorder).defineProperty(Mockito.eq(EvaluateCandidates.DISCARDED),
                                                    Mockito.eq(PropertyScope.INDIVIDUAL),
                                                    Mockito.eq(PropertyValueType.BOOLEAN),
                                                    Mockito.eq(false),
                                                    Mockito.anyString());
        }

        /**
         * @return The indices of the offered candidates that are discarded.
         */
        private List<Integer> discardedIndices() {
            return IntStream.range(0, offered.size())
                            .filter(index -> isDiscarded(offered.get(index)))
                            .boxed()
                            .toList();
        }

        /**
         * Evaluates the inputs within the budget, as the service does: it rejects a batch beyond the budget before
         *   it makes any evaluation.
         */
        private List<TypedEObject> evaluateWithinBudget(final List<TypedEObject> inputs) {
            createdAtEvaluations.add(created);

            final int numberOfInputs = inputs.size();
            if(numberOfInputs > remaining) {
                throw new EvaluationBudgetExhaustedException(EvaluationSource.REAL, 1);
            }
            remaining -= numberOfInputs;

            return inputs.stream()
                         .map(i -> input())
                         .toList();
        }

        @Test
        public void fewerCandidatesThanTheBlockSizeAreOneShorterBlock() {
            // given
            final EvaluateCandidates step = acceptingAbove(8, 10.0);

            // when
            step.execute(state);

            // then
            Assertions.assertEquals(List.of(5), createdAtEvaluations);
            Assertions.assertEquals(values, tested);
        }

        private static boolean isDiscarded(final Candidate candidate) {
            return candidate.properties()
                            .containsKey(EvaluateCandidates.DISCARDED);
        }

        /**
         * @return A new offered candidate, counted in {@link #created}.
         */
        private Candidate newOffered() {
            created += 1;

            final Candidate candidate = unevaluated();
            offered.add(candidate);

            return candidate;
        }

        /**
         * Offers the five candidates anew.
         */
        private void offerCandidates() {
            final int numberOfOffered = values.size();
            final Stream<Candidate> candidates = Stream.generate(this::newOffered)
                                                       .limit(numberOfOffered);
            state.setOffered(candidates);
        }

        @BeforeEach
        public void recordWarnings() {
            levelBefore = logger.getLevel();
            logger.setLevel(Level.WARN);
            appender.start();
            logger.addAppender(appender);
        }

        @BeforeEach
        public void setUp() {
            Mockito.when(evaluationService.remainingEvaluations())
                   .thenAnswer(invocation -> OptionalLong.of(remaining));
            Mockito.when(evaluationService.evaluateAll(Mockito.any()))
                   .thenAnswer(invocation -> evaluateWithinBudget(invocation.getArgument(0)));

            final Iterator<Double> results = Stream.generate(values::stream)
                                                   .flatMap(stream -> stream)
                                                   .iterator();
            Mockito.when(comparator.toValue(Mockito.any(), Mockito.any(), Mockito.any()))
                   .thenAnswer(invocation -> new TestValue(results.next()));

            offerCandidates();
        }

        @AfterEach
        public void stopRecording() {
            logger.detachAppender(appender);
            logger.setLevel(levelBefore);
        }

        @Test
        public void theDescriptionNamesTheBlocks() {
            // given
            final EvaluateCandidates step = acceptingAbove(2, 4.0);

            // when
            final String description = step.description();

            // then
            Assertions.assertEquals("evaluate the offered candidates in blocks until one is accepted", description);
        }

        /**
         * @return The value of an evaluated candidate.
         */
        private double valueOf(final Candidate candidate) {
            return (Double) candidate.value()
                                     .toStatistics()
                                     .getFirst();
        }

        /**
         * @return The values of the candidates.
         */
        private List<Double> valuesOf(final List<Candidate> candidates) {
            return candidates.stream()
                             .map(this::valueOf)
                             .toList();
        }

        /**
         * @return The messages of the recorded warnings.
         */
        private List<String> warnings() {
            return appender.list
                           .stream()
                           .filter(event -> event.getLevel() == Level.WARN)
                           .map(ILoggingEvent::getFormattedMessage)
                           .toList();
        }

        @Test
        public void withinACutBlockWithoutAnAcceptableCandidateTheExhaustionIsRethrownAndTheEvaluationsStay() {
            // given
            remaining = 2;
            final EvaluateCandidates step = acceptingAbove(3, 10.0);

            // when
            final Executable execution = () -> step.execute(state);

            // then
            Assertions.assertThrows(EvaluationBudgetExhaustedException.class, execution);

            final List<Candidate> candidates = state.getCandidates();
            final boolean noneAccepted = state.getAccepted()
                                              .isEmpty();

            Assertions.assertEquals(offered.subList(0, 2), candidates);
            Assertions.assertEquals(List.of(1.0, 5.0), tested);
            Assertions.assertTrue(noneAccepted);
        }

        @Test
        public void withoutAnAcceptableCandidateAllBlocksAreEvaluatedOneAtATimeAndNoneIsDiscarded() {
            // given
            final EvaluateCandidates step = acceptingAbove(2, 10.0);

            // when
            step.execute(state);

            // then
            final List<Candidate> candidates = state.getCandidates();
            final boolean noneAccepted = state.getAccepted()
                                              .isEmpty();
            final List<Integer> discarded = discardedIndices();

            Assertions.assertEquals(List.of(2, 4, 5), createdAtEvaluations);
            Assertions.assertEquals(values, tested);
            Assertions.assertEquals(offered, candidates);
            Assertions.assertTrue(noneAccepted);
            Assertions.assertEquals(List.of(), discarded);
        }
    }

    @Nested
    @DisplayName("given a sampling step")
    class Sampling {
        @Test
        public void allExecutionsTakeTheNextCandidatesOfTheSameStream() {
            // given
            final List<TypedEObject> inputs = Stream.generate(StepsTest::input)
                                                    .limit(5)
                                                    .toList();
            final InitialCandidatesProvider provider = Mockito.mock(InitialCandidatesProvider.class);
            Mockito.when(provider.create()).thenAnswer(invocation -> inputs.stream());
            final SampleCandidates step = new SampleCandidates(provider, 2);
            final SearchState state = new SearchState();

            // when
            step.execute(state);
            final List<Candidate> first = state.getCandidates();
            step.execute(state);
            final List<Candidate> second = state.getCandidates();

            // then
            final List<TypedEObject> expectedFirst = inputs.subList(0, 2);
            final List<TypedEObject> firstInputs = first.stream()
                                                        .map(Candidate::input)
                                                        .toList();
            final List<TypedEObject> expectedSecond = inputs.subList(2, 4);
            final List<TypedEObject> secondInputs = second.stream()
                                                          .map(Candidate::input)
                                                          .toList();
            final boolean withoutPredecessors = second.stream()
                                                      .allMatch(candidate -> candidate.lineage() == Lineage.NONE);

            Assertions.assertEquals(expectedFirst, firstInputs);
            Assertions.assertEquals(expectedSecond, secondInputs);
            Assertions.assertTrue(withoutPredecessors);
            Mockito.verify(provider, Mockito.times(1)).create();
        }

        @Test
        public void anExhaustedProviderIsReported() {
            // given
            final InitialCandidatesProvider provider = Mockito.mock(InitialCandidatesProvider.class);
            final TypedEObject onlyInput = input();
            Mockito.when(provider.create()).thenAnswer(invocation -> Stream.of(onlyInput));
            final SampleCandidates step = new SampleCandidates(provider, 2);
            final SearchState state = new SearchState();

            // when
            final Executable execution = () -> step.execute(state);

            // then
            Assertions.assertThrows(IllegalStateException.class, execution);
        }

        @Test
        public void atLeastOneCandidateIsSampled() {
            // given
            final InitialCandidatesProvider provider = Mockito.mock(InitialCandidatesProvider.class);

            // when
            final Executable creation = () -> new SampleCandidates(provider, 0);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }

        @Test
        public void resamplingContinuesTheStreamOfTheProvider() {
            // given
            final List<TypedEObject> inputs = Stream.generate(StepsTest::input)
                                                    .limit(3)
                                                    .toList();
            final InitialCandidatesProvider provider = Mockito.mock(InitialCandidatesProvider.class);
            Mockito.when(provider.create()).thenAnswer(invocation -> inputs.stream());
            final SampleCandidates step = new SampleCandidates(provider, 2);
            final SearchState state = new SearchState();

            // when
            step.execute(state);
            final Candidate resampled = step.resample(state, 1);

            // then
            final TypedEObject expectedInput = inputs.get(2);
            final TypedEObject input = resampled.input();
            final Lineage lineage = resampled.lineage();

            Assertions.assertSame(expectedInput, input);
            Assertions.assertEquals(Lineage.NONE, lineage);
            Mockito.verify(provider, Mockito.times(1)).create();
        }
    }

    @Nested
    @DisplayName("given a population and accepted candidates")
    class AcceptedCandidates {
        private List<Candidate> candidates;

        private final SearchState state = new SearchState();

        @BeforeEach
        public void setUp() {
            final Candidate candidate = unevaluated();
            final Candidate member = unevaluated();
            final List<Candidate> population = List.of(member);
            candidates = List.of(candidate);
            state.setPopulation(population);
            state.setCandidates(candidates);
        }

        @Test
        public void theAcceptedCandidatesReplaceThePopulation() {
            // given
            final ReplacePopulation step = new ReplacePopulation();

            // when
            step.execute(state);

            // then
            final List<Candidate> population = state.getPopulation();
            final List<Candidate> expectedCandidates = List.of();
            final List<Candidate> remainingCandidates = state.getCandidates();

            Assertions.assertEquals(candidates, population);
            Assertions.assertEquals(expectedCandidates, remainingCandidates);
        }
    }

    @Nested
    @DisplayName("given members with the values 1, 2, 1 and 2")
    class EqualValues {
        @Test
        public void membersOfEqualValueShareARankInTheirOrder() {
            // given
            final List<OptimisationValue> values = List.of(new TestValue(1.0), new TestValue(2.0),
                                                           new TestValue(1.0), new TestValue(2.0));

            // when
            final List<List<Integer>> ranks = Ranking.byValue(values);

            // then
            final List<Integer> best = List.of(1, 3);
            final List<Integer> worse = List.of(0, 2);
            final List<List<Integer>> expected = List.of(best, worse);

            Assertions.assertEquals(expected, ranks);
        }
    }

    @Nested
    @DisplayName("given a search state")
    class StrategyState {
        @Test
        public void theStrategyStateIsTyped() {
            // given
            final StateKey<Double> temperature = new StateKey<>("temperature", Double.class);
            final StateKey<Double> velocity = new StateKey<>("velocity", Double.class);
            final SearchState state = new SearchState();

            // when
            state.setStrategy(temperature, 10.0);

            // then
            final Double temperatureValue = state.strategy(temperature)
                                                 .orElseThrow();
            final boolean withoutVelocity = state.strategy(velocity)
                                                 .isEmpty();

            Assertions.assertEquals(10.0, temperatureValue);
            Assertions.assertTrue(withoutVelocity);
        }
    }
}
