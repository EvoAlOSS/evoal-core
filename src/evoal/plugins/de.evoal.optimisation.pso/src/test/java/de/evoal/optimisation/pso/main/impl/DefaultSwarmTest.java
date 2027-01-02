package de.evoal.optimisation.pso.main.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import de.evoal.core.api.random.RandomService;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.optimisation.api.evaluation.EvaluationBudgetExhaustedException;
import de.evoal.optimisation.api.evaluation.EvaluationExecutor;
import de.evoal.optimisation.api.evaluation.EvaluationSource;
import de.evoal.optimisation.api.fitness.BatchEvaluation;
import de.evoal.optimisation.api.fitness.Evaluation;
import de.evoal.optimisation.api.fitness.Evaluator;
import de.evoal.optimisation.api.model.InitialCandidatesProvider;
import de.evoal.optimisation.pso.api.optimiser.MoveInfluences;
import de.evoal.optimisation.pso.api.optimiser.Mover;
import de.evoal.optimisation.pso.api.optimiser.Topology;
import de.evoal.optimisation.pso.api.swarm.Particle;

public class DefaultSwarmTest {
    private final Evaluator evaluator = Mockito.mock(Evaluator.class);

    private final InitialCandidatesProvider provider = Mockito.mock(InitialCandidatesProvider.class);

    /**
     * The threads of the run, shut down after every test.
     */
    private final EvaluationExecutor executor = EvaluationExecutor.withThreads(4);

    private final RandomService randomService = RandomService.withSeed(42);

    private final DefaultSwarm swarm = new DefaultSwarm(evaluator, provider, randomService, executor);

    private final Space space;

