package de.evoal.optimisation.pso.main.topology;

import org.eclipse.emf.ecore.EObject;

import org.mockito.Mockito;

import de.evoal.core.api.utils.AttributeHelper;

/**
 * Creates the topologies for the tests of other packages, configured as {@code init} reads them
 *   from a valid configuration.
 */
public final class Topologies {
    private Topologies() {
    }

    /**
     * @param numberOfNeighbours The number of neighbours k of a particle, even and at least 2.
     * @return A ring topology with k neighbours.
     */
    public static RingTopology ring(final int numberOfNeighbours) {
        final EObject configuration = Mockito.mock(EObject.class);
        final AttributeHelper helper = Mockito.mock(AttributeHelper.class);
        Mockito.<Object>when(helper.lookup(configuration, "number-of-neighbours"))
               .thenReturn(numberOfNeighbours);

        final RingTopology topology = new RingTopology(helper);
        topology.init(configuration);

        return topology;
    }
}
