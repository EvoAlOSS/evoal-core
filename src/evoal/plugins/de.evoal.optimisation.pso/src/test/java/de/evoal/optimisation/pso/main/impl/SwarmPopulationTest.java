package de.evoal.optimisation.pso.main.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.api.fitness.Evaluation;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.Lineage;

import de.evoal.optimisation.pso.api.optimiser.MoveInfluences;
import de.evoal.optimisation.pso.api.optimiser.Mover;
import de.evoal.optimisation.pso.api.swarm.Particle;
import de.evoal.optimisation.pso.api.swarm.State;

public class SwarmPopulationTest {
    private final Space space = space();

    private final EAttribute x = (EAttribute) space.getEClass().getEStructuralFeature("x");

    private void moveTo(final Particle particle, final double value) {
        final TypedEObject position = position(value);
        particle.getCurrentState().setPosition(position);
    }

    private Particle particle(final int id, final double value) {
        final TypedEObject position = position(value);
        final Evaluation evaluation = TestFitness.evaluation(value);
        final State state = new State(position, evaluation);
        final RandomGenerator random = RandomGenerator.of("L64X128MixRandom");

        return new Particle(id, state, null, random);
    }

    private TypedEObject position(final double value) {
        final TypedEObject position = space.newEObject();
        position.eSet(x, value);

        return position;
    }

