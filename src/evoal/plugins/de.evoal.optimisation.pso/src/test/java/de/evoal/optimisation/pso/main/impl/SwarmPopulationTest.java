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

        @BeforeEach
        public void runSwarm() {
            final SwarmPopulation population = new SwarmPopulation();
            final List<Candidate> initialMembers = population.toMembers(particles);
            populations.add(initialMembers);
            final MoveInfluences towardsTheSecond = MoveInfluences.personalAndNeighbourhoodBest(second);
            final MoveInfluences towardsTheFirst = MoveInfluences.personalAndNeighbourhoodBest(first);
            final MoveInfluences fullyInformed = MoveInfluences.allNeighbours(particles);

            // iteration 1: both move, the first particle sets a new personal best
            move(first, firstMover, 0.5, towardsTheSecond);
            move(second, secondMover, 3.0, fullyInformed);
            final TypedEObject newBestPosition = first.getCurrentPosition();
            final Evaluation newBestEvaluation = first.getCurrentEvaluation();
            first.setBestPosition(newBestPosition);
            first.setBestEvaluation(newBestEvaluation);
            final List<Candidate> membersOfTheFirstIteration = population.toMembers(particles);
            populations.add(membersOfTheFirstIteration);

            // iteration 2: the move of the second particle is undone
            move(first, firstMover, 0.25, towardsTheFirst);
            move(second, secondMover, 4.0, fullyInformed);
            second.undoMove();
            final List<Candidate> membersOfTheSecondIteration = population.toMembers(particles);
            populations.add(membersOfTheSecondIteration);

            // iteration 3: the personal bests are still those of iterations 0 and 1
            move(first, firstMover, 0.125, MoveInfluences.NONE);
            move(second, secondMover, 5.0, fullyInformed);
            final List<Candidate> membersOfTheThirdIteration = population.toMembers(particles);
            populations.add(membersOfTheThirdIteration);
        }

        @Test
        public void allNeighboursInfluenceAFullyInformedMove() {
            // given
            final Candidate firstInitial = memberOf(0, 0);
            final Candidate secondInitial = memberOf(0, 1);
            final List<Candidate> neighbours = List.of(firstInitial, secondInitial);
            final Lineage expected = Lineage.mutation(secondInitial)
                                            .withInfluence(MoveInfluences.NEIGHBOUR, neighbours);

            // when
            final Lineage lineage = lineageOf(1, 1);

            // then
            Assertions.assertEquals(expected, lineage);
        }

        @Test
        public void aMoveIsInfluencedByThePersonalBestsAtTheMove() {
            // given
            final Candidate firstInitial = memberOf(0, 0);
            final Candidate secondInitial = memberOf(0, 1);
            final List<Candidate> personalBest = List.of(firstInitial);
            final List<Candidate> neighbourhoodBest = List.of(secondInitial);
            final Lineage expected = Lineage.mutation(firstInitial)
                                            .withInfluence(MoveInfluences.PERSONAL_BEST, personalBest)
                                            .withInfluence(MoveInfluences.NEIGHBOURHOOD_BEST, neighbourhoodBest);

            // when
            final Lineage lineage = lineageOf(1, 0);

            // then
            Assertions.assertEquals(expected, lineage);
        }

        @Test
        public void aMoveWithoutInfluencesRecordsNone() {
            // given
            final Candidate predecessor = memberOf(2, 0);
            final Lineage expected = Lineage.mutation(predecessor);

            // when
            final Lineage lineage = lineageOf(3, 0);

            // then
            Assertions.assertEquals(expected, lineage);
        }

        @Test
        public void aNewPersonalBestInfluencesTheNextMove() {
            // given
            final Candidate newPersonalBest = memberOf(1, 0);
            final List<Candidate> best = List.of(newPersonalBest);
            final Lineage expected = Lineage.mutation(newPersonalBest)
                                            .withInfluence(MoveInfluences.PERSONAL_BEST, best)
                                            .withInfluence(MoveInfluences.NEIGHBOURHOOD_BEST, best);

            // when
            final Lineage lineage = lineageOf(2, 0);

            // then
            Assertions.assertEquals(expected, lineage);
        }

        @Test
        public void anUndoneMoveIsAnIdentityWithoutInfluences() {
            // given
            final Candidate predecessor = memberOf(1, 1);
            final Lineage expected = Lineage.identity(predecessor);

            // when
            final Lineage lineage = lineageOf(2, 1);

            // then
            Assertions.assertEquals(expected, lineage);
        }

        @Test
        public void aPersonalBestIsReferencedAcrossIterations() {
            // given
            final Candidate firstPersonalBest = memberOf(1, 0);
            final Candidate secondPersonalBest = memberOf(0, 1);
            final Candidate predecessor = memberOf(2, 1);
            final List<Candidate> neighbours = List.of(firstPersonalBest, secondPersonalBest);
            final Lineage expected = Lineage.mutation(predecessor)
                                            .withInfluence(MoveInfluences.NEIGHBOUR, neighbours);

            // when
            final Lineage lineage = lineageOf(3, 1);

            // then
            Assertions.assertEquals(expected, lineage);
        }

        @Test
        public void theInitialMembersHaveNoInfluences() {
            // when
            final Lineage firstLineage = lineageOf(0, 0);
            final Lineage secondLineage = lineageOf(0, 1);

            // then
            final boolean firstHasNone = firstLineage.influences().isEmpty();
            final boolean secondHasNone = secondLineage.influences().isEmpty();
            Assertions.assertTrue(firstHasNone);
            Assertions.assertTrue(secondHasNone);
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
            final int iteration = populations.size();
            final Evaluation evaluation = TestFitness.evaluation(to);
            particle.moveParticle(particles, iteration);
            particle.setCurrentEvaluation(evaluation);
        }

        private Particle particleWith(final int id, final double value, final Mover mover) {
            final TypedEObject position = position(value);
            final Evaluation evaluation = TestFitness.evaluation(value);
            final State state = new State(position, evaluation);
            final RandomGenerator random = RandomGenerator.of("L64X128MixRandom");

            return new Particle(id, state, mover, random);
        }
    }

    /**
     * A mover that moves its particle to the position and reports the influences the test sets
     *   before each move.
     */
    private final class ScriptedMover implements Mover {
        private MoveInfluences influences = MoveInfluences.NONE;

        private double next;

        @Override
        public Mover init(final EObject configuration) {
            return this;
        }

        @Override
        public MoveInfluences moveParticle(final State current,
                                           final State personalBest,
                                           final Particle[] neighbours,
                                           final int iteration,
                                           final RandomGenerator random) {
            final TypedEObject position = position(next);
            current.setPosition(position);
            return influences;
        }

        @Override
        public double[] startVelocity(final TypedEObject position, final RandomGenerator random) {
            return new double[position.eSpace().size()];
        }
    }

    /**
     * Two particles over three iterations: particle 0 moves in every iteration, particle 1
     *   keeps its position (as a new, equal position object, like a mover creates it).
     */
    @Nested
    @DisplayName("given the populations of a swarm in three iterations")
    class ThreeIterations {
        private final Particle moving = particle(0, 1.0);

        private final List<List<Candidate>> populations = new ArrayList<>();

        private final Particle resting = particle(1, 2.0);

        @BeforeEach
        public void runSwarm() {
            final Particle[] particles = {moving, resting};
            final SwarmPopulation population = new SwarmPopulation();

            final List<Candidate> initialMembers = population.toMembers(particles);
            populations.add(initialMembers);

            for(int number = 1; number < 3; ++number) {
                moveTo(moving, 1.0 + number);
                moveTo(resting, 2.0);

                final List<Candidate> members = population.toMembers(particles);
                populations.add(members);
            }
        }

        @Test
        public void theInitialMembersHaveNoPredecessor() {
            // when
            final Lineage movingLineage = lineageOf(0, 0);
            final Lineage restingLineage = lineageOf(0, 1);

            // then
            Assertions.assertEquals(Lineage.NONE, movingLineage);
            Assertions.assertEquals(Lineage.NONE, restingLineage);
        }

        @Test
        public void aMovedParticleIsAMutationOfItsPreviousState() {
            // given
            final Candidate firstState = memberOf(0, 0);
            final Candidate secondState = memberOf(1, 0);
            final Lineage expectedSecond = Lineage.mutation(firstState);
            final Lineage expectedThird = Lineage.mutation(secondState);

            // when
            final Lineage second = lineageOf(1, 0);
            final Lineage third = lineageOf(2, 0);

            // then
            Assertions.assertEquals(expectedSecond, second);
            Assertions.assertEquals(expectedThird, third);
        }

        @Test
        public void anUnchangedParticleIsAnIdentityOfItsPreviousState() {
            // given
            final Candidate firstState = memberOf(0, 1);
            final Candidate secondState = memberOf(1, 1);
            final Lineage expectedSecond = Lineage.identity(firstState);
            final Lineage expectedThird = Lineage.identity(secondState);

            // when
            final Lineage second = lineageOf(1, 1);
            final Lineage third = lineageOf(2, 1);

            // then
            Assertions.assertEquals(expectedSecond, second);
            Assertions.assertEquals(expectedThird, third);
        }

        @Test
        public void theMembersAreTheParticlesInSwarmOrder() {
            // when
            final Candidate first = memberOf(2, 0);

            // then
            final TypedEObject position = moving.getCurrentPosition();
            final Evaluation evaluation = moving.getCurrentEvaluation();
            final TypedEObject input = first.input();
            final Evaluation evaluationOfTheMember = first.evaluation();
            Assertions.assertSame(position, input);
            Assertions.assertSame(evaluation, evaluationOfTheMember);
        }

        private Lineage lineageOf(final int iteration, final int particle) {
            return memberOf(iteration, particle).lineage();
        }

        private Candidate memberOf(final int iteration, final int particle) {
            return populations.get(iteration).get(particle);
        }
    }
}
