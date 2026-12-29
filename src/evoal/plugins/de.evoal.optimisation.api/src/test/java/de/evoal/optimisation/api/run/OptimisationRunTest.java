package de.evoal.optimisation.api.run;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.IntStream;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.impl.MinimalEObjectImpl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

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
import de.evoal.models.v202704.optimisation.memory.MetricDefinition;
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

/**
 * The kernel of a run ({@link OptimisationRun}): the iterations it hands to the statistics writer, the ids,
 *   ranks, lineages, steps and influences of their individuals, the best individual so far and the end of a
 *   run whose budget runs out or whose procedure stops.
 */
public class OptimisationRunTest {
    /**
     * Continues while the number of the last iteration is smaller than {@link #lastIteration}.
     */
    private final TerminationCriterion criterion = Mockito.mock(TerminationCriterion.class);

    /**
     * The dispatcher of the kernel. Its recorder and times are mocks, since a test may run the kernel twice. The
     *   times of a run are checked in {@link RunTimesOfTheRun}.
     */
    private final RunEventDispatcher events = new RunEventDispatcher(Mockito.mock(ExecutionRecorder.class),
                                                                     Mockito.mock(RunTimes.class));

    /**
     * The iterations the statistics writer received.
     */
    private final List<Iteration> iterations = new ArrayList<>();

    /**
     * The kernel with the rule {@code 'best-record'}.
     */
    private OptimisationRun kernel;

    private int lastIteration = 2;

    /**
     * What happened in the run, in order.
     */
    private final List<String> protocol = new ArrayList<>();

    /**
     * Whether the statistics writer reads the steps of the iterations.
     */
    private boolean readsSteps = true;

    /**
     * Checks the properties, accepts every property unless a test says otherwise.
     */
    private final ExecutionRecorder recorder = Mockito.mock(ExecutionRecorder.class);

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
     * @return An evaluation whose fitness and optimisation value are {@code value}.
     */
    private static Evaluation evaluation(final double value) {
        final TypedEObject output = Mockito.mock(TypedEObject.class);
        final FitnessComponent component = FitnessComponent.named("f");
        final List<FitnessComponent> components = List.of(component);
        final FitnessLayout layout = new FitnessLayout(components);
        final Fitness fitness = new Fitness(layout, new double[] {value});

        return new Evaluation(output, fitness, new Value(value));
    }

