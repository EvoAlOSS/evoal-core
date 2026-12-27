package de.evoal.optimisation.pso.main.topology;

import java.util.stream.IntStream;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import de.evoal.optimisation.pso.api.optimiser.Topology;

/**
 * Every particle learns from every particle of the swarm, the gbest topology of Kennedy and
 *   Eberhart 1995 (DL type {@code 'global-topology'}).
 */
@Dependent
@Named("de.evoal.optimisation.pso.optimisation.global-topology")
public class GlobalTopology implements Topology {
    /**
     * @return All particles in the order of the swarm.
     */
    @Override
    public int[] neighboursOf(final int particle, final int swarmSize) {
        return IntStream.range(0, swarmSize)
                        .toArray();
    }
}
