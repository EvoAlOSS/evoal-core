package de.evoal.optimisation.api.checks;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import org.eclipse.emf.ecore.EObject;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.mockito.Mockito;
import org.mockito.invocation.InvocationOnMock;

import org.slf4j.LoggerFactory;

import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;

import de.evoal.optimisation.api.evaluation.EvaluationBudgetExhaustedException;
import de.evoal.optimisation.api.evaluation.EvaluationSource;
import de.evoal.optimisation.api.fitness.BatchEvaluation;
import de.evoal.optimisation.api.fitness.Evaluation;
import de.evoal.optimisation.api.fitness.Evaluator;
import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessLayout;
import de.evoal.optimisation.api.model.InitialCandidatesProvider;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.Lineage;
import de.evoal.optimisation.api.steps.SearchState;

/**
 * The check steps of the search ({@link CheckPopulation}, {@link CheckNewCandidates}): the reactions warn,
 *   replace, resample and repair with their fallbacks, and the validation of the checks of an algorithm.
 */
public class CheckStepsTest {
    private int budget = Integer.MAX_VALUE;

    /**
     * Evaluates every input, unless {@link #budget} is smaller than the batch.
     */
    private final Evaluator evaluator = Mockito.mock(Evaluator.class);

    /**
     * Provides {@link #replacements} and counts how often a stream is created.
     */
    private final InitialCandidatesProvider provider = Mockito.mock(InitialCandidatesProvider.class);

    /**
     * The candidates of the replacement source, in order.
     */
    private final List<TypedEObject> replacements = Stream.generate(() -> Mockito.mock(TypedEObject.class))
                                                          .limit(3)
                                                          .toList();

    private final SearchState state = new SearchState();

    private ConfiguredCheck check(final String name, final CheckPoint point, final CheckReaction reaction,
                                  final Predicate<Candidate> fails) {
        final TestCheck check = new TestCheck(name, point, reaction, fails);

        return reaction == CheckReaction.REPLACE
                ? new ConfiguredCheck(check, () -> new ReplacementSource(provider))
                : ConfiguredCheck.withoutSource(check);
    }

    /**
     * Evaluates the inputs of the call up to the {@link #budget}, the batch reports an exhaustion if the budget
     *   does not cover all of them.
     */
    private BatchEvaluation evaluateWithinBudget(final InvocationOnMock invocation) {
        final List<TypedEObject> inputs = invocation.getArgument(0);
        final List<Evaluation> evaluations = inputs.stream()
                                                   .limit(budget)
                                                   .map(input -> evaluation())
                                                   .toList();
        final EvaluationBudgetExhaustedException exhaustion = evaluations.size() < inputs.size()
                ? new EvaluationBudgetExhaustedException(EvaluationSource.REAL, budget)
                : null;

        return new BatchEvaluation(evaluations, exhaustion);
    }

    private static Evaluation evaluation() {
        return new Evaluation(Mockito.mock(TypedEObject.class),
                              new Fitness(FitnessLayout.EMPTY, new double[0]),
                              Mockito.mock(OptimisationValue.class));
    }

    private static Candidate member() {
        final TypedEObject input = Mockito.mock(TypedEObject.class);
        final Evaluation evaluation = evaluation();
        final Candidate evaluated = Candidate.evaluated(input, evaluation, Lineage.NONE);

        return evaluated.survivor();
    }

    @BeforeEach
    public void mockProviderAndEvaluator() {
        Mockito.when(provider.create()).thenAnswer(invocation -> replacements.stream());
        Mockito.when(evaluator.evaluateAll(Mockito.anyList())).thenAnswer(this::evaluateWithinBudget);
    }

    /**
     * A step that checks new candidates with one check named {@code test}.
     */
    private CheckNewCandidates newCandidatesStep(final CheckReaction reaction, final Predicate<Candidate> fails) {
        final ConfiguredCheck check = check("test", CheckPoint.NEW_CANDIDATES, reaction, fails);
        final List<ConfiguredCheck> checks = List.of(check);

        return CheckNewCandidates.of(checks);
    }