    /**
     * @return The first relationship of the individual with the id in the ranks of the iteration.
     */
    private Relationship firstRelationshipOf(final int iteration, final int id) {
        return individualOf(iteration, id).getRelationships()
                                          .getFirst();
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

    /**
     * @return The sorted ids of the members of the iteration with the number.
     */
    private List<Integer> idsOfIteration(final int number) {
        final Iteration iteration = iterations.get(number);

        return idsOf(iteration);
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

    /**
     * @return The individual with the id in the ranks of the iteration with the number.
     */
    private IndividualRecord individualOf(final int number, final int id) {
        final Iteration iteration = iterations.get(number);

        return individual(iteration, id);
    }

    /**
     * @return The population of the members in one rank.
     */
    private static Population inOneRank(final Candidate... members) {
        final List<Candidate> population = List.of(members);
        final List<List<Integer>> ranks = oneRank(members.length);

        return new Population(population, ranks);
    }

    private OptimisationRun kernel() {
        return kernel(BestRecord.INSTANCE);
    }

    private OptimisationRun kernel(final BestSoFarRule rule) {
        final StatisticsWriter statistics = new StatisticsWriter() {
            @Override
            public void add(final Iteration iteration) {
                final int number = iteration.getNumber();
                protocol.add("iteration " + number);
                iterations.add(iteration);
            }

            @Override
            public StatisticsWriter init(final EObject configuration) {
                return this;
            }

            @Override
            public boolean readsSteps() {
                return readsSteps;
            }

            @Override
            public void start() {
                protocol.add("statistics started");
            }

            @Override
            public void write() {
                protocol.add("statistics written");
            }
        };
        final IndividualIDGenerator ids = new IndividualIDGenerator();

        return new OptimisationRun(events, ids, recorder, statistics, rule);
    }

    /**
     * @return The lineage of the first previous member, as the function creates it, or no lineage in iteration 0.
     */
    private static Lineage lineageOfFirst(final int number, final List<Candidate> previous,
                                          final Function<Candidate, Lineage> lineage) {
        if(number == 0) {
            return Lineage.NONE;
        }

        final Candidate first = previous.getFirst();

        return lineage.apply(first);
    }

    /**
     * @return An evaluated member whose fitness and optimisation value are {@code value}.
     */
    private static Candidate member(final double value, final Lineage lineage) {
        final TypedEObject input = Mockito.mock(TypedEObject.class);
        final Evaluation evaluation = evaluation(value);

        return Candidate.evaluated(input, evaluation, lineage);
    }

    /**
     * @return The members 1 and 2 in one rank.
     */
    private static Population membersOneAndTwo() {
        final Candidate first = member(1, Lineage.NONE);
        final Candidate second = member(2, Lineage.NONE);

        return inOneRank(first, second);
    }

    /**
     * @return A single rank with the indices of the given number of members.
     */
    private static List<List<Integer>> oneRank(final int size) {
        final List<Integer> indices = IntStream.range(0, size)
                                               .boxed()
                                               .toList();

        return List.of(indices);
    }

    /**
     * @return The member re-evaluated with the given value, as by the strategy
     *   {@code 're-evaluation'}.
     */
    private static Candidate reEvaluated(final Candidate member, final double value) {
        final Evaluation evaluation = evaluation(value);

        return member.reEvaluated(evaluation, ConfiguredEvaluationStrategy.RE_EVALUATED);
    }

    /**
     * @return The population of the members, in one rank, whose first step re-evaluated them.
     */
    private static Population reEvaluatedPopulation(final List<Candidate> reEvaluated, final List<Candidate> members) {
        final int size = members.size();
        final List<List<Integer>> ranks = oneRank(size);
        final ExecutedStep reEvaluation = new ExecutedStep("FitnessCalculation", "re-evaluate", reEvaluated);
        final List<ExecutedStep> steps = List.of(reEvaluation);

        return new Population(members, ranks, steps);
    }

    @BeforeEach
    public void setUp() {
        Mockito.when(criterion.shouldContinue(Mockito.any()))
               .thenAnswer(invocation -> invocation.<Iteration>getArgument(0).getNumber() < lastIteration);
        kernel = kernel();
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
        private final FakeProcedure procedure = new FakeProcedure(this::populationOf);

        @Test
        public void aRecordedCandidateCannotBeRecordedAgain() {
            // given: the same candidate object is a member of every iteration
            final Candidate member = member(1, Lineage.NONE);
            final FakeProcedure same = new FakeProcedure((number, previous) -> Population.of(member));

            // when
            final IllegalStateException exception = Assertions.assertThrows(IllegalStateException.class,
                                                                            () -> kernel.execute(criterion, same));

            // then
            final String message = exception.getMessage();
            final boolean isAlreadyRecorded = message.contains("already recorded");

            Assertions.assertTrue(isAlreadyRecorded, message);
        }

        /**
         * @return Iteration {@code n} with the members n, a mutation of the first previous member, and -n,
         *   in two ranks.
         */
        private Population populationOf(final int number, final List<Candidate> previous) {
            final Lineage lineage = lineageOfFirst(number, previous, Lineage::mutation);
            final Candidate first = member(number, lineage);
            final Candidate second = member(-number, Lineage.NONE);
            final List<Candidate> members = List.of(first, second);
            final List<Integer> firstRank = List.of(0);
            final List<Integer> secondRank = List.of(1);
            final List<List<Integer>> ranks = List.of(firstRank, secondRank);

            return new Population(members, ranks);
        }

        @Test
        public void relationshipsToThePreviousIterationEndInStubs() {
            // when
            kernel.execute(criterion, procedure);

            // then
            final Individual target = firstRelationshipOf(2, 4).getTarget()
                                                               .getFirst();
            final IndividualStub stub = Assertions.assertInstanceOf(IndividualStub.class, target);
            final IndividualRecord original = individualOf(1, 2);
            final int id = stub.getId();
            final int iteration = stub.getIteration();
            final EObject container = stub.eContainer();
            final List<Double> expectedFitness = original.getFitness();
            final List<Double> fitness = stub.getFitness();
            final TypedEObject expectedInput = original.getInput();
            final TypedEObject input = stub.getInput();

            Assertions.assertEquals(2, id);
            Assertions.assertEquals(1, iteration);
            Assertions.assertNull(container);
            Assertions.assertEquals(expectedFitness, fitness);
            Assertions.assertSame(expectedInput, input);
        }

        @Test
        public void theBestSoFarIsARecordOfItsIteration() {
            // when
            kernel.execute(criterion, procedure);

            // then
            final IndividualRecord best = iterations.get(2)
                                                    .getBestSoFar();
            final EObject container = best.eContainer();
            final List<Individual> targets = best.getRelationships()
                                                 .stream()
                                                 .map(Relationship::getTarget)
                                                 .flatMap(List::stream)
                                                 .toList();

            Assertions.assertNotNull(container);
            targets.forEach(target -> Assertions.assertInstanceOf(IndividualStub.class, target));
        }

        @Test
        public void theIdsAreAssignedInMemberOrderAcrossIterations() {
            // when
            kernel.execute(criterion, procedure);

            // then
            final List<Integer> idsOfIterationZero = idsOfIteration(0);
            final List<Integer> idsOfIterationOne = idsOfIteration(1);
            final List<Integer> idsOfIterationTwo = idsOfIteration(2);
            final List<Integer> expectedIdsOfIterationZero = List.of(0, 1);
            final List<Integer> expectedIdsOfIterationOne = List.of(2, 3);
            final List<Integer> expectedIdsOfIterationTwo = List.of(4, 5);

            Assertions.assertEquals(expectedIdsOfIterationZero, idsOfIterationZero);
            Assertions.assertEquals(expectedIdsOfIterationOne, idsOfIterationOne);
            Assertions.assertEquals(expectedIdsOfIterationTwo, idsOfIterationTwo);
        }

        @Test
        public void theIndividualsHaveTheFitnessOfTheirMembers() {
            // when
            kernel.execute(criterion, procedure);

            // then
            final List<Double> fitnessOfTheFirst = individualOf(1, 2).getFitness();
            final List<Double> fitnessOfTheSecond = individualOf(1, 3).getFitness();
            final List<Double> expectedFitnessOfTheFirst = List.of(1.0);
            final List<Double> expectedFitnessOfTheSecond = List.of(-1.0);

            Assertions.assertEquals(expectedFitnessOfTheFirst, fitnessOfTheFirst);
            Assertions.assertEquals(expectedFitnessOfTheSecond, fitnessOfTheSecond);
        }

        @Test
        public void theLineageRefersToTheIndividualsOfThePreviousIteration() {
            // when
            kernel.execute(criterion, procedure);

            // then
            final Relationship relationship = firstRelationshipOf(2, 4);
            final List<Integer> targets = targetIds(relationship);
            final List<Integer> expectedTargets = List.of(2);
            Assertions.assertInstanceOf(Mutation.class, relationship);
            Assertions.assertEquals(expectedTargets, targets);

            final IndividualRecord unrelated = individualOf(2, 5);
            final List<Relationship> relationshipsOfUnrelated = unrelated.getRelationships();
            final List<Relationship> noRelationships = List.of();
            Assertions.assertEquals(noRelationships, relationshipsOfUnrelated);
        }

        @Test
        public void theMembersOfARecordedIterationForgetTheirPredecessors() {
            // given
            final List<Candidate> members = new ArrayList<>();
            final FakeProcedure recording = new FakeProcedure((number, previous) -> {
                final Lineage lineage = lineageOfFirst(number, previous, Lineage::mutation);
                final Candidate member = member(number, lineage);
                members.add(member);

                return Population.of(member);
            });

            // when
            kernel.execute(criterion, recording);

            // then
            final List<Lineage.Kind> kinds = members.stream()
                                                    .map(Candidate::lineage)
                                                    .map(Lineage::kind)
                                                    .toList();

            kinds.forEach(kind -> Assertions.assertEquals(Lineage.Kind.RECORDED, kind));
        }

        @Test
        public void theRanksKeepTheOrderOfThePopulation() {
            // when
            kernel.execute(criterion, procedure);

            // then
            final List<Rank> ranks = iterations.get(1)
                                               .getRanks();
            final List<Integer> numbers = ranks.stream()
                                               .map(Rank::getNumber)
                                               .toList();
            final int idInTheFirstRank = ranks.get(0)
                                              .getMembers()
                                              .getFirst()
                                              .getId();
            final int idInTheSecondRank = ranks.get(1)
                                               .getMembers()
                                               .getFirst()
                                               .getId();
            final List<Integer> expectedNumbers = List.of(0, 1);

            Assertions.assertEquals(expectedNumbers, numbers);
            Assertions.assertEquals(2, idInTheFirstRank);
            Assertions.assertEquals(3, idInTheSecondRank);
        }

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
    }

    @Nested
    @DisplayName("given a population whose best member gets worse")
    class BestSoFar {
        /**
         * Iteration 0 has the values 1 and 2 (ids 0, 1), iteration 1 the values 3 and 2
         *   (ids 2, 3), iteration 2 the values 0 and 3 (ids 4, 5).
         */
        private final double[][] values = {{1.0, 2.0}, {3.0, 2.0}, {0.0, 3.0}};

        @Test
        public void aBetterIndividualBecomesTheBestSoFar() {
            // when
            final int best = bestSoFarId(1);

            // then
            Assertions.assertEquals(2, best);
        }

        @Test
        public void anIdentityRefersToTheUnchangedIndividual() {
            // when
            final Relationship relationship = firstRelationshipOf(1, 2);

            // then
            final List<Integer> targets = targetIds(relationship);
            final List<Integer> expectedTargets = List.of(0);

            Assertions.assertInstanceOf(Identity.class, relationship);
            Assertions.assertEquals(expectedTargets, targets);
        }

        private int bestSoFarId(final int iteration) {
            return iterations.get(iteration)
                             .getBestSoFar()
                             .getId();
        }

        /**
         * @return Iteration {@code n} with the {@link #values} of the iteration in one rank, the first one
         *   an identity of the first previous member.
         */
        private Population populationOf(final int number, final List<Candidate> previous) {
            final Lineage lineage = lineageOfFirst(number, previous, Lineage::identity);
            final Candidate first = member(values[number][0], lineage);
            final Candidate second = member(values[number][1], Lineage.NONE);

            return inOneRank(first, second);
        }

        @BeforeEach
        public void setUp() {
            final FakeProcedure procedure = new FakeProcedure(this::populationOf);

            kernel.execute(criterion, procedure);
        }

        @Test
        public void theBestOfTheInitialPopulationIsTheBestSoFar() {
            // when
            final int best = bestSoFarId(0);

            // then
            Assertions.assertEquals(1, best);
        }

        @Test
        public void theBestSoFarStaysWhenThePopulationGetsWorseOrOnlyEqual() {
            // when
            final int best = bestSoFarId(2);

            // then
            Assertions.assertEquals(2, best);
        }
    }

    @Nested
    @DisplayName("given a lucky member that a re-evaluation corrects")
    class CorrectedByReEvaluation {
        private final FakeProcedure procedure = new FakeProcedure(this::populationOf);

        /**
         * @return Iteration 0 has a = 5 and b = 3 (ids 0, 1). Iteration 1 re-evaluates both, a to 1 and
         *   b to 3 (ids 2, 3). Iteration 2 carries both over unchanged (ids 4, 5).
         */
        private Population populationOf(final int number, final List<Candidate> previous) {
            if(number == 0) {
                final Candidate a = member(5, Lineage.NONE);
                final Candidate b = member(3, Lineage.NONE);

                return inOneRank(a, b);
            }

            final Candidate survivorOfA = previous.get(0)
                                                  .survivor();
            final Candidate survivorOfB = previous.get(1)
                                                  .survivor();
            if(number == 1) {
                final Candidate reEvaluatedA = reEvaluated(survivorOfA, 1);
                final Candidate reEvaluatedB = reEvaluated(survivorOfB, 3);
                final List<Candidate> reEvaluated = List.of(reEvaluatedA, reEvaluatedB);

                return reEvaluatedPopulation(reEvaluated, reEvaluated);
            }

            return inOneRank(survivorOfA, survivorOfB);
        }

        @Test
        public void theBestRecordKeepsTheLuckyValue() {
            // when
            kernel.execute(criterion, procedure);

            // then
            final List<Integer> bestIds = bestSoFarIds();
            final List<Integer> expectedBestIds = List.of(0, 0, 0);

            Assertions.assertEquals(expectedBestIds, bestIds);
        }

        @Test
        public void theCurrentEstimateChangesToTheOtherCandidateAndKeepsItsIndividualWhileItIsUnchanged() {
            // given
            final BestCurrentEstimate rule = new BestCurrentEstimate(1);
            final OptimisationRun estimating = kernel(rule);

            // when
            estimating.execute(criterion, procedure);

            // then
            final List<Integer> bestIds = bestSoFarIds();
            final List<Integer> expectedBestIds = List.of(0, 3, 3);

            Assertions.assertEquals(expectedBestIds, bestIds);
        }
    }

    @Nested
    @DisplayName("given a member that is re-evaluated and leaves the population in the same iteration")
    class LeftThePopulation {
        @Test
        public void itKeepsTheEstimateOfItsReEvaluation() {
            // when
            final List<Integer> bestIds = bestSoFarIds();
            final List<Double> fitness = iterations.get(2)
                                                   .getBestSoFar()
                                                   .getFitness();

            // then
            final List<Integer> expectedBestIds = List.of(0, 2, 2);
            final List<Double> expectedFitness = List.of(4.0);

            Assertions.assertEquals(expectedBestIds, bestIds);
            Assertions.assertEquals(expectedFitness, fitness);
        }

        /**
         * @return Iteration 0 has a = 5 and b = 3 (ids 0, 1). Iteration 1 re-evaluates a to 4 and b to
         *   2 (ids 2, 3) and keeps b and a new candidate c = 3.5 (id 4). Iteration 2 keeps only c
         *   (id 5).
         */
        private Population populationOf(final int number, final List<Candidate> previous) {
            if(number == 0) {
                final Candidate a = member(5, Lineage.NONE);
                final Candidate b = member(3, Lineage.NONE);

                return inOneRank(a, b);
            }

            if(number == 1) {
                final Candidate survivorOfA = previous.get(0)
                                                      .survivor();
                final Candidate survivorOfB = previous.get(1)
                                                      .survivor();
                final Candidate a = reEvaluated(survivorOfA, 4);
                final Candidate b = reEvaluated(survivorOfB, 2);
                final Candidate c = member(3.5, Lineage.NONE);
                final List<Candidate> reEvaluated = List.of(a, b);
                final List<Candidate> members = List.of(b, c);

                return reEvaluatedPopulation(reEvaluated, members);
            }

            final Candidate survivorOfC = previous.get(1)
                                                  .survivor();

            return Population.of(survivorOfC);
        }

        /**
         * Runs the procedure under the rule {@code 'best-current-estimate'}.
         */
        private void runUnderTheCurrentEstimate() {
            final BestCurrentEstimate rule = new BestCurrentEstimate(1);
            final OptimisationRun estimating = kernel(rule);
            final FakeProcedure procedure = new FakeProcedure(this::populationOf);

            estimating.execute(criterion, procedure);
        }

        @BeforeEach
        public void setUp() {
            runUnderTheCurrentEstimate();
        }

        @Test
        public void withoutAReaderOfTheStepsTheBestSoFarHasTheSameId() {
            // given
            iterations.clear();
            readsSteps = false;

            // when
            runUnderTheCurrentEstimate();

            // then
            final List<Integer> bestIds = bestSoFarIds();
            final List<Double> fitness = iterations.get(1)
                                                   .getBestSoFar()
                                                   .getFitness();
            final List<Integer> expectedBestIds = List.of(0, 2, 2);
            final List<Double> expectedFitness = List.of(4.0);

            Assertions.assertEquals(expectedBestIds, bestIds);
            Assertions.assertEquals(expectedFitness, fitness);
        }
    }

    @Nested
    @DisplayName("given two copies of a member that are re-evaluated separately")
    class TwoCopies {
        @Test
        public void eachCopyCompetesWithItsOwnEstimate() {
            // given: a = 5 (id 0), its copies are re-evaluated to 1 and 4 (ids 1, 2)
            lastIteration = 1;
            final FakeProcedure procedure = new FakeProcedure(this::populationOf);
            final BestCurrentEstimate rule = new BestCurrentEstimate(1);
            final OptimisationRun estimating = kernel(rule);

            // when
            estimating.execute(criterion, procedure);

            // then
            final List<Integer> bestIds = bestSoFarIds();
            final List<Integer> expectedBestIds = List.of(0, 2);

            Assertions.assertEquals(expectedBestIds, bestIds);
        }

        /**
         * @return Iteration 0 with a = 5, iteration 1 with the survivor of a re-evaluated to 1 and a copy of a
         *   re-evaluated to 4.
         */
        private Population populationOf(final int number, final List<Candidate> previous) {
            if(number == 0) {
                final Candidate a = member(5, Lineage.NONE);

                return Population.of(a);
            }

            final Candidate a = previous.getFirst();
            final Candidate survivor = a.survivor();
            final Candidate first = reEvaluated(survivor, 1);
            final Candidate copy = a.copy();
            final Candidate second = reEvaluated(copy, 4);
            final List<Candidate> copies = List.of(first, second);

            return reEvaluatedPopulation(copies, copies);
        }
    }

    @Nested
    @DisplayName("given a rule that ranks by its own value and lets only non-negative candidates compete")
    class OwnRankingValue {
        /**
         * Ranks by the negated fitness, so the smallest fitness is the best, and lets only
         *   candidates with a non-negative fitness compete.
         */
        private final BestSoFarRule rule = new TestRule(true, this::rankingValue);

        /**
         * @return Iteration 0 has -1 (id 0), iteration 1 re-evaluates it to 2 and adds 1 and 3 (ids 1, 2, 3).
         */
        private Population populationOf(final int number, final List<Candidate> previous) {
            if(number == 0) {
                final Candidate negative = member(-1, Lineage.NONE);

                return Population.of(negative);
            }

            final Candidate survivor = previous.getFirst()
                                               .survivor();
            final Candidate reEvaluated = reEvaluated(survivor, 2);
            final Candidate second = member(1, Lineage.NONE);
            final Candidate third = member(3, Lineage.NONE);
            final List<Candidate> reEvaluatedMembers = List.of(reEvaluated);
            final List<Candidate> members = List.of(reEvaluated, second, third);

            return reEvaluatedPopulation(reEvaluatedMembers, members);
        }

        private Optional<OptimisationValue> rankingValue(final Evaluation evaluation) {
            final double fitness = evaluation.fitness()
                                             .value(0);
            if(fitness < 0) {
                return Optional.empty();
            }

            return Optional.of(new Value(-fitness));
        }

        @Test
        public void thereIsNoBestSoFarUntilACandidateCompetesAndThenTheRuleDecides() {
            // given
            lastIteration = 1;
            final FakeProcedure procedure = new FakeProcedure(this::populationOf);
            final OptimisationRun ranking = kernel(rule);

            // when
            ranking.execute(criterion, procedure);

            // then
            final List<Integer> bestIds = bestSoFarIds();
            final List<Integer> expectedBestIds = List.of(-1, 2);

            Assertions.assertEquals(expectedBestIds, bestIds);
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
        /**
         * @return A population with a single new member whose value is the iteration number.
         */
        private Population singleMember(final int number, final List<Candidate> previous) {
            final Candidate member = member(number, Lineage.NONE);

            return Population.of(member);
        }

        @Test
        public void theStoppedIterationIsRecordedAndEndsTheRun() {
            // given
            lastIteration = 10;
            final FakeProcedure procedure = new FakeProcedure(this::singleMember);
            procedure.stopInIteration = 2;

            // when
            kernel.execute(criterion, procedure);

            // then
            final List<Integer> numbers = iterations.stream()
                                                    .map(Iteration::getNumber)
                                                    .toList();
            final List<Integer> expectedNumbers = List.of(0, 1, 2);

            Assertions.assertEquals(expectedNumbers, numbers);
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
                final Candidate member = member(number, lineage);

                return Population.of(member);
            });
            final RunFinished finished = new RunFinished(null);

            // when
            final Executable execution = () -> kernel.execute(criterion, procedure);
            Assertions.assertThrows(IllegalStateException.class, execution);
            events.publish(finished);

            // then
            final boolean statisticsWritten = protocol.contains("statistics written");

            Assertions.assertFalse(statisticsWritten);
        }
    }

    @Nested
    @DisplayName("given a member that combines two members")
    class Recombining {
        @Test
        public void aRecombinationRefersToAllParents() {
            // given
            final FakeProcedure procedure = new FakeProcedure(this::populationOf);
            lastIteration = 1;

            // when
            kernel.execute(criterion, procedure);

            // then
            final Relationship relationship = firstRelationshipOf(1, 2);
            final List<Integer> targets = targetIds(relationship);
            final List<Integer> expectedTargets = List.of(0, 1);

            Assertions.assertInstanceOf(Recombination.class, relationship);
            Assertions.assertEquals(expectedTargets, targets);
        }

        /**
         * @return Iteration 0 with the members 1 and 2, iteration 1 with a recombination of both.
         */
        private Population populationOf(final int number, final List<Candidate> previous) {
            if(number == 0) {
                return membersOneAndTwo();
            }

            final Lineage recombination = Lineage.recombination(previous);
            final Candidate child = member(3, recombination);

            return Population.of(child);
        }
    }

    @Nested
    @DisplayName("given two children of the same recombination")
    class Siblings {
        @Test
        public void aChildThatIsAMemberTwiceIsLinkedOnce() {
            // given: a selection with replacement kept the first child twice
            final FakeProcedure procedure = new FakeProcedure(this::duplicatedChildOf);
            lastIteration = 1;

            // when
            kernel.execute(criterion, procedure);

            // then
            final Recombination first = (Recombination) firstRelationshipOf(1, 2);
            final Recombination duplicate = (Recombination) firstRelationshipOf(1, 3);
            final Recombination second = (Recombination) firstRelationshipOf(1, 4);
            final Recombination otherOfFirst = first.getOther();
            final Recombination otherOfSecond = second.getOther();
            final Recombination otherOfDuplicate = duplicate.getOther();

            Assertions.assertSame(second, otherOfFirst);
            Assertions.assertSame(first, otherOfSecond);
            Assertions.assertNull(otherOfDuplicate);
        }

        @Test
        public void aChildWithoutRecordedSiblingHasNoSibling() {
            // given
            final FakeProcedure procedure = new FakeProcedure(this::onlyChildOf);
            lastIteration = 1;

            // when
            kernel.execute(criterion, procedure);

            // then
            final Recombination recombination = (Recombination) firstRelationshipOf(1, 2);
            final Recombination other = recombination.getOther();

            Assertions.assertNull(other);
        }

        /**
         * @return Iteration 0 with the members 1 and 2, iteration 1 with the first of two siblings twice and
         *   the second one.
         */
        private Population duplicatedChildOf(final int number, final List<Candidate> previous) {
            if(number == 0) {
                return membersOneAndTwo();
            }

            final Object pair = new Object();
            final List<Candidate> reversed = previous.reversed();
            final Lineage firstRecombination = Lineage.recombination(previous, pair);
            final Lineage secondRecombination = Lineage.recombination(reversed, pair);
            final Candidate first = member(3, firstRecombination);
            final Candidate second = member(4, secondRecombination);

            return inOneRank(first, first, second);
        }

        /**
         * @return Iteration 0 with the members 1 and 2, iteration 1 with one child of a recombination whose
         *   sibling is not recorded.
         */
        private Population onlyChildOf(final int number, final List<Candidate> previous) {
            if(number == 0) {
                return membersOneAndTwo();
            }

            final Object pair = new Object();
            final Lineage recombination = Lineage.recombination(previous, pair);
            final Candidate child = member(3, recombination);

            return Population.of(child);
        }

        /**
         * @return Iteration 0 with the members 1 and 2, iteration 1 with the two children of one
         *   recombination.
         */
        private Population siblingsOf(final int number, final List<Candidate> previous) {
            if(number == 0) {
                return membersOneAndTwo();
            }

            final Object pair = new Object();
            final List<Candidate> reversed = previous.reversed();
            final Lineage firstRecombination = Lineage.recombination(previous, pair);
            final Lineage secondRecombination = Lineage.recombination(reversed, pair);
            final Candidate first = member(3, firstRecombination);
            final Candidate second = member(4, secondRecombination);

            return inOneRank(first, second);
        }

        @Test
        public void theirRecombinationsReferToEachOther() {
            // given
            final FakeProcedure procedure = new FakeProcedure(this::siblingsOf);
            lastIteration = 1;

            // when
            kernel.execute(criterion, procedure);

            // then
            final Recombination first = (Recombination) firstRelationshipOf(1, 2);
            final Recombination second = (Recombination) firstRelationshipOf(1, 3);
            final Recombination otherOfFirst = first.getOther();
            final Recombination otherOfSecond = second.getOther();

            Assertions.assertSame(second, otherOfFirst);
            Assertions.assertSame(first, otherOfSecond);
        }
    }

    @Nested
    @DisplayName("given lineages, ranks or members that do not fit")
    class InvalidParts {
        @Test
        public void aLineageMustFitItsKind() {
            // given
            final Candidate first = member(1, Lineage.NONE);
            final Candidate second = member(2, Lineage.NONE);
            final List<Candidate> two = List.of(first, second);
            final List<Candidate> one = List.of(first);
            final List<Candidate> none = List.of();
            final Map<String, Object> noProperties = Map.of();
            final Object pair = new Object();

            // when
            final Executable mutationOfTwo = () -> new Lineage(Lineage.Kind.MUTATION, two);
            final Executable noneWithAPredecessor = () -> new Lineage(Lineage.Kind.NONE, one);
            final Executable replacementOfNothing = () -> new Lineage(Lineage.Kind.REPLACEMENT, none);
            final Executable propertyOfNone = () -> Lineage.NONE.withProperty("reason", "none");
            final Executable mutationWithAPair = () -> new Lineage(Lineage.Kind.MUTATION, one, noProperties, pair);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, mutationOfTwo);
            Assertions.assertThrows(IllegalArgumentException.class, noneWithAPredecessor);
            Assertions.assertThrows(IllegalArgumentException.class, replacementOfNothing);
            Assertions.assertThrows(IllegalArgumentException.class, propertyOfNone);
            Assertions.assertThrows(IllegalArgumentException.class, mutationWithAPair);
        }

        @Test
        public void aMemberMustBeEvaluated() {
            // given
            final TypedEObject input = Mockito.mock(TypedEObject.class);
            final Candidate unevaluated = new Candidate(input, Lineage.NONE);
            final List<Candidate> members = List.of(unevaluated);
            final List<List<Integer>> ranks = oneRank(1);

            // when
            final Executable creation = () -> new Population(members, ranks);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }

        @Test
        public void aRankMustReferToMembers() {
            // given
            final Candidate member = member(1, Lineage.NONE);
            final List<Candidate> members = List.of(member);
            final List<Integer> rank = List.of(1);
            final List<List<Integer>> ranks = List.of(rank);

            // when
            final Executable creation = () -> new Population(members, ranks);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }
    }

