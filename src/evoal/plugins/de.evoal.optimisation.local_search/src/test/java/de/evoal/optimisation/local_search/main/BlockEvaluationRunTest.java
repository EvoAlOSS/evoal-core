package de.evoal.optimisation.local_search.main;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import jakarta.enterprise.inject.Instance;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.impl.MinimalEObjectImpl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.Mockito;

import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.reproducibility.ReproducibilityProtocol;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;
import de.evoal.models.v202704.optimisation.execution.OptimisationValueWithDistance;
import de.evoal.models.v202704.optimisation.execution.impl.OptimisationFunctionImpl;
import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;
import de.evoal.optimisation.api.cdi.OptimisationComponentProducer;
import de.evoal.optimisation.api.evaluation.EvaluationBudgetExhaustedException;
import de.evoal.optimisation.api.evaluation.EvaluationExecutor;
import de.evoal.optimisation.api.evaluation.EvaluationService;
import de.evoal.optimisation.api.evaluation.EvaluationSource;
import de.evoal.optimisation.api.evaluation.ExhaustionPolicy;
import de.evoal.optimisation.api.events.RunEventDispatcher;
import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.execution.MetricContributor;
import de.evoal.optimisation.api.fitness.Evaluator;
import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessPipeline;
import de.evoal.optimisation.api.fitness.Goals;
import de.evoal.optimisation.api.model.InitialCandidatesProvider;
import de.evoal.optimisation.api.model.OptimisationValueComparator;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.ExecutedStep;
import de.evoal.optimisation.api.run.Population;
import de.evoal.optimisation.api.run.Progress;
import de.evoal.optimisation.api.run.RunClock;
import de.evoal.optimisation.api.run.RunTimes;
import de.evoal.optimisation.api.steps.EvaluateCandidates;
import de.evoal.optimisation.api.steps.Template;

import de.evoal.optimisation.local_search.api.accepting.AcceptingStrategy;
import de.evoal.optimisation.local_search.api.evaluation.NeighbourEvaluation;
import de.evoal.optimisation.local_search.api.neighbour.NeighbourChoosingStrategy;
import de.evoal.optimisation.local_search.main.accepting.HillClimberStrategy;
import de.evoal.optimisation.local_search.main.accepting.ThresholdAcceptingStrategy;
import de.evoal.optimisation.local_search.main.cooling.GeometricDecreaseFunction;
import de.evoal.optimisation.local_search.main.evaluation.BlockEvaluation;
import de.evoal.optimisation.local_search.main.evaluation.SequentialEvaluation;
import de.evoal.optimisation.local_search.main.neighbour.FixedSteps;
import de.evoal.optimisation.local_search.main.neighbour.MooreNeighbourhoodStrategy;
import de.evoal.optimisation.local_search.main.neighbour.NumberNeighbours;
import de.evoal.optimisation.local_search.main.neighbour.OneExchangeNeighbourhoodStrategy;

/**
 * Local searches with {@code 'block-evaluation'} and {@code 'sequential-evaluation'} on the template of
 *   {@link LocalSearchAlgorithm}, with real neighbourhoods, accepting strategies, the real {@link Evaluator} and
 *   {@link EvaluationService}, and a deterministic optimisation function. The fixtures are built from the
 *   exported API of optimisation.api. A run is described by its moves (the member after every iteration) and by
 *   the outputs of every step, in their order, with their values and the discarded ones marked.
 */
public class BlockEvaluationRunTest {
    /**
     * The description of the step that evaluates in blocks.
     */
    private static final String IN_BLOCKS = "evaluate the offered candidates in blocks until one is accepted";

    /**
     * The largest number of iterations of a run, enough for every search to end by itself.
     */
    private static final int MAXIMUM_ITERATIONS = 100;

    /**
     * The minimum of the function.
     */
    private static final double[] OPTIMUM = {1.3, -2.2};

    /**
     * The seed of the runs.
     */
    private static final long SEED = 42;

