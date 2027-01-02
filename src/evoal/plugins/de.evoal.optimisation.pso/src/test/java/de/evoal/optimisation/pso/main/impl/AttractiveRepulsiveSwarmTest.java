package de.evoal.optimisation.pso.main.impl;

import java.util.Map;
import java.util.random.RandomGenerator;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.optimisation.api.evaluation.EvaluationExecutor;
import de.evoal.optimisation.api.fitness.Evaluation;
import de.evoal.optimisation.api.fitness.Evaluator;
import de.evoal.optimisation.api.model.InitialCandidatesProvider;
import de.evoal.optimisation.pso.api.swarm.Particle;
import de.evoal.optimisation.pso.api.swarm.State;
import de.evoal.optimisation.pso.main.mover.AttractiveRepulsiveMover;
import de.evoal.optimisation.pso.main.mover.Movers;

public class AttractiveRepulsiveSwarmTest {
    private final EClass eClass = EcoreFactory.eINSTANCE.createEClass();

    private final EAttribute x = attribute("x");

    private final EAttribute y = attribute("y");

    private final Space space;

    public AttractiveRepulsiveSwarmTest() {
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);
        space = new Space(eClass);
    }

    private EAttribute attribute(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);
        eClass.getEStructuralFeatures().add(attribute);

        return attribute;
    }

    private Particle particle(final int id, final double xValue, final double yValue) {
        final TypedEObject position = space.newEObject();
        position.eSet(x, xValue);
        position.eSet(y, yValue);

        final Evaluation evaluation = TestFitness.evaluation(0.0);
        final State state = new State(position, evaluation);
        final RandomGenerator random = RandomGenerator.of("L64X128MixRandom");

        return new Particle(id, state, null, random);
    }

    @Nested
    @DisplayName("given particles in a search space")
    class Diversity {
        @Test
        public void theDiversityIsTheMeanDistanceToTheMeanPositionRelativeToTheDiagonal() {
            // given: the mean position is (1, 10), every particle has the distance 1 to it
            final Particle[] particles = {particle(0, 0.0, 10.0), particle(1, 2.0, 10.0)};

            // when
            final double diversity = AttractiveRepulsiveSwarm.diversity(particles, 4.0);

            // then
            Assertions.assertEquals(1.0 / 4.0, diversity, 1e-12);
        }

        @Test
        public void everyVariableIsComparedWithItsOwnMean() {
            // given: the mean position is (0, 10), the distances are 3 and 4 in different variables
            final Particle[] particles = {particle(0, 3.0, 10.0), particle(1, -3.0, 10.0),
                                          particle(2, 0.0, 14.0), particle(3, 0.0, 6.0)};

            // when
            final double diversity = AttractiveRepulsiveSwarm.diversity(particles, 1.0);

            // then: (3 + 3 + 4 + 4) / 4
            Assertions.assertEquals(3.5, diversity, 1e-12);
        }
    }

    @Nested
    @DisplayName("given a swarm with the thresholds 0.1 and 0.3 in the box [0, 3] x [0, 4] with the diagonal 5")
    class Thresholds {
        private final AttractiveRepulsiveMover mover;

        private final AttractiveRepulsiveSwarm swarm;

        Thresholds() throws InitializationException {
            final FeatureBoundaries boundaries = new FeatureBoundaries();
            boundaries.add(x, new FeatureBoundaries.Boundaries(0.0, true, 3.0, true));
            boundaries.add(y, new FeatureBoundaries.Boundaries(0.0, true, 4.0, true));

            final EObject configuration = Mockito.mock(EObject.class);
            final AttributeHelper helper = Mockito.mock(AttributeHelper.class);
            Mockito.<Object>when(helper.lookup(configuration, "diversity-low")).thenReturn(0.1);
            Mockito.<Object>when(helper.lookup(configuration, "diversity-high")).thenReturn(0.3);

            final Evaluator evaluator = Mockito.mock(Evaluator.class);
            final InitialCandidatesProvider provider = Mockito.mock(InitialCandidatesProvider.class);
            final RandomService randomService = RandomService.withSeed(42);
            final EvaluationExecutor executor = Mockito.mock(EvaluationExecutor.class);
            swarm = new AttractiveRepulsiveSwarm(evaluator, provider, randomService, executor, boundaries, helper);
            swarm.init(configuration);

            final EEnumLiteral wrap = Movers.boundaryHandling("wrap");
            final EEnumLiteral zero = Movers.velocityInitialisation("zero");
            final Map<String, Object> values = Map.of("boundary-handling", wrap,
                                                      "maximum-velocity-fraction", 1.0,
                                                      "velocity-initialisation", zero,
                                                      "inertia-start", 0.5,
                                                      "inertia-end", 0.5,
                                                      "inertia-iterations", 1,
                                                      "c1", 1.0,
                                                      "c2", 1.0);
            mover = Movers.attractiveRepulsiveMover(boundaries, space, values);
            swarm.connect(mover, (particle, swarmSize) -> new int[] {particle}, 2);
        }

        /**
         * Places two particles at the distance {@code 10 diversity} on the y axis, so that the
         *   swarm has the diversity.
         */
        private void placeWithDiversity(final double diversity) {
            swarm.setParticles(new Particle[] {particle(0, 0.0, 0.0), particle(1, 0.0, 10.0 * diversity)});
        }

        @Test
        public void anAttractingSwarmRepelsBelowTheLowThreshold() {
            // given
            placeWithDiversity(0.05);

            // when
            swarm.adjust(1);

            // then
            final int direction = mover.getDirection();
            Assertions.assertEquals(-1, direction);
        }

        @Test
        public void theSwarmKeepsItsDirectionBetweenTheThresholds() {
            // given
            placeWithDiversity(0.2);

            // when
            swarm.adjust(1);
            final int attracting = mover.getDirection();
            mover.setDirection(-1);
            swarm.adjust(2);
            final int repelling = mover.getDirection();

            // then
            Assertions.assertEquals(1, attracting);
            Assertions.assertEquals(-1, repelling);
        }

        @Test
        public void aRepellingSwarmAttractsAboveTheHighThreshold() {
            // given
            placeWithDiversity(0.35);
            mover.setDirection(-1);

            // when
            swarm.adjust(1);

            // then
            final int direction = mover.getDirection();
            Assertions.assertEquals(1, direction);
        }
    }
}