    @Nested
    @DisplayName("given a member that replaces a previous member")
    class Replacing {
        private final FakeProcedure procedure = new FakeProcedure(this::populationOf);

        @Test
        public void anUndefinedPropertyIsRejected() {
            // given
            Mockito.doThrow(new IllegalStateException("not defined"))
                   .when(recorder)
                   .requireProperty("reason", PropertyScope.RELATIONSHIP, "too old");

            // when
            final Executable execution = () -> kernel.execute(criterion, procedure);

            // then
            Assertions.assertThrows(IllegalStateException.class, execution);
        }

        /**
         * @return Iteration 0 with the member 1, iteration 1 with a replacement of its survivor with the
         *   relationship property {@code reason} and the individual property {@code age}.
         */
        private Population populationOf(final int number, final List<Candidate> previous) {
            if(number == 0) {
                final Candidate first = member(1, Lineage.NONE);

                return Population.of(first);
            }

            final Candidate survivor = previous.getFirst()
                                               .survivor();
            final Lineage replacing = Lineage.replacement(survivor)
                                             .withProperty("reason", "too old");
            final Candidate replacement = member(2, replacing);
            replacement.setProperty("age", 0L);

            return Population.of(replacement);
        }

        @BeforeEach
        public void setUp() {
            lastIteration = 1;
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
        public void theReplacementRefersToTheReplacedIndividualWithItsProperties() {
            // when
            kernel.execute(criterion, procedure);

            // then
            final IndividualRecord replacement = individualOf(1, 1);
            final Relationship relationship = replacement.getRelationships()
                                                         .getFirst();
            final List<Integer> targets = targetIds(relationship);
            final List<Integer> expectedTargets = List.of(0);
            final Object reason = relationship.getProperties()
                                              .get("reason");
            final Object age = replacement.getProperties()
                                          .get("age");

            Assertions.assertInstanceOf(Replacement.class, relationship);
            Assertions.assertEquals(expectedTargets, targets);
            Assertions.assertEquals("too old", reason);
            Assertions.assertEquals(0L, age);
        }
    }

