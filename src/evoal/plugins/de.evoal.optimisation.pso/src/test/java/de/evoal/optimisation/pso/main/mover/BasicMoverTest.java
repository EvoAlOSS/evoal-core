package de.evoal.optimisation.pso.main.mover;

import java.util.random.RandomGenerator;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.mockito.Mockito;

import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;
import de.evoal.optimisation.api.fitness.Evaluation;
import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessLayout;

import de.evoal.optimisation.pso.api.swarm.Particle;
import de.evoal.optimisation.pso.api.swarm.State;

public class BasicMoverTest {
    private final EAttribute x = EcoreFactory.eINSTANCE.createEAttribute();

    private final Space space = space();

    private final FeatureBoundaries boundaries = new FeatureBoundaries();

    /**
     * Draws 0, so that the personal and the neighbourhood best do not attract.
     */
    private final RandomGenerator random = Mockito.mock(RandomGenerator.class);

    public BasicMoverTest() {
        boundaries.add(x, new FeatureBoundaries.Boundaries(-5.0, true, 5.0, true));
    }

    private Space space() {
        x.setName("x");
        x.setEType(EcorePackage.Literals.EDOUBLE);

        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.getEStructuralFeatures().add(x);
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    /**
     * @return A state at the position with the velocity.
     */
    private State state(final double position, final double velocity) {
        final TypedEObject point = space.newEObject();
        point.eSet(x, position);

        final OptimisationValue value = Mockito.mock(OptimisationValue.class);
        final Fitness fitness = new Fitness(FitnessLayout.EMPTY, new double[0]);
        final Evaluation evaluation = new Evaluation(Mockito.mock(TypedEObject.class), fitness, value);
        final State state = new State(point, evaluation);
        state.setVelocity(new Double[] {velocity});

        return state;
    }

    /**
     * Moves a particle at 4 with the velocity 3 and the inertia 1, so towards 7, beyond the upper
     *   boundary 5.
     *
     * @return The state after the move.
     */
    private State moveBeyondTheUpperBoundary(final BasicMover mover) {
        final State current = state(4.0, 3.0);
        final State personalBest = state(4.0, 0.0);
        final Particle neighbour = new Particle(0, state(4.0, 0.0), mover, random);

        mover.moveParticle(current, personalBest, new Particle[] {neighbour}, 1, random);

        return current;
    }

    @Nested
    @DisplayName("given two movers whose configurations name different boundary handlings")
    class TwoConfigurations {
        private final BasicMover sticking = Movers.basicMover(boundaries, space, "stick", 1.0, 1.0, 1, 2.0, 2.0);

        private final BasicMover bouncing = Movers.basicMover(boundaries, space, "bounce", 1.0, 1.0, 1, 2.0, 2.0);

        @Test
        public void everyMoverKeepsTheBoundaryHandlingOfItsOwnConfiguration() {
            // when
            final State stuck = moveBeyondTheUpperBoundary(sticking);
            final State bounced = moveBeyondTheUpperBoundary(bouncing);

            // then
            Assertions.assertEquals(5.0, stuck.getPosition().eGetAsDouble(x));
            Assertions.assertEquals(0.0, stuck.getVelocity()[0]);
            Assertions.assertEquals(3.0, bounced.getPosition().eGetAsDouble(x));
            Assertions.assertEquals(-3.0, bounced.getVelocity()[0]);
        }
    }
}
