package de.evoal.optimisation.pso.main.topology;

import java.util.stream.IntStream;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import de.evoal.core.api.utils.AttributeHelper;

import de.evoal.optimisation.pso.api.optimiser.AbstractTopology;

/**
 * Every particle learns from every particle of the swarm, from itself if {@code 'self-included'} is
 *   true: the gbest topology of Kennedy and Eberhart 1995 (DL type {@code 'global-topology'}).
 */
@Dependent
@Named("de.evoal.optimisation.pso.optimisation.global-topology")
public class GlobalTopology extends AbstractTopology {
    /**
     * Creates the topology for CDI, which injects its fields.
     */
    public GlobalTopology() {
    }

    /**
     * Creates the topology with its collaborator, for tests.
     *
     * @param helper Reads the configuration in {@link #init}.
     */
    GlobalTopology(final AttributeHelper helper) {
        super(helper);
    }

    /**
     * @return All particles in the order of the swarm.
     */
    @Override
    protected int[] neighbourhoodOf(final int particle, final int swarmSize) {
        return IntStream.range(0, swarmSize)
                        .toArray();
    }
}