    /**
     * A step that checks new candidates with one check named {@code test} and resamples with the resampler.
     */
    private CheckNewCandidates newCandidatesStep(final CheckReaction reaction, final Predicate<Candidate> fails,
                                                 final Resampler resampler) {
        final ConfiguredCheck check = check("test", CheckPoint.NEW_CANDIDATES, reaction, fails);
        final List<ConfiguredCheck> checks = List.of(check);

        return CheckNewCandidates.of(checks, resampler);
    }

    /**
     * A step that checks the population with one check named {@code test}.
     */
    private CheckPopulation populationStep(final CheckReaction reaction, final Predicate<Candidate> fails) {
        final ConfiguredCheck check = check("test", CheckPoint.POPULATION, reaction, fails);
        final List<ConfiguredCheck> checks = List.of(check);

        return CheckPopulation.of(checks, evaluator);
    }

    @Nested
    @DisplayName("given a population check")
    class PopulationChecks {
        private final Candidate failing = member();

        private final Candidate passing = member();

        @Test
        public void aFailedMemberIsReplacedByAnEvaluatedCandidateThatRefersToIt() {
            // given
            final CheckPopulation step = populationStep(CheckReaction.REPLACE, candidate -> candidate == failing);

            // when
            step.execute(state);

            // then
            final List<Candidate> population = state.getPopulation();
            final Candidate first = population.getFirst();
            final Candidate replacement = population.get(1);
            final TypedEObject firstReplacement = replacements.getFirst();
            final TypedEObject input = replacement.input();
            final boolean isEvaluated = replacement.isEvaluated();
            final int age = replacement.age();
            final Lineage expectedLineage = Lineage.replacement(failing)
                                                   .withProperty("reason", "test: failed");
            final Lineage lineage = replacement.lineage();
            Assertions.assertSame(passing, first);
            Assertions.assertSame(firstReplacement, input);
            Assertions.assertTrue(isEvaluated);
            Assertions.assertEquals(0, age);
            Assertions.assertEquals(expectedLineage, lineage);
        }

        @Test
        public void aMemberStaysIfTheBudgetDoesNotCoverItsReplacement() {
            // given
            budget = 0;
            final CheckPopulation step = populationStep(CheckReaction.REPLACE, candidate -> candidate == failing);

            // when
            final Executable execution = () -> step.execute(state);

            // then
            Assertions.assertThrows(EvaluationBudgetExhaustedException.class, execution);

            final List<Candidate> expected = List.of(passing, failing);
            final List<Candidate> population = state.getPopulation();
            Assertions.assertEquals(expected, population);
        }

        @Test
        public void aMemberThatIsNewInTheIterationIsReplacedWithoutPredecessor() {
            // given: the failing member is not carried over, so it is not recorded
            final Candidate parent = member();
            final TypedEObject offspringInput = Mockito.mock(TypedEObject.class);
            final Evaluation offspringEvaluation = evaluation();
            final Lineage offspringLineage = Lineage.mutation(parent);
            final Candidate offspring = Candidate.evaluated(offspringInput, offspringEvaluation, offspringLineage);
            final List<Candidate> population = List.of(passing, offspring);
            state.setPopulation(population);
            final CheckPopulation step = populationStep(CheckReaction.REPLACE, candidate -> candidate == offspring);

            // when
            step.execute(state);

            // then
            final Candidate replacement = state.getPopulation().get(1);
            final Lineage lineage = replacement.lineage();
            final Object reason = replacement.properties().get("reason");
            final boolean isEvaluated = replacement.isEvaluated();
            Assertions.assertEquals(Lineage.NONE, lineage);
            Assertions.assertEquals("test: failed", reason);
            Assertions.assertTrue(isEvaluated);
        }

