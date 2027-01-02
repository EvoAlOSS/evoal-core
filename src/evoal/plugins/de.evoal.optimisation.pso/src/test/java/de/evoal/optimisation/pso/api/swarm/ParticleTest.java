package de.evoal.optimisation.pso.api.swarm;

import java.util.List;
import java.util.Map;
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

import de.evoal.optimisation.pso.api.optimiser.MoveInfluences;
import de.evoal.optimisation.pso.api.optimiser.Mover;

public class ParticleTest {
    private final Space space = space();

    private final EAttribute x = (EAttribute) space.getEClass().getEStructuralFeature("x");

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
     * A mover that moves the particle to a fixed position, as a mover changes the current state,
     *   and reports the personal bests of all neighbours as its influences.
     */
    private static final class MoveTo implements Mover {
        private final TypedEObject target;

        private MoveTo(final TypedEObject target) {
            this.target = target;
        }

        @Override
        public Mover init(final EObject configuration) {
            return this;
        }

        @Override
        public MoveInfluences moveParticle(final State current,
                                           final State personalBest,
                                           final Particle[] neighbours,
                                           final int generation,
                                           final RandomGenerator random) {
            current.setPosition(target);
            return MoveInfluences.allNeighbours(neighbours);
        }

        @Override
        public double[] startVelocity(final TypedEObject position, final RandomGenerator random) {
            return new double[position.eSpace().size()];
        }
    }

    @Nested
    @DisplayName("given a particle at its start position")
    class ParticleAtStartPosition {
        private Particle particle;

        @BeforeEach
        public void createParticle() {
            final TypedEObject start = position(1.0);
            final TypedEObject target = position(5.0);
            final MoveTo mover = new MoveTo(target);
            final RandomGenerator random = RandomGenerator.of("L64X128MixRandom");

            particle = new Particle(0, new State(start, null), mover, random);
        }

        @Test
        public void movingDoesNotChangeThePersonalBest() {
            // when
            particle.moveParticle(new Particle[] {particle}, 1);

            // then
            final Object current = particle.getCurrentPosition().eGet(x);
            final Object best = particle.getBestPosition().eGet(x);
            Assertions.assertEquals(5.0, current);
            Assertions.assertEquals(1.0, best);
        }

        @Test
        public void theBestPositionIsACopyOfTheGivenPosition() {
            // given
            final TypedEObject newBest = position(3.0);
            particle.setBestPosition(newBest);

            // when
            newBest.eSet(x, 7.0);

            // then
            final Object best = particle.getBestPosition().eGet(x);
            Assertions.assertEquals(3.0, best);
        }

        @Test
        public void aParticleThatWasNotMovedHasNoInfluences() {
            // when
            final MoveInfluences influences = particle.getLastMoveInfluences();

            // then
            Assertions.assertSame(MoveInfluences.NONE, influences);
        }

        @Test
        public void movingKeepsTheInfluencesTheMoverReported() {
            // when
            particle.moveParticle(new Particle[] {particle}, 1);

            // then
            final MoveInfluences influences = particle.getLastMoveInfluences();
            final boolean usesPersonalBest = influences.usesPersonalBest();
            final List<Particle> itself = List.of(particle);
            final Map<String, List<Particle>> expected = Map.of(MoveInfluences.NEIGHBOUR, itself);
            final Map<String, List<Particle>> recorded = influences.neighbours();
            Assertions.assertFalse(usesPersonalBest);
            Assertions.assertEquals(expected, recorded);
        }

        @Test
        public void undoingAMoveForgetsItsInfluences() {
            // given
            particle.moveParticle(new Particle[] {particle}, 1);

            // when
            particle.undoMove();

            // then
            final MoveInfluences influences = particle.getLastMoveInfluences();
            Assertions.assertSame(MoveInfluences.NONE, influences);
        }

        @Test
        public void undoingAMoveRestoresThePreviousState() {
            // given
            final double[] startVelocity = particle.getCurrentState().getVelocity();
            particle.moveParticle(new Particle[] {particle}, 1);

            // when
            particle.undoMove();

            // then
            final Object position = particle.getCurrentPosition().eGet(x);
            final double[] velocity = particle.getCurrentState().getVelocity();
            Assertions.assertEquals(1.0, position);
            Assertions.assertSame(startVelocity, velocity);
        }

        @Test
        public void aMoveCannotBeUndoneBeforeTheFirstMove() {
            // when, then
            Assertions.assertThrows(IllegalStateException.class, particle::undoMove);
        }
    }
}
