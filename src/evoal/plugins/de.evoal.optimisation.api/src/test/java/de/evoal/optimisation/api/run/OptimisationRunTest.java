package de.evoal.optimisation.api.run;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;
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
import de.evoal.models.v202704.optimisation.execution.TerminationCriterion;
import de.evoal.models.v202704.optimisation.memory.Identity;
import de.evoal.models.v202704.optimisation.memory.Individual;
import de.evoal.models.v202704.optimisation.memory.IndividualRecord;
import de.evoal.models.v202704.optimisation.memory.IndividualStub;
import de.evoal.models.v202704.optimisation.memory.Influence;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.IterationStep;
import de.evoal.models.v202704.optimisation.memory.Mutation;
import de.evoal.models.v202704.optimisation.memory.PropertyScope;
import de.evoal.models.v202704.optimisation.memory.Rank;
import de.evoal.models.v202704.optimisation.memory.Recombination;
import de.evoal.models.v202704.optimisation.memory.Relationship;
import de.evoal.models.v202704.optimisation.memory.Replacement;
import de.evoal.models.v202704.optimisation.memory.UnorderedIterationStep;

import de.evoal.optimisation.api.evaluation.BestSoFarRule;
import de.evoal.optimisation.api.evaluation.ConfiguredEvaluationStrategy;
import de.evoal.optimisation.api.evaluation.EvaluationBudgetExhaustedException;
import de.evoal.optimisation.api.evaluation.EvaluationService;
import de.evoal.optimisation.api.evaluation.EvaluationSource;
import de.evoal.optimisation.api.events.RunEventDispatcher;
import de.evoal.optimisation.api.events.RunFinished;
import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.fitness.Evaluation;
import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessComponent;
import de.evoal.optimisation.api.fitness.FitnessLayout;
import de.evoal.optimisation.api.model.IndividualIDGenerator;
import de.evoal.optimisation.api.statistics.writer.StatisticsWriter;
import de.evoal.optimisation.main.evaluation.BestCurrentEstimate;
import de.evoal.optimisation.main.evaluation.BestRecord;

import org.eclipse.emf.ecore.EObject;

public class OptimisationRunTest {
    /**
     * What happened in the run, in order.
     */
    private final List<String> protocol = new ArrayList<>();

    /**
     * The iterations the statistics writer received.
     */
    private final List<Iteration> iterations = new ArrayList<>();

    /**
     * Checks the properties; accepts every property unless a test says otherwise.
     */
    private final ExecutionRecorder recorder = Mockito.mock(ExecutionRecorder.class);

    /**
     * The dispatcher of the kernel.
     */
    private final RunEventDispatcher events = new RunEventDispatcher(Mockito.mock(ExecutionRecorder.class));

    private final OptimisationRun kernel = kernel();

    /**
     * Continues while the number of the last iteration is smaller than {@link #lastIteration}.
     */
    private final TerminationCriterion criterion = Mockito.mock(TerminationCriterion.class);

    private int lastIteration = 2;

    /**
     * Whether the statistics writer reads the steps of the iterations.
     */
    private boolean readsSteps = true;

    private OptimisationRun kernel() {
        return kernel(BestRecord.INSTANCE);
    }

    private OptimisationRun kernel(final BestSoFarRule rule) {
        final StatisticsWriter statistics = new StatisticsWriter() {
            @Override
            public void start() {
                protocol.add("statistics started");
            }

            @Override
            public void add(final Iteration iteration) {
                protocol.add("iteration " + iteration.getNumber());
                iterations.add(iteration);
            }

            @Override
            public void write() {
                protocol.add("statistics written");
            }

            @Override
            public StatisticsWriter init(final EObject configuration) {
                return this;
            }

            @Override
            public boolean readsSteps() {
                return readsSteps;
            }
        };

        return new OptimisationRun(events, new IndividualIDGenerator(), recorder, statistics, rule);
    }

    @BeforeEach
    public void configureCriterion() {
        Mockito.when(criterion.shouldContinue(Mockito.any()))
               .thenAnswer(invocation -> invocation.<Iteration>getArgument(0).getNumber() < lastIteration);
    }

    /**
     * @return An evaluated member whose fitness and optimisation value are {@code value}.
     */
    private static Candidate member(final double value, final Lineage lineage) {
        final TypedEObject input = Mockito.mock(TypedEObject.class);

        return Candidate.evaluated(input, evaluation(value), lineage);
    }

    /**
     * @return An evaluation whose fitness and optimisation value are {@code value}.
     */
    private static Evaluation evaluation(final double value) {
        final TypedEObject output = Mockito.mock(TypedEObject.class);
        final FitnessLayout layout = new FitnessLayout(List.of(FitnessComponent.named("f")));
        final Fitness fitness = new Fitness(layout, new double[] {value});

        return new Evaluation(output, fitness, new Value(value));
    }

    private static List<Integer> idsOf(final Iteration iteration) {
        return iteration.getRanks()
                        .stream()
                        .map(Rank::getMembers)
                        .flatMap(List::stream)
                        .map(Individual::getId)
                        .sorted()
                        .toList();
    }

    private static IndividualRecord individual(final Iteration iteration, final int id) {
        return iteration.getRanks()
                        .stream()
                        .map(Rank::getMembers)
                        .flatMap(List::stream)
                        .filter(individual -> individual.getId() == id)
                        .findFirst()
                        .orElseThrow();
    }

    private static List<Integer> targetIds(final Relationship relationship) {
        return relationship.getTarget()
                           .stream()
                           .map(Individual::getId)
                           .sorted()
                           .toList();
    }

    @Nested
    @DisplayName("given a procedure that always continues")
    class ContinuingProcedure {
        private final FakeProcedure procedure = new FakeProcedure((number, previous) -> {
            final Lineage lineage = number == 0 ? Lineage.NONE : Lineage.mutation(previous.getFirst());
            return new Population(List.of(member(number, lineage), member(-number, Lineage.NONE)),
                                  List.of(List.of(0), List.of(1)));
        });

        @Test
        public void theWritersReceiveEveryIteration() {
            // when
            kernel.execute(criterion, procedure);

            // then
            final List<String> expected = List.of("statistics started",
                                                  "initialise",
                                                  "iteration 0",
                                                  "iterate 1",
                                                  "iteration 1",
                                                  "iterate 2",
                                                  "iteration 2",
                                                  "statistics written");
            Assertions.assertEquals(expected, protocol);
        }

        @Test
        public void theIdsAreAssignedInMemberOrderAcrossIterations() {
            // when
            kernel.execute(criterion, procedure);

            // then
            Assertions.assertEquals(List.of(0, 1), idsOf(iterations.get(0)));
            Assertions.assertEquals(List.of(2, 3), idsOf(iterations.get(1)));
            Assertions.assertEquals(List.of(4, 5), idsOf(iterations.get(2)));
        }

        @Test
        public void theIndividualsHaveTheFitnessOfTheirMembers() {
            // when
            kernel.execute(criterion, procedure);

            // then
            Assertions.assertEquals(List.of(1.0), individual(iterations.get(1), 2).getFitness());
            Assertions.assertEquals(List.of(-1.0), individual(iterations.get(1), 3).getFitness());
        }

        @Test
        public void theRanksKeepTheOrderOfThePopulation() {
            // when
            kernel.execute(criterion, procedure);

            // then
            final List<Rank> ranks = iterations.get(1).getRanks();
            Assertions.assertEquals(List.of(0, 1), ranks.stream().map(Rank::getNumber).toList());
            Assertions.assertEquals(2, ranks.get(0).getMembers().getFirst().getId());
            Assertions.assertEquals(3, ranks.get(1).getMembers().getFirst().getId());
        }