        @Test
        public void aReplacementThatFailsALaterCheckIsReplacedAgainAndRefersToTheMember() {
            // given: the second check fails everything that is not passing
            final ConfiguredCheck first = check("first", CheckPoint.POPULATION, CheckReaction.REPLACE,
                                                candidate -> candidate == failing);
            final ConfiguredCheck second = check("second", CheckPoint.POPULATION, CheckReaction.REPLACE,
                                                 candidate -> candidate != passing);
            final List<ConfiguredCheck> checks = List.of(first, second);
            final CheckPopulation step = CheckPopulation.of(checks, evaluator);

            // when
            step.execute(state);

            // then: every check has its own source
            final Candidate replacement = state.getPopulation().get(1);
            final TypedEObject firstReplacement = replacements.getFirst();
            final TypedEObject input = replacement.input();
            final Lineage expectedLineage = Lineage.replacement(failing)
                                                   .withProperty("reason", "second: failed");
            final Lineage lineage = replacement.lineage();
            final String description = step.description();
            Assertions.assertSame(firstReplacement, input);
            Assertions.assertEquals(expectedLineage, lineage);
            Assertions.assertEquals("first (replace): 1 of 2 candidates failed, "
                                    + "second (replace): 1 of 2 candidates failed",
                                    description);
        }

        @Test
        public void aWarningKeepsThePopulation() {
            // given
            final CheckPopulation step = populationStep(CheckReaction.WARN, candidate -> candidate == failing);

            // when
            step.execute(state);

            // then
            final List<Candidate> expected = List.of(passing, failing);
            final List<Candidate> population = state.getPopulation();
            final String description = step.description();
            final String kind = step.kind();
            final List<TypedEObject> noInputs = List.of();
            Assertions.assertEquals(expected, population);
            Assertions.assertEquals("test (warn): 1 of 2 candidates failed", description);
            Assertions.assertEquals("Check", kind);
            Mockito.verify(evaluator).evaluateAll(noInputs);
        }

        @BeforeEach
        public void population() {
            final List<Candidate> population = List.of(passing, failing);
            state.setPopulation(population);
        }

        @Test
        public void replacementsContinueTheStreamOfTheSource() {
            // given
            final CheckPopulation step = populationStep(CheckReaction.REPLACE, candidate -> candidate == failing);
            step.execute(state);
            final List<Candidate> population = List.of(passing, failing);
            state.setPopulation(population);

            // when
            step.execute(state);

            // then
            final TypedEObject secondReplacement = replacements.get(1);
            final TypedEObject input = state.getPopulation()
                                            .get(1)
                                            .input();
            Assertions.assertSame(secondReplacement, input);
            Mockito.verify(provider, Mockito.times(1)).create();
        }
    }

    @Nested
    @DisplayName("given a check of new candidates")
    class NewCandidateChecks {
        private final Candidate failing = new Candidate(Mockito.mock(TypedEObject.class), Lineage.NONE);

        private final Candidate passing = new Candidate(Mockito.mock(TypedEObject.class), Lineage.NONE);

        @Test
        public void aFailedCandidateIsReplacedByAnUnevaluatedOneWithTheReason() {
            // given
            final CheckNewCandidates step = newCandidatesStep(CheckReaction.REPLACE, candidate -> candidate == failing);

            // when
            step.execute(state);

            // then
            final List<Candidate> candidates = state.getCandidates();
            final Candidate first = candidates.getFirst();
            final Candidate replacement = candidates.get(1);
            final TypedEObject firstReplacement = replacements.getFirst();
            final TypedEObject input = replacement.input();
            final boolean isEvaluated = replacement.isEvaluated();
            final Lineage lineage = replacement.lineage();
            final Object reason = replacement.properties().get("reason");
            Assertions.assertSame(passing, first);
            Assertions.assertSame(firstReplacement, input);
            Assertions.assertFalse(isEvaluated);
            Assertions.assertEquals(Lineage.NONE, lineage);
            Assertions.assertEquals("test: failed", reason);
            Mockito.verifyNoInteractions(evaluator);
        }

        @Test
        public void afterTheLastAttemptTheCandidateIsKept() {
            // given: every candidate fails
            final CountingResampler resampler = new CountingResampler();
            final CheckNewCandidates step = newCandidatesStep(CheckReaction.RESAMPLE, candidate -> true, resampler);

            // when
            step.execute(state);

            // then: 3 attempts per candidate, the last one is kept
            final int numberOfResamples = resampler.created.size();
            final TypedEObject lastCreatedInput = resampler.created.get(5).input();
            final Candidate kept = state.getCandidates().get(1);
            final TypedEObject keptInput = kept.input();
            final Object attempts = kept.lineage().properties().get("attempts");
            Assertions.assertEquals(6, numberOfResamples);
            Assertions.assertSame(lastCreatedInput, keptInput);
            Assertions.assertEquals(4L, attempts);
        }