    @Nested
    @DisplayName("given members influenced by a member of two iterations before")
    class Influenced {
        /**
         * The member of iteration 0 (id 0), which influences the member of iteration 2.
         */
        private Candidate origin;

        @Test
        public void anUnchangedCopyStandsForItsOriginal() {
            // given
            final FakeProcedure procedure = procedure(this::unchangedCopyOf);

            // when
            kernel.execute(criterion, procedure);

            // then
            final Relationship influence = individualOf(2, 2).getRelationships()
                                                             .get(1);
            final List<Integer> targets = targetIds(influence);
            final List<Integer> expectedTargets = List.of(0);

            Assertions.assertEquals(expectedTargets, targets);
        }

        @Test
        public void aTargetOfAnEarlierExecutionIsRejected() {
            // given: the origin of a first execution
            final FakeProcedure firstExecution = procedure(List::of);
            kernel.execute(criterion, firstExecution);
            final Candidate ofTheFirstExecution = origin;
            final List<Candidate> targetsOfTheFirstExecution = List.of(ofTheFirstExecution);
            final FakeProcedure secondExecution = procedure(candidate -> targetsOfTheFirstExecution);

            // when
            final IllegalStateException exception = Assertions.assertThrows(IllegalStateException.class,
                                                                            () -> kernel.execute(criterion,
                                                                                                 secondExecution));

            // then
            final String message = exception.getMessage();
            final boolean isNotRecorded = message.contains("not a recorded individual");

            Assertions.assertTrue(isNotRecorded, message);
        }

