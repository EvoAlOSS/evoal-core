package de.evoal.optimisation.pso.main.impl;

import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import jakarta.enterprise.inject.Instance;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.Mockito;

import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.reproducibility.ReproducibilityProtocol;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;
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
import de.evoal.optimisation.api.fitness.FitnessStep;
import de.evoal.optimisation.api.fitness.Goal;
import de.evoal.optimisation.api.fitness.Goals;
import de.evoal.optimisation.api.model.InitialCandidatesProvider;
import de.evoal.optimisation.api.model.OptimisationValueComparator;
import de.evoal.optimisation.api.run.RunClock;
import de.evoal.optimisation.api.run.RunTimes;

import de.evoal.optimisation.pso.api.optimiser.MoveInfluences;
import de.evoal.optimisation.pso.api.swarm.Particle;
import de.evoal.optimisation.pso.main.mover.AttractiveRepulsiveMover;
import de.evoal.optimisation.pso.main.mover.InertiaWeightMover;
import de.evoal.optimisation.pso.main.mover.Movers;
import de.evoal.optimisation.pso.main.topology.RingTopology;
import de.evoal.optimisation.pso.main.topology.Topologies;

/**
 * The particles of a swarm do not depend on the number of threads that move and evaluate
 *   them. A {@link DefaultSwarm} with an {@link InertiaWeightMover} and an
 *   {@link AttractiveRepulsiveSwarm} with its mover run with a ring topology and random start
 *   velocities on the real evaluator and evaluation service. Its optimisation function needs a random time per
 *   evaluation, so the evaluations end in a different order in every run, and adds a random
 *   number of its task stream to the objective. The budget ends in the middle of a batch
 *   ({@code cut-off}), so the last particles undo their move.
 */
public class ParallelSwarmReproducibilityTest {
    private static final int SIZE_OF_SWARM = 8;

    /**
     * The number of neighbours of a particle on the ring.
     */
    private static final int NUMBER_OF_NEIGHBOURS = 2;

    /**
     * The budget of real evaluations. It ends in the middle of the batch of iteration 6.
     */
    private static final int BUDGET = 6 * SIZE_OF_SWARM + 3;

    /**
     * The search space: {@code x:0} and {@code x:1} in [-5, 5].
     */
    private final Space searchSpace = space("x:0", "x:1");

    /**
     * The optimisation space: {@code y}.
     */
    private final Space optimisationSpace = space("y");

    private final List<EAttribute> searchFeatures = searchSpace.getEClass().getEAllAttributes();

    private final EAttribute objective = optimisationSpace.getEClass().getEAllAttributes().getFirst();

    private static Space space(final String... names) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

        for(final String name : names) {
            final EAttribute feature = EcoreFactory.eINSTANCE.createEAttribute();
            feature.setName(name);
            feature.setEType(EcorePackage.Literals.EDOUBLE);
            eClass.getEStructuralFeatures().add(feature);
        }