        @Test
        public void aResampledCandidateCountsItsAttempts() {
            // given: the original and the first resampled candidate fail
            final CountingResampler resampler = new CountingResampler();
            final CheckNewCandidates step = newCandidatesStep(CheckReaction.RESAMPLE,
                                                              candidate -> candidate == failing
                                                                           || resampler.isFirstCreated(candidate),
                                                              resampler);

            // when
            step.execute(state);

            // then: two resamples, so three attempts
            final List<Candidate> candidates = state.getCandidates();
            final Candidate resampled = candidates.get(1);
            final int numberOfResamples = resampler.created.size();
            final TypedEObject secondCreatedInput = resampler.created.get(1).input();
            final TypedEObject resampledInput = resampled.input();
            final Object attempts = resampled.lineage().properties().get("attempts");
            final Candidate first = candidates.getFirst();
            Assertions.assertEquals(2, numberOfResamples);
            Assertions.assertSame(secondCreatedInput, resampledInput);
            Assertions.assertEquals(3L, attempts);
            Assertions.assertSame(passing, first);
        }

        @Test
        public void aStepWithAnotherResamplerSharesTheReplacementSource() {
            // given: the initial candidates and the children are checked by two steps
            final CheckNewCandidates children = newCandidatesStep(CheckReaction.REPLACE,
                                                                  candidate -> candidate == failing);
            final CheckNewCandidates initial = children.withResampler((searchState, index) -> failing);

            // when
            initial.execute(state);
            final TypedEObject first = state.getCandidates().get(1).input();
            final List<Candidate> candidates = List.of(passing, failing);
            state.setCandidates(candidates);
            children.execute(state);
            final TypedEObject second = state.getCandidates().get(1).input();

            // then: one stream for both steps
            final TypedEObject firstReplacement = replacements.get(0);
            final TypedEObject secondReplacement = replacements.get(1);
            Assertions.assertSame(firstReplacement, first);
            Assertions.assertSame(secondReplacement, second);
            Mockito.verify(provider, Mockito.times(1)).create();
        }

        @Test
        public void aStepWithoutResamplerRejectsResampling() {
            // given
            final CheckNewCandidates step = newCandidatesStep(CheckReaction.RESAMPLE,
                                                              candidate -> candidate == failing);

            // when
            final Executable execution = () -> step.execute(state);

            // then
            Assertions.assertThrows(IllegalStateException.class, execution);
        }

        @Test
        public void aWarningKeepsTheCandidates() {
            // given
            final CheckNewCandidates step = newCandidatesStep(CheckReaction.WARN, candidate -> candidate == failing);

            // when
            step.execute(state);

            // then
            final List<Candidate> expected = List.of(passing, failing);
            final List<Candidate> candidates = state.getCandidates();
            final String description = step.description();
            Assertions.assertEquals(expected, candidates);
            Assertions.assertEquals("test (warn): 1 of 2 candidates failed", description);
        }

        @BeforeEach
        public void candidates() {
            final List<Candidate> candidates = List.of(passing, failing);
            state.setCandidates(candidates);
        }

        /**
         * Gives new mutations of a member and records them in the order of their creation.
         */
        private final class CountingResampler implements Resampler {
            private final List<Candidate> created = new ArrayList<>();

            /**
             * @return Whether the candidate is the first one this resampler created.
             */
            private boolean isFirstCreated(final Candidate candidate) {
                return !created.isEmpty() && candidate == created.getFirst();
            }

            @Override
            public Candidate resample(final SearchState state, final int index) {
                final TypedEObject input = Mockito.mock(TypedEObject.class);
                final Candidate predecessor = member();
                final Lineage lineage = Lineage.mutation(predecessor);
                final Candidate candidate = new Candidate(input, lineage);
                created.add(candidate);

                return candidate;
            }
        }
    }

    @Nested
    @DisplayName("given a resampling check that every candidate fails for its own reason")
    class FailingResampling {
        private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

        private final CandidateCheck check = Mockito.mock(CandidateCheck.class);