        @Test
        public void theLineageRefersToTheIndividualsOfThePreviousIteration() {
            // when
            kernel.execute(criterion, procedure);

            // then
            final IndividualRecord mutated = individual(iterations.get(2), 4);
            final Relationship relationship = mutated.getRelationships().getFirst();
            Assertions.assertInstanceOf(Mutation.class, relationship);
            Assertions.assertEquals(List.of(2), targetIds(relationship));

            final IndividualRecord unrelated = individual(iterations.get(2), 5);
            Assertions.assertEquals(List.of(), unrelated.getRelationships());
        }

        @Test
        public void relationshipsToThePreviousIterationEndInStubs() {
            // when
            kernel.execute(criterion, procedure);

            // then
            final Individual target = individual(iterations.get(2), 4).getRelationships().getFirst().getTarget().getFirst();
            final IndividualStub stub = Assertions.assertInstanceOf(IndividualStub.class, target);
            Assertions.assertEquals(2, stub.getId());
            Assertions.assertEquals(1, stub.getIteration());
            Assertions.assertNull(stub.eContainer());
            Assertions.assertEquals(individual(iterations.get(1), 2).getFitness(), stub.getFitness());
            Assertions.assertSame(individual(iterations.get(1), 2).getInput(), stub.getInput());
        }

        @Test
        public void theBestSoFarIsARecordOfItsIteration() {
            // when
            kernel.execute(criterion, procedure);

            // then
            final IndividualRecord best = iterations.get(2).getBestSoFar();
            Assertions.assertNotNull(best.eContainer());
            best.getRelationships()
                .forEach(relationship -> relationship.getTarget()
                                                     .forEach(target -> Assertions.assertInstanceOf(IndividualStub.class, target)));
        }

        @Test
        public void theMembersOfARecordedIterationForgetTheirPredecessors() {
            // given
            final List<Candidate> members = new ArrayList<>();
            final FakeProcedure recording = new FakeProcedure((number, previous) -> {
                final Lineage lineage = number == 0 ? Lineage.NONE : Lineage.mutation(previous.getFirst());
                final Candidate member = member(number, lineage);
                members.add(member);
                return Population.of(member);
            });

            // when
            kernel.execute(criterion, recording);

            // then
            members.forEach(member -> Assertions.assertEquals(Lineage.Kind.RECORDED, member.lineage().kind()));
        }

        @Test
        public void aRecordedCandidateCannotBeRecordedAgain() {
            // given: the same candidate object is a member of every iteration
            final Candidate member = member(1, Lineage.NONE);
            final FakeProcedure same = new FakeProcedure((number, previous) -> Population.of(member));

            // when
            final IllegalStateException exception = Assertions.assertThrows(IllegalStateException.class,
                                                                            () -> kernel.execute(criterion, same));

            // then
            Assertions.assertTrue(exception.getMessage().contains("already recorded"), exception.getMessage());
        }
    }

    @Nested
    @DisplayName("given a population whose best member gets worse")
    class BestSoFar {
        /**
         * Iteration 0 has the values 1 and 2 (ids 0, 1), iteration 1 the values 3 and 2
         *   (ids 2, 3), iteration 2 the values 0 and 3 (ids 4, 5).
         */
        private final double[][] values = {{1.0, 2.0}, {3.0, 2.0}, {0.0, 3.0}};

        @BeforeEach
        public void run() {
            final FakeProcedure procedure = new FakeProcedure((number, previous) -> {
                final Lineage lineage = number == 0 ? Lineage.NONE : Lineage.identity(previous.getFirst());
                final List<Candidate> members = List.of(member(values[number][0], lineage),
                                                     member(values[number][1], Lineage.NONE));

                return new Population(members, List.of(List.of(0, 1)));
            });

            kernel.execute(criterion, procedure);
        }

        private int bestSoFarId(final int iteration) {
            return iterations.get(iteration).getBestSoFar().getId();
        }

        @Test
        public void theBestOfTheInitialPopulationIsTheBestSoFar() {
            Assertions.assertEquals(1, bestSoFarId(0));
        }

        @Test
        public void aBetterIndividualBecomesTheBestSoFar() {
            Assertions.assertEquals(2, bestSoFarId(1));
        }

        @Test
        public void theBestSoFarStaysWhenThePopulationGetsWorseOrOnlyEqual() {
            Assertions.assertEquals(2, bestSoFarId(2));
        }

        @Test
        public void anIdentityRefersToTheUnchangedIndividual() {
            final Relationship relationship = individual(iterations.get(1), 2).getRelationships().getFirst();

            Assertions.assertInstanceOf(Identity.class, relationship);
            Assertions.assertEquals(List.of(0), targetIds(relationship));
        }
    }

    /**
     * @return The id of the best individual so far of every iteration, -1 for none.
     */
    private List<Integer> bestSoFarIds() {
        return iterations.stream()
                         .map(Iteration::getBestSoFar)
                         .map(best -> best == null ? -1 : best.getId())
                         .toList();
    }

    /**
     * @return The member re-evaluated with the given value, as by the strategy
     *   {@code 're-evaluation'}.
     */
    private static Candidate reEvaluated(final Candidate member, final double value) {
        return member.reEvaluated(evaluation(value), ConfiguredEvaluationStrategy.RE_EVALUATED);
    }

    /**
     * @return The population of the members, in one rank, whose first step re-evaluated them.
     */
    private static Population reEvaluatedPopulation(final List<Candidate> reEvaluated, final List<Candidate> members) {
        final List<List<Integer>> ranks = List.of(IntStream.range(0, members.size()).boxed().toList());

        final ExecutedStep reEvaluation = new ExecutedStep("FitnessCalculation", "re-evaluate", reEvaluated);

        return new Population(members, ranks, List.of(reEvaluation));
    }

    @Nested
    @DisplayName("given a lucky member that a re-evaluation corrects")
    class CorrectedByReEvaluation {
        /**
         * Iteration 0 has a = 5 and b = 3 (ids 0, 1). Iteration 1 re-evaluates both, a to 1 and
         *   b to 3 (ids 2, 3). Iteration 2 carries both over unchanged (ids 4, 5).
         */
        private final BiFunction<Integer, List<Candidate>, Population> populations = (number, previous) -> {
            if(number == 0) {
                final List<Candidate> initial = List.of(member(5, Lineage.NONE), member(3, Lineage.NONE));
                return new Population(initial, List.of(List.of(0, 1)));
            }
            if(number == 1) {
                final List<Candidate> reEvaluated = List.of(reEvaluated(previous.get(0).survivor(), 1),
                                                            reEvaluated(previous.get(1).survivor(), 3));
                return reEvaluatedPopulation(reEvaluated, reEvaluated);
            }

            final List<Candidate> survivors = List.of(previous.get(0).survivor(), previous.get(1).survivor());
            return new Population(survivors, List.of(List.of(0, 1)));
        };

        @Test
        public void theBestRecordKeepsTheLuckyValue() {
            // when
            kernel.execute(criterion, new FakeProcedure(populations));

            // then
            Assertions.assertEquals(List.of(0, 0, 0), bestSoFarIds());
        }

