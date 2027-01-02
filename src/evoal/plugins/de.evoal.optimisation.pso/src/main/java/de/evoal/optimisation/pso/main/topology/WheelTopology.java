package de.evoal.optimisation.pso.main.topology;

import java.util.stream.IntStream;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import de.evoal.core.api.utils.AttributeHelper;

import de.evoal.optimisation.pso.api.optimiser.AbstractTopology;

/**
 * The particle 0 is the hub: it learns from every particle, and every other particle learns from
 *   the hub (DL type {@code 'wheel-topology'}). If {@code 'self-included'} is true, every particle
 *   learns from itself as well. Kennedy and Mendes 2002 call the topology "star", Engelbrecht 2007
 *   calls it "wheel" and uses "star" for gbest.
 */
@Dependent
@Named("de.evoal.optimisation.pso.optimisation.wheel-topology")
public class WheelTopology extends AbstractTopology {
    /**
     * The index of the hub.
     */
    private static final int HUB = 0;

    /**
     * Creates the topology for CDI, which injects its fields.
     */
    public WheelTopology() {
    }

    /**
     * Creates the topology with its collaborator, for tests.
     *
     * @param helper Reads the configuration in {@link #init}.
     */
    WheelTopology(final AttributeHelper helper) {
        super(helper);
    }

    /**
     * @return All particles in the order of the swarm for the hub, else the hub and the particle.
     */
    @Override
    protected int[] neighbourhoodOf(final int particle, final int swarmSize) {
        if(particle == HUB) {
            return IntStream.range(0, swarmSize)
                            .toArray();
        }

        return new int[] {HUB, particle};
    }
}
