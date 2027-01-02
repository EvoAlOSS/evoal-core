package de.evoal.optimisation.pso.api.optimiser;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.eclipse.emf.ecore.EObject;

import org.mockito.Mockito;

import de.evoal.core.api.utils.AttributeHelper;

public class AbstractTopologyTest {
    /**
     * @return A topology whose neighbourhoods are the given indexes for every particle.
     */
    private static Topology topology(final boolean selfIncluded, final int... neighbourhood) {
        final EObject configuration = Mockito.mock(EObject.class);
        final AttributeHelper helper = Mockito.mock(AttributeHelper.class);
        Mockito.<Object>when(helper.lookup(configuration, "self-included")).thenReturn(selfIncluded);

        final AbstractTopology topology = new AbstractTopology(helper) {
            @Override
            protected int[] neighbourhoodOf(final int particle, final int swarmSize) {
                return neighbourhood;
            }
        };

        return topology.init(configuration);
    }

    @Nested
    @DisplayName("given a topology with the particle itself")
    class WithItself {
        @Test
        public void theNeighboursAreTheWholeNeighbourhood() {
            // given
            final Topology topology = topology(true, 3, 1, 2);

            // when
            final int[] neighbours = topology.neighboursOf(1, 4);

            // then
            Assertions.assertArrayEquals(new int[] {3, 1, 2}, neighbours);
        }

        @Test
        public void aSwarmOfOneParticleLearnsFromItself() {
            // given
            final Topology topology = topology(true, 0);

            // when
            final int[] neighbours = topology.neighboursOf(0, 1);

            // then
            Assertions.assertArrayEquals(new int[] {0}, neighbours);
        }
    }

    @Nested
    @DisplayName("given a topology without the particle itself")
    class WithoutItself {
        @Test
        public void everyOccurrenceOfTheParticleIsRemovedAndTheOrderOfTheOthersKept() {
            // given
            final Topology topology = topology(false, 1, 3, 1, 2);

            // when
            final int[] neighbours = topology.neighboursOf(1, 4);

            // then
            Assertions.assertArrayEquals(new int[] {3, 2}, neighbours);
        }

        @Test
        public void aSwarmOfOneParticleFromACallIsRejected() {
            // given: a swarm of 1, as a 'size-of-population' computed by a call gives it. evoal-lang
            // cannot evaluate a call, so the check of the DL leaves such a size to the run
            final Topology topology = topology(false, 0);

            // when
            final IllegalArgumentException error = Assertions.assertThrows(IllegalArgumentException.class,
                                                                           () -> topology.neighboursOf(0, 1));

            // then
            final String message = error.getMessage();
            Assertions.assertEquals("The particle 0 has no neighbour in a swarm of size 1, since 'self-included' of "
                                    + "the topology is false.", message);
        }
    }
}
