package de.evoal.optimisation.api.checks;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.DoubleUnaryOperator;
import java.util.function.Predicate;
import java.util.stream.Stream;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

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

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;

import de.evoal.optimisation.api.constraints.Constraint;
import de.evoal.optimisation.api.constraints.ConstraintEvaluation;
import de.evoal.optimisation.api.constraints.ConstraintKind;
import de.evoal.optimisation.api.constraints.ConstraintMeasure;
import de.evoal.optimisation.api.constraints.Constraints;
import de.evoal.optimisation.api.constraints.PartialViolationRecord;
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
import de.evoal.optimisation.api.steps.SampleCandidates;
import de.evoal.optimisation.api.steps.SearchState;
import de.evoal.optimisation.main.checks.ConstraintCheck;
import de.evoal.optimisation.main.checks.DuplicateCheck;
import de.evoal.optimisation.main.constraints.ExactMeasure;

/**
 * The check steps of the search ({@link CheckPopulation}, {@link CheckNewCandidates}): the reactions warn,
 *   replace, resample and repair with their fallbacks, several checks in their order, the
 *   {@code 'duplicate-check'}, and the validation of the checks of an algorithm.
 */
public class CheckStepsTest {
    private static final EAttribute NUMBER = EcoreFactory.eINSTANCE.createEAttribute();

    /**
     * A search space with the number {@link #NUMBER}.
     */
    private static final Space NUMBERS = numbers();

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

    /**
     * @return The numbers of the candidates after the step.
     */
    private List<Double> execute(final CheckNewCandidates step) {
        step.execute(state);

        return state.getCandidates()
                    .stream()
                    .map(CheckStepsTest::valueOf)
                    .toList();
    }

    /**
     * @return An input of {@link #NUMBERS}.
     */
    private static TypedEObject input(final double value) {
        final TypedEObject input = NUMBERS.newEObject();
        input.eSet(NUMBER, value);

        return input;
    }

    private static Candidate member() {
        final TypedEObject input = Mockito.mock(TypedEObject.class);
        final Evaluation evaluation = evaluation();
        final Candidate evaluated = Candidate.evaluated(input, evaluation, Lineage.NONE);

        return evaluated.survivor();
    }