        @Test
        public void theCurrentEstimateChangesToTheOtherCandidateAndKeepsItsIndividualWhileItIsUnchanged() {
            // when
            kernel(new BestCurrentEstimate(1)).execute(criterion, new FakeProcedure(populations));

            // then
            Assertions.assertEquals(List.of(0, 3, 3), bestSoFarIds());
        }
    }

    @Nested
    @DisplayName("given a member that is re-evaluated and leaves the population in the same iteration")
    class LeftThePopulation {
        /**
         * Iteration 0 has a = 5 and b = 3 (ids 0, 1). Iteration 1 re-evaluates a to 4 and b to
         *   2 (ids 2, 3) and keeps b and a new candidate c = 3.5 (id 4). Iteration 2 keeps only c
         *   (id 5).
         */
        private final BiFunction<Integer, List<Candidate>, Population> populations = (number, previous) -> {
            if(number == 0) {
                final List<Candidate> initial = List.of(member(5, Lineage.NONE), member(3, Lineage.NONE));
                return new Population(initial, List.of(List.of(0, 1)));
            }
            if(number == 1) {
                final Candidate a = reEvaluated(previous.get(0).survivor(), 4);
                final Candidate b = reEvaluated(previous.get(1).survivor(), 2);
                return reEvaluatedPopulation(List.of(a, b), List.of(b, member(3.5, Lineage.NONE)));
            }

            return Population.of(previous.get(1).survivor());
        };

        @BeforeEach
        public void run() {
            kernel(new BestCurrentEstimate(1)).execute(criterion, new FakeProcedure(populations));
        }

        @Test
        public void itKeepsTheEstimateOfItsReEvaluation() {
            Assertions.assertEquals(List.of(0, 2, 2), bestSoFarIds());
            Assertions.assertEquals(List.of(4.0), iterations.get(2).getBestSoFar().getFitness());
        }

        @Test
        public void withoutAReaderOfTheStepsTheBestSoFarHasTheSameId() {
            // given
            iterations.clear();
            readsSteps = false;

            // when
            kernel(new BestCurrentEstimate(1)).execute(criterion, new FakeProcedure(populations));

            // then
            Assertions.assertEquals(List.of(0, 2, 2), bestSoFarIds());
            Assertions.assertEquals(List.of(4.0), iterations.get(1).getBestSoFar().getFitness());
        }
    }

    @Nested
    @DisplayName("given two copies of a member that are re-evaluated separately")
    class TwoCopies {
        @Test
        public void eachCopyCompetesWithItsOwnEstimate() {
            // given: a = 5 (id 0), its copies are re-evaluated to 1 and 4 (ids 1, 2)
            lastIteration = 1;
            final FakeProcedure procedure = new FakeProcedure((number, previous) -> {
                if(number == 0) {
                    return Population.of(member(5, Lineage.NONE));
                }

                final List<Candidate> copies = List.of(reEvaluated(previous.getFirst().survivor(), 1),
                                                       reEvaluated(previous.getFirst().copy(), 4));
                return reEvaluatedPopulation(copies, copies);
            });

            // when
            kernel(new BestCurrentEstimate(1)).execute(criterion, procedure);

            // then
            Assertions.assertEquals(List.of(0, 2), bestSoFarIds());
        }
    }

    @Nested
    @DisplayName("given a rule that ranks by its own value and lets only non-negative candidates compete")
    class OwnRankingValue {
        /**
         * Ranks by the negated fitness, so the smallest fitness is the best, and lets only
         *   candidates with a non-negative fitness compete.
         */
        private final BestSoFarRule rule = new TestRule(true, evaluation -> {
            final double fitness = evaluation.fitness().value(0);
            return fitness < 0 ? Optional.empty() : Optional.of(new Value(-fitness));
        });

        @Test
        public void thereIsNoBestSoFarUntilACandidateCompetesAndThenTheRuleDecides() {
            // given: iteration 0 has -1 (id 0), iteration 1 re-evaluates it to 2 and adds 1 and
            //   3 (ids 1, 2, 3)
            lastIteration = 1;
            final FakeProcedure procedure = new FakeProcedure((number, previous) -> {
                if(number == 0) {
                    return Population.of(member(-1, Lineage.NONE));
                }

                final Candidate reEvaluated = reEvaluated(previous.getFirst().survivor(), 2);
                return reEvaluatedPopulation(List.of(reEvaluated),
                                             List.of(reEvaluated, member(1, Lineage.NONE), member(3, Lineage.NONE)));
            });

            // when
            kernel(rule).execute(criterion, procedure);

            // then
            Assertions.assertEquals(List.of(-1, 2), bestSoFarIds());
        }
    }

    @Nested
    @DisplayName("given a procedure whose budget runs out")
    class ExhaustedBudget {
        @Test
        public void anInterruptedInitialisationIsRecordedAndEndsTheRun() {
            // given
            final FakeProcedure procedure = new FakeProcedure(this::singleMember);
            procedure.exhaustedInIteration = 0;

            // when
            kernel.execute(criterion, procedure);

            // then
            final List<Integer> numbers = iterations.stream()
                                                    .map(Iteration::getNumber)
                                                    .toList();
            final List<Integer> expectedNumbers = List.of(0);
            Assertions.assertEquals(expectedNumbers, numbers);
            Mockito.verifyNoInteractions(criterion);
        }

        @Test
        public void anInterruptedInitialisationWithoutMembersHasTheBestEvaluatedCandidateAsTheBestSoFar() {
            // given: the initialisation evaluates 1 and 2 (ids 0, 1) and not u (id 2) before
            //   the budget runs out, so the population is empty
            final FakeProcedure procedure = new FakeProcedure(this::sampledWithoutMembers);
            procedure.exhaustedInIteration = 0;

            // when
            kernel.execute(criterion, procedure);

            // then
            final List<Rank> ranks = iterations.getFirst()
                                               .getRanks();
            final boolean hasNoRanks = ranks.isEmpty();
            final List<Integer> bestIds = bestSoFarIds();
            final List<Integer> expectedBestIds = List.of(1);
            Assertions.assertTrue(hasNoRanks);
            Assertions.assertEquals(expectedBestIds, bestIds);
        }

        @Test
        public void anInterruptedIterationIsRecordedAndEndsTheRun() {
            // given
            lastIteration = 10;
            final FakeProcedure procedure = new FakeProcedure(this::singleMember);
            procedure.exhaustedInIteration = 1;

            // when
            kernel.execute(criterion, procedure);

            // then
            final List<Integer> numbers = iterations.stream()
                                                    .map(Iteration::getNumber)
                                                    .toList();
            final List<Integer> expectedNumbers = List.of(0, 1);
            final boolean statisticsWritten = protocol.contains("statistics written");
            Assertions.assertEquals(expectedNumbers, numbers);
            Assertions.assertTrue(statisticsWritten);
        }

        @Test
        public void onlyTheInterruptedIterationHasTheMetricInterrupted() {
            // given
            lastIteration = 10;
            final FakeProcedure procedure = new FakeProcedure(this::singleMember);
            procedure.exhaustedInIteration = 1;

            // when
            kernel.execute(criterion, procedure);

            // then
            final boolean firstIsInterrupted = iterations.get(0)
                                                         .getMetrics()
                                                         .containsKey(EvaluationService.INTERRUPTED_METRIC);
            final Number interrupted = iterations.get(1)
                                                 .getMetrics()
                                                 .get(EvaluationService.INTERRUPTED_METRIC);
            Assertions.assertFalse(firstIsInterrupted);
            Assertions.assertEquals(1L, interrupted);
        }

