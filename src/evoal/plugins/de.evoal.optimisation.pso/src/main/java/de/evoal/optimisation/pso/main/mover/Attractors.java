package de.evoal.optimisation.pso.main.mover;

import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.pso.api.optimiser.MoveInfluences;
import de.evoal.optimisation.pso.api.swarm.Particle;
import de.evoal.optimisation.pso.api.swarm.State;

/**
 * The two positions that attract a particle in one move of the inertia weight and the
 *   constriction factor mover: its personal best and the best personal best of its neighbours.
 *
 * @param personalBest The personal best position of the particle.
 * @param neighbourhoodBest The neighbour with the best personal best.
 * @param neighbourhoodBestPosition The personal best position of that neighbour.
 */
record Attractors(TypedEObject personalBest, Particle neighbourhoodBest, TypedEObject neighbourhoodBestPosition) {
    /**
     * @return The personal bests of the move: the particle's own and the neighbourhood best.
     */
    MoveInfluences influences() {
        return MoveInfluences.personalAndNeighbourhoodBest(neighbourhoodBest);
    }

    /**
     * @param personalBest The best state the particle ever reached.
     * @param neighbours The neighbours of the particle.
     * @return The attractors of the particle.
     */
    static Attractors of(final State personalBest, final Particle[] neighbours) {
        final Particle neighbourhoodBest = Particle.getNeighbourhoodBest(neighbours);

        final TypedEObject personalBestPosition = personalBest.getPosition();
        final TypedEObject neighbourhoodBestPosition = neighbourhoodBest.getBestPosition();

        return new Attractors(personalBestPosition, neighbourhoodBest, neighbourhoodBestPosition);
    }
}
