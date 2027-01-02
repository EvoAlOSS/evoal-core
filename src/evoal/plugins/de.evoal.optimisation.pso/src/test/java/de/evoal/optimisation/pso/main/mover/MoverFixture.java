package de.evoal.optimisation.pso.main.mover;

import java.util.HashMap;
import java.util.Map;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnumLiteral;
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

import de.evoal.optimisation.pso.api.optimiser.Mover;
import de.evoal.optimisation.pso.api.swarm.Particle;
import de.evoal.optimisation.pso.api.swarm.State;

/**
 * A search space of the two variables x and y within [-10, 10], the states and particles in it,
 *   and the configuration that every mover needs.
 */
final class MoverFixture {
    final FeatureBoundaries boundaries = new FeatureBoundaries();

    final Space space;

    final EAttribute x = attribute("x");

    final EAttribute y = attribute("y");

    MoverFixture() {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.getEStructuralFeatures().add(x);
        eClass.getEStructuralFeatures().add(y);
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);
        space = new Space(eClass);

        final FeatureBoundaries.Boundaries range = new FeatureBoundaries.Boundaries(-10.0, true, 10.0, true);
        boundaries.add(x, range);
        boundaries.add(y, range);
    }

    private static EAttribute attribute(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);

        return attribute;
    }

    /**
     * @param boundaryHandling The literal of {@code 'boundary-handling'}.
     * @param maximumVelocityFraction The value of {@code 'maximum-velocity-fraction'}.
     * @return The values of the attributes of {@code 'pso-mover'} with the start velocity zero, to
     *   which a test adds the values of its mover.
     */
    static Map<String, Object> configuration(final String boundaryHandling, final double maximumVelocityFraction) {
        final Map<String, Object> values = new HashMap<>();
        final EEnumLiteral literal = Movers.boundaryHandling(boundaryHandling);
        values.put("boundary-handling", literal);
        values.put("maximum-velocity-fraction", maximumVelocityFraction);
        final EEnumLiteral zero = Movers.velocityInitialisation("zero");
        values.put("velocity-initialisation", zero);

        return values;
    }

    /**
     * @return A particle whose personal best is at the position, as the first neighbour the
     *   neighbourhood best, since its value is never better than another one.
     */
    Particle particleAt(final double positionOfX, final double positionOfY, final Mover mover) {
        final State state = state(positionOfX, positionOfY, 0.0, 0.0);

        return new Particle(0, state, mover, new FixedRandom());
    }

    /**
     * @return A state at the position with the velocity.
     */
    State state(final double positionOfX,
                final double positionOfY,
                final double velocityOfX,
                final double velocityOfY) {
        final TypedEObject point = space.newEObject();
        point.eSet(x, positionOfX);
        point.eSet(y, positionOfY);

        final Fitness fitness = new Fitness(FitnessLayout.EMPTY, new double[0]);
        final OptimisationValue value = Mockito.mock(OptimisationValue.class);
        final TypedEObject candidate = Mockito.mock(TypedEObject.class);
        final Evaluation evaluation = new Evaluation(candidate, fitness, value);
        final State state = new State(point, evaluation);
        state.setVelocity(new double[] {velocityOfX, velocityOfY});

        return state;
    }
}
