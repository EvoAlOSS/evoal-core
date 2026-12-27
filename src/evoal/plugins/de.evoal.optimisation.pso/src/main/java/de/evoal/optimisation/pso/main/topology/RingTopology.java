package de.evoal.optimisation.pso.main.topology;

import java.util.stream.IntStream;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.api.utils.Requirements;

import de.evoal.optimisation.pso.api.optimiser.Topology;

/**
 * The particles lie on a ring in the order of the swarm, and every particle learns from its
 *   {@code 'number-of-neighbours'} k nearest particles on the ring, k/2 on each side, and from
 *   itself (DL type {@code 'ring-topology'}): the ring with k neighbours of Kennedy and Mendes
 *   2002, lbest(k) of Helwig 2010. The DL checks that k is even, at least 2 and smaller than the
 *   size of the swarm.
 */
@Dependent
@Named("de.evoal.optimisation.pso.optimisation.ring-topology")
public class RingTopology implements Topology {
    @Inject
    private AttributeHelper helper;

    /**
     * The number of neighbours k of a particle, without the particle itself.
     */
    private int numberOfNeighbours;

    /**
     * Creates the topology for CDI, which injects its fields.
     */
    public RingTopology() {
    }

    /**
     * Creates the topology with its collaborator, for tests.
     *
     * @param helper Reads the configuration in {@link #init}.
     */
    RingTopology(final AttributeHelper helper) {
        this.helper = helper;
    }

    /**
     * Reads {@code 'number-of-neighbours'}.
     */
    @Override
    public Topology init(final EObject configuration) {
        this.numberOfNeighbours = helper.<Number>lookup(configuration, "number-of-neighbours")
                                        .intValue();

        return this;
    }

    /**
     * @return The particles from k/2 places before the particle to k/2 places after it on the
     *   ring, in ascending order around the particle, e.g., 9, 0, 1 for the particle 0 of a swarm
     *   of 10 and k = 2.
     * @throws IllegalArgumentException if the swarm has no more particles than k, since a
     *   particle would then be its own neighbour on the other side.
     */
    @Override
    public int[] neighboursOf(final int particle, final int swarmSize) {
        final int neighbours = numberOfNeighbours;
        Requirements.requireTrue(neighbours < swarmSize,
                                 () -> "The ring has " + neighbours + " neighbours, but the swarm has only "
                                       + swarmSize + " particles.");

        final int perSide = neighbours / 2;

        return IntStream.rangeClosed(particle - perSide, particle + perSide)
                        .map(index -> Math.floorMod(index, swarmSize))
                        .toArray();
    }
}