        private Level levelBefore;

        private final Logger logger = (Logger) LoggerFactory.getLogger(CheckStep.class);

        private Candidate candidate(final String name) {
            final TypedEObject input = Mockito.mock(TypedEObject.class, name);

            return new Candidate(input, Lineage.NONE);
        }

        private Optional<String> reasonOf(final InvocationOnMock invocation) {
            final Candidate candidate = invocation.getArgument(0);

            return Optional.of("violated by " + candidate.input());
        }

        @BeforeEach
        public void recordWarnings() {
            levelBefore = logger.getLevel();
            logger.setLevel(Level.WARN);
            appender.start();
            logger.addAppender(appender);
        }

        @BeforeEach
        public void setUpCheck() {
            Mockito.when(check.maximumAttempts()).thenReturn(1);
            Mockito.when(check.name()).thenReturn("test");
            Mockito.when(check.reaction()).thenReturn(CheckReaction.RESAMPLE);
            Mockito.when(check.test(Mockito.any())).thenAnswer(this::reasonOf);
        }

        @AfterEach
        public void stopRecording() {
            logger.detachAppender(appender);
            logger.setLevel(levelBefore);
        }

        @Test
        public void theWarningStatesTheReasonOfTheKeptCandidate() {
            // given
            final Candidate first = candidate("first");
            final Candidate second = candidate("second");
            final List<Candidate> candidates = List.of(first);
            state.setCandidates(candidates);
            final ConfiguredCheck configured = ConfiguredCheck.withoutSource(check);
            final List<ConfiguredCheck> checks = List.of(configured);
            final CheckNewCandidates step = CheckNewCandidates.of(checks, (searchState, index) -> second);

            // when
            step.execute(state);

            // then
            final List<String> expected = List.of("Iteration 0: the candidate second still fails the check test: "
                                                  + "violated by second after 2 attempts, keeping it.");
            final List<String> warnings = appender.list.stream()
                                                       .map(ILoggingEvent::getFormattedMessage)
                                                       .toList();
            Assertions.assertEquals(expected, warnings);
        }
    }

    @Nested
    @DisplayName("given a repairing check of new candidates")
    class RepairingChecks {
        private final Candidate parent = member();

        private final Candidate failing = new Candidate(Mockito.mock(TypedEObject.class),
                                                        Lineage.mutation(parent)
                                                               .withProperty("operators", "gaussian"));

        private final Candidate passing = new Candidate(Mockito.mock(TypedEObject.class), Lineage.mutation(parent));

        /**
         * The results of the repair attempts, in order.
         */
        private final List<TypedEObject> repaired = new ArrayList<>();

        @Test
        public void aRepairedCandidateKeepsTheLineageOfTheFailedOneWithRepairAndAttempts() {
            // given: the first repair result still fails
            final CheckNewCandidates step = stepWithoutSource(1, CheckReaction.WARN);

            // when
            step.execute(state);

            // then
            final List<Candidate> candidates = state.getCandidates();
            final Candidate first = candidates.getFirst();
            final Candidate result = candidates.get(1);
            final TypedEObject secondRepair = repaired.get(1);
            final TypedEObject input = result.input();
            final Lineage expectedLineage = Lineage.mutation(parent)
                                                   .withProperty("operators", "gaussian")
                                                   .withProperty("repair", "test-repair")
                                                   .withProperty("attempts", 2L);
            final Lineage lineage = result.lineage();
            final boolean isEvaluated = result.isEvaluated();
            final String description = step.description();
            Assertions.assertSame(passing, first);
            Assertions.assertSame(secondRepair, input);
            Assertions.assertEquals(expectedLineage, lineage);
            Assertions.assertFalse(isEvaluated);
            Assertions.assertEquals("test (repair): 1 of 2 candidates failed", description);
        }

