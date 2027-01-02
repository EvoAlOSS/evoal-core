package de.evoal.optimisation.pso.api.optimiser;

import java.util.stream.IntStream;

import jakarta.inject.Inject;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.api.utils.Requirements;

/**
 * A topology that respects the attribute {@code 'self-included'} of the DL type
 *   {@value Topology#CONFIGURING_TYPE}. A subclass computes the neighbourhood of a particle with the
 *   particle itself ({@link #neighbourhoodOf}). If {@code 'self-included'} is false, this class removes
 *   the particle from it. That gives the variants "U" of Mendes, Kennedy and Neves 2004 (p. 208) and
 *   "without self" of Kennedy and Mendes 2002 (p. 1673).
 */
public abstract class AbstractTopology implements Topology {
    @Inject
    private AttributeHelper helper;

    /**
     * Whether a particle is in its own neighbourhood, read in {@link #init}.
     */
    private boolean selfIncluded;

    /**
     * Creates the topology for CDI, which injects its fields.
     */
    protected AbstractTopology() {
    }

    /**
     * Creates the topology with its collaborator, for tests.
     *
     * @param helper Reads the configuration in {@link #init}.
     */
    protected AbstractTopology(final AttributeHelper helper) {
        this.helper = helper;
    }

    /**
     * Reads the values of the topology's own attributes. Does nothing by default, for a topology
     *   without attributes of its own.
     *
     * @param configuration The configuration of the topology.
     * @param helper Reads the attributes of the configuration.
     */
    protected void configure(final EObject configuration, final AttributeHelper helper) {
    }

    /**
     * Reads {@code 'self-included'} and lets the subclass read its own attributes
     *   ({@link #configure}).
     */
    @Override
    public final Topology init(final EObject configuration) {
        selfIncluded = helper.<Boolean>lookup(configuration, "self-included");
        configure(configuration, helper);

        return this;
    }

    /**
     * @param particle The index of the particle in the swarm.
     * @param swarmSize The number of particles of the swarm.
     * @return The indexes of the particles in the neighbourhood of the particle, the particle itself
     *   included, each index once.
     */
    protected abstract int[] neighbourhoodOf(int particle, int swarmSize);

    /**
     * @return The neighbourhood of the particle in the order of {@link #neighbourhoodOf}, without the
     *   particle itself if {@code 'self-included'} is false.
     * @throws IllegalArgumentException if no neighbour is left without the particle itself, as in a
     *   swarm of one particle. The DL checks it as well, except for a {@code 'size-of-population'} that
     *   a call computes.
     */
    @Override
    public final int[] neighboursOf(final int particle, final int swarmSize) {
        final int[] neighbourhood = neighbourhoodOf(particle, swarmSize);
        if(selfIncluded) {
            return neighbourhood;
        }

        final int[] others = IntStream.of(neighbourhood)
                                      .filter(neighbour -> neighbour != particle)
                                      .toArray();
        Requirements.requireTrue(others.length > 0,
                                 () -> "The particle " + particle + " has no neighbour in a swarm of size " + swarmSize
                                       + ", since 'self-included' of the topology is false.");

        return others;
    }
}