        return new Space(eClass);
    }

    private static void inject(final Object target,
                               final Class<?> declaringClass,
                               final String name,
                               final Object value) throws Exception {
        final Field field = declaringClass.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    /**
     * A thread-safe function that needs between 1 and 5 ms per evaluation and computes
     *   {@code x0² + x1²} plus a random number of the evaluation's task stream. It records the
     *   threads that evaluated.
     */
    private final class DelayedFunction extends OptimisationFunctionImpl {
        private final RandomService randomService;

        private final Set<String> threads = ConcurrentHashMap.newKeySet();

        DelayedFunction(final RandomService randomService) {
            this.randomService = randomService;
        }

        @Override
        public boolean isThreadSafe() {
            return true;
        }

        @Override
        public TypedEObject evaluate(final TypedEObject candidate) {
            final String thread = Thread.currentThread().getName();
            threads.add(thread);
            waitRandomly();

            final EAttribute featureX0 = searchFeatures.get(0);
            final EAttribute featureX1 = searchFeatures.get(1);
            final double x0 = (Double) candidate.eGet(featureX0);
            final double x1 = (Double) candidate.eGet(featureX1);
            final double noise = randomService.taskRandom("test/noise").nextDouble();
            final double value = x0 * x0 + x1 * x1 + noise;

            final TypedEObject output = optimisationSpace.newEObject();
            output.eSet(objective, value);

            return output;
        }

        /**
         * Waits between 1 and 5 ms, chosen independently of the seed.
         */
        private static void waitRandomly() {
            final int milliseconds = ThreadLocalRandom.current().nextInt(1, 6);
            try {
                Thread.sleep(milliseconds);
            } catch(final InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
        }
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

            return new TestFitness(-value);
        }
    }

    /**
     * Provides random points of the search space.
     */
    private final class RandomPoints implements InitialCandidatesProvider {
        private final RandomGenerator random;

        RandomPoints(final RandomService randomService) {
            this.random = randomService.random("test/candidates");
        }

        @Override
        public InitialCandidatesProvider init(final EObject configuration) {
            return this;
        }

        @Override
        public Stream<TypedEObject> create() {
            return Stream.generate(this::randomPoint);
        }

        private TypedEObject randomPoint() {
            final TypedEObject point = searchSpace.newEObject();
            for(final EAttribute feature : searchFeatures) {
                final double value = random.nextDouble(-5.0, 5.0);
                point.eSet(feature, value);
            }

            return point;
        }
    }

    /**
     * The result of a run.
     *
     * @param states The states of the particles after every iteration.
     * @param threads The names of the threads that evaluated.
     */
    private record RunResult(List<String> states, Set<String> threads) {
    }

    /**
     * A swarm and the phase of its mover.
     *
     * @param swarm The swarm.
     * @param phase Describes whether the mover attracts or repels, empty for a mover that only
     *   attracts.
     */
    private record CreatedSwarm(DefaultSwarm swarm, Supplier<String> phase) {
    }

    /**
     * Creates a swarm with its mover and topology.
     */
    @FunctionalInterface
    private interface SwarmFactory {
        CreatedSwarm create(Evaluator evaluator, RandomService randomService, EvaluationExecutor executor)
            throws InitializationException;
    }

    /**
     * Initialises the swarm and moves it until the budget ends, with the steps of an iteration of
     *   the algorithm.
     */
    private RunResult runWithThreads(final int numberOfThreads, final SwarmFactory factory) throws Exception {
        final RandomService randomService = RandomService.withSeed(42);

        final DelayedFunction function = new DelayedFunction(randomService);
        final EvaluationExecutor executor = EvaluationExecutor.withThreads(numberOfThreads);
        final EvaluationService evaluationService = evaluationService(function, randomService, executor);
        final List<Goal> noGoals = List.of();
        final List<FitnessStep> noSteps = List.of();
        final FitnessPipeline pipeline = new FitnessPipeline(new Goals(noGoals), noSteps);
        final Evaluator evaluator = new Evaluator(evaluationService, pipeline, new MinimiseObjective());
        final CreatedSwarm created = factory.create(evaluator, randomService, executor);
        final DefaultSwarm swarm = created.swarm();

        final List<String> states = new ArrayList<>();
        try {
            swarm.initialise();
            final String initialState = describe(swarm);
            states.add(initialState);

            for(int iteration = 1; iteration <= 10; ++iteration) {
                swarm.adjust(iteration);
                final String phase = created.phase().get();
                states.add(phase);
                swarm.move(iteration);
                swarm.evaluate();
                swarm.updatePersonalBests();
                final String state = describe(swarm);
                states.add(state);
            }

            Assertions.fail("The budget should have ended the run.");
        } catch(final EvaluationBudgetExhaustedException e) {
            final String finalState = describe(swarm);
            states.add(finalState);
        } finally {
            executor.shutdown();
        }

        return new RunResult(states, function.threads);
    }

    private static EvaluationService evaluationService(final OptimisationFunction function,
                                                      final RandomService randomService,
                                                      final EvaluationExecutor executor) throws Exception {
        final OptimisationComponentProducer componentProducer = Mockito.mock(OptimisationComponentProducer.class);
        Mockito.when(componentProducer.create(OptimisationFunction.class,
                                              OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION,
                                              "algorithm.optimisation-function"))
               .thenReturn(function);

        final EvaluationService service = new EvaluationService();
        final ExecutionRecorder recorder = new ExecutionRecorder();
        inject(service, EvaluationService.class, "componentProducer", componentProducer);
        inject(service, EvaluationService.class, "randomService", randomService);
        inject(service, EvaluationService.class, "executor", executor);
        final RunTimes times = fixedTimes();
        final RunEventDispatcher events = new RunEventDispatcher(recorder, times);
        inject(service, EvaluationService.class, "events", events);
        inject(service, EvaluationService.class, "recorder", recorder);

        @SuppressWarnings("unchecked")
        final Instance<MetricContributor> contributors = Mockito.mock(Instance.class, Mockito.CALLS_REAL_METHODS);
        Mockito.doAnswer(invocation -> List.<MetricContributor>of(service).iterator())
               .when(contributors)
               .iterator();
        inject(recorder, ExecutionRecorder.class, "contributors", contributors);
        inject(recorder, ExecutionRecorder.class, "reproducibility", new ReproducibilityProtocol());

        recorder.defineContributions();
        service.limit(EvaluationSource.REAL, BUDGET, ExhaustionPolicy.CUT_OFF);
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
     * @return A default swarm with an inertia weight mover.
     */
    private CreatedSwarm defaultSwarm(final Evaluator evaluator,
                                      final RandomService randomService,
                                      final EvaluationExecutor executor) {
        final RandomPoints provider = new RandomPoints(randomService);
        final DefaultSwarm swarm = new DefaultSwarm(evaluator, provider, randomService, executor);
        final FeatureBoundaries boundaries = boundaries();
        final Map<String, Object> values = moverValues();
        final InertiaWeightMover mover = Movers.inertiaWeightMover(boundaries, searchSpace, values);
        final RingTopology ring = Topologies.ring(NUMBER_OF_NEIGHBOURS);
        swarm.connect(mover, ring, SIZE_OF_SWARM);

        return new CreatedSwarm(swarm, () -> "");
    }

    /**
     * @return An attractive and repulsive swarm with its mover. Its thresholds 0.45 and 0.49 lie
     *   above the diversity of the random start positions, so it repels from the first iteration.
     */
    private CreatedSwarm attractiveRepulsiveSwarm(final Evaluator evaluator,
                                                  final RandomService randomService,
                                                  final EvaluationExecutor executor) throws InitializationException {
        final RandomPoints provider = new RandomPoints(randomService);
        final EObject configuration = Mockito.mock(EObject.class);
        final AttributeHelper helper = Mockito.mock(AttributeHelper.class);
        Mockito.<Object>when(helper.lookup(configuration, "diversity-low")).thenReturn(0.45);
        Mockito.<Object>when(helper.lookup(configuration, "diversity-high")).thenReturn(0.49);
        final FeatureBoundaries swarmBoundaries = boundaries();
        final AttractiveRepulsiveSwarm swarm = new AttractiveRepulsiveSwarm(evaluator, provider, randomService,
                                                                            executor, swarmBoundaries, helper);
        swarm.init(configuration);

        final FeatureBoundaries moverBoundaries = boundaries();
        final Map<String, Object> values = moverValues();
        final AttractiveRepulsiveMover mover = Movers.attractiveRepulsiveMover(moverBoundaries, searchSpace, values);
        final RingTopology ring = Topologies.ring(NUMBER_OF_NEIGHBOURS);
        swarm.connect(mover, ring, SIZE_OF_SWARM);

        return new CreatedSwarm(swarm, () -> mover.getDirection() < 0 ? "repelling" : "attracting");
    }

    /**
     * @return The boundaries [-5, 5] of the search variables.
     */
    private FeatureBoundaries boundaries() {
        final FeatureBoundaries boundaries = new FeatureBoundaries();
        final FeatureBoundaries.Boundaries interval = new FeatureBoundaries.Boundaries(-5.0, true, 5.0, true);
        searchFeatures.forEach(feature -> boundaries.add(feature, interval));

        return boundaries;
    }

    /**
     * @return The configuration of a mover with the inertia from 0.9 to 0.4 within 10 iterations
     *   and c1 = c2 = 2 that bounces off the boundaries and draws the start velocities with
     *   {@code half-diff}.
     */
    private static Map<String, Object> moverValues() {
        final EEnumLiteral bounce = Movers.boundaryHandling("bounce");
        final EEnumLiteral halfDiff = Movers.velocityInitialisation("half-diff");

        return Map.of("boundary-handling", bounce,
                      "maximum-velocity-fraction", 1.0,
                      "velocity-initialisation", halfDiff,
                      "inertia-start", 0.9,
                      "inertia-end", 0.4,
                      "inertia-iterations", 10,
                      "c1", 2.0,
                      "c2", 2.0);
    }

    /**
     * @return The positions, velocities and values of the particles, their personal bests and
     *   the influences of their last moves.
     */
    private String describe(final DefaultSwarm swarm) {
        final Particle[] particles = swarm.getParticles();
        final Collector<CharSequence, ?, String> lines = Collectors.joining("\n");

        return Arrays.stream(particles)
                     .map(this::describe)
                     .collect(lines);
    }

    private String describe(final Particle particle) {
        final TypedEObject currentPosition = particle.getCurrentPosition();
        final String position = describe(currentPosition);
        final double[] currentVelocity = particle.getCurrentState().getVelocity();
        final String velocity = Arrays.toString(currentVelocity);
        final OptimisationValue value = particle.getCurrentEvaluation().value();
        final TypedEObject personalBest = particle.getBestPosition();
        final String bestPosition = describe(personalBest);
        final OptimisationValue bestValue = particle.getBestEvaluation().value();

        final MoveInfluences lastMove = particle.getLastMoveInfluences();
        final String influences = describe(lastMove);

        return position + " " + velocity + " " + value.toStatistics()
               + " best " + bestPosition + " " + bestValue.toStatistics()
               + " influences " + influences;
    }

    private static List<Integer> idsOf(final List<Particle> particles) {
        return particles.stream()
                        .map(Particle::getId)
                        .toList();
    }

    private static String describe(final MoveInfluences influences) {
        final Collector<CharSequence, ?, String> commaSeparated = Collectors.joining(", ");
        final String neighbours = influences.neighbours()
                                            .entrySet()
                                            .stream()
                                            .map(role -> {
                                                final List<Particle> particles = role.getValue();
                                                return role.getKey() + "=" + idsOf(particles);
                                            })
                                            .collect(commaSeparated);

        return (influences.usesPersonalBest() ? "personal-best " : "") + neighbours;
    }

    private String describe(final TypedEObject position) {
        final Collector<CharSequence, ?, String> tuple = Collectors.joining(", ", "(", ")");

        return searchFeatures.stream()
                             .map(position::eGet)
                             .map(String::valueOf)
                             .collect(tuple);
    }

    @Nested
    @DisplayName("given a default swarm with an inertia weight mover on a ring")
    class DefaultSwarmWithInertiaWeightMover {
        private final SwarmFactory factory = ParallelSwarmReproducibilityTest.this::defaultSwarm;

        @ParameterizedTest
        @ValueSource(ints = { 2, 8 })
        public void theParticlesDoNotDependOnTheThreads(final int numberOfThreads) throws Exception {
            // given
            final RunResult sequential = runWithThreads(1, factory);

            // when
            final RunResult parallel = runWithThreads(numberOfThreads, factory);

            // then
            final Set<String> threads = parallel.threads();
            final boolean onSeveralThreads = threads.size() > 1;
            final List<String> sequentialStates = sequential.states();
            final int numberOfStates = sequentialStates.size();
            final List<String> parallelStates = parallel.states();
            Assertions.assertTrue(onSeveralThreads, "evaluated on " + threads);
            Assertions.assertEquals(13, numberOfStates);
            Assertions.assertEquals(sequentialStates, parallelStates);
        }
    }

    @Nested
    @DisplayName("given an attractive and repulsive swarm that repels from the first iteration")
    class RepellingSwarm {
        private final SwarmFactory factory = ParallelSwarmReproducibilityTest.this::attractiveRepulsiveSwarm;

        @ParameterizedTest
        @ValueSource(ints = { 2, 8 })
        public void theRepellingParticlesDoNotDependOnTheThreads(final int numberOfThreads) throws Exception {
            // given
            final RunResult sequential = runWithThreads(1, factory);

            // when
            final RunResult parallel = runWithThreads(numberOfThreads, factory);

            // then
            final Set<String> threads = parallel.threads();
            final boolean onSeveralThreads = threads.size() > 1;
            final List<String> sequentialStates = sequential.states();
            final boolean repelled = sequentialStates.contains("repelling");
            final List<String> parallelStates = parallel.states();
            Assertions.assertTrue(onSeveralThreads, "evaluated on " + threads);
            Assertions.assertTrue(repelled, "the swarm never repelled");
            Assertions.assertEquals(sequentialStates, parallelStates);
        }
    }
}