        @Test
        public void aTargetThatIsNotRecordedIsRejected() {
            // given: a candidate of no iteration
            final Candidate unrecorded = member(4, Lineage.NONE);
            final List<Candidate> unrecordedTargets = List.of(unrecorded);
            final FakeProcedure procedure = procedure(candidate -> unrecordedTargets);

            // when
            final Executable execution = () -> kernel.execute(criterion, procedure);

            // then
            Assertions.assertThrows(IllegalStateException.class, execution);
        }

        @Test
        public void furtherPropertiesOfTheInfluenceAreRecordedAndChecked() {
            // given
            final Map<String, Object> properties = Map.of("weight", 0.5);
            final FakeProcedure procedure = procedure(List::of, properties);

            // when
            kernel.execute(criterion, procedure);

            // then
            final Relationship influence = individualOf(2, 2).getRelationships()
                                                             .get(1);
            final Object weight = influence.getProperties()
                                           .get("weight");

            Assertions.assertEquals(0.5, weight);
            Mockito.verify(recorder, Mockito.times(2)).requireProperty("weight", PropertyScope.RELATIONSHIP, 0.5);
        }

        /**
         * @return Iteration 0 samples the origin (id 0), iteration 1 mutates it (id 1), iteration 2
         *   mutates that member in a step (id 2) under the influence of the targets the function
         *   returns, with the given properties.
         */
        private Population influencedPopulation(final int number, final List<Candidate> previous,
                                                final Function<Candidate, List<Candidate>> targets,
                                                final Map<String, Object> properties) {
            if(number == 0) {
                origin = member(1, Lineage.NONE);

                return Population.of(origin);
            }

            final Candidate predecessor = previous.getFirst();
            final Lineage lineage = Lineage.mutation(predecessor);
            if(number == 1) {
                final Candidate mutated = member(2, lineage);

                return Population.of(mutated);
            }

            final List<Candidate> influencing = targets.apply(origin);
            final Lineage.Influence influence = new Lineage.Influence("personal-best", influencing, properties);
            final Lineage influenced = lineage.withInfluence(influence);
            final Candidate moved = member(3, influenced);
            final List<Candidate> outputs = List.of(moved);
            final ExecutedStep step = new ExecutedStep("Adaption", "move", outputs);
            final List<ExecutedStep> steps = List.of(step);
            final List<List<Integer>> ranks = oneRank(1);

            return new Population(outputs, ranks, steps);
        }

