package de.evoal.optimisation.pso.api.optimiser;

import de.evoal.models.core.cdi.ConfiguredBy;
import de.evoal.models.core.cdi.EvoalComponent;

/**
 * Decides which particles a particle learns from: the particles whose personal bests the mover
 *   uses. The attribute {@code 'self-included'} of its DL type says whether the particle itself is one
 *   of them. {@link AbstractTopology} reads the attribute and respects it, so a topology extends that
 *   class or has to respect the attribute itself. A topology is a bean that is named after the
 *   fully-qualified name of its DL type, whose type extends {@value #CONFIGURING_TYPE}. The topology
 *   never changes during a run, so the swarm asks once for the neighbours of every particle.
 */
@ConfiguredBy(Topology.CONFIGURING_TYPE)
public interface Topology extends EvoalComponent<Topology> {
    /**
     * The fully-qualified name of the DL type that all topologies extend.
     */
    String CONFIGURING_TYPE = "de.evoal.optimisation.pso.optimisation.topology";

    /**
     * @param particle The index of the particle in the swarm.
     * @param swarmSize The number of particles of the swarm.
     * @return The indexes of the particles that the particle learns from, at least one and each index
     *   once. The particle itself is one of them if {@code 'self-included'} is true, and else none.
     */
    int[] neighboursOf(int particle, int swarmSize);
}