    public DefaultSwarmTest() {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);
        final EAttribute x = EcoreFactory.eINSTANCE.createEAttribute();
        x.setName("x");
        x.setEType(EcorePackage.Literals.EDOUBLE);
        eClass.getEStructuralFeatures().add(x);
        space = new Space(eClass);
    }

    @AfterEach
    public void shutDown() {
        executor.shutdown();
    }

    /**
     * @return {@code n} particles whose positions are points of the space.
     */
    private Particle[] particles(final int n) {
        final Particle[] particles = new Particle[n];
        for(int i = 0; i < n; ++i) {
            final TypedEObject position = space.newEObject();
            particles[i] = Mockito.mock(Particle.class);
            Mockito.when(particles[i].getCurrentPosition()).thenReturn(position);
        }

        return particles;
    }

    @Nested
    @DisplayName("given an evaluation budget that runs out after two particles")
    class ExhaustedBudget {
        private final EvaluationBudgetExhaustedException exhaustion =
            new EvaluationBudgetExhaustedException(EvaluationSource.REAL, 2);

        @Test
        public void particlesBeyondTheBudgetUndoTheirMove() {
            // given
            final Particle[] particles = particles(4);
            swarm.setParticles(particles);
            final Evaluation first = TestFitness.evaluation(1.0);
            final Evaluation second = TestFitness.evaluation(2.0);
            final List<Evaluation> evaluations = List.of(first, second);
            Mockito.when(evaluator.evaluateAll(ArgumentMatchers.any()))
                   .thenReturn(new BatchEvaluation(evaluations, exhaustion));

            // when
            final EvaluationBudgetExhaustedException thrown =
                Assertions.assertThrows(EvaluationBudgetExhaustedException.class, swarm::evaluate);

            // then
            Assertions.assertSame(exhaustion, thrown);
            Mockito.verify(particles[0]).setCurrentEvaluation(first);
            Mockito.verify(particles[1]).setCurrentEvaluation(second);
            for(int i = 0; i < 4; ++i) {
                Mockito.verify(particles[i], Mockito.times(i < 2 ? 0 : 1)).undoMove();
            }
            Mockito.verify(particles[2], Mockito.never()).setCurrentEvaluation(ArgumentMatchers.any());
        }

        @Test
        public void theInitialSwarmConsistsOfTheEvaluatedParticles() {
            // given
            final List<TypedEObject> positions = new ArrayList<>();
            for(int i = 0; i < 4; ++i) {
                final TypedEObject position = space.newEObject();
                positions.add(position);
            }
            Mockito.when(provider.create()).thenAnswer(invocation -> positions.stream());
            final Mover mover = Mockito.mock(Mover.class);
            Mockito.when(mover.startVelocity(ArgumentMatchers.any(), ArgumentMatchers.any()))
                   .thenReturn(new double[1]);
            swarm.connect(mover, (particle, swarmSize) -> new int[] {particle}, 4);
            final Evaluation first = TestFitness.evaluation(1.0);
            final Evaluation second = TestFitness.evaluation(2.0);
            final List<Evaluation> evaluations = List.of(first, second);
            Mockito.when(evaluator.evaluateAll(positions)).thenReturn(new BatchEvaluation(evaluations, exhaustion));

            // when
            Assertions.assertThrows(EvaluationBudgetExhaustedException.class, swarm::initialise);

            // then
            final Particle[] particles = swarm.getParticles();
            Assertions.assertEquals(2, particles.length);
            for(int i = 0; i < 2; ++i) {
                final TypedEObject expectedPosition = positions.get(i);
                final TypedEObject position = particles[i].getCurrentPosition();
                final Evaluation expectedEvaluation = evaluations.get(i);
                final Evaluation evaluation = particles[i].getCurrentEvaluation();
                Assertions.assertSame(expectedPosition, position);
                Assertions.assertSame(expectedEvaluation, evaluation);
            }
        }
    }

    @Nested
    @DisplayName("given an evaluation budget that covers every particle")
    class SufficientBudget {
        @Test
        public void allParticlesAreEvaluatedAsOneBatch() {
            // given
            final Particle[] particles = particles(3);
            swarm.setParticles(particles);
            final Evaluation first = TestFitness.evaluation(1.0);
            final Evaluation second = TestFitness.evaluation(2.0);
            final Evaluation third = TestFitness.evaluation(3.0);
            final List<Evaluation> evaluations = List.of(first, second, third);
            Mockito.when(evaluator.evaluateAll(ArgumentMatchers.any()))
                   .thenReturn(new BatchEvaluation(evaluations, null));

            // when
            swarm.evaluate();

            // then
            final List<TypedEObject> positions = Stream.of(particles)
                                                       .map(Particle::getCurrentPosition)
                                                       .toList();
            Mockito.verify(evaluator).evaluateAll(positions);
            for(int i = 0; i < 3; ++i) {
                final Evaluation evaluation = evaluations.get(i);
                Mockito.verify(particles[i]).setCurrentEvaluation(evaluation);
                Mockito.verify(particles[i], Mockito.never()).undoMove();
            }
        }
    }

    @Nested
    @DisplayName("given a mover that draws the start velocity")
    class StartVelocity {
        private final Mover mover = Mockito.mock(Mover.class);

        private final List<TypedEObject> positions = List.of(space.newEObject(), space.newEObject());

        /**
         * Initialises a swarm of two particles, whose start velocity is one number of the random
         *   generator that the mover gets.
         */
        private Particle[] initialisedParticles() {
            Mockito.when(provider.create()).thenAnswer(invocation -> positions.stream());
            final Evaluation first = TestFitness.evaluation(1.0);
            final Evaluation second = TestFitness.evaluation(2.0);
            final List<Evaluation> evaluations = List.of(first, second);
            Mockito.when(evaluator.evaluateAll(positions)).thenReturn(new BatchEvaluation(evaluations, null));
            Mockito.when(mover.startVelocity(ArgumentMatchers.any(), ArgumentMatchers.any()))
                   .thenAnswer(invocation -> {
                       final RandomGenerator random = invocation.getArgument(1);
                       return new double[] {random.nextDouble()};
                   });
            swarm.connect(mover, (particle, swarmSize) -> new int[] {particle}, 2);
            swarm.initialise();

            return swarm.getParticles();
        }

        @Test
        public void everyParticleStartsWithTheVelocityOfItsPositionAndItsOwnRandomStream() {
            // when
            final Particle[] particles = initialisedParticles();

            // then
            final RandomService sameSeed = RandomService.withSeed(42);
            for(int id = 0; id < 2; ++id) {
                final double expected = sameSeed.random("de.evoal.optimisation.pso/particle-" + id).nextDouble();
                final double[] velocity = particles[id].getCurrentState().getVelocity();
                final TypedEObject position = positions.get(id);
                Assertions.assertArrayEquals(new double[] {expected}, velocity);
                Mockito.verify(mover).startVelocity(ArgumentMatchers.same(position), ArgumentMatchers.any());
            }
        }

        @Test
        public void theFirstMoveContinuesTheRandomStreamOfTheStartVelocity() {
            // given
            final Particle[] particles = initialisedParticles();
            final List<Double> drawnByTheMove = new ArrayList<>();
            Mockito.when(mover.moveParticle(ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any(),
                                            ArgumentMatchers.anyInt(), ArgumentMatchers.any()))
                   .thenAnswer(invocation -> {
                       final RandomGenerator random = invocation.getArgument(4);
                       final double number = random.nextDouble();
                       drawnByTheMove.add(number);
                       return MoveInfluences.NONE;
                   });

            // when
            particles[0].moveParticle(new Particle[] {particles[0]}, 1);

            // then
            final RandomService sameSeed = RandomService.withSeed(42);
            final RandomGenerator stream = sameSeed.random("de.evoal.optimisation.pso/particle-0");
            stream.nextDouble();
            final double secondNumber = stream.nextDouble();
            final List<Double> expected = List.of(secondNumber);
            Assertions.assertEquals(expected, drawnByTheMove);
        }
    }

    @Nested
    @DisplayName("given a swarm of 20 particles on the four threads of the run")
    class TwentyParticles {
        @Test
        public void everyParticleMovesOnceOnTheThreadsOfTheRun() {
            // given
            final Particle[] particles = particles(20);
            swarm.setParticles(particles);
            final Mover mover = Mockito.mock(Mover.class);
            swarm.connect(mover, (particle, swarmSize) -> new int[0], 20);

            final Set<String> threads = ConcurrentHashMap.newKeySet();
            for(final Particle particle : particles) {
                Mockito.doAnswer(invocation -> {
                           final String name = Thread.currentThread().getName();
                           return threads.add(name);
                       })
                       .when(particle)
                       .moveParticle(ArgumentMatchers.any(), ArgumentMatchers.eq(7));
            }

            // when
            swarm.move(7);

            // then
            for(final Particle particle : particles) {
                Mockito.verify(particle).moveParticle(ArgumentMatchers.any(), ArgumentMatchers.eq(7));
            }
            // the calling thread is one of the threads of the run
            final String caller = Thread.currentThread().getName();
            final boolean onTheThreadsOfTheRun = threads.stream()
                                                        .allMatch(name -> name.startsWith("evoal-evaluation-")
                                                                          || name.equals(caller));
            Assertions.assertTrue(onTheThreadsOfTheRun);
        }
    }

    @Nested
    @DisplayName("given a topology that records the swarm sizes it is asked for")
    class RecordingTopology {
        @Test
        public void theNeighboursAreComputedOnceAndAgainForNewParticles() {
            // given
            final List<Integer> swarmSizes = new ArrayList<>();
            final Topology topology = (particle, swarmSize) -> {
                swarmSizes.add(swarmSize);
                return new int[] {particle};
            };
            final Mover mover = Mockito.mock(Mover.class);
            swarm.connect(mover, topology, 2);

            // when
            final Particle[] initial = particles(2);
            swarm.setParticles(initial);
            swarm.move(1);
            swarm.move(2);
            final Particle[] replaced = particles(3);
            swarm.setParticles(replaced);
            swarm.move(3);

            // then
            final List<Integer> expectedSwarmSizes = List.of(2, 2, 3, 3, 3);
            Assertions.assertEquals(expectedSwarmSizes, swarmSizes);
            Mockito.verify(replaced[2]).moveParticle(new Particle[] {replaced[2]}, 3);
        }
    }
}