        /**
         * @return The procedure of {@link #influencedPopulation}.
         */
        private FakeProcedure procedure(final Function<Candidate, List<Candidate>> targets,
                                        final Map<String, Object> properties) {
            return new FakeProcedure((number, previous) -> influencedPopulation(number, previous, targets,
                                                                                properties));
        }

        private FakeProcedure procedure(final Function<Candidate, List<Candidate>> targets) {
            final Map<String, Object> noProperties = Map.of();

            return procedure(targets, noProperties);
        }

        private List<Relationship> relationshipsInTheStep() {
            final List<IterationStep> steps = iterations.get(2)
                                                        .getSteps();
            final UnorderedIterationStep step = (UnorderedIterationStep) steps.getFirst();

            return step.getIndividuals()
                       .getFirst()
                       .getRelationships();
        }

        @Test
        public void theInfluenceIsRecordedBesidesTheMainRelationshipAndRefersToTheEarlierIndividual() {
            // given
            final FakeProcedure procedure = procedure(List::of);

            // when
            kernel.execute(criterion, procedure);

            // then
            final List<Relationship> relationships = individualOf(2, 2).getRelationships();
            final int numberOfRelationships = relationships.size();
            final Relationship mutation = relationships.get(0);
            final Relationship influence = relationships.get(1);
            final List<Integer> mutationTargets = targetIds(mutation);
            final List<Integer> influenceTargets = targetIds(influence);
            final List<Integer> expectedMutationTargets = List.of(1);
            final List<Integer> expectedInfluenceTargets = List.of(0);
            final Object role = influence.getProperties()
                                         .get(Lineage.INFLUENCE_ROLE);

            Assertions.assertEquals(2, numberOfRelationships);
            Assertions.assertInstanceOf(Mutation.class, mutation);
            Assertions.assertEquals(expectedMutationTargets, mutationTargets);
            Assertions.assertInstanceOf(Influence.class, influence);
            Assertions.assertEquals(expectedInfluenceTargets, influenceTargets);
            Assertions.assertEquals("personal-best", role);
        }

        @Test
        public void theRoleIsCheckedByTheRecorder() {
            // given
            final FakeProcedure procedure = procedure(List::of);

            // when
            kernel.execute(criterion, procedure);

            // then: once for the final version and once for the steps version
            Mockito.verify(recorder, Mockito.times(2))
                   .requireProperty(Lineage.INFLUENCE_ROLE, PropertyScope.RELATIONSHIP, "personal-best");
        }

        @Test
        public void theStepsVersionRecordsTheInfluenceToo() {
            // given
            final FakeProcedure procedure = procedure(List::of);

            // when
            kernel.execute(criterion, procedure);

            // then
            final List<Relationship> relationships = relationshipsInTheStep();
            final Relationship influence = relationships.get(1);
            final List<Integer> targets = targetIds(influence);
            final List<Integer> expectedTargets = List.of(0);

            Assertions.assertInstanceOf(Influence.class, influence);
            Assertions.assertEquals(expectedTargets, targets);
        }

        /**
         * @return An unchanged copy of the candidate as the only target.
         */
        private List<Candidate> unchangedCopyOf(final Candidate candidate) {
            final Candidate copy = candidate.copy();

            return List.of(copy);
        }
    }

    @Nested
    @DisplayName("given a member that refers to an unchanged copy of a previous member")
    class CopiedPredecessor {
        /**
         * @return Iteration 0 with the member 1, iteration 1 with a mutation of a copy of a copy of it.
         */
        private Population populationOf(final int number, final List<Candidate> previous) {
            if(number == 0) {
                final Candidate first = member(1, Lineage.NONE);

                return Population.of(first);
            }

            final Candidate copy = previous.getFirst()
                                           .copy()
                                           .copy();
            final Lineage mutation = Lineage.mutation(copy);
            final Candidate mutated = member(2, mutation);

            return Population.of(mutated);
        }

        @Test
        public void theCopyStandsForItsOriginal() {
            // given: the previous member 0 is copied twice, the new member mutates the copy
            final FakeProcedure procedure = new FakeProcedure(this::populationOf);
            lastIteration = 1;

            // when
            kernel.execute(criterion, procedure);

            // then
            final Relationship relationship = firstRelationshipOf(1, 1);
            final List<Integer> targets = targetIds(relationship);
            final List<Integer> expectedTargets = List.of(0);

            Assertions.assertInstanceOf(Mutation.class, relationship);
            Assertions.assertEquals(expectedTargets, targets);
        }
    }

    @Nested
    @DisplayName("given steps with outputs")
    class StepOutputs {
        @Test
        public void anIndividualOfSeveralStepsIsACopyWithTheSameValues() {
            // when
            final IndividualRecord mutated = inStep(2, 0);
            final IndividualRecord evaluated = inStep(3, 0);

            // then
            final TypedEObject inputOfMutated = mutated.getInput();
            final TypedEObject inputOfEvaluated = evaluated.getInput();
            final TypedEObject outputOfMutated = mutated.getOutput();
            final TypedEObject outputOfEvaluated = evaluated.getOutput();
            final List<Double> fitnessOfMutated = mutated.getFitness();
            final List<Double> fitnessOfEvaluated = evaluated.getFitness();

            Assertions.assertNotSame(mutated, evaluated);
            Assertions.assertSame(inputOfMutated, inputOfEvaluated);
            Assertions.assertSame(outputOfMutated, outputOfEvaluated);
            Assertions.assertEquals(fitnessOfMutated, fitnessOfEvaluated);
        }

        @Test
        public void anUnevaluatedOutputHasNoOutput() {
            // when
            final IndividualRecord unevaluated = inStep(2, 1);

            // then
            final TypedEObject output = unevaluated.getOutput();
            final List<Double> fitness = unevaluated.getFitness();
            final List<Double> noFitness = List.of();

            Assertions.assertNull(output);
            Assertions.assertEquals(noFitness, fitness);
        }

        @Test
        public void everyStepHoldsItsOutputsWithIdsInTheOrderOfTheirFirstOccurrence() {
            // when
            final List<String> descriptions = steps().stream()
                                                     .map(IterationStep::getDescription)
                                                     .toList();
            final List<Integer> idsOfTheSelection = idsOfStep(0);
            final List<Integer> idsOfTheRecombination = idsOfStep(1);
            final List<Integer> idsOfTheMutation = idsOfStep(2);
            final List<Integer> idsOfTheEvaluation = idsOfStep(3);
            final List<Integer> idsOfTheReplacement = idsOfStep(4);
            final List<Integer> idsOfTheAdjustment = idsOfStep(5);
            final List<Integer> idsOfTheMembers = idsOfIteration(1);

            // then
            final List<String> expectedDescriptions = List.of("Selection: select", "Adaption: recombine",
                                                              "Adaption: mutate", "FitnessCalculation: evaluate",
                                                              "Acceptance: replace", "ParameterAdjustment: adjust");
            final List<Integer> expectedIdsOfTheSelection = List.of(2, 3);
            final List<Integer> expectedIdsOfTheRecombination = List.of(4);
            final List<Integer> expectedIdsOfTheMutation = List.of(5, 6);
            final List<Integer> expectedIdsOfTheEvaluation = List.of(5);
            final List<Integer> expectedIdsOfTheReplacement = List.of(5, 2);
            final List<Integer> noIds = List.of();
            final List<Integer> expectedIdsOfTheMembers = List.of(2, 5);

            Assertions.assertEquals(expectedDescriptions, descriptions);
            Assertions.assertEquals(expectedIdsOfTheSelection, idsOfTheSelection);
            Assertions.assertEquals(expectedIdsOfTheRecombination, idsOfTheRecombination);
            Assertions.assertEquals(expectedIdsOfTheMutation, idsOfTheMutation);
            Assertions.assertEquals(expectedIdsOfTheEvaluation, idsOfTheEvaluation);
            Assertions.assertEquals(expectedIdsOfTheReplacement, idsOfTheReplacement);
            Assertions.assertEquals(noIds, idsOfTheAdjustment);
            Assertions.assertEquals(expectedIdsOfTheMembers, idsOfTheMembers);
        }

