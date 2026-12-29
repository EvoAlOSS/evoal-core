package de.evoal.optimisation.api.steps;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.mockito.Mockito;

import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.memory.IterationStep;

import de.evoal.optimisation.api.evaluation.EvaluationBudgetExhaustedException;
import de.evoal.optimisation.api.evaluation.EvaluationSource;
import de.evoal.optimisation.api.events.RunEvent;
import de.evoal.optimisation.api.events.RunEventDispatcher;
import de.evoal.optimisation.api.events.RunListener;
import de.evoal.optimisation.api.events.StepExecuted;
import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.fitness.Evaluation;
import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessLayout;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.ExecutedStep;
import de.evoal.optimisation.api.run.Lineage;
import de.evoal.optimisation.api.run.Population;
import de.evoal.optimisation.api.run.Progress;
import de.evoal.optimisation.api.run.RunTimes;
import de.evoal.optimisation.api.run.RunTimesFixtures;

/**
 * The template of a search ({@link Template}): the steps it executes and publishes, and the population with its
 *   ranks and the steps of its iteration.
 */
public class TemplateTest {
    /**
     * The published steps as "iteration: description".
     */
    private final List<String> published = new ArrayList<>();

    /**
     * The times of a run whose clock stands still at 1970-01-01T00:00:00Z, since the template does not publish the
     *   start of the run.
     */
    private final RunTimes times = RunTimesFixtures.fixedTimes(0L);

    private final RunEventDispatcher events = new RunEventDispatcher(Mockito.mock(ExecutionRecorder.class), times);

    /**
     * @return An acceptance that executes the action.
     */
    private static Step acceptance(final String description, final Consumer<SearchState> action) {
        return new Acceptance() {
            @Override
            public String description() {
                return description;
            }

            @Override
            public void execute(final SearchState state) {
                action.accept(state);
            }
        };
    }

    private static List<String> descriptionsOf(final Population population) {
        return population.steps()
                         .stream()
                         .map(step -> step.kind() + ": " + step.description())
                         .toList();
    }

    private static Candidate evaluated(final double value, final Lineage lineage) {
        final TypedEObject input = Mockito.mock(TypedEObject.class);
        final TypedEObject output = Mockito.mock(TypedEObject.class);
        final Fitness fitness = new Fitness(FitnessLayout.EMPTY, new double[0]);
        final Evaluation evaluation = new Evaluation(output, fitness, new TestValue(value));

        return Candidate.evaluated(input, evaluation, lineage);
    }

    @BeforeEach
    public void listen() {
        final RunListener listener = this::publish;
        final List<RunListener> listeners = List.of(listener);
        events.dispatchTo(listeners);
    }

    /**
     * Records an executed step as "iteration: description".
     */
    private void publish(final RunEvent event) {
        if(event instanceof StepExecuted(final int iteration, final IterationStep step)) {
            final String description = step.getDescription();
            published.add(iteration + ": " + description);
        }
    }

    /**
     * @return An acceptance that sets the population to a new evaluated member with the value.
     */
    private static Step startWith(final double value) {
        return acceptance("start", state -> {
            final Candidate member = evaluated(value, Lineage.NONE);
            final List<Candidate> population = List.of(member);
            state.setPopulation(population);
        });
    }

    @Nested
    @DisplayName("given a template that replaces its population in every iteration")
    class ReplacingTemplate {
        private Template template;

        @Test
        public void aMemberThatStaysIsAnIdentityOfItself() {
            // when
            template.initialise(events);
            final Population initial = template.population();
            template.iterate(1);
            final Population population = template.population();

            // then
            final List<Lineage> lineages = population.members()
                                                     .stream()
                                                     .map(Candidate::lineage)
                                                     .toList();
            final List<Lineage> expected = initial.members()
                                                  .stream()
                                                  .map(Lineage::identity)
                                                  .toList();
            final Candidate firstOfInitial = initial.members()
                                                    .getFirst();
            final Candidate first = population.members()
                                              .getFirst();

            Assertions.assertEquals(expected, lineages);
            Assertions.assertNotSame(firstOfInitial, first);
        }