    /**
     * The boundaries of the search variables, [-5, 5].
     */
    private final FeatureBoundaries boundaries = new FeatureBoundaries();

    /**
     * The objective {@code y}.
     */
    private final EAttribute objective;

    /**
     * The optimisation space: {@code y}.
     */
    private final Space optimisationSpace = space("y");

    /**
     * The features of the search space.
     */
    private final List<EAttribute> searchFeatures;

    /**
     * The search space: {@code x:0} and {@code x:1} in [-5, 5].
     */
    private final Space searchSpace = space("x:0", "x:1");

    public BlockEvaluationRunTest() {
        searchFeatures = searchSpace.getEClass()
                                    .getEAllAttributes();
        objective = optimisationSpace.getEClass()
                                     .getEAllAttributes()
                                     .getFirst();

        final FeatureBoundaries.Boundaries interval = new FeatureBoundaries.Boundaries(-5.0, true, 5.0, true);
        searchFeatures.forEach(feature -> boundaries.add(feature, interval));
    }

    /**
     * @return The accepting strategy: {@code 'hill-climber'} or {@code 'threshold-accepting'} with the initial
     *   threshold 2 and a {@code 'geometric-decrease'} of 0.5.
     */
    private static AcceptingStrategy acceptingStrategy(final Strategy strategy) throws Exception {
        if(strategy == Strategy.HILL_CLIMBER) {
            return new HillClimberStrategy();
        }

        final GeometricDecreaseFunction decrease = new GeometricDecreaseFunction();
        inject(decrease, "rate", 0.5);

        final ThresholdAcceptingStrategy thresholdAccepting = new ThresholdAcceptingStrategy();
        inject(thresholdAccepting, "decreasingFunction", decrease);
        inject(thresholdAccepting, "initialThreshold", 2.0);
        inject(thresholdAccepting, "threshold", 2.0);

        return thresholdAccepting;
    }

    /**
     * @return The searches of the comparison with {@code 'sequential-evaluation'}: every neighbourhood, accepting
     *   strategy, block size 1, 2, 3 and 8, and a start inside the boundaries or at a corner.
     */
    private static Stream<Arguments> configurations() {
        final List<Arguments> configurations = new ArrayList<>();
        for(final Neighbourhood neighbourhood : Neighbourhood.values()) {
            for(final Strategy strategy : Strategy.values()) {
                for(final int blockSize : new int[] {1, 2, 3, 8}) {
                    configurations.add(Arguments.of(neighbourhood, strategy, blockSize, Start.INSIDE));
                    configurations.add(Arguments.of(neighbourhood, strategy, blockSize, Start.AT_A_CORNER));
                }
            }
        }

        return configurations.stream();
    }

    /**
     * @return The description of a candidate: its input and its value, and whether it is discarded.
     */
    private String describe(final Candidate candidate) {
        final String input = describeInput(candidate.input());
        final Object value = candidate.value()
                                      .toStatistics()
                                      .getFirst();
        final boolean discarded = candidate.properties()
                                           .containsKey(EvaluateCandidates.DISCARDED);

        return input + " = " + value + (discarded ? " discarded" : "");
    }

    /**
     * @return The values of the search variables of the input.
     */
    private String describeInput(final TypedEObject input) {
        return searchFeatures.stream()
                             .map(input::eGet)
                             .map(String::valueOf)
                             .collect(Collectors.joining(", ", "(", ")"));
    }

    /**
     * @return The outputs of the step, described.
     */
    private String describeOutputs(final ExecutedStep step) {
        return step.description() + ": " + step.outputs()
                                               .stream()
                                               .map(this::describe)
                                               .collect(Collectors.joining("; "));
    }

