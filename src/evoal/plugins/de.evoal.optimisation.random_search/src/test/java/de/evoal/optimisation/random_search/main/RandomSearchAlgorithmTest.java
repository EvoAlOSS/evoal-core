package de.evoal.optimisation.random_search.main;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import org.eclipse.emf.ecore.EObject;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;
import de.evoal.optimisation.api.checks.CandidateCheck;
import de.evoal.optimisation.api.checks.CandidateCheckProducer;
import de.evoal.optimisation.api.checks.CheckPoint;
import de.evoal.optimisation.api.checks.CheckReaction;
import de.evoal.optimisation.api.checks.Repair;
import de.evoal.optimisation.api.events.RunEventDispatcher;
import de.evoal.optimisation.api.fitness.BatchEvaluation;
import de.evoal.optimisation.api.fitness.Evaluation;
import de.evoal.optimisation.api.fitness.Evaluator;
import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessLayout;
import de.evoal.optimisation.api.model.InitialCandidatesProvider;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.Lineage;
import de.evoal.optimisation.api.run.Population;
import de.evoal.optimisation.api.steps.Template;

/**
 * Random search ({@link RandomSearchAlgorithm}): the samples and the steps of its iterations without candidate checks,
 *   and the candidate checks it accepts.
 */
@ExtendWith(MockitoExtension.class)
public class RandomSearchAlgorithmTest {
    @InjectMocks
    private RandomSearchAlgorithm algorithm;

    @Mock
    private Evaluator evaluator;

    @Mock
    private AttributeHelper helper;

    @Mock
    private InitialCandidatesProvider provider;

    private static CandidateCheck check(final CheckPoint checkPoint, final CheckReaction reaction) {
        final CandidateCheck check = Mockito.mock(CandidateCheck.class, Mockito.CALLS_REAL_METHODS);
        final Set<CheckReaction> reactions = Set.of(CheckReaction.values());
        Mockito.doReturn(checkPoint).when(check).checkPoint();
        Mockito.doReturn(reaction).when(check).reaction();
        Mockito.doReturn(reactions).when(check).supportedReactions();

        return check;
    }

    private static Evaluation evaluation() {
        final TypedEObject output = Mockito.mock(TypedEObject.class);
        final Fitness fitness = new Fitness(FitnessLayout.EMPTY, new double[0]);
        final OptimisationValue value = Mockito.mock(OptimisationValue.class);

        return new Evaluation(output, fitness, value);
    }

    private static List<TypedEObject> inputsOf(final Population population) {
        return population.members()
                         .stream()
                         .map(Candidate::input)
                         .toList();
    }

    private static List<Lineage> lineagesOf(final Population population) {
        return population.members()
                         .stream()
                         .map(Candidate::lineage)
                         .toList();
    }

    /**
     * @return The executed steps as "kind: description".
     */
    private static List<String> stepsOf(final Population population) {
        return population.steps()
                         .stream()
                         .map(step -> step.kind() + ": " + step.description())
                         .toList();
    }

    @Nested
    @DisplayName("given a candidate check")
    class Checks {
        @ParameterizedTest
        @EnumSource(CheckReaction.class)
        public void aCheckOfNewCandidatesIsAccepted(final CheckReaction reaction) {
            // given
            final CandidateCheck check = check(CheckPoint.NEW_CANDIDATES, reaction);
            final Repair repair = new Repair("repair", input -> input, CheckReaction.RESAMPLE);
            Mockito.lenient().doReturn(Optional.of(repair)).when(check).repair();

            // when / then
            Assertions.assertDoesNotThrow(() -> validate(check));
        }

        @Test
        public void aCheckOfThePopulationIsRejected() {
            // given
            final CandidateCheck check = check(CheckPoint.POPULATION, CheckReaction.WARN);

            // when
            final InitializationException exception =
                    Assertions.assertThrows(InitializationException.class, () -> validate(check));

            // then
            final String message = exception.getMessage();
            final boolean namesTheCheckPoint = message.contains("does not offer the check point POPULATION");

            Assertions.assertTrue(namesTheCheckPoint, message);
        }