        @Test
        public void aRepairedCandidateWithoutPredecessorHasRepairAndAttemptsItself() {
            // given
            final TypedEObject failingInput = failing.input();
            final Candidate initial = new Candidate(failingInput, Lineage.NONE);
            final List<Candidate> candidates = List.of(initial);
            state.setCandidates(candidates);
            final CheckNewCandidates step = stepWithoutSource(0, CheckReaction.WARN);

            // when
            step.execute(state);

            // then
            final Candidate result = state.getCandidates().getFirst();
            final Lineage lineage = result.lineage();
            final Map<String, Object> properties = result.properties();
            final Object repair = properties.get("repair");
            final Object attempts = properties.get("attempts");
            Assertions.assertEquals(Lineage.NONE, lineage);
            Assertions.assertEquals("test-repair", repair);
            Assertions.assertEquals(1L, attempts);
        }

        @Test
        public void aReplacingFallbackNeedsASource() {
            // given
            final RepairingCheck check = check(0, CheckReaction.REPLACE);

            // when
            final Executable configuration = () -> ConfiguredCheck.withoutSource(check);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, configuration);
        }

        @Test
        public void aResamplingFallbackNeedsAnAlgorithmThatCanResample() {
            // given
            final RepairingCheck check = check(0, CheckReaction.RESAMPLE);
            final List<CandidateCheck> checks = List.of(check);
            final Set<CheckPoint> points = Set.of(CheckPoint.NEW_CANDIDATES);

            // when
            final Executable withoutResampling = () -> CandidateCheckProducer.validate(checks, points, false,
                                                                                         "algorithm");
            final Executable withResampling = () -> CandidateCheckProducer.validate(checks, points, true, "algorithm");

            // then
            Assertions.assertThrows(InitializationException.class, withoutResampling);
            Assertions.assertDoesNotThrow(withResampling);
        }

        @BeforeEach
        public void candidates() {
            final List<Candidate> candidates = List.of(passing, failing);
            state.setCandidates(candidates);
        }

        /**
         * @param failedAttempts The number of repair results that still fail.
         */
        private RepairingCheck check(final int failedAttempts, final CheckReaction fallback) {
            final Repair repair = new Repair("test-repair", this::repair, fallback);

            return new RepairingCheck(candidate -> fails(candidate, failedAttempts), repair);
        }

        /**
         * @return Whether the candidate is the failing one or one of the first {@code failedAttempts} repair results.
         */
        private boolean fails(final Candidate candidate, final int failedAttempts) {
            final TypedEObject input = candidate.input();
            final TypedEObject failingInput = failing.input();
            final int attempt = repaired.indexOf(input);

            return input == failingInput || attempt >= 0 && attempt < failedAttempts;
        }

        /**
         * A repair attempt: a new input that is recorded in {@link #repaired}.
         */
        private TypedEObject repair(final TypedEObject input) {
            final TypedEObject result = Mockito.mock(TypedEObject.class);
            repaired.add(result);

            return result;
        }

        /**
         * A step with the repairing check, without replacement source.
         */
        private CheckNewCandidates stepWithoutSource(final int failedAttempts, final CheckReaction fallback) {
            final RepairingCheck check = check(failedAttempts, fallback);
            final ConfiguredCheck configured = ConfiguredCheck.withoutSource(check);
            final List<ConfiguredCheck> checks = List.of(configured);

            return CheckNewCandidates.of(checks);
        }

        @Test
        public void theFallbackReplaceTakesACandidateFromTheSource() {
            // given
            final RepairingCheck check = check(3, CheckReaction.REPLACE);
            final ConfiguredCheck configured = new ConfiguredCheck(check, () -> new ReplacementSource(provider));
            final List<ConfiguredCheck> checks = List.of(configured);
            final CheckNewCandidates step = CheckNewCandidates.of(checks);

            // when
            step.execute(state);

            // then
            final Candidate replacement = state.getCandidates().get(1);
            final TypedEObject firstReplacement = replacements.getFirst();
            final TypedEObject input = replacement.input();
            final Object reason = replacement.properties().get("reason");
            Assertions.assertSame(firstReplacement, input);
            Assertions.assertEquals("test: failed", reason);
        }