    private static EvaluationService evaluationService(final OptimisationFunction function,
                                                      final RandomService randomService,
                                                      final EvaluationExecutor executor,
                                                      final ExecutionRecorder recorder,
                                                      final long budget) throws Exception {
        final OptimisationComponentProducer componentProducer = Mockito.mock(OptimisationComponentProducer.class);
        Mockito.when(componentProducer.create(OptimisationFunction.class,
                                              OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION,
                                              "algorithm.optimisation-function"))
               .thenReturn(function);

        final EvaluationService service = new EvaluationService();
        final RunTimes times = fixedTimes();
        final RunEventDispatcher events = new RunEventDispatcher(recorder, times);
        inject(service, "componentProducer", componentProducer);
        inject(service, "randomService", randomService);
        inject(service, "executor", executor);
        inject(service, "events", events);
        inject(service, "recorder", recorder);

        @SuppressWarnings("unchecked")
        final Instance<MetricContributor> contributors = Mockito.mock(Instance.class, Mockito.CALLS_REAL_METHODS);
        Mockito.doAnswer(invocation -> List.<MetricContributor>of(service).iterator())
               .when(contributors)
               .iterator();
        inject(recorder, "contributors", contributors);
        inject(recorder, "reproducibility", new ReproducibilityProtocol());

        recorder.defineContributions();
        if(budget > 0) {
            service.limit(EvaluationSource.REAL, budget, ExhaustionPolicy.CUT_OFF);
        }
        recorder.beginExecution();

        return service;
    }

    /**
     * @return The times of a run whose clock stands still at 1970-01-01T00:00:00Z, since the test does not publish the
     *   start of the run.
     */
    private static RunTimes fixedTimes() {
        final Clock wall = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);
        final RunClock clock = new RunClock(wall, () -> 0L);