        @Test
        public void aMemberThatStaysIsOneIterationOlder() {
            // when
            template.initialise(events);
            template.population();
            template.iterate(1);
            final Population population = template.population();

            // then
            final List<Integer> expectedAges = List.of(1, 1, 1);
            final List<Integer> ages = population.members()
                                                 .stream()
                                                 .map(Candidate::age)
                                                 .toList();
            final List<Integer> expectedAgesOfTheState = List.of(2, 2, 2);
            final List<Integer> agesOfTheState = template.state()
                                                         .getPopulation()
                                                         .stream()
                                                         .map(Candidate::age)
                                                         .toList();

            Assertions.assertEquals(expectedAges, ages);
            Assertions.assertEquals(expectedAgesOfTheState, agesOfTheState);
        }

        @Test
        public void aStepCanStopTheSearch() {
            // when
            template.initialise(events);
            template.population();
            final Progress progress = template.iterate(1);

            // then
            Assertions.assertEquals(Progress.STOP, progress);
        }

        @Test
        public void everyExecutedStepIsPublishedWithItsKind() {
            // when
            template.initialise(events);
            template.population();
            template.iterate(1);

            // then
            final List<String> expected = List.of("0: Acceptance: start", "1: Acceptance: keep",
                                                  "1: Acceptance: stop");

            Assertions.assertEquals(expected, published);
        }

        @BeforeEach
        public void setUp() {
            final Step start = acceptance("start", this::startWithThreeMembers);
            final Step keep = acceptance("keep", state -> { });
            final Step stop = acceptance("stop", SearchState::stop);
            final List<Step> initialisation = List.of(start);
            final List<Step> iteration = List.of(keep, stop);

            template = new Template(initialisation, iteration);
        }

        /**
         * Sets the population to three evaluated members with the values 1, 3 and 1.
         */
        private void startWithThreeMembers(final SearchState state) {
            final Candidate first = evaluated(1.0, Lineage.NONE);
            final Candidate second = evaluated(3.0, Lineage.NONE);
            final Candidate third = evaluated(1.0, Lineage.NONE);
            final List<Candidate> population = List.of(first, second, third);

            state.setPopulation(population);
        }

        @Test
        public void thePopulationHasTheStepsOfItsIterationOnly() {
            // when
            template.initialise(events);
            final Population initial = template.population();
            template.iterate(1);
            final Population next = template.population();

            // then
            final List<String> expectedInitial = List.of("Acceptance: start");
            final List<String> initialDescriptions = descriptionsOf(initial);
            final List<String> expectedNext = List.of("Acceptance: keep", "Acceptance: stop");
            final List<String> nextDescriptions = descriptionsOf(next);

            Assertions.assertEquals(expectedInitial, initialDescriptions);
            Assertions.assertEquals(expectedNext, nextDescriptions);
        }

        @Test
        public void thePopulationIsRankedByValue() {
            // when
            template.initialise(events);
            final Population population = template.population();

            // then
            final List<Integer> best = List.of(1);
            final List<Integer> worse = List.of(0, 2);
            final List<List<Integer>> expected = List.of(best, worse);
            final List<List<Integer>> ranks = population.ranks();

            Assertions.assertEquals(expected, ranks);
        }
    }

    @Nested
    @DisplayName("given a template that describes its members itself")
    class SelfDescribingTemplate {
        private Candidate member;

        private Template template;

        @Test
        public void aTemplateCanDescribeItsMembersItself() {
            // when
            final Population population = template.population();

            // then
            final List<Candidate> expectedMembers = List.of(member);
            final List<Candidate> members = population.members();
            final List<Integer> rank = List.of(0);
            final List<List<Integer>> expectedRanks = List.of(rank);
            final List<List<Integer>> ranks = population.ranks();

            Assertions.assertEquals(expectedMembers, members);
            Assertions.assertEquals(expectedRanks, ranks);
        }

        @BeforeEach
        public void setUp() {
            final List<Step> noSteps = List.of();
            member = evaluated(4.0, Lineage.NONE);
            template = new Template(noSteps, noSteps) {
                @Override
                protected List<Candidate> members() {
                    return List.of(member);
                }
            };
            template.initialise(events);
        }
    }

    @Nested
    @DisplayName("given a template whose start sets an unevaluated member")
    class UnevaluatedMember {
        private Template template;

        @Test
        public void anUnevaluatedMemberIsRejected() {
            // when
            final Executable population = template::population;

            // then
            Assertions.assertThrows(IllegalArgumentException.class, population);
        }

