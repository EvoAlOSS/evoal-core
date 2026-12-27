package de.evoal.optimisation.pso.main.impl;

import java.util.random.RandomGenerator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.fitness.Evaluation;

import de.evoal.optimisation.pso.api.optimiser.Mover;
import de.evoal.optimisation.pso.api.optimiser.Swarm;
import de.evoal.optimisation.pso.api.optimiser.Topology;
import de.evoal.optimisation.pso.api.swarm.Particle;
import de.evoal.optimisation.pso.api.swarm.State;
import de.evoal.optimisation.pso.main.mover.AttractiveRepulsiveMover;

@ExtendWith(MockitoExtension.class)
public class ParticleSwarmAlgorithmTest {
    @Mock
    private EObject configuration;

    @Mock
    private AttributeHelper helper;

    @Mock
    private ExecutionRecorder recorder;

    @InjectMocks
    private ParticleSwarmAlgorithm algorithm;

    @Nested
    @DisplayName("given a configuration of a swarm of 7 particles with its mover and topology")
    class Configuration {
        @Mock
        private EObject swarmConfiguration;

        @Mock
        private EObject moverConfiguration;

        @Mock
        private EObject topologyConfiguration;

        @Mock
        private Swarm swarm;

        @Mock
        private Mover mover;

        @Mock
        private Topology topology;

        @Test
        public void theSwarmGetsTheMoverTheTopologyAndTheSizeThatTheAlgorithmCreated() throws Exception {
            // given
            Mockito.<Object>when(helper.lookup(configuration, "swarm")).thenReturn(swarmConfiguration);
            Mockito.<Object>when(helper.lookup(configuration, "mover")).thenReturn(moverConfiguration);
            Mockito.<Object>when(helper.lookup(configuration, "topology")).thenReturn(topologyConfiguration);
            Mockito.<Object>when(helper.lookup(configuration, "size-of-population")).thenReturn(7);

            try(final MockedStatic<BeanFactory> factory = Mockito.mockStatic(BeanFactory.class)) {
                factory.when(() -> BeanFactory.createComponent(Swarm.class, swarmConfiguration)).thenReturn(swarm);
                factory.when(() -> BeanFactory.createComponent(Mover.class, moverConfiguration)).thenReturn(mover);
                factory.when(() -> BeanFactory.createComponent(Topology.class, topologyConfiguration))
                       .thenReturn(topology);

                // when
                algorithm.configure(configuration);
            }

            // then
            Mockito.verify(swarm).connect(mover, topology, 7);
        }
    }

    @Nested
    @DisplayName("given a configuration of an attractive and repulsive swarm with its mover")
    class AttractiveRepulsive {
        @Mock
        private EObject swarmConfiguration;

        @Mock
        private EObject moverConfiguration;

        @Mock
        private EObject topologyConfiguration;

        @Mock
        private AttractiveRepulsiveMover mover;

        @Mock
        private Topology topology;

        @Test
        public void theSwarmSwitchesTheMoverThatTheAlgorithmCreated() throws Exception {
            // given
            final EAttribute x = EcoreFactory.eINSTANCE.createEAttribute();
            x.setName("x");
            x.setEType(EcorePackage.Literals.EDOUBLE);
            final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
            eClass.getEStructuralFeatures().add(x);
            EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);
            final Space space = new Space(eClass);
            final FeatureBoundaries boundaries = new FeatureBoundaries();
            boundaries.add(x, new FeatureBoundaries.Boundaries(0.0, true, 1.0, true));

            Mockito.<Object>when(helper.lookup(swarmConfiguration, "diversity-low")).thenReturn(0.1);
            Mockito.<Object>when(helper.lookup(swarmConfiguration, "diversity-high")).thenReturn(0.3);
            final RandomService randomService = RandomService.withSeed(42);
            final AttractiveRepulsiveSwarm swarm = new AttractiveRepulsiveSwarm(null, null, randomService, null,
                                                                                boundaries, helper);
            swarm.init(swarmConfiguration);

            Mockito.<Object>when(helper.lookup(configuration, "swarm")).thenReturn(swarmConfiguration);
            Mockito.<Object>when(helper.lookup(configuration, "mover")).thenReturn(moverConfiguration);
            Mockito.<Object>when(helper.lookup(configuration, "topology")).thenReturn(topologyConfiguration);
            Mockito.<Object>when(helper.lookup(configuration, "size-of-population")).thenReturn(2);
            Mockito.when(mover.getDirection()).thenReturn(1);

            try(final MockedStatic<BeanFactory> factory = Mockito.mockStatic(BeanFactory.class)) {
                factory.when(() -> BeanFactory.createComponent(Swarm.class, swarmConfiguration)).thenReturn(swarm);
                factory.when(() -> BeanFactory.createComponent(Mover.class, moverConfiguration)).thenReturn(mover);
                factory.when(() -> BeanFactory.createComponent(Topology.class, topologyConfiguration))
                       .thenReturn(topology);
                algorithm.configure(configuration);
            }

            final TypedEObject position = space.newEObject();
            final Evaluation evaluation = TestFitness.evaluation(0.0);
            final State state = new State(position, evaluation);
            final RandomGenerator random = RandomGenerator.of("L64X128MixRandom");
            swarm.setParticles(new Particle[] {new Particle(0, state, mover, random),
                                               new Particle(1, new State(state), mover, random)});

            // when: both particles at one position, so the diversity 0 lies below 'diversity-low'
            swarm.adjust(1);

            // then
            Mockito.verify(mover).setDirection(-1);
        }
    }
}