    private static Space space() {
        final EAttribute feature = EcoreFactory.eINSTANCE.createEAttribute();
        feature.setName("x");
        feature.setEType(EcorePackage.Literals.EDOUBLE);

        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.getEStructuralFeatures().add(feature);
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    /**
     * Two particles over three iterations: particle 0 moves in every iteration, particle 1
     *   keeps its position (as a new, equal position object, like a mover creates it).
     */
    @Nested
    @DisplayName("given the populations of a swarm in three iterations")
    class ThreeIterations {
        private final List<List<Candidate>> populations = new ArrayList<>();

        private final Particle moving = particle(0, 1.0);

        private final Particle resting = particle(1, 2.0);

        @BeforeEach
        public void runSwarm() {
            final Particle[] particles = {moving, resting};
            final SwarmPopulation population = new SwarmPopulation();

            populations.add(population.toMembers(particles));

            for(int number = 1; number < 3; ++number) {
                moveTo(moving, 1.0 + number);
                moveTo(resting, 2.0);

                populations.add(population.toMembers(particles));
            }
        }

        private Candidate memberOf(final int iteration, final int particle) {
            return populations.get(iteration).get(particle);
        }

        private Lineage lineageOf(final int iteration, final int particle) {
            return memberOf(iteration, particle).lineage();
        }

        @Test
        public void theInitialMembersHaveNoPredecessor() {
            Assertions.assertEquals(Lineage.NONE, lineageOf(0, 0));
            Assertions.assertEquals(Lineage.NONE, lineageOf(0, 1));
        }

        @Test
        public void aMovedParticleIsAMutationOfItsPreviousState() {
            Assertions.assertEquals(Lineage.mutation(memberOf(0, 0)), lineageOf(1, 0));
            Assertions.assertEquals(Lineage.mutation(memberOf(1, 0)), lineageOf(2, 0));
        }

        @Test
        public void anUnchangedParticleIsAnIdentityOfItsPreviousState() {
            Assertions.assertEquals(Lineage.identity(memberOf(0, 1)), lineageOf(1, 1));
            Assertions.assertEquals(Lineage.identity(memberOf(1, 1)), lineageOf(2, 1));
        }

        @Test
        public void theMembersAreTheParticlesInSwarmOrder() {
            final Candidate first = populations.get(2).get(0);

            Assertions.assertSame(moving.getCurrentPosition(), first.input());
            Assertions.assertSame(moving.getCurrentEvaluation(), first.evaluation());
        }
    }

    /**
     * A mover that moves its particle to the position and reports the influences the test sets
     *   before each move.
     */
    private final class ScriptedMover implements Mover {
        private double next;

        private MoveInfluences influences = MoveInfluences.NONE;

        @Override
        public Mover init(final EObject configuration) {
            return this;
        }

        @Override
        public MoveInfluences moveParticle(final State current,
                                           final State personalBest,
                                           final Particle[] neighbors,
                                           final int iteration,
                                           final RandomGenerator random) {
            current.setPosition(position(next));
            return influences;
        }
    }

    /**
     * Two particles over four iterations with movers that report influences. Particle 0 sets a
     *   new personal best in iteration 1 only, particle 1 never. In iteration 2 the move of
     *   particle 1 is undone, e.g., because the budget ran out.
     */
    @Nested
    @DisplayName("given the populations of a swarm whose movers report influences")
    class InfluencedMoves {
        private final ScriptedMover firstMover = new ScriptedMover();

        private final Particle first = particleWith(0, 1.0, firstMover);

        private final List<List<Candidate>> populations = new ArrayList<>();

        private final ScriptedMover secondMover = new ScriptedMover();

        private final Particle second = particleWith(1, 2.0, secondMover);

        private final Particle[] particles = {first, second};

        @Test
        public void allNeighboursInfluenceAFullyInformedMove() {
            // then
            final List<Candidate> neighbours = List.of(memberOf(0, 0), memberOf(0, 1));
            final Lineage expected = Lineage.mutation(memberOf(0, 1))
                                            .withInfluence(MoveInfluences.NEIGHBOUR, neighbours);

            Assertions.assertEquals(expected, lineageOf(1, 1));
        }

        @Test
        public void aMoveIsInfluencedByThePersonalBestsAtTheMove() {
            // then
            final Lineage expected = Lineage.mutation(memberOf(0, 0))
                                            .withInfluence(MoveInfluences.PERSONAL_BEST, List.of(memberOf(0, 0)))
                                            .withInfluence(MoveInfluences.NEIGHBOURHOOD_BEST, List.of(memberOf(0, 1)));

            Assertions.assertEquals(expected, lineageOf(1, 0));
        }

        @Test
        public void aMoveWithoutInfluencesRecordsNone() {
            // then
            Assertions.assertEquals(Lineage.mutation(memberOf(2, 0)), lineageOf(3, 0));
        }

        @Test
        public void aNewPersonalBestInfluencesTheNextMove() {
            // then
            final Lineage expected = Lineage.mutation(memberOf(1, 0))
                                            .withInfluence(MoveInfluences.PERSONAL_BEST, List.of(memberOf(1, 0)))
                                            .withInfluence(MoveInfluences.NEIGHBOURHOOD_BEST, List.of(memberOf(1, 0)));

            Assertions.assertEquals(expected, lineageOf(2, 0));
        }

        @Test
        public void anUndoneMoveIsAnIdentityWithoutInfluences() {
            // then
            Assertions.assertEquals(Lineage.identity(memberOf(1, 1)), lineageOf(2, 1));
        }

        @Test
        public void aPersonalBestIsReferencedAcrossIterations() {
            // then
            final List<Candidate> neighbours = List.of(memberOf(1, 0), memberOf(0, 1));
            final Lineage expected = Lineage.mutation(memberOf(2, 1))
                                            .withInfluence(MoveInfluences.NEIGHBOUR, neighbours);

            Assertions.assertEquals(expected, lineageOf(3, 1));
        }

        private Lineage lineageOf(final int iteration, final int particle) {
            return memberOf(iteration, particle).lineage();
        }

        private Candidate memberOf(final int iteration, final int particle) {
            return populations.get(iteration).get(particle);
        }

        private void move(final Particle particle,
                          final ScriptedMover mover,
                          final double to,
                          final MoveInfluences influences) {
            mover.next = to;
            mover.influences = influences;
            particle.moveParticle(particles, populations.size());
            particle.setCurrentEvaluation(TestFitness.evaluation(to));
        }

        private Particle particleWith(final int id, final double value, final Mover mover) {
            final State state = new State(position(value), TestFitness.evaluation(value));
            final RandomGenerator random = RandomGenerator.of("L64X128MixRandom");

            return new Particle(id, state, mover, random);
        }

        @BeforeEach
        public void runSwarm() {
            final SwarmPopulation population = new SwarmPopulation();
            populations.add(population.toMembers(particles));

            // iteration 1: both move, the first particle sets a new personal best
            move(first, firstMover, 0.5, MoveInfluences.personalAndNeighbourhoodBest(second));
            move(second, secondMover, 3.0, MoveInfluences.allNeighbours(particles));
            first.setBestPosition(first.getCurrentPosition());
            first.setBestEvaluation(first.getCurrentEvaluation());
            populations.add(population.toMembers(particles));

            // iteration 2: the move of the second particle is undone
            move(first, firstMover, 0.25, MoveInfluences.personalAndNeighbourhoodBest(first));
            move(second, secondMover, 4.0, MoveInfluences.allNeighbours(particles));
            second.undoMove();
            populations.add(population.toMembers(particles));

            // iteration 3: the personal bests are still those of iterations 0 and 1
            move(first, firstMover, 0.125, MoveInfluences.NONE);
            move(second, secondMover, 5.0, MoveInfluences.allNeighbours(particles));
            populations.add(population.toMembers(particles));
        }

        @Test
        public void theInitialMembersHaveNoInfluences() {
            // then
            Assertions.assertEquals(List.of(), lineageOf(0, 0).influences());
            Assertions.assertEquals(List.of(), lineageOf(0, 1).influences());
        }
    }
}
