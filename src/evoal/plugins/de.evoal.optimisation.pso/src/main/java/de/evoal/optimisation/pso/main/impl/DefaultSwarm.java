/* %%
 *
 * This code is based on JPSO (https://github.com/jpr86/JPSO), an Apache 2.0
 *   licensed software by Jeff Ridder.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.evoal.optimisation.pso.main.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.random.RandomGenerator;
import java.util.stream.IntStream;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.ecore.misc.ConcurrentEClassAccess;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.optimisation.api.evaluation.EvaluationExecutor;
import de.evoal.optimisation.api.fitness.BatchEvaluation;
import de.evoal.optimisation.api.fitness.Evaluation;
import de.evoal.optimisation.api.fitness.Evaluator;
import de.evoal.optimisation.api.model.InitialCandidatesProvider;

import de.evoal.optimisation.pso.api.optimiser.Mover;
import de.evoal.optimisation.pso.api.optimiser.Swarm;
import de.evoal.optimisation.pso.api.optimiser.Topology;
import de.evoal.optimisation.pso.api.swarm.Particle;
import de.evoal.optimisation.pso.api.swarm.State;

/**
 * The swarm of the basic particle swarm optimisation (DL type {@code 'default-swarm'}): a
 *   fixed number of particles that move in parallel, each towards its personal best and the
 *   best of its neighbourhood ({@link Topology}), and are evaluated in parallel
 *   if the optimisation function allows it. Both use the threads of the run
 *   ({@link EvaluationExecutor}); since every particle draws from its own random stream and
 *   the evaluations from their task streams, the results do not depend on the threads.
 */
@Dependent
@Named("de.evoal.optimisation.pso.optimisation.default-swarm")
@Slf4j
public class DefaultSwarm implements Swarm {
    /**
     * The start of the names of the particles' random streams.
     */
    private static final String STREAM = "de.evoal.optimisation.pso";

    @Inject
    private AttributeHelper helper;

    /**
     * Moves the particles, given by the algorithm ({@link #connect}).
     */
    protected Mover mover;

    /**
     * The indexes of the neighbours of every particle, by particle index. Computed on the loop
     *   thread before the first move of the particles, {@code null} before.
     */
    private int[][] neighbourIds;

    /**
     * Decides which particles a particle learns from, given by the algorithm ({@link #connect}).
     */
    private Topology topology;

    /**
     * Evaluates the positions of the particles.
     */
    @Inject
    private Evaluator evaluator;

    @Getter
    protected Particle[] particles;

    @Inject @Named("initial")
    private InitialCandidatesProvider provider;

    @Inject
    private RandomService randomService;

    /**
     * The threads of the run.
     */
    @Inject
    private EvaluationExecutor executor;

    /**
     * Whether the class of the positions has been prepared for the moves on several threads.
     */
    private boolean preparedForThreads;

    /**
     * The start of the names of the particles' random streams: {@link #STREAM} and the path of
     *   the swarm's configuration ({@link RandomService#streamName}).
     */
    private String streamName = STREAM;

    /**
     * The number of particles, given by the algorithm ({@link #connect}).
     */
    private int sizeOfPopulation;

    /**
     * Creates the swarm for CDI, which injects its fields.
     */
    public DefaultSwarm() {
    }

    /**
     * Creates the swarm with its collaborators, for tests.
     *
     * @param evaluator Evaluates the positions of the particles.
     * @param provider Provides the start positions.
     * @param randomService Gives every particle its random stream.
     * @param executor The threads that move the particles.
     */
    DefaultSwarm(final Evaluator evaluator,
                 final InitialCandidatesProvider provider,
                 final RandomService randomService,
                 final EvaluationExecutor executor) {
        this.evaluator = evaluator;
        this.provider = provider;
        this.randomService = randomService;
        this.executor = executor;
    }

    @Override
    public void connect(final Mover mover, final Topology topology, final int sizeOfPopulation) {
        this.mover = mover;
        this.topology = topology;
        this.sizeOfPopulation = sizeOfPopulation;
    }

    /**
     * Names the random streams of the particles after the swarm's configuration.
     */
    @Override
    public Swarm init(final EObject configuration) throws InitializationException {
        streamName = RandomService.streamName(STREAM, configuration);

        return this;
    }

    /**
     * Moves the particles in the swarm, in parallel on the threads of the run.
     */
    @Override
    public void move(final int iteration) {
        prepareMove();

        final List<Callable<Void>> moves = new ArrayList<>(particles.length);
        for(int i = 0; i < particles.length; ++i) {
            final int index = i;

            moves.add(() -> {
                final Particle[] neighbours = getNeighbours(index);
                particles[index].moveParticle(neighbours, iteration);
                return null;
            });
        }

        executor.invokeAll(moves);
    }

