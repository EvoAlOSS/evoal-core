package de.evoal.optimisation.pso.main.impl;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.eclipse.emf.ecore.EObject;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.optimisation.api.execution.ExecutionRecorder;

import de.evoal.optimisation.pso.api.optimiser.Mover;
import de.evoal.optimisation.pso.api.optimiser.Swarm;
import de.evoal.optimisation.pso.api.optimiser.Topology;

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
}