        /**
         * @return An iteration without members whose initialisation evaluated 1 and 2 but not a
         *   third candidate.
         */
        private Population sampledWithoutMembers(final int number, final List<Candidate> previous) {
            final TypedEObject input = Mockito.mock(TypedEObject.class);
            final Candidate unevaluated = new Candidate(input, Lineage.NONE);
            final Candidate first = member(1, Lineage.NONE);
            final Candidate second = member(2, Lineage.NONE);
            final List<Candidate> sampled = List.of(first, second, unevaluated);
            final ExecutedStep sample = new ExecutedStep("Initialization", "sample", sampled);
            final List<Candidate> noMembers = List.of();
            final List<List<Integer>> noRanks = List.of();
            final List<ExecutedStep> steps = List.of(sample);

            return new Population(noMembers, noRanks, steps);
        }

        /**
         * @return A population with a single new member whose value is the iteration number.
         */
        private Population singleMember(final int number, final List<Candidate> previous) {
            final Candidate member = member(number, Lineage.NONE);

            return Population.of(member);
        }
    }

    @Nested
    @DisplayName("given an EA-like iteration whose budget runs out while the offspring are evaluated")
    class CutOffOffspring {
        /**
         * The value of the child that is evaluated before the budget runs out.
         */
        private double childValue = 3;

        @Test
        public void aBetterCutOffCandidateBecomesTheBestSoFar() {
            // when
            run(BestRecord.INSTANCE);

            // then
            final List<Integer> bestIds = bestSoFarIds();
            final List<Integer> expectedBestIds = List.of(1, 5);
            final List<Double> fitness = iterations.get(1)
                                                   .getBestSoFar()
                                                   .getFitness();
            final List<Double> expectedFitness = List.of(3.0);
            Assertions.assertEquals(expectedBestIds, bestIds);
            Assertions.assertEquals(expectedFitness, fitness);
        }

        @Test
        public void aCutOffCandidateAsGoodAsTheBestSoFarLeavesIt() {
            // given
            childValue = 2;

            // when
            run(BestRecord.INSTANCE);

            // then
            final List<Integer> bestIds = bestSoFarIds();
            final List<Integer> expectedBestIds = List.of(1, 1);
            Assertions.assertEquals(expectedBestIds, bestIds);
        }

        @Test
        public void aWorseCutOffCandidateLeavesTheBestSoFar() {
            // given
            childValue = 1.5;

            // when
            run(BestRecord.INSTANCE);

            // then
            final List<Integer> bestIds = bestSoFarIds();
            final List<Integer> expectedBestIds = List.of(1, 1);
            Assertions.assertEquals(expectedBestIds, bestIds);
        }

        /**
         * @return Iteration 0 with a = 1 and b = 2 (ids 0, 1). Iteration 1 selects the survivors
         *   of a and b (ids 2, 3), recombines them into r (id 4), mutates r into m with the
         *   {@link #childValue} (id 5) and mutates b into u (id 6), and evaluates m before the
         *   budget runs out. Its population is the survivors of a and b.
         */
        private Population populationOf(final int number, final List<Candidate> previous) {
            final List<Integer> firstRank = List.of(1);
            final List<Integer> secondRank = List.of(0);
            final List<List<Integer>> ranks = List.of(firstRank, secondRank);
            if(number == 0) {
                final Candidate a = member(1, Lineage.NONE);
                final Candidate b = member(2, Lineage.NONE);
                final List<Candidate> initial = List.of(a, b);

                return new Population(initial, ranks);
            }

            final Candidate parentA = previous.get(0)
                                              .survivor();
            final Candidate parentB = previous.get(1)
                                              .survivor();
            final List<Candidate> parents = List.of(parentA, parentB);

            final TypedEObject recombinedInput = Mockito.mock(TypedEObject.class);
            final Lineage recombination = Lineage.recombination(parents);
            final Candidate recombined = new Candidate(recombinedInput, recombination);

            final TypedEObject mutatedInput = Mockito.mock(TypedEObject.class);
            final Lineage recombinationOfMutated = Lineage.recombination(parents);
            final Lineage mutation = Lineage.mutation(recombined);
            final Candidate mutated = new Candidate(mutatedInput, recombinationOfMutated, mutation);
            final Evaluation evaluation = evaluation(childValue);
            mutated.evaluate(evaluation);

            final TypedEObject unevaluatedInput = Mockito.mock(TypedEObject.class);
            final Lineage mutationOfB = Lineage.mutation(parentB);
            final Candidate unevaluated = new Candidate(unevaluatedInput, mutationOfB);

            final List<Candidate> recombinedChildren = List.of(recombined);
            final List<Candidate> mutatedChildren = List.of(mutated, unevaluated);
            final List<Candidate> evaluatedChildren = List.of(mutated);
            final ExecutedStep selection = new ExecutedStep("Selection", "select", parents);
            final ExecutedStep recombining = new ExecutedStep("Adaption", "recombine", recombinedChildren);
            final ExecutedStep mutating = new ExecutedStep("Adaption", "mutate", mutatedChildren);
            final ExecutedStep evaluating = new ExecutedStep("FitnessCalculation", "evaluate", evaluatedChildren);
            final List<ExecutedStep> steps = List.of(selection, recombining, mutating, evaluating);

            return new Population(parents, ranks, steps);
        }

        /**
         * Runs the procedure until the budget runs out in iteration 1.
         */
        private void run(final BestSoFarRule rule) {
            lastIteration = 10;
            final FakeProcedure procedure = new FakeProcedure(this::populationOf);
            procedure.exhaustedInIteration = 1;

            kernel(rule).execute(criterion, procedure);
        }

        @Test
        public void theFinalVersionRelatesTheCutOffBestSoFarToThePreviousIteration() {
            // given
            readsSteps = false;

            // when
            run(BestRecord.INSTANCE);

            // then
            final IndividualRecord best = iterations.get(1)
                                                    .getBestSoFar();
            final EObject container = best.eContainer();
            final Relationship relationship = best.getRelationships()
                                                  .getFirst();
            final List<Integer> targets = targetIds(relationship);
            final List<Integer> expectedTargets = List.of(0, 1);
            Assertions.assertNull(container);
            Assertions.assertInstanceOf(Recombination.class, relationship);
            Assertions.assertEquals(expectedTargets, targets);
        }

        @Test
        public void theInterruptedIterationHasTheMetricInterrupted() {
            // when
            run(BestRecord.INSTANCE);

            // then
            final Number interrupted = iterations.get(1)
                                                 .getMetrics()
                                                 .get(EvaluationService.INTERRUPTED_METRIC);
            Assertions.assertEquals(1L, interrupted);
        }

        @Test
        public void theRanksHoldThePopulationAsItWas() {
            // when
            run(BestRecord.INSTANCE);

            // then
            final Iteration interrupted = iterations.get(1);
            final List<Integer> ids = idsOf(interrupted);
            final List<Integer> survivorIds = List.of(2, 3);
            Assertions.assertEquals(survivorIds, ids);
        }

        @Test
        public void theStepsVersionHoldsTheCutOffBestSoFarInItsStepWithTheSameId() {
            // when
            run(BestRecord.INSTANCE);

            // then
            final IndividualRecord best = iterations.get(1)
                                                    .getBestSoFar();
            final EObject container = best.eContainer();
            final Relationship relationship = best.getRelationships()
                                                  .getFirst();
            final List<Integer> targets = targetIds(relationship);
            final List<Integer> expectedTargets = List.of(4);
            final int bestId = best.getId();
            Assertions.assertEquals(5, bestId);
            Assertions.assertInstanceOf(UnorderedIterationStep.class, container);
            Assertions.assertInstanceOf(Mutation.class, relationship);
            Assertions.assertEquals(expectedTargets, targets);
        }