        return new RunTimes(clock);
    }

    /**
     * Sets a field that CDI or the configuration would set.
     */
    private static void inject(final Object target, final String name, final Object value) throws Exception {
        Class<?> type = target.getClass();
        while(type != null) {
            try {
                final Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                field.set(target, value);

                return;
            } catch(final NoSuchFieldException e) {
                type = type.getSuperclass();
            }
        }

        throw new NoSuchFieldException(name);
    }

    /**
     * @return The neighbourhood: {@code 'moore-neighbourhood'} with the step 1 for both variables, or
     *   {@code 'one-exchange-neighbourhood'} with {@code 'fixed-steps'} of 1.
     */
    private NeighbourChoosingStrategy neighbourhood(final Neighbourhood neighbourhood,
                                                    final boolean randomOrder,
                                                    final RandomService randomService) throws Exception {
        final RandomGenerator random = randomService.random("test/neighbour-order");

        if(neighbourhood == Neighbourhood.MOORE) {
            final TypedEObject stepValues = searchSpace.newEObject();
            searchFeatures.forEach(feature -> stepValues.eSet(feature, 1.0));

            final MooreNeighbourhoodStrategy moore = new MooreNeighbourhoodStrategy();
            inject(moore, "space", searchSpace);
            inject(moore, "stepValues", stepValues);
            inject(moore, "boundaries", boundaries);
            inject(moore, "random", random);
            inject(moore, "randomOrder", randomOrder);

            return moore;
        }

        final Map<EStructuralFeature, Double> steps = searchFeatures.stream()
                                                                    .collect(Collectors.toMap(feature -> feature,
                                                                                              feature -> 1.0));
        final Constructor<FixedSteps> stepsConstructor = FixedSteps.class.getDeclaredConstructor(FeatureBoundaries.class,
                                                                                                 Map.class);
        stepsConstructor.setAccessible(true);
        final FixedSteps fixedSteps = stepsConstructor.newInstance(boundaries, steps);

        final Constructor<OneExchangeNeighbourhoodStrategy> constructor =
                OneExchangeNeighbourhoodStrategy.class.getDeclaredConstructor(Space.class,
                                                                              NumberNeighbours.class,
                                                                              boolean.class,
                                                                              RandomGenerator.class);
        constructor.setAccessible(true);

        return constructor.newInstance(searchSpace, fixedSteps, randomOrder, random);
    }

    /**
     * @return The neighbour evaluation: {@code 'sequential-evaluation'} for block size 0, otherwise
     *   {@code 'block-evaluation'} with the block size.
     */
    private static NeighbourEvaluation neighbourEvaluation(final int blockSize) throws Exception {
        if(blockSize == 0) {
            return new SequentialEvaluation();
        }

        final BlockEvaluation blocks = new BlockEvaluation();
        inject(blocks, "blockSize", blockSize);

        return blocks;
    }

    /**
     * Runs a local search on the template of {@link LocalSearchAlgorithm} until it ends by itself, after
     *   {@link #MAXIMUM_ITERATIONS} or when the budget runs out.
     */
    private RunResult run(final Search search) throws Exception {
        final RandomService randomService = RandomService.withSeed(SEED);
        final TestFunction function = new TestFunction(search.delayed());
        final EvaluationExecutor executor = EvaluationExecutor.withThreads(search.threads());
        final ExecutionRecorder recorder = new ExecutionRecorder();
        final EvaluationService evaluationService = evaluationService(function, randomService, executor, recorder,
                                                                      search.budget());
        final Goals goals = new Goals(List.of());
        final FitnessPipeline pipeline = new FitnessPipeline(goals, List.of());
        final Evaluator evaluator = new Evaluator(evaluationService, pipeline, new MinimiseObjective());

        final AcceptingStrategy acceptingStrategy = acceptingStrategy(search.strategy());
        final NeighbourChoosingStrategy neighbourStrategy = neighbourhood(search.neighbourhood(),
                                                                          search.randomOrder(),
                                                                          randomService);
        final NeighbourEvaluation neighbourEvaluation = neighbourEvaluation(search.blockSize());
        final InitialCandidatesProvider provider = new StartPoint(search.start());

        final LocalSearchAlgorithm algorithm = new LocalSearchAlgorithm();
        inject(algorithm, "acceptingStrategy", acceptingStrategy);
        inject(algorithm, "evaluator", evaluator);
        inject(algorithm, "neighbourEvaluation", neighbourEvaluation);
        inject(algorithm, "neighbourStrategy", neighbourStrategy);
        inject(algorithm, "provider", provider);

        final List<String> moves = new ArrayList<>();
        final List<String> steps = new ArrayList<>();
        try {
            final Template template = algorithm.template();
            final RunTimes times = fixedTimes();
            final RunEventDispatcher events = new RunEventDispatcher(recorder, times);
            template.initialise(events);
            record(template, moves, steps);

            for(int iteration = 1; iteration <= MAXIMUM_ITERATIONS; ++iteration) {
                final Progress progress = runIteration(template, iteration, moves, steps);
                if(progress == Progress.STOP) {
                    break;
                }
            }
        } finally {
            executor.shutdown();
        }

        final long evaluations = evaluationService.numberOfEvaluations(EvaluationSource.REAL);

        return new RunResult(moves, steps, evaluations, function.threads);
    }

    /**
     * Runs an iteration and records it, also when the budget interrupts it.
     *
     * @return Whether the search goes on, {@code STOP} also for an interrupted iteration.
     */
    private Progress runIteration(final Template template,
                                                  final int iteration,
                                                  final List<String> moves,
                                                  final List<String> steps) {
        try {
            final Progress progress = template.iterate(iteration);
            record(template, moves, steps);

            return progress;
        } catch(final EvaluationBudgetExhaustedException e) {
            // an interrupted iteration makes no move
            final List<String> noMoves = new ArrayList<>();
            record(template, noMoves, steps);

            return Progress.STOP;
        }
    }

    /**
     * Records the member and the outputs of the steps since the last population.
     */
    private void record(final Template template, final List<String> moves, final List<String> steps) {
        final Population population = template.population();
        final Candidate member = population.members()
                                           .getFirst();
        final String move = describe(member);
        moves.add(move);
        population.steps()
                  .stream()
                  .map(this::describeOutputs)
                  .forEach(steps::add);
    }

    private static Space space(final String... names) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        EcoreFactory.eINSTANCE.createEPackage()
                              .getEClassifiers()
                              .add(eClass);

        for(final String name : names) {
            final EAttribute feature = EcoreFactory.eINSTANCE.createEAttribute();
            feature.setName(name);
            feature.setEType(EcorePackage.Literals.EDOUBLE);
            eClass.getEStructuralFeatures()
                  .add(feature);
        }

        return new Space(eClass);
    }

    @Nested
    @DisplayName("given the fixed neighbour order")
    class FixedOrder {
        @ParameterizedTest
        @MethodSource("de.evoal.optimisation.local_search.main.BlockEvaluationRunTest#configurations")
        public void blocksMakeTheMovesOfTheSequentialEvaluationWithMoreEvaluations(final Neighbourhood neighbourhood,
                                                                                    final Strategy strategy,
                                                                                    final int blockSize,
                                                                                    final Start start)
                throws Exception {
            // given
            final Search sequential = Search.of(neighbourhood, strategy, false, 0, start);
            final Search blocks = Search.of(neighbourhood, strategy, false, blockSize, start);

            // when
            final RunResult sequentialRun = run(sequential);
            final RunResult blockRun = run(blocks);

            // then
            final int numberOfMoves = sequentialRun.moves().size();
            final long sequentialEvaluations = sequentialRun.evaluations();
            final long blockEvaluations = blockRun.evaluations();
            final boolean evaluatedInBlocks = blockRun.steps()
                                                      .stream()
                                                      .anyMatch(step -> step.startsWith(IN_BLOCKS));

            Assertions.assertTrue(numberOfMoves > 2, () -> "only " + numberOfMoves + " moves");
            Assertions.assertTrue(evaluatedInBlocks);
            Assertions.assertEquals(sequentialRun.moves(), blockRun.moves());
            Assertions.assertTrue(blockEvaluations >= sequentialEvaluations,
                                  () -> blockEvaluations + " < " + sequentialEvaluations);
        }

        @Test
        public void blocksOfFourWithACutOffBudgetMakeAPrefixOfTheMovesOfTheSequentialEvaluation() throws Exception {
            // given
            final Search sequential = Search.of(Neighbourhood.MOORE, Strategy.HILL_CLIMBER, false, 0, Start.INSIDE);
            final Search blocks = Search.of(Neighbourhood.MOORE, Strategy.HILL_CLIMBER, false, 4, Start.INSIDE)
                                        .withBudget(15);

            // when
            final RunResult sequentialRun = run(sequential);
            final RunResult blockRun = run(blocks);

            // then
            final List<String> blockMoves = blockRun.moves();
            final int numberOfBlockMoves = blockMoves.size();
            final List<String> prefix = sequentialRun.moves()
                                                     .subList(0, numberOfBlockMoves);

            Assertions.assertTrue(numberOfBlockMoves < sequentialRun.moves().size());
            Assertions.assertEquals(prefix, blockMoves);
            Assertions.assertEquals(15, blockRun.evaluations());
        }
    }

    @Nested
    @DisplayName("given the random neighbour order")
    class RandomOrder {
        @Test
        public void blockSizeOneMakesTheMovesOutputsAndEvaluationsOfTheSequentialEvaluation() throws Exception {
            // given
            final Search sequential = Search.of(Neighbourhood.MOORE, Strategy.THRESHOLD_ACCEPTING, true, 0,
                                                Start.INSIDE);
            final Search blocks = Search.of(Neighbourhood.MOORE, Strategy.THRESHOLD_ACCEPTING, true, 1, Start.INSIDE);

            // when
            final RunResult sequentialRun = run(sequential);
            final RunResult blockRun = run(blocks);

            // then
            final List<String> sequentialSteps = withoutDescriptions(sequentialRun.steps());
            final List<String> blockSteps = withoutDescriptions(blockRun.steps());

            Assertions.assertEquals(sequentialRun.moves(), blockRun.moves());
            Assertions.assertEquals(sequentialSteps, blockSteps);
            Assertions.assertEquals(sequentialRun.evaluations(), blockRun.evaluations());
        }

        @Test
        public void blocksOfFourWithACutOffBudgetMakeAPrefixOfTheMovesWithoutABudget() throws Exception {
            // given
            final Search unlimited = Search.of(Neighbourhood.ONE_EXCHANGE, Strategy.THRESHOLD_ACCEPTING, true, 4,
                                               Start.INSIDE);
            final Search limited = unlimited.withBudget(10);

            // when
            final RunResult unlimitedRun = run(unlimited);
            final RunResult limitedRun = run(limited);

            // then
            final List<String> limitedMoves = limitedRun.moves();
            final int numberOfLimitedMoves = limitedMoves.size();
            final List<String> prefix = unlimitedRun.moves()
                                                    .subList(0, numberOfLimitedMoves);

            Assertions.assertTrue(numberOfLimitedMoves < unlimitedRun.moves().size());
            Assertions.assertEquals(prefix, limitedMoves);
            Assertions.assertEquals(10, limitedRun.evaluations());
        }

        @ParameterizedTest
        @ValueSource(ints = {2, 8})
        public void blocksOfFourDoNotDependOnTheNumberOfThreads(final int numberOfThreads) throws Exception {
            // given
            final Search search = Search.of(Neighbourhood.MOORE, Strategy.THRESHOLD_ACCEPTING, true, 4, Start.INSIDE)
                                        .withDelays();
            final Search parallelSearch = search.withThreads(numberOfThreads);

            // when
            final RunResult sequentialRun = run(search);
            final RunResult parallelRun = run(parallelSearch);

            // then
            final Set<String> threads = parallelRun.threads();
            final boolean hasDiscarded = parallelRun.steps()
                                                    .stream()
                                                    .anyMatch(step -> step.contains("discarded"));

            Assertions.assertTrue(threads.size() > 1, () -> "evaluated on " + threads);
            Assertions.assertTrue(hasDiscarded);
            Assertions.assertEquals(sequentialRun.moves(), parallelRun.moves());
            Assertions.assertEquals(sequentialRun.steps(), parallelRun.steps());
            Assertions.assertEquals(sequentialRun.evaluations(), parallelRun.evaluations());
        }

        /**
         * @return The step outputs without the descriptions of the steps, which name the mode of the evaluation.
         */
        private static List<String> withoutDescriptions(final List<String> steps) {
            return steps.stream()
                        .map(step -> step.substring(step.indexOf(": ") + 2))
                        .toList();
        }
    }

    /**
     * The neighbourhoods of the runs.
     */
    enum Neighbourhood {
        MOORE,
        ONE_EXCHANGE
    }

    /**
     * The start points of the runs.
     */
    enum Start {
        /**
         * The point (4.0, 3.0).
         */
        INSIDE,

        /**
         * The corner (5.0, -5.0) of the boundaries.
         */
        AT_A_CORNER
    }

    /**
     * The accepting strategies of the runs.
     */
    enum Strategy {
        HILL_CLIMBER,
        THRESHOLD_ACCEPTING
    }

    /**
     * Minimises {@code y}: the optimisation value is {@code -y}.
     */
    private final class MinimiseObjective implements OptimisationValueComparator {
        @Override
        public OptimisationValueComparator init(final EObject configuration) {
            return this;
        }

        @Override
        public OptimisationValue toValue(final TypedEObject objectives, final Fitness fitness) {
            final double value = (Double) objectives.eGet(objective);

            return new TestValue(-value);
        }
    }

    /**
     * The result of a run.
     *
     * @param moves The member after the initialisation and after every iteration.
     * @param steps The outputs of every step, in execution order.
     * @param evaluations The number of evaluations.
     * @param threads The names of the threads that evaluated.
     */
    private record RunResult(List<String> moves, List<String> steps, long evaluations, Set<String> threads) {
    }

    /**
     * A local search of the test.
     *
     * @param neighbourhood The neighbourhood.
     * @param strategy The accepting strategy.
     * @param randomOrder Whether the neighbours have a random order.
     * @param blockSize The block size of {@code 'block-evaluation'}, 0 for {@code 'sequential-evaluation'}.
     * @param start The start point.
     * @param budget The number of evaluations of a cut-off budget, 0 without a budget.
     * @param threads The number of threads.
     * @param delayed Whether every evaluation waits a random time.
     */
    private record Search(Neighbourhood neighbourhood, Strategy strategy, boolean randomOrder, int blockSize,
                          Start start, long budget, int threads, boolean delayed) {
        static Search of(final Neighbourhood neighbourhood, final Strategy strategy, final boolean randomOrder,
                         final int blockSize, final Start start) {
            return new Search(neighbourhood, strategy, randomOrder, blockSize, start, 0, 1, false);
        }

        Search withBudget(final long evaluations) {
            return new Search(neighbourhood, strategy, randomOrder, blockSize, start, evaluations, threads, delayed);
        }

        Search withDelays() {
            return new Search(neighbourhood, strategy, randomOrder, blockSize, start, budget, threads, true);
        }

        Search withThreads(final int numberOfThreads) {
            return new Search(neighbourhood, strategy, randomOrder, blockSize, start, budget, numberOfThreads,
                              delayed);
        }
    }

    /**
     * Provides the start point.
     */
    private final class StartPoint implements InitialCandidatesProvider {
        private final Start start;

        StartPoint(final Start start) {
            this.start = start;
        }

        @Override
        public Stream<TypedEObject> create() {
            final TypedEObject point = searchSpace.newEObject();
            final boolean atACorner = start == Start.AT_A_CORNER;
            point.eSet(searchFeatures.get(0), atACorner ? 5.0 : 4.0);
            point.eSet(searchFeatures.get(1), atACorner ? -5.0 : 3.0);

            return Stream.of(point);
        }

        @Override
        public InitialCandidatesProvider init(final EObject configuration) {
            return this;
        }
    }

    /**
     * A thread-safe function: the squared distance of the candidate from {@link #OPTIMUM}. A delayed one waits
     *   up to 2 ms per evaluation, chosen independently of the seed, so the evaluations of a batch end in another
     *   order in every run. It records the threads that evaluated.
     */
    private final class TestFunction extends OptimisationFunctionImpl {
        private final boolean delayed;

        private final Set<String> threads = ConcurrentHashMap.newKeySet();

        TestFunction(final boolean delayed) {
            this.delayed = delayed;
        }

        @Override
        public TypedEObject evaluate(final TypedEObject candidate) {
            final String thread = Thread.currentThread()
                                        .getName();
            threads.add(thread);
            if(delayed) {
                waitRandomly();
            }

            double value = 0.0;
            for(int i = 0; i < OPTIMUM.length; ++i) {
                final double x = (Double) candidate.eGet(searchFeatures.get(i));
                final double difference = x - OPTIMUM[i];
                value += difference * difference;
            }

            final TypedEObject output = optimisationSpace.newEObject();
            output.eSet(objective, value);

            return output;
        }

        @Override
        public boolean isThreadSafe() {
            return true;
        }

        /**
         * Waits up to 2 ms, chosen independently of the seed.
         */
        private static void waitRandomly() {
            final int milliseconds = ThreadLocalRandom.current()
                                                      .nextInt(3);
            try {
                Thread.sleep(milliseconds);
            } catch(final InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
        }
    }

    /**
     * An optimisation value with a single number and a distance, greater values are better.
     */
    private static final class TestValue extends MinimalEObjectImpl.Container
            implements OptimisationValueWithDistance {
        private final double value;

        TestValue(final double value) {
            this.value = value;
        }

        @Override
        public int compareTo(final OptimisationValue other) {
            return Double.compare(value, ((TestValue) other).value);
        }

        @Override
        public double distanceFrom(final OptimisationValue other) {
            return Math.abs(value - ((TestValue) other).value);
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

        @Override
        public String toString() {
            return Double.toString(value);
        }
    }
}
