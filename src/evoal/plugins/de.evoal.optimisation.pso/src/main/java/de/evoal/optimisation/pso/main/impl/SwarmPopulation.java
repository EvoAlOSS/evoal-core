package de.evoal.optimisation.pso.main.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import de.evoal.core.api.utils.TypedEObjects;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.api.fitness.Evaluation;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.Lineage;

import de.evoal.optimisation.pso.api.optimiser.MoveInfluences;
import de.evoal.optimisation.pso.api.swarm.Particle;

/**
 * Describes the particles of a swarm as members of a population of the run kernel. Every particle is a
 *   member, its index in the swarm is its index in the population. From the second
 *   population on, every member refers to the member of the same particle in the
 *   previous population: a mutation if the particle moved, an identity if its position
 *   has the same values.
 * <p>
 * A member also records the personal bests that the last move of its particle used, as
 *   influences ({@link Lineage#influences()}) on the members whose positions became these
 *   personal bests. Such a member can belong to any earlier population.
 * <p>
 * The swarm has to return its particles in the same order in every iteration.
 */
public class SwarmPopulation {
    /**
     * The evaluation of each particle's personal best when its member was chosen, by particle
     *   index. A different evaluation means that the swarm set a new personal best.
     */
    private final List<Evaluation> personalBestEvaluations = new ArrayList<>();

    /**
     * The member whose position is the personal best of each particle, by particle index, empty
     *   before the first population.
     */
    private final List<Candidate> personalBests = new ArrayList<>();

    /**
     * The members of the previous population, by particle index, empty before the first one.
     */
    private List<Candidate> previous = List.of();

    /**
     * @return A mutation if the position changed, otherwise an identity.
     */
    private Lineage lineageOf(final int particleIndex, final TypedEObject position) {
        final boolean hasPredecessor = particleIndex < previous.size();
        if(!hasPredecessor) {
            return Lineage.NONE;
        }

        final Candidate predecessor = previous.get(particleIndex);
        final TypedEObject predecessorPosition = predecessor.input();
        final boolean moved = !TypedEObjects.haveSameValues(predecessorPosition, position);

        return moved ? Lineage.mutation(predecessor) : Lineage.identity(predecessor);
    }

    /**
     * Creates the members of the particles' current states and remembers them for the
     *   lineage of the next population.
     *
     * @param particles The particles of the swarm, in the same order in every iteration.
     * @return The members, by particle index.
     */
    public List<Candidate> toMembers(final Particle[] particles) {
        final List<Candidate> members = new ArrayList<>();

        for(int index = 0; index < particles.length; ++index) {
            final Particle particle = particles[index];
            final TypedEObject position = particle.getCurrentPosition();
            final Evaluation evaluation = particle.getCurrentEvaluation();
            final Lineage lineage = lineageOf(index, position);
            final Lineage influenced = withInfluences(lineage, particle);
            final Candidate member = Candidate.evaluated(position, evaluation, influenced);
            members.add(member);
        }

        updatePersonalBests(particles, members);
        previous = members;

        return members;
    }

    /**
     * Makes a new member the personal best member of its particle if the swarm set the
     *   particle's personal best to its position in this iteration, or if it is the first member
     *   of the particle.
     */
    private void updatePersonalBests(final Particle[] particles, final List<Candidate> members) {
        for(int index = 0; index < particles.length; ++index) {
            final Evaluation best = particles[index].getBestEvaluation();
            final Candidate member = members.get(index);

            if(index >= personalBests.size()) {
                personalBests.add(member);
                personalBestEvaluations.add(best);
            } else if(best != personalBestEvaluations.get(index)) {
                personalBests.set(index, member);
                personalBestEvaluations.set(index, best);
            }
        }
    }

    /**
     * Adds the personal bests that the last move of the particle used, as they were at the move.
     */
    private Lineage withInfluences(final Lineage lineage, final Particle particle) {
        if(lineage.kind() == Lineage.Kind.NONE) {
            return lineage;
        }

        final MoveInfluences influences = particle.getLastMoveInfluences();
        Lineage result = lineage;
        if(influences.usesPersonalBest()) {
            final int id = particle.getId();
            final Candidate personalBest = personalBests.get(id);
            final List<Candidate> personalBestTargets = List.of(personalBest);
            result = result.withInfluence(MoveInfluences.PERSONAL_BEST, personalBestTargets);
        }

        for(final Map.Entry<String, List<Particle>> role : influences.neighbours().entrySet()) {
            final List<Candidate> targets = role.getValue()
                                                .stream()
                                                .map(Particle::getId)
                                                .map(personalBests::get)
                                                .toList();
            final String roleName = role.getKey();
            result = result.withInfluence(roleName, targets);
        }

        return result;
    }
}