        @Test
        public void underTheCurrentEstimateABetterCutOffCandidateBecomesTheBestSoFar() {
            // given
            final BestCurrentEstimate rule = new BestCurrentEstimate(1);

            // when
            run(rule);

            // then
            final List<Integer> bestIds = bestSoFarIds();
            final List<Integer> expectedBestIds = List.of(1, 5);
            Assertions.assertEquals(expectedBestIds, bestIds);
        }
    }

    @Nested
    @DisplayName("given a re-evaluation in an iteration whose budget runs out while the offspring are evaluated")
    class CutOffAfterReEvaluation {
        /**
         * @return Iteration 0 with a = 5 and b = 3 (ids 0, 1).
         */
        private Population initialPopulation() {
            final Candidate a = member(5, Lineage.NONE);
            final Candidate b = member(3, Lineage.NONE);
            final List<Candidate> initial = List.of(a, b);
            final List<Integer> indices = List.of(0, 1);
            final List<List<Integer>> ranks = List.of(indices);

            return new Population(initial, ranks);
        }

        /**
         * @return Iteration 0 ({@link #initialPopulation()}). Iteration 1 evaluates a copy of a
         *   once more with 9 (id 2) before the budget runs out. Its population is the survivors
         *   of a and b (ids 3, 4).
         */
        private Population reEvaluatedCopy(final int number, final List<Candidate> previous) {
            if(number == 0) {
                return initialPopulation();
            }

            final Candidate a = previous.get(0);
            final Candidate b = previous.get(1);
            final Candidate copyOfA = a.copy();
            final Candidate copy = reEvaluated(copyOfA, 9);
            final Candidate survivorOfA = a.survivor();
            final Candidate survivorOfB = b.survivor();
            final List<Candidate> members = List.of(survivorOfA, survivorOfB);

            final List<Candidate> reEvaluatedCandidates = List.of(copy);
            final ExecutedStep reEvaluation = new ExecutedStep("FitnessCalculation",
                                                               "re-evaluate",
                                                               reEvaluatedCandidates);
            final List<Integer> indices = List.of(0, 1);
            final List<List<Integer>> ranks = List.of(indices);
            final List<ExecutedStep> steps = List.of(reEvaluation);

            return new Population(members, ranks, steps);
        }

        /**
         * @return Iteration 0 ({@link #initialPopulation()}). Iteration 1 re-evaluates a to 1 and
         *   b to 3 (ids 2, 3), and evaluates the mutated a with 4 (id 4) before the budget runs
         *   out. Its population is the re-evaluated a and b.
         */
        private Population reEvaluatedMembers(final int number, final List<Candidate> previous) {
            if(number == 0) {
                return initialPopulation();
            }

            final Candidate survivorOfA = previous.get(0)
                                                  .survivor();
            final Candidate survivorOfB = previous.get(1)
                                                  .survivor();
            final Candidate reEvaluatedA = reEvaluated(survivorOfA, 1);
            final Candidate reEvaluatedB = reEvaluated(survivorOfB, 3);
            final List<Candidate> members = List.of(reEvaluatedA, reEvaluatedB);
            final Lineage mutation = Lineage.mutation(reEvaluatedA);
            final Candidate mutated = member(4, mutation);

            final List<Candidate> mutatedChildren = List.of(mutated);
            final ExecutedStep reEvaluation = new ExecutedStep("FitnessCalculation", "re-evaluate", members);
            final ExecutedStep mutating = new ExecutedStep("Adaption", "mutate", mutatedChildren);
            final ExecutedStep evaluating = new ExecutedStep("FitnessCalculation", "evaluate", mutatedChildren);
            final List<ExecutedStep> steps = List.of(reEvaluation, mutating, evaluating);
            final List<Integer> indices = List.of(0, 1);
            final List<List<Integer>> ranks = List.of(indices);

            return new Population(members, ranks, steps);
        }

        /**
         * Runs the procedure until the budget runs out in iteration 1.
         */
        private void run(final BestSoFarRule rule, final BiFunction<Integer, List<Candidate>, Population> populations) {
            lastIteration = 10;
            final FakeProcedure procedure = new FakeProcedure(populations);
            procedure.exhaustedInIteration = 1;

            kernel(rule).execute(criterion, procedure);
        }

        @Test
        public void theBestRecordKeepsTheLuckyValue() {
            // when
            run(BestRecord.INSTANCE, this::reEvaluatedMembers);

            // then
            final List<Integer> bestIds = bestSoFarIds();
            final List<Integer> expectedBestIds = List.of(0, 0);
            Assertions.assertEquals(expectedBestIds, bestIds);
        }

        @Test
        public void theCurrentEstimateLetsTheCutOffCandidateBeatTheCorrectedMembers() {
            // given
            final BestCurrentEstimate rule = new BestCurrentEstimate(1);

            // when
            run(rule, this::reEvaluatedMembers);

            // then
            final List<Integer> bestIds = bestSoFarIds();
            final List<Integer> expectedBestIds = List.of(0, 4);
            Assertions.assertEquals(expectedBestIds, bestIds);
        }

        @Test
        public void underTheBestRecordAReEvaluatedCopyIsNoCandidateOfItsOwn() {
            // when
            run(BestRecord.INSTANCE, this::reEvaluatedCopy);

            // then
            final List<Integer> bestIds = bestSoFarIds();
            final List<Integer> expectedBestIds = List.of(0, 0);
            Assertions.assertEquals(expectedBestIds, bestIds);
        }

        @Test
        public void underTheCurrentEstimateAReEvaluatedCopyIsNoCandidateOfItsOwn() {
            // given
            final BestCurrentEstimate rule = new BestCurrentEstimate(1);

            // when
            run(rule, this::reEvaluatedCopy);

            // then
            final List<Integer> bestIds = bestSoFarIds();
            final List<Integer> expectedBestIds = List.of(0, 0);
            Assertions.assertEquals(expectedBestIds, bestIds);
        }
    }

    @Nested
    @DisplayName("given a procedure that stops")
    class StoppingProcedure {
        @Test
        public void theStoppedIterationIsRecordedAndEndsTheRun() {
            // given
            lastIteration = 10;
            final FakeProcedure procedure = new FakeProcedure((number, previous) -> Population.of(member(number, Lineage.NONE)));
            procedure.stopInIteration = 2;

            // when
            kernel.execute(criterion, procedure);

            // then
            Assertions.assertEquals(List.of(0, 1, 2), iterations.stream().map(Iteration::getNumber).toList());
        }
    }

    @Nested
    @DisplayName("given an invalid lineage")
    class InvalidLineage {
        @Test
        public void aPredecessorOutsideThePreviousPopulationIsRejectedAndTheEventsAreNoLongerDispatched() {
            // given
            final Candidate unknown = member(5, Lineage.NONE);
            final FakeProcedure procedure = new FakeProcedure((number, previous) -> {
                final Lineage lineage = number == 0 ? Lineage.NONE : Lineage.mutation(unknown);
                return Population.of(member(number, lineage));
            });

            // when
            Assertions.assertThrows(IllegalStateException.class, () -> kernel.execute(criterion, procedure));
            events.publish(new RunFinished(null));

            // then
            Assertions.assertFalse(protocol.contains("statistics written"));
        }
    }