    /**
     * @param index The index of a particle.
     * @return The particles that the particle learns from, in the order of the topology.
     */
    protected Particle[] getNeighbours(final int index) {
        return Arrays.stream(neighbourIds[index])
                     .mapToObj(neighbour -> particles[neighbour])
                     .toArray(Particle[]::new);
    }

    /**
     * Prepares the class of the positions for the moves on several threads and computes the
     *   neighbours of every particle from the topology, both on the loop thread and once, since
     *   the topology never changes during a run.
     */
    protected void prepareMove() {
        if(!preparedForThreads && particles.length > 0) {
            ConcurrentEClassAccess.prepare(particles[0].getCurrentPosition().eClass());
            preparedForThreads = true;
        }

        if(neighbourIds == null) {
            final int swarmSize = particles.length;
            neighbourIds = IntStream.range(0, swarmSize)
                                    .mapToObj(index -> topology.neighboursOf(index, swarmSize))
                                    .toArray(int[][]::new);
        }
    }

    /**
     * Replaces the particles. Their neighbours are computed again before the next move.
     *
     * @param particles The new particles.
     */
    public void setParticles(final Particle[] particles) {
        this.particles = particles;
        this.neighbourIds = null;
    }

    @Override
    public Particle [] getParticles() {
        final Particle [] result = new Particle[particles.length];

        System.arraycopy(particles, 0, result, 0, particles.length);

        return result;
    }

    /**
     * Evaluates the particles in the swarm as one batch and sets their current evaluation. If
     *   the evaluation budget runs out, the first particles that it covers keep their
     *   evaluation and the others undo their last move, as in a sequential evaluation.
     *
     * @throws de.evoal.optimisation.api.evaluation.EvaluationBudgetExhaustedException if the
     *   evaluation budget runs out.
     */
    @Override
    public void evaluate() {
        final List<TypedEObject> positions = Arrays.stream(particles)
                                                   .map(Particle::getCurrentPosition)
                                                   .toList();

        final BatchEvaluation batch = evaluator.evaluateAll(positions);
        final List<Evaluation> evaluations = batch.evaluations();
        for(int index = 0; index < evaluations.size(); ++index) {
            particles[index].setCurrentEvaluation(evaluations.get(index));
        }

        if(batch.isExhausted()) {
            undoMoves(evaluations.size());
            batch.rethrowExhaustion();
        }
    }

    @Override
    public void updatePersonalBests() {
        for(final Particle particle : particles) {
            final Evaluation current = particle.getCurrentEvaluation();
            final Evaluation best = particle.getBestEvaluation();

            if (current.value().isBetter(best.value())) {
                particle.setBestPosition(particle.getCurrentPosition());
                particle.setBestEvaluation(current);
            }
        }
    }

    /**
     * Creates the start positions of the initial swarm, evaluates them as one batch and
     *   creates a particle per evaluated position. If the evaluation budget runs out, the swarm
     *   consists of the particles of the first positions that it covers.
     *
     * @throws de.evoal.optimisation.api.evaluation.EvaluationBudgetExhaustedException if the
     *   evaluation budget runs out.
     */
    @Override
    public void initialise() {
        log.info("Initializing swarm with {} members.", sizeOfPopulation);

        final List<TypedEObject> positions = provider.create()
                                                     .limit(sizeOfPopulation)
                                                     .toList();

        final BatchEvaluation batch = evaluator.evaluateAll(positions);
        final List<Evaluation> evaluations = batch.evaluations();
        final List<Particle> created = new ArrayList<>(evaluations.size());
        for(int id = 0; id < evaluations.size(); ++id) {
            created.add(toParticle(id, positions.get(id), evaluations.get(id)));
        }
        final Particle[] swarm = created.toArray(Particle[]::new);
        setParticles(swarm);

        batch.rethrowExhaustion();
    }

    /**
     * Creates a particle at an evaluated position.
     *
     * @param id The id of the particle (its index in the swarm).
     * @param candidate The start position of the particle.
     * @param evaluation The evaluation of the start position.
     * @return The new particle.
     */
    private Particle toParticle(final int id, final TypedEObject candidate, final Evaluation evaluation) {
        final State start = new State(candidate, evaluation);
        final RandomGenerator random = randomService.random(streamName + "/particle-" + id);

        return new Particle(id, start, mover, random);
    }

    /**
     * Undoes the last move of the particles from the given index on.
     *
     * @param firstIndex The index of the first particle whose move is undone.
     */
    private void undoMoves(final int firstIndex) {
        Arrays.stream(particles, firstIndex, particles.length)
              .forEach(Particle::undoMove);
    }
}