        /**
         * @return The first relationship of the individual at the index in the step of iteration 1.
         */
        private Relationship firstRelationshipInStep(final int step, final int index) {
            return inStep(step, index).getRelationships()
                                      .getFirst();
        }

        private List<Integer> idsOfStep(final int step) {
            final UnorderedIterationStep unordered = (UnorderedIterationStep) steps().get(step);

            return unordered.getIndividuals()
                            .stream()
                            .map(Individual::getId)
                            .toList();
        }

        private IndividualRecord inStep(final int step, final int index) {
            final UnorderedIterationStep unordered = (UnorderedIterationStep) steps().get(step);

            return unordered.getIndividuals()
                            .get(index);
        }

        /**
         * @return Iteration 0 samples a (id 0) and b (id 1). Iteration 1 selects the survivor of a twice
         *   (ids 2, 3), recombines it with the survivor of b, which occurs in no step, into r
         *   (4), mutates r into m (5) and creates u (6), which is not evaluated, evaluates m and
         *   keeps m and the survivor of a.
         */
        private Population populationOf(final int number, final List<Candidate> previous) {
            if(number == 0) {
                final Candidate a = member(1, Lineage.NONE);
                final Candidate b = member(2, Lineage.NONE);
                final List<Candidate> sampled = List.of(a, b);
                final ExecutedStep sample = new ExecutedStep("Initialization", "sample", sampled);
                final List<ExecutedStep> steps = List.of(sample);
                final List<List<Integer>> ranks = oneRank(2);

                return new Population(sampled, ranks, steps);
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
            final Evaluation evaluation = evaluation(3);
            mutated.evaluate(evaluation);

            final TypedEObject unevaluatedInput = Mockito.mock(TypedEObject.class);
            final Lineage mutationOfA = Lineage.mutation(parentA);
            final Candidate unevaluated = new Candidate(unevaluatedInput, mutationOfA);

            final List<Candidate> selected = List.of(parentA, parentA);
            final List<Candidate> recombinedChildren = List.of(recombined);
            final List<Candidate> mutatedChildren = List.of(mutated, unevaluated);
            final List<Candidate> evaluatedChildren = List.of(mutated);
            final List<Candidate> accepted = List.of(mutated, parentA);
            final List<Candidate> adjusted = List.of();
            final List<ExecutedStep> steps = List.of(new ExecutedStep("Selection", "select", selected),
                                                     new ExecutedStep("Adaption", "recombine", recombinedChildren),
                                                     new ExecutedStep("Adaption", "mutate", mutatedChildren),
                                                     new ExecutedStep("FitnessCalculation", "evaluate",
                                                                      evaluatedChildren),
                                                     new ExecutedStep("Acceptance", "replace", accepted),
                                                     new ExecutedStep("ParameterAdjustment", "adjust", adjusted));
            final List<Integer> firstRank = List.of(0);
            final List<Integer> secondRank = List.of(1);
            final List<List<Integer>> ranks = List.of(firstRank, secondRank);
            final List<Candidate> members = List.of(mutated, parentA);

            return new Population(members, ranks, steps);
        }

        @BeforeEach
        public void setUp() {
            lastIteration = 1;
            final FakeProcedure procedure = new FakeProcedure(this::populationOf);

            kernel.execute(criterion, procedure);
        }

        private List<IterationStep> steps() {
            return iterations.get(1)
                             .getSteps();
        }

        @Test
        public void theRanksRelateTheMembersToThePreviousIteration() {
            // when
            final Relationship recombination = firstRelationshipOf(1, 5);
            final Relationship identity = firstRelationshipOf(1, 2);
            final IndividualRecord replacedInTheStep = inStep(4, 0);
            final IndividualRecord member = individualOf(1, 5);

            // then
            final List<Integer> recombinationTargets = targetIds(recombination);
            final List<Integer> identityTargets = targetIds(identity);
            final List<Integer> expectedRecombinationTargets = List.of(0, 1);
            final List<Integer> expectedIdentityTargets = List.of(0);

            Assertions.assertInstanceOf(Recombination.class, recombination);
            Assertions.assertEquals(expectedRecombinationTargets, recombinationTargets);
            Assertions.assertInstanceOf(Identity.class, identity);
            Assertions.assertEquals(expectedIdentityTargets, identityTargets);
            Assertions.assertNotSame(replacedInTheStep, member);
        }

        @Test
        public void theStepsRelateEveryIndividualToItsDirectPredecessor() {
            // when: the selected survivor stands for a, the survivor of b that occurs in no step for b
            final Relationship firstSelection = firstRelationshipInStep(0, 0);
            final Relationship secondSelection = firstRelationshipInStep(0, 1);
            final Relationship recombination = firstRelationshipInStep(1, 0);
            final Relationship mutation = firstRelationshipInStep(2, 0);
            final Relationship mutationOfA = firstRelationshipInStep(2, 1);

            // then
            final List<Integer> secondSelectionTargets = targetIds(secondSelection);
            final List<Integer> recombinationTargets = targetIds(recombination);
            final List<Integer> mutationTargets = targetIds(mutation);
            final List<Integer> mutationOfATargets = targetIds(mutationOfA);
            final List<Integer> expectedSecondSelectionTargets = List.of(0);
            final List<Integer> expectedRecombinationTargets = List.of(1, 2);
            final List<Integer> expectedMutationTargets = List.of(4);
            final List<Integer> expectedMutationOfATargets = List.of(2);

            Assertions.assertInstanceOf(Identity.class, firstSelection);
            Assertions.assertEquals(expectedSecondSelectionTargets, secondSelectionTargets);
            Assertions.assertInstanceOf(Recombination.class, recombination);
            Assertions.assertEquals(expectedRecombinationTargets, recombinationTargets);
            Assertions.assertInstanceOf(Mutation.class, mutation);
            Assertions.assertEquals(expectedMutationTargets, mutationTargets);
            Assertions.assertEquals(expectedMutationOfATargets, mutationOfATargets);
        }

        @Test
        public void withoutAReaderOfTheStepsTheIterationsHaveNoStepsAndTheSameIds() {
            // given
            final List<Iteration> withSteps = List.copyOf(iterations);
            iterations.clear();
            readsSteps = false;
            final OptimisationRun withoutStepReader = kernel();
            final FakeProcedure procedure = new FakeProcedure(this::populationOf);

            // when
            withoutStepReader.execute(criterion, procedure);

            // then
            final List<IterationStep> stepsOfIterationZero = iterations.get(0)
                                                                       .getSteps();
            final List<IterationStep> stepsOfIterationOne = iterations.get(1)
                                                                      .getSteps();
            final List<IterationStep> noSteps = List.of();
            final Iteration iterationZeroWithSteps = withSteps.get(0);
            final Iteration iterationOneWithSteps = withSteps.get(1);
            final List<Integer> idsOfIterationZeroWithSteps = idsOf(iterationZeroWithSteps);
            final List<Integer> idsOfIterationOneWithSteps = idsOf(iterationOneWithSteps);
            final List<Integer> idsOfIterationZero = idsOfIteration(0);
            final List<Integer> idsOfIterationOne = idsOfIteration(1);
            final Relationship recombination = firstRelationshipOf(1, 5);
            final Relationship identity = firstRelationshipOf(1, 2);
            final List<Integer> recombinationTargets = targetIds(recombination);
            final List<Integer> identityTargets = targetIds(identity);
            final List<Integer> expectedRecombinationTargets = List.of(0, 1);
            final List<Integer> expectedIdentityTargets = List.of(0);

            Assertions.assertEquals(noSteps, stepsOfIterationZero);
            Assertions.assertEquals(noSteps, stepsOfIterationOne);
            Assertions.assertEquals(idsOfIterationZeroWithSteps, idsOfIterationZero);
            Assertions.assertEquals(idsOfIterationOneWithSteps, idsOfIterationOne);
            Assertions.assertEquals(expectedRecombinationTargets, recombinationTargets);
            Assertions.assertEquals(expectedIdentityTargets, identityTargets);
        }
    }