    @Nested
    @DisplayName("given a member that combines two members")
    class Recombining {
        @Test
        public void aRecombinationRefersToAllParents() {
            // given
            final FakeProcedure procedure = new FakeProcedure((number, previous) -> {
                if(number == 0) {
                    return new Population(List.of(member(1, Lineage.NONE), member(2, Lineage.NONE)),
                                          List.of(List.of(0, 1)));
                }
                return Population.of(member(3, Lineage.recombination(previous)));
            });
            lastIteration = 1;

            // when
            kernel.execute(criterion, procedure);

            // then
            final Relationship relationship = individual(iterations.get(1), 2).getRelationships().getFirst();
            Assertions.assertInstanceOf(Recombination.class, relationship);
            Assertions.assertEquals(List.of(0, 1), targetIds(relationship));
        }
    }

    @Nested
    @DisplayName("given two children of the same recombination")
    class Siblings {
        @Test
        public void theirRecombinationsReferToEachOther() {
            // given
            final FakeProcedure procedure = new FakeProcedure((number, previous) -> {
                if(number == 0) {
                    return new Population(List.of(member(1, Lineage.NONE), member(2, Lineage.NONE)), List.of(List.of(0, 1)));
                }
                final Object pair = new Object();
                return new Population(List.of(member(3, Lineage.recombination(previous, pair)),
                                              member(4, Lineage.recombination(previous.reversed(), pair))),
                                      List.of(List.of(0, 1)));
            });
            lastIteration = 1;

            // when
            kernel.execute(criterion, procedure);

            // then
            final Recombination first = (Recombination) individual(iterations.get(1), 2).getRelationships().getFirst();
            final Recombination second = (Recombination) individual(iterations.get(1), 3).getRelationships().getFirst();
            Assertions.assertSame(second, first.getOther());
            Assertions.assertSame(first, second.getOther());
        }

        @Test
        public void aChildWithoutRecordedSiblingHasNoSibling() {
            // given
            final FakeProcedure procedure = new FakeProcedure((number, previous) -> {
                if(number == 0) {
                    return new Population(List.of(member(1, Lineage.NONE), member(2, Lineage.NONE)), List.of(List.of(0, 1)));
                }
                return Population.of(member(3, Lineage.recombination(previous, new Object())));
            });
            lastIteration = 1;

            // when
            kernel.execute(criterion, procedure);

            // then
            final Recombination recombination = (Recombination) individual(iterations.get(1), 2).getRelationships().getFirst();
            Assertions.assertNull(recombination.getOther());
        }

        @Test
        public void aChildThatIsAMemberTwiceIsLinkedOnce() {
            // given: a selection with replacement kept the first child twice
            final FakeProcedure procedure = new FakeProcedure((number, previous) -> {
                if(number == 0) {
                    return new Population(List.of(member(1, Lineage.NONE), member(2, Lineage.NONE)), List.of(List.of(0, 1)));
                }
                final Object pair = new Object();
                final Candidate first = member(3, Lineage.recombination(previous, pair));
                final Candidate second = member(4, Lineage.recombination(previous.reversed(), pair));
                return new Population(List.of(first, first, second), List.of(List.of(0, 1, 2)));
            });
            lastIteration = 1;

            // when
            kernel.execute(criterion, procedure);

            // then
            final Recombination first = (Recombination) individual(iterations.get(1), 2).getRelationships().getFirst();
            final Recombination duplicate = (Recombination) individual(iterations.get(1), 3).getRelationships().getFirst();
            final Recombination second = (Recombination) individual(iterations.get(1), 4).getRelationships().getFirst();
            Assertions.assertSame(second, first.getOther());
            Assertions.assertSame(first, second.getOther());
            Assertions.assertNull(duplicate.getOther());
        }
    }

    @Test
    public void aLineageMustFitItsKind() {
        Assertions.assertThrows(IllegalArgumentException.class,
                                () -> new Lineage(Lineage.Kind.MUTATION, List.of(member(1, Lineage.NONE), member(2, Lineage.NONE))));
        Assertions.assertThrows(IllegalArgumentException.class,
                                () -> new Lineage(Lineage.Kind.NONE, List.of(member(1, Lineage.NONE))));
        Assertions.assertThrows(IllegalArgumentException.class,
                                () -> new Lineage(Lineage.Kind.REPLACEMENT, List.of()));
        Assertions.assertThrows(IllegalArgumentException.class,
                                () -> Lineage.NONE.withProperty("reason", "none"));
        Assertions.assertThrows(IllegalArgumentException.class,
                                () -> new Lineage(Lineage.Kind.MUTATION, List.of(member(1, Lineage.NONE)), java.util.Map.of(), new Object()));
    }

    @Test
    public void aRankMustReferToMembers() {
        Assertions.assertThrows(IllegalArgumentException.class,
                                () -> new Population(List.of(member(1, Lineage.NONE)), List.of(List.of(1))));
    }

    @Test
    public void aMemberMustBeEvaluated() {
        final Candidate unevaluated = new Candidate(Mockito.mock(TypedEObject.class), Lineage.NONE);

        Assertions.assertThrows(IllegalArgumentException.class,
                                () -> new Population(List.of(unevaluated), List.of(List.of(0))));
    }

    @Nested
    @DisplayName("given a member that replaces a previous member")
    class Replacing {
        private final FakeProcedure procedure = new FakeProcedure((number, previous) -> {
            if(number == 0) {
                return Population.of(member(1, Lineage.NONE));
            }

            final Candidate survivor = previous.getFirst().survivor();
            final Candidate replacement = member(2, Lineage.replacement(survivor).withProperty("reason", "too old"));
            replacement.setProperty("age", 0L);
            return Population.of(replacement);
        });

        @BeforeEach
        public void lastIterationIsOne() {
            lastIteration = 1;
        }

        @Test
        public void theReplacementRefersToTheReplacedIndividualWithItsProperties() {
            // when
            kernel.execute(criterion, procedure);

            // then
            final IndividualRecord replacement = individual(iterations.get(1), 1);
            final Relationship relationship = replacement.getRelationships().getFirst();
            Assertions.assertInstanceOf(Replacement.class, relationship);
            Assertions.assertEquals(List.of(0), targetIds(relationship));
            Assertions.assertEquals("too old", relationship.getProperties().get("reason"));
            Assertions.assertEquals(0L, replacement.getProperties().get("age"));
        }

        @Test
        public void thePropertiesAreCheckedByTheRecorder() {
            // when
            kernel.execute(criterion, procedure);

            // then
            Mockito.verify(recorder).requireProperty("reason", PropertyScope.RELATIONSHIP, "too old");
            Mockito.verify(recorder).requireProperty("age", PropertyScope.INDIVIDUAL, 0L);
        }

        @Test
        public void anUndefinedPropertyIsRejected() {
            // given
            Mockito.doThrow(new IllegalStateException("not defined"))
                   .when(recorder)
                   .requireProperty("reason", PropertyScope.RELATIONSHIP, "too old");

            // when, then
            Assertions.assertThrows(IllegalStateException.class, () -> kernel.execute(criterion, procedure));
        }
    }

    @Nested
    @DisplayName("given members influenced by a member of two iterations before")
    class Influenced {
        /**
         * The member of iteration 0 (id 0), which influences the member of iteration 2.
         */
        private Candidate origin;

