package de.evoal.optimisation.pso.main.topology;

import java.util.stream.IntStream;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import de.evoal.optimisation.pso.api.optimiser.Topology;

/**
 * The particle 0 is the hub: it learns from every particle, and every other particle learns from
 *   the hub and itself (DL type {@code 'wheel-topology'}). Kennedy and Mendes 2002 call it "star",
 *   Engelbrecht 2007 calls it "wheel" and uses "star" for gbest.
 */
@Dependent
@Named("de.evoal.optimisation.pso.optimisation.wheel-topology")
public class WheelTopology implements Topology {
    /**
     * The index of the hub.
     */
    private static final int HUB = 0;

    /**
     * @return All particles in the order of the swarm for the hub, else the hub and the particle.
     */
    @Override
    public int[] neighboursOf(final int particle, final int swarmSize) {
        if(particle == HUB) {
            return IntStream.range(0, swarmSize)
                            .toArray();
        }

        return new int[] {HUB, particle};
    }
}