    /**
     * @return An evaluated candidate with the number, carried over from the previous iteration.
     */
    private static Candidate member(final double value) {
        final TypedEObject input = input(value);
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
     * @return A new candidate with the number, without predecessor.
     */
    private static Candidate newCandidate(final double value) {
        final TypedEObject input = input(value);

        return new Candidate(input, Lineage.NONE);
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

    private static Space numbers() {
        NUMBER.setName("number");
        NUMBER.setEType(EcorePackage.Literals.EDOUBLE);
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.getEStructuralFeatures().add(NUMBER);
        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    /**
     * A step that checks the population with one check named {@code test}.
     */
    private CheckPopulation populationStep(final CheckReaction reaction, final Predicate<Candidate> fails) {
        final ConfiguredCheck check = check("test", CheckPoint.POPULATION, reaction, fails);
        final List<ConfiguredCheck> checks = List.of(check);

        return CheckPopulation.of(checks, evaluator);
    }

    /**
     * Sets the new candidates with the numbers.
     */
    private void setCandidates(final double... values) {
        final List<Candidate> candidates = Arrays.stream(values)
                                                 .mapToObj(CheckStepsTest::newCandidate)
                                                 .toList();
        state.setCandidates(candidates);
    }

    /**
     * Sets a population of evaluated members with the numbers.
     */
    private void setPopulation(final double... values) {
        final List<Candidate> population = Arrays.stream(values)
                                                 .mapToObj(value -> member(value))
                                                 .toList();
        state.setPopulation(population);
    }

    /**
     * A step with the checks, none of which replaces.
     */
    private static CheckNewCandidates stepOf(final Resampler resampler, final CandidateCheck... checks) {
        final List<ConfiguredCheck> configured = Arrays.stream(checks)
                                                       .map(ConfiguredCheck::withoutSource)
                                                       .toList();

        return CheckNewCandidates.of(configured, resampler);
    }

    private static double valueOf(final Candidate candidate) {
        return (Double) candidate.input().eGet(NUMBER);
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
            Mockito.when(check.test(Mockito.any(), Mockito.anyList())).thenCallRealMethod();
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
            final List<String> warnings = warnings();
            Assertions.assertEquals(expected, warnings);
        }

        @Test
        public void theWarningStatesTheReasonOfTheFailedCandidateIfEveryAttemptFailsAnEarlierCheck() {
            // given
            final Candidate first = candidate("first");
            final Candidate second = candidate("second");
            final List<Candidate> candidates = List.of(first);
            state.setCandidates(candidates);
            final TestCheck earlier = new TestCheck("earlier", CheckPoint.NEW_CANDIDATES, CheckReaction.RESAMPLE,
                                                    candidate -> candidate == second);
            final CheckNewCandidates step = stepOf((searchState, index) -> second, earlier, check);

            // when
            step.execute(state);

            // then
            final List<String> expected = List.of("Iteration 0: the candidate first still fails the check test: "
                                                  + "violated by first after 2 attempts, keeping it.");
            final List<String> warnings = warnings();
            Assertions.assertEquals(expected, warnings);
        }

        private List<String> warnings() {
            return appender.list.stream()
                                .map(ILoggingEvent::getFormattedMessage)
                                .toList();
        }
    }

    @Nested
    @DisplayName("given a 'duplicate-check' of new candidates")
    class Duplicates {
        private final DuplicateCheck resampling = new DuplicateCheck(CheckReaction.RESAMPLE, 3);

        @Test
        public void aDuplicateIsReplaced() {
            // given
            final TypedEObject replacement = input(7.0);
            Mockito.when(provider.create()).thenAnswer(invocation -> Stream.of(replacement));
            setPopulation(1.0);
            setCandidates(1.0);
            final DuplicateCheck check = new DuplicateCheck(CheckReaction.REPLACE, 3);
            final ConfiguredCheck configured = new ConfiguredCheck(check, () -> new ReplacementSource(provider));
            final List<ConfiguredCheck> checks = List.of(configured);
            final CheckNewCandidates step = CheckNewCandidates.of(checks);

            // when
            final List<Double> values = execute(step);

            // then
            final List<Double> expected = List.of(7.0);
            final Object reason = state.getCandidates().getFirst().properties().get("reason");
            Assertions.assertEquals(expected, values);
            Assertions.assertEquals("duplicate-check: another candidate has the same values", reason);
        }

        @Test
        public void aDuplicateOfAMemberIsCreatedAgain() {
            // given
            setPopulation(1.0, 2.0);
            setCandidates(5.0, 2.0);
            final NumberResampler resampler = new NumberResampler(1.0, 3.0);
            final CheckNewCandidates step = stepOf(resampler, resampling);

            // when
            final List<Double> values = execute(step);

            // then
            final List<Double> expected = List.of(5.0, 3.0);
            final Object attempts = state.getCandidates().get(1).lineage().properties().get("attempts");
            final String description = step.description();
            Assertions.assertEquals(expected, values);
            Assertions.assertEquals(3L, attempts);
            Assertions.assertEquals("duplicate-check (resample): 1 of 2 candidates failed", description);
        }

        @Test
        public void anUnchangedCopyOfAParentFailsAndKeepsItsEvaluationIfNoAttemptPassesTheEarlierCheck() {
            // given
            final Candidate parent = member(1.0);
            final List<Candidate> population = List.of(parent);
            state.setPopulation(population);
            final Candidate copy = parent.copy();
            final List<Candidate> candidates = List.of(copy);
            state.setCandidates(candidates);
            final NumberResampler resampler = new NumberResampler(20.0, 20.0, 20.0);
            final TestCheck earlier = new TestCheck("earlier", CheckPoint.NEW_CANDIDATES, CheckReaction.RESAMPLE,
                                                    candidate -> valueOf(candidate) > 10.0);
            final CheckNewCandidates step = stepOf(resampler, earlier, resampling);

            // when
            step.execute(state);

            // then
            final Candidate kept = state.getCandidates().getFirst();
            final Lineage lineage = kept.lineage();
            final Lineage expectedLineage = Lineage.identity(parent)
                                                   .withProperty("attempts", 4L);
            final Evaluation evaluation = kept.evaluation();
            final Evaluation expectedEvaluation = parent.evaluation();
            final int age = kept.age();
            Assertions.assertEquals(expectedLineage, lineage);
            Assertions.assertSame(expectedEvaluation, evaluation);
            Assertions.assertEquals(1, age);
        }

        @Test
        public void aResampledCandidateOfALaterCheckDiffersFromTheCandidatesBehindItInTheList() {
            // given: the second check fails the first candidate, and the first attempt equals the second one
            setCandidates(3.0, 4.0);
            final NumberResampler resampler = new NumberResampler(4.0, 5.0);
            final TestCheck later = new TestCheck("later", CheckPoint.NEW_CANDIDATES, CheckReaction.RESAMPLE,
                                                  candidate -> valueOf(candidate) == 3.0);
            final CheckNewCandidates step = stepOf(resampler, resampling, later);

            // when
            final List<Double> values = execute(step);

            // then
            final List<Double> expected = List.of(5.0, 4.0);
            final Object attempts = state.getCandidates().getFirst().lineage().properties().get("attempts");
            Assertions.assertEquals(expected, values);
            Assertions.assertEquals(3L, attempts);
        }

        @Test
        public void fewerGivenCandidatesThanThePopulationNeedsStayDuplicates() {
            // given: two given candidates that repeat, for a population of three
            final TypedEObject firstInput = input(1.0);
            final TypedEObject secondInput = input(2.0);
            final List<TypedEObject> given = List.of(firstInput, secondInput);
            Mockito.when(provider.create())
                   .thenAnswer(invocation -> Stream.iterate(0, i -> (i + 1) % 2)
                                                   .map(given::get));
            final SampleCandidates sample = new SampleCandidates(provider, 3);
            sample.execute(state);
            final CheckNewCandidates step = stepOf(sample, resampling);

            // when: the attempts give 2, 1 and 2
            final List<Double> values = execute(step);

            // then
            final List<Double> expected = List.of(1.0, 2.0, 2.0);
            final Object attempts = state.getCandidates().get(2).properties().get("attempts");
            Assertions.assertEquals(expected, values);
            Assertions.assertEquals(4L, attempts);
        }

        @Test
        public void ofEqualInitialCandidatesTheFirstOneStays() {
            // given: no population yet
            setCandidates(1.0, 1.0, 1.0);
            final Candidate first = state.getCandidates().getFirst();
            final NumberResampler resampler = new NumberResampler(2.0, 2.0, 3.0);
            final CheckNewCandidates step = stepOf(resampler, resampling);

            // when
            final List<Double> values = execute(step);

            // then
            final List<Double> expected = List.of(1.0, 2.0, 3.0);
            final Candidate firstAfterTheStep = state.getCandidates().getFirst();
            Assertions.assertEquals(expected, values);
            Assertions.assertSame(first, firstAfterTheStep);
        }

        @Test
        public void theLastAttemptIsKeptIfEveryAttemptIsADuplicate() {
            // given
            setPopulation(1.0, 2.0);
            setCandidates(1.0);
            final NumberResampler resampler = new NumberResampler(1.0, 1.0, 2.0);
            final CheckNewCandidates step = stepOf(resampler, resampling);

            // when
            final List<Double> values = execute(step);

            // then
            final List<Double> expected = List.of(2.0);
            final Object attempts = state.getCandidates().getFirst().lineage().properties().get("attempts");
            Assertions.assertEquals(expected, values);
            Assertions.assertEquals(4L, attempts);
        }

        @Test
        public void warnKeepsTheDuplicates() {
            // given
            setCandidates(1.0, 1.0, 1.0);
            final List<Candidate> candidates = state.getCandidates();
            final DuplicateCheck warning = new DuplicateCheck(CheckReaction.WARN, 3);
            final CheckNewCandidates step = stepOf(null, warning);

            // when
            step.execute(state);

            // then
            final List<Candidate> kept = state.getCandidates();
            final String description = step.description();
            Assertions.assertEquals(candidates, kept);
            Assertions.assertEquals("duplicate-check (warn): 2 of 3 candidates failed", description);
        }
    }

    @Nested
    @DisplayName("given a check that compares candidates")
    class ComparingChecks {
        /**
         * The numbers that the tested candidates were compared with, in the order of the tests.
         */
        private final List<List<Double>> compared = new ArrayList<>();

        private final CandidateCheck comparing = Mockito.mock(CandidateCheck.class);

        @Test
        public void aCandidateThatALaterCheckCreatesAgainIsComparedWithAllOthers() {
            // given
            setPopulation(1.0);
            setCandidates(5.0, 6.0, 7.0);
            final NumberResampler resampler = new NumberResampler(8.0);
            final TestCheck later = new TestCheck("later", CheckPoint.NEW_CANDIDATES, CheckReaction.RESAMPLE,
                                                  candidate -> valueOf(candidate) == 6.0);
            final CheckNewCandidates step = stepOf(resampler, comparing, later);

            // when
            step.execute(state);

            // then: three tests of the first pass, then the one of the new candidate
            final List<Double> comparedWithTheNewCandidate = compared.getLast();
            final List<Double> expected = List.of(1.0, 5.0, 7.0);
            final int numberOfTests = compared.size();
            Assertions.assertEquals(4, numberOfTests);
            Assertions.assertEquals(expected, comparedWithTheNewCandidate);
        }

        @Test
        public void aMemberIsComparedWithTheMembersBeforeIt() {
            // given
            setPopulation(1.0, 2.0, 3.0);
            final ConfiguredCheck configured = ConfiguredCheck.withoutSource(comparing);
            final List<ConfiguredCheck> checks = List.of(configured);
            final CheckPopulation step = CheckPopulation.of(checks, evaluator);

            // when
            step.execute(state);

            // then
            final List<Double> othersOfTheFirst = List.of();
            final List<Double> othersOfTheSecond = List.of(1.0);
            final List<Double> othersOfTheThird = List.of(1.0, 2.0);
            final List<List<Double>> expected = List.of(othersOfTheFirst, othersOfTheSecond, othersOfTheThird);
            Assertions.assertEquals(expected, compared);
        }

        @Test
        public void aNewCandidateIsComparedWithThePopulationAndTheCandidatesBeforeIt() {
            // given
            setPopulation(1.0, 2.0);
            setCandidates(5.0, 6.0, 7.0);
            final CheckNewCandidates step = stepOf(null, comparing);

            // when
            step.execute(state);

            // then
            final List<Double> othersOfTheFirst = List.of(1.0, 2.0);
            final List<Double> othersOfTheSecond = List.of(1.0, 2.0, 5.0);
            final List<Double> othersOfTheThird = List.of(1.0, 2.0, 5.0, 6.0);
            final List<List<Double>> expected = List.of(othersOfTheFirst, othersOfTheSecond, othersOfTheThird);
            Assertions.assertEquals(expected, compared);
        }

        /**
         * Records the numbers of the other candidates, which cannot be changed.
         */
        private Optional<String> record(final InvocationOnMock invocation) {
            final Candidate candidate = invocation.getArgument(0);
            final List<Candidate> others = invocation.getArgument(1);
            final List<Double> values = others.stream()
                                              .map(CheckStepsTest::valueOf)
                                              .toList();
            compared.add(values);

            Assertions.assertThrows(UnsupportedOperationException.class, () -> others.add(candidate));
            Assertions.assertThrows(UnsupportedOperationException.class, () -> others.remove(0));

            return Optional.empty();
        }

        @BeforeEach
        public void setUpCheck() {
            Mockito.when(comparing.name()).thenReturn("comparing");
            Mockito.when(comparing.reaction()).thenReturn(CheckReaction.RESAMPLE);
            Mockito.when(comparing.maximumAttempts()).thenReturn(3);
            Mockito.when(comparing.test(Mockito.any(), Mockito.anyList())).thenAnswer(this::record);
        }
    }

    @Nested
    @DisplayName("given a resampling check after another check")
    class SeveralChecks {
        /**
         * The last check: it fails the number 1.
         */
        private final TestCheck last = new TestCheck("last", CheckPoint.NEW_CANDIDATES, CheckReaction.RESAMPLE,
                                                     candidate -> valueOf(candidate) == 1.0);

        @Test
        public void aFailedCandidateThatIsKeptKeepsAllItsData() {
            // given: a mutated child of a recombined child, measured by an earlier check
            final Candidate parent = member(0.0);
            final Lineage lineage = Lineage.mutation(parent);
            final TypedEObject recombinedInput = input(0.5);
            final Candidate recombined = new Candidate(recombinedInput, lineage);
            final Lineage stepLineage = Lineage.mutation(recombined);
            final TypedEObject failingInput = input(1.0);
            final Candidate failing = new Candidate(failingInput, lineage, stepLineage);
            failing.setProperty("detail", "kept");
            final Constraint constraint = constraint(0.0);
            final Map<Integer, Double> degrees = Map.of(1, 0.0);
            final PartialViolationRecord measured = PartialViolationRecord.of(degrees);
            failing.addMeasuredViolations(measured);
            final List<Candidate> candidates = List.of(failing);
            state.setCandidates(candidates);
            final NumberResampler resampler = new NumberResampler(20.0, 20.0, 20.0);
            final TestCheck limit = limit(CheckReaction.RESAMPLE);
            final CheckNewCandidates step = stepOf(resampler, limit, last);

            // when
            step.execute(state);

            // then
            final Candidate kept = state.getCandidates().getFirst();
            final double value = valueOf(kept);
            final Lineage expectedLineage = lineage.withProperty("attempts", 4L);
            final Lineage lineageOfKept = kept.lineage();
            final Lineage expectedStepLineage = stepLineage.withProperty("attempts", 4L);
            final Lineage stepLineageOfKept = kept.stepLineage();
            final Map<String, Object> expectedProperties = Map.of("detail", "kept");
            final Map<String, Object> properties = kept.properties();
            final Optional<Double> expectedDegree = Optional.of(0.0);
            final Optional<Double> degree = kept.measuredViolations().degree(constraint);
            Assertions.assertEquals(1.0, value);
            Assertions.assertEquals(expectedLineage, lineageOfKept);
            Assertions.assertEquals(expectedStepLineage, stepLineageOfKept);
            Assertions.assertEquals(expectedProperties, properties);
            Assertions.assertEquals(expectedDegree, degree);
        }

        @Test
        public void anAttemptHasToPassTheEarlierCheck() {
            // given
            setCandidates(1.0);
            final NumberResampler resampler = new NumberResampler(20.0, 5.0);
            final TestCheck limit = limit(CheckReaction.RESAMPLE);
            final CheckNewCandidates step = stepOf(resampler, limit, last);

            // when
            final List<Double> values = execute(step);

            // then
            final List<Double> expected = List.of(5.0);
            final Object attempts = attemptsOfTheFirstCandidate();
            final String description = step.description();
            Assertions.assertEquals(expected, values);
            Assertions.assertEquals(3L, attempts);
            Assertions.assertEquals("limit (resample): 0 of 1 candidates failed, "
                                    + "last (resample): 1 of 1 candidates failed",
                                    description);
        }

        @Test
        public void anAttemptIsRejectedIfTheRepairOfTheEarlierCheckFails() {
            // given
            setCandidates(1.0);
            final NumberResampler resampler = new NumberResampler(20.0, 5.0);
            final RepairingCheck repairing = repairingLimit(value -> value + 1.0, CheckReaction.WARN);
            final CheckNewCandidates step = stepOf(resampler, repairing, last);

            // when
            final List<Double> values = execute(step);

            // then
            final List<Double> expected = List.of(5.0);
            final Object attempts = attemptsOfTheFirstCandidate();
            Assertions.assertEquals(expected, values);
            Assertions.assertEquals(3L, attempts);
        }

        @Test
        public void anAttemptMayFailAnEarlierCheckThatWarns() {
            // given
            setCandidates(1.0);
            final NumberResampler resampler = new NumberResampler(20.0, 5.0);
            final TestCheck limit = limit(CheckReaction.WARN);
            final CheckNewCandidates step = stepOf(resampler, limit, last);

            // when
            final List<Double> values = execute(step);

            // then
            final List<Double> expected = List.of(20.0);
            final Object attempts = attemptsOfTheFirstCandidate();
            Assertions.assertEquals(expected, values);
            Assertions.assertEquals(2L, attempts);
        }

        @Test
        public void anEarlierCheckRepairsTheAttempt() {
            // given
            setCandidates(1.0);
            final NumberResampler resampler = new NumberResampler(20.0);
            final RepairingCheck repairing = repairingLimit(value -> 10.0, CheckReaction.WARN);
            final CheckNewCandidates step = stepOf(resampler, repairing, last);

            // when
            final List<Double> values = execute(step);

            // then: the attempts count the creations, not the repairs
            final List<Double> expected = List.of(10.0);
            final Object attempts = attemptsOfTheFirstCandidate();
            final Object repair = state.getCandidates().getFirst().lineage().properties().get("repair");
            Assertions.assertEquals(expected, values);
            Assertions.assertEquals(2L, attempts);
            Assertions.assertEquals("test-repair", repair);
        }

        @Test
        public void aRepairedCandidateThatIsKeptHasTheNumberOfCreations() {
            // given: the first check repairs 20 to 1, and every attempt is rejected, since its repair fails
            final Candidate parent = member(0.0);
            final Lineage lineage = Lineage.mutation(parent);
            final TypedEObject input = input(20.0);
            final Candidate failing = new Candidate(input, lineage);
            final List<Candidate> candidates = List.of(failing);
            state.setCandidates(candidates);
            final NumberResampler resampler = new NumberResampler(30.0, 30.0, 30.0);
            final RepairingCheck repairing = repairingLimit(value -> value == 20.0 ? 1.0 : value,
                                                            CheckReaction.RESAMPLE);
            final CheckNewCandidates step = stepOf(resampler, repairing, last);

            // when
            final List<Double> values = execute(step);

            // then: one repair attempt, but four creations
            final List<Double> expected = List.of(1.0);
            final Lineage expectedLineage = lineage.withProperty("repair", "test-repair")
                                                   .withProperty("attempts", 4L);
            final Lineage lineageOfKept = state.getCandidates().getFirst().lineage();
            Assertions.assertEquals(expected, values);
            Assertions.assertEquals(expectedLineage, lineageOfKept);
        }

        private Object attemptsOfTheFirstCandidate() {
            return state.getCandidates()
                        .getFirst()
                        .lineage()
                        .properties()
                        .get("attempts");
        }

        /**
         * An inequality without features, whose g has the same value for every candidate.
         */
        private static Constraint constraint(final double value) {
            final List<EStructuralFeature> noFeatures = List.of();
            final Map<EStructuralFeature, Double> noDeviations = Map.of();

            return new Constraint(1, "group", "c1", ConstraintKind.INEQUALITY, false, noFeatures, noFeatures,
                                  noDeviations, values -> value, null);
        }

        @Test
        public void constraintsOfAnEarlierCheckAreNotMeasuredAgain() throws InitializationException {
            // given
            final Constraint constraint = constraint(1.0);
            final List<Constraint> listOfConstraints = List.of(constraint);
            final Constraints constraints = new Constraints(listOfConstraints);
            final ConstraintMeasure measure = new ExactMeasure(1.0e-4);
            final ConstraintEvaluation evaluation = new ConstraintEvaluation();
            evaluation.setUp(constraints, measure);
            final ConstraintCheck constraintCheck = new ConstraintCheck("group", CheckReaction.RESAMPLE, 3, evaluation,
                                                                        null, CheckReaction.WARN);
            setCandidates(1.0);
            final NumberResampler resampler = new NumberResampler(5.0);
            final CheckNewCandidates step = stepOf(resampler, constraintCheck, last);

            // when
            step.execute(state);
            final long afterTheChecks = evaluation.numberOfEvaluations();
            final Candidate resampled = state.getCandidates().getFirst();
            final TypedEObject input = resampled.input();
            final PartialViolationRecord measured = resampled.measuredViolations();
            evaluation.measure(input, input, measured);

            // then: once for the failed candidate and once for the attempt, the evaluation measures nothing
            final long afterTheEvaluation = evaluation.numberOfEvaluations();
            Assertions.assertEquals(2, afterTheChecks);
            Assertions.assertEquals(2, afterTheEvaluation);
        }

        /**
         * A check named {@code limit} that fails numbers greater than 10.
         */
        private TestCheck limit(final CheckReaction reaction) {
            return new TestCheck("limit", CheckPoint.NEW_CANDIDATES, reaction, candidate -> valueOf(candidate) > 10.0);
        }

        private static TypedEObject repaired(final TypedEObject input, final DoubleUnaryOperator operation) {
            final double value = input.eGetAsDouble(NUMBER);
            final double repairedValue = operation.applyAsDouble(value);

            return input(repairedValue);
        }

        private RepairingCheck repairing(final Predicate<Candidate> fails,
                                         final DoubleUnaryOperator operation,
                                         final CheckReaction fallback) {
            final Repair repair = new Repair("test-repair", input -> repaired(input, operation), fallback);

            return new RepairingCheck(fails, repair);
        }

        /**
         * A repairing check that fails numbers greater than 10.
         */
        private RepairingCheck repairingLimit(final DoubleUnaryOperator operation, final CheckReaction fallback) {
            return repairing(candidate -> valueOf(candidate) > 10.0, operation, fallback);
        }

        @Test
        public void theAttemptsAreThoseOfTheLastCheckThatCreatedTheCandidateAgain() {
            // given: the first check needs two new attempts, and the second one fails their result
            setCandidates(20.0);
            final NumberResampler resampler = new NumberResampler(30.0, 1.0, 5.0);
            final TestCheck limit = limit(CheckReaction.RESAMPLE);
            final CheckNewCandidates step = stepOf(resampler, limit, last);

            // when
            final List<Double> values = execute(step);

            // then: the failed candidate and one new attempt of the second check
            final List<Double> expected = List.of(5.0);
            final Object attempts = attemptsOfTheFirstCandidate();
            final String description = step.description();
            Assertions.assertEquals(expected, values);
            Assertions.assertEquals(2L, attempts);
            Assertions.assertEquals("limit (resample): 1 of 1 candidates failed, "
                                    + "last (resample): 1 of 1 candidates failed",
                                    description);
        }

        @Test
        public void theFallbackResampleHasToPassTheEarlierCheckToo() {
            // given: the repair of the last check never succeeds
            setCandidates(1.0);
            final NumberResampler resampler = new NumberResampler(20.0, 5.0);
            final RepairingCheck repairing = repairing(candidate -> valueOf(candidate) == 1.0, value -> value,
                                                       CheckReaction.RESAMPLE);
            final TestCheck limit = limit(CheckReaction.RESAMPLE);
            final CheckNewCandidates step = stepOf(resampler, limit, repairing);

            // when
            final List<Double> values = execute(step);

            // then
            final List<Double> expected = List.of(5.0);
            final Object attempts = attemptsOfTheFirstCandidate();
            Assertions.assertEquals(expected, values);
            Assertions.assertEquals(3L, attempts);
        }

        @Test
        public void theLastAttemptThatPassedTheEarlierCheckIsKept() {
            // given: the second of three attempts passes the first check
            final Candidate failing = newCandidate(1.0);
            final List<Candidate> candidates = List.of(failing);
            state.setCandidates(candidates);
            final NumberResampler resampler = new NumberResampler(20.0, 1.0, 20.0);
            final TestCheck limit = limit(CheckReaction.RESAMPLE);
            final CheckNewCandidates step = stepOf(resampler, limit, last);

            // when
            step.execute(state);

            // then
            final Candidate kept = state.getCandidates().getFirst();
            final TypedEObject input = kept.input();
            final TypedEObject secondAttempt = resampler.created.get(1).input();
            final Object attempts = attemptsOfTheFirstCandidate();
            Assertions.assertSame(secondAttempt, input);
            Assertions.assertEquals(4L, attempts);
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
     * Gives mutations of a member with the numbers, in their order.
     */
    private static final class NumberResampler implements Resampler {
        private final List<Candidate> created = new ArrayList<>();

        private final double[] values;

        private NumberResampler(final double... values) {
            this.values = values;
        }

        @Override
        public Candidate resample(final SearchState state, final int index) {
            final int position = created.size();
            final TypedEObject input = input(values[position]);
            final Candidate predecessor = member(0.0);
            final Lineage lineage = Lineage.mutation(predecessor);
            final Candidate candidate = new Candidate(input, lineage);
            created.add(candidate);

            return candidate;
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