        /**
         * Iteration 0 samples the origin (id 0), iteration 1 mutates it (id 1), iteration 2
         *   mutates that member in a step (id 2) under the influence of the targets the function
         *   returns, with the given properties.
         */
        private FakeProcedure procedure(final Function<Candidate, List<Candidate>> targets,
                                        final Map<String, Object> properties) {
            return new FakeProcedure((number, previous) -> {
                if(number == 0) {
                    origin = member(1, Lineage.NONE);
                    return Population.of(origin);
                }

                final Lineage lineage = Lineage.mutation(previous.getFirst());
                if(number == 1) {
                    return Population.of(member(2, lineage));
                }

                final List<Candidate> influencing = targets.apply(origin);
                final Lineage.Influence influence = new Lineage.Influence("personal-best", influencing, properties);
                final Candidate moved = member(3, lineage.withInfluence(influence));
                final ExecutedStep step = new ExecutedStep("Adaption", "move", List.of(moved));

                return new Population(List.of(moved), List.of(List.of(0)), List.of(step));
            });
        }

        private FakeProcedure procedure(final Function<Candidate, List<Candidate>> targets) {
            return procedure(targets, Map.of());
        }

        private List<Relationship> relationshipsInTheStep() {
            final UnorderedIterationStep step = (UnorderedIterationStep) iterations.get(2).getSteps().getFirst();

            return step.getIndividuals().getFirst().getRelationships();
        }

        @Test
        public void theInfluenceIsRecordedBesidesTheMainRelationshipAndRefersToTheEarlierIndividual() {
            // when
            kernel.execute(criterion, procedure(List::of));

            // then
            final List<Relationship> relationships = individual(iterations.get(2), 2).getRelationships();
            Assertions.assertEquals(2, relationships.size());
            Assertions.assertInstanceOf(Mutation.class, relationships.get(0));
            Assertions.assertEquals(List.of(1), targetIds(relationships.get(0)));
            Assertions.assertInstanceOf(Influence.class, relationships.get(1));
            Assertions.assertEquals(List.of(0), targetIds(relationships.get(1)));
            final Object role = relationships.get(1).getProperties().get(Lineage.INFLUENCE_ROLE);
            Assertions.assertEquals("personal-best", role);
        }

        @Test
        public void theStepsVersionRecordsTheInfluenceToo() {
            // when
            kernel.execute(criterion, procedure(List::of));

            // then
            final List<Relationship> relationships = relationshipsInTheStep();
            Assertions.assertInstanceOf(Influence.class, relationships.get(1));
            Assertions.assertEquals(List.of(0), targetIds(relationships.get(1)));
        }

        @Test
        public void theRoleIsCheckedByTheRecorder() {
            // when
            kernel.execute(criterion, procedure(List::of));

            // then: once for the final version and once for the steps version
            Mockito.verify(recorder, Mockito.times(2))
                   .requireProperty(Lineage.INFLUENCE_ROLE, PropertyScope.RELATIONSHIP, "personal-best");
        }

        @Test
        public void furtherPropertiesOfTheInfluenceAreRecordedAndChecked() {
            // when
            kernel.execute(criterion, procedure(List::of, Map.of("weight", 0.5)));

            // then
            final Relationship influence = individual(iterations.get(2), 2).getRelationships().get(1);
            Assertions.assertEquals(0.5, influence.getProperties().get("weight"));
            Mockito.verify(recorder, Mockito.times(2)).requireProperty("weight", PropertyScope.RELATIONSHIP, 0.5);
        }

        @Test
        public void anUnchangedCopyStandsForItsOriginal() {
            // when
            kernel.execute(criterion, procedure(candidate -> List.of(candidate.copy())));

            // then
            final Relationship influence = individual(iterations.get(2), 2).getRelationships().get(1);
            Assertions.assertEquals(List.of(0), targetIds(influence));
        }

        @Test
        public void aTargetOfAnEarlierExecutionIsRejected() {
            // given: the origin of a first execution
            kernel.execute(criterion, procedure(List::of));
            final Candidate ofTheFirstExecution = origin;
            final FakeProcedure secondExecution = procedure(candidate -> List.of(ofTheFirstExecution));

            // when
            final IllegalStateException exception = Assertions.assertThrows(IllegalStateException.class,
                                                                            () -> kernel.execute(criterion,
                                                                                                 secondExecution));

            // then
            Assertions.assertTrue(exception.getMessage().contains("not a recorded individual"),
                                  exception.getMessage());
        }

        @Test
        public void aTargetThatIsNotRecordedIsRejected() {
            // given: a candidate of no iteration
            final Candidate unrecorded = member(4, Lineage.NONE);
            final FakeProcedure procedure = procedure(candidate -> List.of(unrecorded));

            // when, then
            Assertions.assertThrows(IllegalStateException.class, () -> kernel.execute(criterion, procedure));
        }
    }

    @Nested
    @DisplayName("given a member that refers to an unchanged copy of a previous member")
    class CopiedPredecessor {
        @Test
        public void theCopyStandsForItsOriginal() {
            // given: the previous member 0 is copied twice, the new member mutates the copy
            final FakeProcedure procedure = new FakeProcedure((number, previous) -> {
                if(number == 0) {
                    return Population.of(member(1, Lineage.NONE));
                }
                final Candidate copy = previous.getFirst().copy().copy();
                return Population.of(member(2, Lineage.mutation(copy)));
            });
            lastIteration = 1;

            // when
            kernel.execute(criterion, procedure);

            // then
            final Relationship relationship = individual(iterations.get(1), 1).getRelationships().getFirst();
            Assertions.assertInstanceOf(Mutation.class, relationship);
            Assertions.assertEquals(List.of(0), targetIds(relationship));
        }
    }

    @Nested
    @DisplayName("given steps with outputs")
    class StepOutputs {
        /**
         * Iteration 0 samples a (id 0) and b (id 1). Iteration 1 selects the survivor of a twice
         *   (ids 2, 3), recombines it with the survivor of b, which occurs in no step, into r
         *   (4), mutates r into m (5) and creates u (6), which is not evaluated, evaluates m and
         *   keeps m and the survivor of a.
         */
        private final BiFunction<Integer, List<Candidate>, Population> populations = (number, previous) -> {
            if(number == 0) {
                final Candidate a = member(1, Lineage.NONE);
                final Candidate b = member(2, Lineage.NONE);
                return new Population(List.of(a, b), List.of(List.of(0, 1)),
                                      List.of(new ExecutedStep("Initialization", "sample", List.of(a, b))));
            }

            final Candidate parentA = previous.get(0).survivor();
            final Candidate parentB = previous.get(1).survivor();
            final Candidate recombined = new Candidate(Mockito.mock(TypedEObject.class),
                                                       Lineage.recombination(List.of(parentA, parentB)));
            final Candidate mutated = new Candidate(Mockito.mock(TypedEObject.class),
                                                    Lineage.recombination(List.of(parentA, parentB)),
                                                    Lineage.mutation(recombined));
            mutated.evaluate(evaluation(3));
            final Candidate unevaluated = new Candidate(Mockito.mock(TypedEObject.class), Lineage.mutation(parentA));

            final List<ExecutedStep> steps = List.of(
                    new ExecutedStep("Selection", "select", List.of(parentA, parentA)),
                    new ExecutedStep("Adaption", "recombine", List.of(recombined)),
                    new ExecutedStep("Adaption", "mutate", List.of(mutated, unevaluated)),
                    new ExecutedStep("FitnessCalculation", "evaluate", List.of(mutated)),
                    new ExecutedStep("Acceptance", "replace", List.of(mutated, parentA)),
                    new ExecutedStep("ParameterAdjustment", "adjust", List.of()));
            return new Population(List.of(mutated, parentA), List.of(List.of(0), List.of(1)), steps);
        };

