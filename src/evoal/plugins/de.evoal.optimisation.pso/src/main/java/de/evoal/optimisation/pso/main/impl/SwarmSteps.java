package de.evoal.optimisation.pso.main.impl;

import java.util.List;

import lombok.extern.slf4j.Slf4j;

import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.steps.Acceptance;
import de.evoal.optimisation.api.steps.Adaption;
import de.evoal.optimisation.api.steps.Initialization;
import de.evoal.optimisation.api.steps.ParameterAdjustment;
import de.evoal.optimisation.api.steps.SearchState;
import de.evoal.optimisation.api.steps.FitnessCalculation;
import de.evoal.optimisation.api.steps.Step;

import de.evoal.optimisation.pso.api.optimiser.Swarm;

/**
 * The steps of particle swarm optimisation. The particles of the swarm (positions, velocities, personal bests) are the
 *   state of the algorithm, and the steps work on the swarm. The steps record no outputs: the candidates stay inside
 *   the swarm, and the members of an iteration record every particle with its lineage and influences
 *   ({@link SwarmPopulation}).
 */
@Slf4j
final class SwarmSteps {
    private SwarmSteps() {
    }

    /**
     * @return Creates the particles of the swarm at the initial positions and evaluates them as one batch, in parallel
     *   if the optimisation function allows it. If the budget runs out, the swarm consists of the particles of the
     *   first positions that it covers.
     */
    static Step initialise(final Swarm swarm) {
        return new Initialization() {
            @Override
            public String description() {
                return "create and evaluate the particles";
            }

            @Override
            public void execute(final SearchState state) {
                swarm.initialise();
            }
        };
    }

    /**
     * @return Adjusts the parameters of the swarm before the particles move, e.g., the direction of the
     *   attractive and repulsive swarm (ARPSO). The inertia is adjusted by the mover.
     */
    static Step adjust(final Swarm swarm) {
        return new ParameterAdjustment() {
            @Override
            public String description() {
                return "adjust the swarm";
            }

            @Override
            public void execute(final SearchState state) {
                final int iteration = state.getIteration();
                swarm.adjust(iteration);
            }
        };
    }

    /**
     * @return Moves every particle in parallel: its velocity is updated towards its personal and its neighbourhood
     *   best, then its position by the velocity.
     */
    static Step move(final Swarm swarm) {
        return new Adaption() {
            @Override
            public String description() {
                return "move the particles";
            }

            @Override
            public void execute(final SearchState state) {
                final int iteration = state.getIteration();
                log.debug("Moving the particles in iteration {}.", iteration);

                swarm.move(iteration);
            }
        };
    }

    /**
     * @return Evaluates the new positions of the particles as one batch, in parallel if the optimisation function
     *   allows it. If the budget runs out, the particles that are not evaluated undo their move.
     */
    static Step evaluate(final Swarm swarm) {
        return new FitnessCalculation() {
            @Override
            public String description() {
                return "evaluate the particles";
            }

            @Override
            public void execute(final SearchState state) {
                swarm.evaluate();
            }
        };
    }

    /**
     * @return Accepts the new positions as personal bests of the particles where they are
     *   better.
     */
    static Step updatePersonalBests(final Swarm swarm) {
        return new Acceptance() {
            @Override
            public String description() {
                return "update the personal bests";
            }

            @Override
            public void execute(final SearchState state) {
                swarm.updatePersonalBests();
            }

            /**
             * @return None: the particles stay in the swarm, the members of the iteration are its
             *   particles ({@link ParticleSwarmAlgorithm}), not the population of the search state.
             */
            @Override
            public List<Candidate> outputs(final SearchState state) {
                return List.of();
            }
        };
    }
}
