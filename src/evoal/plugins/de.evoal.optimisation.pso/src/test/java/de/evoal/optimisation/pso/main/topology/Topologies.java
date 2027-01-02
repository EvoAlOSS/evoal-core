package de.evoal.optimisation.pso.main.topology;

import java.util.Map;
import java.util.function.Function;

import org.eclipse.emf.ecore.EObject;

import org.mockito.Mockito;

import de.evoal.core.api.utils.AttributeHelper;

import de.evoal.optimisation.pso.api.optimiser.AbstractTopology;

/**
 * Creates the topologies for the tests, also of other packages, configured as {@code init} reads them
 *   from a valid configuration.
 */
public final class Topologies {
    private Topologies() {
    }

    /**
     * @param selfIncluded Whether a particle is in its own neighbourhood.
     * @return A global topology.
     */
    public static GlobalTopology global(final boolean selfIncluded) {
        final Map<String, Object> values = Map.of("self-included", selfIncluded);

        return initialised(values, GlobalTopology::new);
    }

    /**
     * Creates a topology with a helper that reads the values from a configuration and initialises
     *   it with the configuration.
     */
    private static <T extends AbstractTopology> T initialised(final Map<String, Object> values,
                                                              final Function<AttributeHelper, T> constructor) {
        final EObject configuration = Mockito.mock(EObject.class);
        final AttributeHelper helper = Mockito.mock(AttributeHelper.class);
        values.forEach((name, value) -> Mockito.<Object>when(helper.lookup(configuration, name)).thenReturn(value));

        final T topology = constructor.apply(helper);
        topology.init(configuration);

        return topology;
    }

    /**
     * @param numberOfNeighbours The number of neighbours k of a particle, even and at least 2.
     * @return A ring topology with k neighbours and the particle itself.
     */
    public static RingTopology ring(final int numberOfNeighbours) {
        return ring(numberOfNeighbours, true);
    }

    /**
     * @param numberOfNeighbours The number of neighbours k of a particle, even and at least 2.
     * @param selfIncluded Whether a particle is in its own neighbourhood.
     * @return A ring topology with k neighbours.
     */
    public static RingTopology ring(final int numberOfNeighbours, final boolean selfIncluded) {
        final Map<String, Object> values = Map.of("number-of-neighbours", numberOfNeighbours,
                                                  "self-included", selfIncluded);

        return initialised(values, RingTopology::new);
    }

    /**
     * @param selfIncluded Whether a particle is in its own neighbourhood.
     * @return A von Neumann topology.
     */
    public static VonNeumannTopology vonNeumann(final boolean selfIncluded) {
        final Map<String, Object> values = Map.of("self-included", selfIncluded);

        return initialised(values, VonNeumannTopology::new);
    }

    /**
     * @param selfIncluded Whether a particle is in its own neighbourhood.
     * @return A wheel topology.
     */
    public static WheelTopology wheel(final boolean selfIncluded) {
        final Map<String, Object> values = Map.of("self-included", selfIncluded);

        return initialised(values, WheelTopology::new);
    }
}