        @BeforeEach
        public void run() {
            lastIteration = 1;
            kernel.execute(criterion, new FakeProcedure(populations));
        }

        @Test
        public void withoutAReaderOfTheStepsTheIterationsHaveNoStepsAndTheSameIds() {
            final List<Iteration> withSteps = List.copyOf(iterations);
            iterations.clear();
            readsSteps = false;

            kernel().execute(criterion, new FakeProcedure(populations));

            Assertions.assertEquals(List.of(), iterations.get(0).getSteps());
            Assertions.assertEquals(List.of(), iterations.get(1).getSteps());
            Assertions.assertEquals(idsOf(withSteps.get(0)), idsOf(iterations.get(0)));
            Assertions.assertEquals(idsOf(withSteps.get(1)), idsOf(iterations.get(1)));
            Assertions.assertEquals(List.of(0, 1), targetIds(individual(iterations.get(1), 5).getRelationships().getFirst()));
            Assertions.assertEquals(List.of(0), targetIds(individual(iterations.get(1), 2).getRelationships().getFirst()));
        }

        private List<IterationStep> steps() {
            return iterations.get(1).getSteps();
        }

        private IndividualRecord inStep(final int step, final int index) {
            return ((UnorderedIterationStep) steps().get(step)).getIndividuals().get(index);
        }

        private List<Integer> idsOfStep(final int step) {
            return ((UnorderedIterationStep) steps().get(step)).getIndividuals()
                                                                .stream()
                                                                .map(Individual::getId)
                                                                .toList();
        }

        @Test
        public void everyStepHoldsItsOutputsWithIdsInTheOrderOfTheirFirstOccurrence() {
            Assertions.assertEquals(List.of("Selection: select", "Adaption: recombine", "Adaption: mutate",
                                            "FitnessCalculation: evaluate", "Acceptance: replace",
                                            "ParameterAdjustment: adjust"),
                                    steps().stream().map(IterationStep::getDescription).toList());
            Assertions.assertEquals(List.of(2, 3), idsOfStep(0));
            Assertions.assertEquals(List.of(4), idsOfStep(1));
            Assertions.assertEquals(List.of(5, 6), idsOfStep(2));
            Assertions.assertEquals(List.of(5), idsOfStep(3));
            Assertions.assertEquals(List.of(5, 2), idsOfStep(4));
            Assertions.assertEquals(List.of(), idsOfStep(5));
            Assertions.assertEquals(List.of(2, 5), idsOf(iterations.get(1)));
        }

        @Test
        public void anIndividualOfSeveralStepsIsACopyWithTheSameValues() {
            final IndividualRecord mutated = inStep(2, 0);
            final IndividualRecord evaluated = inStep(3, 0);

            Assertions.assertNotSame(mutated, evaluated);
            Assertions.assertSame(mutated.getInput(), evaluated.getInput());
            Assertions.assertSame(mutated.getOutput(), evaluated.getOutput());
            Assertions.assertEquals(mutated.getFitness(), evaluated.getFitness());
        }

        @Test
        public void anUnevaluatedOutputHasNoOutput() {
            final IndividualRecord unevaluated = inStep(2, 1);

            Assertions.assertNull(unevaluated.getOutput());
            Assertions.assertEquals(List.of(), unevaluated.getFitness());
        }

        @Test
        public void theStepsRelateEveryIndividualToItsDirectPredecessor() {
            // the selected survivor stands for a, the survivor of b that occurs in no step for b
            Assertions.assertInstanceOf(Identity.class, inStep(0, 0).getRelationships().getFirst());
            Assertions.assertEquals(List.of(0), targetIds(inStep(0, 1).getRelationships().getFirst()));
            Assertions.assertInstanceOf(Recombination.class, inStep(1, 0).getRelationships().getFirst());
            Assertions.assertEquals(List.of(1, 2), targetIds(inStep(1, 0).getRelationships().getFirst()));

            final Relationship mutation = inStep(2, 0).getRelationships().getFirst();
            Assertions.assertInstanceOf(Mutation.class, mutation);
            Assertions.assertEquals(List.of(4), targetIds(mutation));
            Assertions.assertEquals(List.of(2), targetIds(inStep(2, 1).getRelationships().getFirst()));
        }

        @Test
        public void theRanksRelateTheMembersToThePreviousIteration() {
            final Relationship recombination = individual(iterations.get(1), 5).getRelationships().getFirst();
            Assertions.assertInstanceOf(Recombination.class, recombination);
            Assertions.assertEquals(List.of(0, 1), targetIds(recombination));

            final Relationship identity = individual(iterations.get(1), 2).getRelationships().getFirst();
            Assertions.assertInstanceOf(Identity.class, identity);
            Assertions.assertEquals(List.of(0), targetIds(identity));
            Assertions.assertNotSame(inStep(4, 0), individual(iterations.get(1), 5));
        }
    }

    /**
     * A procedure whose population of iteration {@code n} is given by a function.
     */
    private final class FakeProcedure implements SearchProcedure {
        /**
         * Creates the population of an iteration from its number and the members of the
         *   previous population.
         */
        private final BiFunction<Integer, List<Candidate>, Population> populations;

        private List<Candidate> previous = List.of();

        private int iteration;

        /**
         * The iteration in which the budget runs out, -1 for none.
         */
        private int exhaustedInIteration = -1;

        /**
         * The iteration that stops the search, -1 for none.
         */
        private int stopInIteration = -1;

        private FakeProcedure(final BiFunction<Integer, List<Candidate>, Population> populations) {
            this.populations = populations;
        }

        @Override
        public void initialise(final RunEventDispatcher events) {
            protocol.add("initialise");
            exhaustIn(0);
        }

        @Override
        public Progress iterate(final int iteration) {
            this.iteration = iteration;
            protocol.add("iterate " + iteration);
            exhaustIn(iteration);

            return iteration == stopInIteration ? Progress.STOP : Progress.CONTINUE;
        }

        private void exhaustIn(final int iteration) {
            if(iteration == exhaustedInIteration) {
                throw new EvaluationBudgetExhaustedException(EvaluationSource.REAL, 3);
            }
        }

        @Override
        public Population population() {
            final Population population = populations.apply(iteration, previous);
            previous = population.members();

            return population;
        }
    }

    /**
     * A rule for the best individual so far with a given ranking value.
     */
    private static final class TestRule implements BestSoFarRule {
        private final boolean followsEstimates;

        private final Function<Evaluation, Optional<OptimisationValue>> rankingValue;

        private TestRule(final boolean followsEstimates,
                         final Function<Evaluation, Optional<OptimisationValue>> rankingValue) {
            this.followsEstimates = followsEstimates;
            this.rankingValue = rankingValue;
        }

        @Override
        public boolean followsEstimates() {
            return followsEstimates;
        }

        @Override
        public BestSoFarRule init(final EObject configuration) {
            return this;
        }

        @Override
        public Optional<OptimisationValue> rankingValue(final Evaluation evaluation) {
            return rankingValue.apply(evaluation);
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
        public TypedEObject toOptmisationSpace() {
            return null;
        }

        @Override
        public List<Object> toStatistics() {
            return List.of(value);
        }
    }
}