        @Test
        public void theFallbackResampleRedoesTheVariation() {
            // given
            final Lineage mutation = Lineage.mutation(parent);
            final Candidate resampled = new Candidate(Mockito.mock(TypedEObject.class), mutation);
            final RepairingCheck check = check(3, CheckReaction.RESAMPLE);
            final ConfiguredCheck configured = ConfiguredCheck.withoutSource(check);
            final List<ConfiguredCheck> checks = List.of(configured);
            final CheckNewCandidates step = CheckNewCandidates.of(checks, (searchState, index) -> resampled);

            // when
            step.execute(state);

            // then
            final Candidate result = state.getCandidates().get(1);
            final TypedEObject resampledInput = resampled.input();
            final TypedEObject input = result.input();
            final Object attempts = result.lineage().properties().get("attempts");
            Assertions.assertSame(resampledInput, input);
            Assertions.assertEquals(2L, attempts);
        }

        @Test
        public void theFallbackWarnKeepsTheUnrepairedCandidate() {
            // given: every repair result fails
            final CheckNewCandidates step = stepWithoutSource(3, CheckReaction.WARN);

            // when
            step.execute(state);

            // then
            final int numberOfRepairs = repaired.size();
            final Candidate kept = state.getCandidates().get(1);
            Assertions.assertEquals(3, numberOfRepairs);
            Assertions.assertSame(failing, kept);
        }