        private void validate(final CandidateCheck check) throws InitializationException {
            final List<CandidateCheck> checks = List.of(check);
            final Set<CheckPoint> checkPoints = algorithm.checkPoints();
            final boolean resamples = algorithm.resamples();

            CandidateCheckProducer.validate(checks, checkPoints, resamples, "random-search");
        }
    }

    @Nested
    @DisplayName("given two samples per iteration and no candidate checks")
    class TwoSamplesPerIteration {
        private final RunEventDispatcher events = Mockito.mock(RunEventDispatcher.class);

        /**
         * The candidates of the provider, in their order.
         */
        private final List<TypedEObject> samples = IntStream.range(0, 4)
                                                            .mapToObj(index -> Mockito.mock(TypedEObject.class))
                                                            .toList();

        @Test
        public void allIterationsSampleFromOneStream() {
            // given
            final Template template = algorithm.template();

            // when
            template.initialise(events);
            final Population initial = template.population();
            template.iterate(1);
            final Population next = template.population();

            // then
            final List<TypedEObject> initialInputs = inputsOf(initial);
            final List<TypedEObject> nextInputs = inputsOf(next);
            final List<TypedEObject> firstSamples = samples.subList(0, 2);
            final List<TypedEObject> secondSamples = samples.subList(2, 4);

            Assertions.assertEquals(firstSamples, initialInputs);
            Assertions.assertEquals(secondSamples, nextInputs);
        }

        @BeforeEach
        public void configure() {
            final EObject configuration = Mockito.mock(EObject.class);
            Mockito.when(helper.lookup(configuration, "samples-per-iteration")).thenReturn(2);
            Mockito.when(provider.create()).thenAnswer(invocation -> samples.stream());
            Mockito.when(evaluator.evaluateAll(Mockito.any(), Mockito.any())).thenAnswer(invocation -> {
                final List<TypedEObject> inputs = invocation.getArgument(0);
                final List<Evaluation> evaluations = inputs.stream()
                                                           .map(input -> evaluation())
                                                           .toList();

                return new BatchEvaluation(evaluations, null);
            });

            algorithm.configure(configuration);
        }

        @Test
        public void everyIterationSamplesEvaluatesAndReplacesThePopulation() {
            // given
            final Template template = algorithm.template();

            // when
            template.initialise(events);
            final Population initial = template.population();
            template.iterate(1);
            final Population next = template.population();

            // then
            final List<String> expected = List.of("Initialization: sample 2 candidates",
                                                  "FitnessCalculation: evaluate the candidates",
                                                  "Acceptance: replace the population by the candidates");
            final List<String> initialSteps = stepsOf(initial);
            final List<String> nextSteps = stepsOf(next);

            Assertions.assertEquals(expected, initialSteps);
            Assertions.assertEquals(expected, nextSteps);
        }

        @Test
        public void everyRunSamplesFromItsOwnStream() {
            // given
            final Template firstRun = algorithm.template();
            final Template secondRun = algorithm.template();

            // when
            firstRun.initialise(events);
            secondRun.initialise(events);

            // then
            final Population firstPopulation = firstRun.population();
            final Population secondPopulation = secondRun.population();
            final List<TypedEObject> firstInputs = inputsOf(firstPopulation);
            final List<TypedEObject> secondInputs = inputsOf(secondPopulation);
            final List<TypedEObject> firstSamples = samples.subList(0, 2);

            Assertions.assertEquals(firstSamples, firstInputs);
            Assertions.assertEquals(firstSamples, secondInputs);
        }

        @Test
        public void theSamplesHaveNoPredecessors() {
            // given
            final Template template = algorithm.template();

            // when
            template.initialise(events);
            final Population initial = template.population();
            template.iterate(1);
            final Population next = template.population();

            // then
            final List<Lineage> expected = List.of(Lineage.NONE, Lineage.NONE);
            final List<Lineage> initialLineages = lineagesOf(initial);
            final List<Lineage> nextLineages = lineagesOf(next);

            Assertions.assertEquals(expected, initialLineages);
            Assertions.assertEquals(expected, nextLineages);
        }
    }
}