    @Nested
    @DisplayName("given a run with a real recorder and the times of the run")
    class RunTimesOfTheRun {
        /**
         * 2026-12-28T10:00:00Z in milliseconds since 1970-01-01T00:00:00Z.
         */
        private static final long START = 1_798_452_000_000L;

        /**
         * The iterations the statistics writer received.
         */
        private final List<Iteration> added = new ArrayList<>();

        /**
         * The execution metrics when the statistics writer started.
         */
        private Map<String, Number> metricsAtStart;

        /**
         * The execution metrics when the statistics writer wrote.
         */
        private Map<String, Number> metricsAtWrite;

        /**
         * The nanoseconds of the monotonic source, one millisecond more at every read.
         */
        private long nanoseconds;

        private final ExecutionRecorder realRecorder = new ExecutionRecorder();

        /**
         * The kernel of the run, which has executed once.
         */
        private OptimisationRun timedKernel;

        @Test
        public void aSecondExecutionInTheSameRunScopeFails() {
            // given
            final FakeProcedure procedure = new FakeProcedure(this::singleMember);

            // when
            final IllegalStateException exception = Assertions.assertThrows(IllegalStateException.class,
                                                                            () -> timedKernel.execute(criterion,
                                                                                                      procedure));

            // then
            final String message = exception.getMessage();
            final boolean namesTheRule = message.contains("the kernel runs once per run scope");
            Assertions.assertTrue(namesTheRule, message);
        }

        /**
         * @return The end of every iteration the statistics writer received, in their order.
         */
        private List<Number> endsOfTheIterations() {
            return added.stream()
                        .map(Iteration::getMetrics)
                        .map(metrics -> metrics.get(RunTimes.ITERATION_END))
                        .toList();
        }

        @Test
        public void everyIterationHasItsEndWhenTheWriterReceivesIt() {
            // when
            final List<Number> ends = endsOfTheIterations();

            // then
            final List<Number> expected = List.of(START + 1, START + 2, START + 3);
            Assertions.assertEquals(expected, ends);
        }

        /**
         * @return A copy of the execution metrics of the run.
         */
        private Map<String, Number> executionMetrics() {
            final Map<String, Number> metrics = realRecorder.getExecution()
                                                            .getMetrics()
                                                            .map();

            return new LinkedHashMap<>(metrics);
        }

        /**
         * @return The next nanoseconds of the monotonic source.
         */
        private long nextNanoseconds() {
            nanoseconds += 1_000_000L;

            return nanoseconds;
        }

        /**
         * Runs iterations 0 to 2 on a kernel whose dispatcher and recorder are real and whose only metric
         *   contributor is the times of the run, with a clock that starts at {@link #START} and moves one
         *   millisecond at every read.
         */
        @BeforeEach
        public void runKernel() throws Exception {
            final RunTimes times = RunTimesFixtures.times(START, this::nextNanoseconds);
            RunTimesFixtures.defineContributions(realRecorder, times);
            realRecorder.beginExecution();

            final RunEventDispatcher dispatcher = new RunEventDispatcher(realRecorder, times);
            final IndividualIDGenerator ids = new IndividualIDGenerator();
            final StatisticsWriter writer = writer();
            timedKernel = new OptimisationRun(dispatcher, ids, realRecorder, writer, BestRecord.INSTANCE);
            final FakeProcedure procedure = new FakeProcedure(this::singleMember);

            timedKernel.execute(criterion, procedure);
        }

        /**
         * @return A population with a single new member whose value is the iteration number.
         */
        private Population singleMember(final int number, final List<Candidate> previous) {
            final Candidate member = member(number, Lineage.NONE);

            return Population.of(member);
        }

        @Test
        public void theRunDefinesTheThreeTimes() {
            // when
            final List<String> names = realRecorder.getExecution()
                                                   .getMetricDefinitions()
                                                   .stream()
                                                   .map(MetricDefinition::getName)
                                                   .toList();

            // then
            final List<String> expected = List.of(RunTimes.RUN_START, RunTimes.ITERATION_END, RunTimes.RUN_END);
            Assertions.assertEquals(expected, names);
        }

        @Test
        public void theStartAndTheEndOfTheRunAreRecordedWhenTheWriterWrites() {
            // then
            final Map<String, Number> expected = Map.of(RunTimes.RUN_START, START, RunTimes.RUN_END, START + 4);
            Assertions.assertEquals(expected, metricsAtWrite);
        }

        @Test
        public void theStartOfTheRunIsRecordedWhenTheWriterStarts() {
            // then
            final Map<String, Number> expected = Map.of(RunTimes.RUN_START, START);
            Assertions.assertEquals(expected, metricsAtStart);
        }

        @Test
        public void theTimesDoNotDecrease() {
            // given
            final Number start = metricsAtWrite.get(RunTimes.RUN_START);
            final Number end = metricsAtWrite.get(RunTimes.RUN_END);
            final List<Number> times = new ArrayList<>();
            times.add(start);
            times.addAll(endsOfTheIterations());
            times.add(end);

            // when
            final List<Long> values = times.stream()
                                           .map(Number::longValue)
                                           .toList();
            final List<Long> sorted = values.stream()
                                            .sorted()
                                            .toList();

            // then
            Assertions.assertEquals(sorted, values);
        }

        /**
         * @return A statistics writer that copies the execution metrics when it starts and writes, and keeps
         *   the iterations it receives.
         */
        private StatisticsWriter writer() {
            return new StatisticsWriter() {
                @Override
                public void add(final Iteration iteration) {
                    added.add(iteration);
                }

                @Override
                public StatisticsWriter init(final EObject configuration) {
                    return this;
                }

                @Override
                public void start() {
                    metricsAtStart = executionMetrics();
                }

                @Override
                public void write() {
                    metricsAtWrite = executionMetrics();
                }
            };
        }
    }

    /**
     * A procedure whose population of iteration {@code n} is given by a function.
     */
    private final class FakeProcedure implements SearchProcedure {
        /**
         * The iteration in which the budget runs out, -1 for none.
         */
        private int exhaustedInIteration = -1;

        private int iteration;

        /**
         * Creates the population of an iteration from its number and the members of the
         *   previous population.
         */
        private final BiFunction<Integer, List<Candidate>, Population> populations;

        private List<Candidate> previous = List.of();

        /**
         * The iteration that stops the search, -1 for none.
         */
        private int stopInIteration = -1;

        private FakeProcedure(final BiFunction<Integer, List<Candidate>, Population> populations) {
            this.populations = populations;
        }

        private void exhaustIn(final int iteration) {
            if(iteration == exhaustedInIteration) {
                throw new EvaluationBudgetExhaustedException(EvaluationSource.REAL, 3);
            }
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
        public TypedEObject toOptimisationSpace() {
            return null;
        }

        @Override
        public List<Object> toStatistics() {
            return List.of(value);
        }
    }
}