        @Test
        public void theRepairCannotFallBackToRepair() {
            // when
            final Executable creation = () -> new Repair("test-repair", input -> input, CheckReaction.REPAIR);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }
    }

    @Nested
    @DisplayName("given the checks of an algorithm")
    class Validation {
        @Test
        public void aCheckPointThatTheAlgorithmDoesNotOfferIsRejected() {
            // given
            final TestCheck check = new TestCheck("test", CheckPoint.NEW_CANDIDATES, CheckReaction.WARN,
                                                  candidate -> false);
            final List<CandidateCheck> checks = List.of(check);
            final Set<CheckPoint> points = Set.of(CheckPoint.POPULATION);

            // when
            final Executable validation = () -> CandidateCheckProducer.validate(checks, points, false, "algorithm");

            // then
            Assertions.assertThrows(InitializationException.class, validation);
        }

        @Test
        public void anUnsupportedReactionIsRejected() {
            // given
            final TestCheck check = new TestCheck("test", CheckPoint.POPULATION, CheckReaction.REPAIR,
                                                  candidate -> false);
            final List<CandidateCheck> checks = List.of(check);
            final Set<CheckPoint> points = Set.of(CheckPoint.POPULATION);

            // when
            final Executable validation = () -> CandidateCheckProducer.validate(checks, points, false, "algorithm");

            // then
            Assertions.assertThrows(InitializationException.class, validation);
        }

        @Test
        public void aReplacingCheckNeedsASource() {
            // given
            final TestCheck check = new TestCheck("test", CheckPoint.POPULATION, CheckReaction.REPLACE,
                                                  candidate -> false);

            // when
            final Executable configuration = () -> ConfiguredCheck.withoutSource(check);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, configuration);
        }

        @Test
        public void resamplingNeedsACheckOfNewCandidatesAndAnAlgorithmThatCanResample() {
            // given
            final TestCheck populationCheck = new TestCheck("test", CheckPoint.POPULATION, CheckReaction.RESAMPLE,
                                                            candidate -> false);
            final TestCheck newCandidatesCheck = new TestCheck("test", CheckPoint.NEW_CANDIDATES,
                                                               CheckReaction.RESAMPLE, candidate -> false);
            final List<CandidateCheck> population = List.of(populationCheck);
            final List<CandidateCheck> newCandidates = List.of(newCandidatesCheck);
            final Set<CheckPoint> both = Set.of(CheckPoint.POPULATION, CheckPoint.NEW_CANDIDATES);

            // when
            final Executable atPopulation = () -> CandidateCheckProducer.validate(population, both, true, "algorithm");
            final Executable withoutResampling = () -> CandidateCheckProducer.validate(newCandidates, both, false,
                                                                                         "algorithm");
            final Executable withResampling = () -> CandidateCheckProducer.validate(newCandidates, both, true,
                                                                                      "algorithm");

            // then
            Assertions.assertThrows(InitializationException.class, atPopulation);
            Assertions.assertThrows(InitializationException.class, withoutResampling);
            Assertions.assertDoesNotThrow(withResampling);
        }

        @Test
        public void supportedReactionsAtOfferedCheckPointsAreAccepted() {
            // given
            final TestCheck check = new TestCheck("test", CheckPoint.POPULATION, CheckReaction.REPLACE,
                                                  candidate -> false);
            final List<CandidateCheck> checks = List.of(check);
            final Set<CheckPoint> points = Set.of(CheckPoint.POPULATION);

            // when
            final Executable validation = () -> CandidateCheckProducer.validate(checks, points, false, "algorithm");

            // then
            Assertions.assertDoesNotThrow(validation);
        }

        @Test
        public void theReactionRepairNeedsARepairStrategy() {
            // given
            final CandidateCheck check = new CandidateCheck() {
                @Override
                public CheckPoint checkPoint() {
                    return CheckPoint.NEW_CANDIDATES;
                }

                @Override
                public int maximumAttempts() {
                    return 3;
                }

                @Override
                public String name() {
                    return "test";
                }

                @Override
                public CheckReaction reaction() {
                    return CheckReaction.REPAIR;
                }

                @Override
                public EObject replacementSource() {
                    return null;
                }

                @Override
                public Set<CheckReaction> supportedReactions() {
                    return EnumSet.allOf(CheckReaction.class);
                }

                @Override
                public Optional<String> test(final Candidate candidate) {
                    return Optional.empty();
                }
            };
            final List<CandidateCheck> checks = List.of(check);
            final Set<CheckPoint> points = Set.of(CheckPoint.NEW_CANDIDATES);

            // when
            final Executable validation = () -> CandidateCheckProducer.validate(checks, points, true, "algorithm");

            // then
            Assertions.assertThrows(InitializationException.class, validation);
        }

        @Test
        public void theReactionsAreReadFromTheirLiterals() {
            // when
            final List<CheckReaction> reactions = Stream.of("warn", "replace", "resample", "repair")
                                                        .map(CheckReaction::of)
                                                        .toList();
            final Executable unknownLiteral = () -> CheckReaction.of("ignore");

            // then
            final List<CheckReaction> expected = List.of(CheckReaction.WARN, CheckReaction.REPLACE,
                                                         CheckReaction.RESAMPLE, CheckReaction.REPAIR);
            Assertions.assertEquals(expected, reactions);
            Assertions.assertThrows(IllegalArgumentException.class, unknownLiteral);
        }
    }

    /**
     * A check that fails the candidates of a predicate with the reason "failed". It supports
     *   {@code warn}, {@code replace} and {@code resample} with at most 3 attempts.
     */
    private record TestCheck(String name, CheckPoint checkPoint, CheckReaction reaction, Predicate<Candidate> fails)
            implements CandidateCheck {
        @Override
        public int maximumAttempts() {
            return 3;
        }

        @Override
        public EObject replacementSource() {
            return null;
        }

        @Override
        public Set<CheckReaction> supportedReactions() {
            return EnumSet.of(CheckReaction.WARN, CheckReaction.REPLACE, CheckReaction.RESAMPLE);
        }

        @Override
        public Optional<String> test(final Candidate candidate) {
            return fails.test(candidate) ? Optional.of("failed") : Optional.empty();
        }
    }

    /**
     * A check of new candidates with the reaction {@code repair} that fails the candidates of
     *   a predicate with the reason "failed", with at most 3 attempts.
     */
    private record RepairingCheck(Predicate<Candidate> fails, Repair repairOfCheck) implements CandidateCheck {
        @Override
        public CheckPoint checkPoint() {
            return CheckPoint.NEW_CANDIDATES;
        }

        @Override
        public int maximumAttempts() {
            return 3;
        }

        @Override
        public String name() {
            return "test";
        }

        @Override
        public CheckReaction reaction() {
            return CheckReaction.REPAIR;
        }

        @Override
        public Optional<Repair> repair() {
            return Optional.of(repairOfCheck);
        }

        @Override
        public EObject replacementSource() {
            return null;
        }

        @Override
        public Set<CheckReaction> supportedReactions() {
            return EnumSet.allOf(CheckReaction.class);
        }

        @Override
        public Optional<String> test(final Candidate candidate) {
            return fails.test(candidate) ? Optional.of("failed") : Optional.empty();
        }
    }
}