        @BeforeEach
        public void setUp() {
            final TypedEObject input = Mockito.mock(TypedEObject.class);
            final Candidate unevaluated = new Candidate(input, Lineage.NONE);
            final List<Candidate> members = List.of(unevaluated);
            final Step start = acceptance("start", state -> state.setPopulation(members));
            final List<Step> initialisation = List.of(start);

            final List<Step> iteration = List.of();

            template = new Template(initialisation, iteration);
            template.initialise(events);
        }
    }

    @Nested
    @DisplayName("given a template whose iteration fails")
    class FailingIteration {
        private Template template;

        @Test
        public void anInterruptedIterationKeepsThePopulation() {
            // given
            final Candidate initial = template.population()
                                              .members()
                                              .getFirst();

            // when
            final Executable iteration = () -> template.iterate(1);

            // then
            Assertions.assertThrows(IllegalStateException.class, iteration);

            final Population population = template.population();
            final Lineage identity = Lineage.identity(initial);
            final List<Lineage> expectedLineages = List.of(identity);
            final List<Lineage> lineages = population.members()
                                                     .stream()
                                                     .map(Candidate::lineage)
                                                     .toList();
            final List<ExecutedStep> expectedSteps = List.of();
            final List<ExecutedStep> steps = population.steps();

            Assertions.assertEquals(expectedLineages, lineages);
            Assertions.assertEquals(expectedSteps, steps);
        }

        @BeforeEach
        public void setUp() {
            final Step start = startWith(2.0);
            final Step interrupted = acceptance("interrupted", state -> {
                throw new IllegalStateException("interrupted");
            });
            final List<Step> initialisation = List.of(start);
            final List<Step> iteration = List.of(interrupted);

            template = new Template(initialisation, iteration);
            template.initialise(events);
        }
    }

    @Nested
    @DisplayName("given a start of an acceptance that outputs the new population and a parameter adjustment")
    class AcceptanceAndParameterAdjustment {
        private Candidate member;

        private Template template;

        @BeforeEach
        public void setUp() {
            member = evaluated(2.0, Lineage.NONE);
            final List<Candidate> members = List.of(member);
            final Step start = acceptance("start", state -> state.setPopulation(members));
            final Step adjustment = new ParameterAdjustment() {
                @Override
                public String description() {
                    return "adjust";
                }

                @Override
                public void execute(final SearchState state) {
                }
            };
            final List<Step> initialisation = List.of(start, adjustment);

            final List<Step> iteration = List.of();

            template = new Template(initialisation, iteration);
            template.initialise(events);
        }

        @Test
        public void theStepsOfThePopulationHoldTheirOutputs() {
            // when
            final Population population = template.population();

            // then
            final List<Candidate> acceptanceOutputs = List.of(member);
            final List<Candidate> adjustmentOutputs = List.of();
            final List<List<Candidate>> expected = List.of(acceptanceOutputs, adjustmentOutputs);
            final List<List<Candidate>> outputs = population.steps()
                                                            .stream()
                                                            .map(ExecutedStep::outputs)
                                                            .toList();

            Assertions.assertEquals(expected, outputs);
        }
    }

    @Nested
    @DisplayName("given an iteration whose step exhausts the budget after it set a new population")
    class ExhaustingIteration {
        private Candidate evaluated;

        private Template template;

        @Test
        public void aStepInterruptedByAnExhaustedBudgetIsRecordedWithItsOutputsSoFar() {
            // given
            template.population();

            // when
            final Executable iteration = () -> template.iterate(1);

            // then
            Assertions.assertThrows(EvaluationBudgetExhaustedException.class, iteration);

            final Population population = template.population();
            final List<String> expectedDescriptions = List.of("Acceptance: interrupted");
            final List<String> descriptions = descriptionsOf(population);
            final List<Candidate> expectedOutputs = List.of(evaluated);
            final List<Candidate> outputs = population.steps()
                                                      .getFirst()
                                                      .outputs();

            Assertions.assertEquals(expectedDescriptions, descriptions);
            Assertions.assertEquals(expectedOutputs, outputs);
        }

        @BeforeEach
        public void setUp() {
            evaluated = evaluated(2.0, Lineage.NONE);
            final List<Candidate> members = List.of(evaluated);
            final Step start = startWith(1.0);
            final Step interrupted = acceptance("interrupted", state -> {
                state.setPopulation(members);
                throw new EvaluationBudgetExhaustedException(EvaluationSource.REAL, 3);
            });
            final List<Step> initialisation = List.of(start);
            final List<Step> iteration = List.of(interrupted);

            template = new Template(initialisation, iteration);
            template.initialise(events);
        }
    }
}
