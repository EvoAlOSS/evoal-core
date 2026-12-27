package de.evoal.optimisation.pso.main.topology;

import java.util.stream.IntStream;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import de.evoal.optimisation.pso.api.optimiser.Topology;

/**
 * The particles lie on a grid that wraps around at its edges, and every particle learns from
 *   itself and its neighbours to the left, to the right, above and below: the von Neumann topology
 *   of Kennedy and Mendes 2002 and Mendes, Kennedy and Neves 2004 (DL type
 *   {@code 'von-neumann-topology'}). The grid has as many rows as the largest divisor of the size
 *   of the swarm that is not larger than its square root, and the particles fill it row by row.
 *   A grid with fewer than three rows or columns repeats a neighbour, which is listed once, e.g.,
 *   a prime size gives one row, so the particle has only its left and its right neighbour.
 */
@Dependent
@Named("de.evoal.optimisation.pso.optimisation.von-neumann-topology")
public class VonNeumannTopology implements Topology {
    /**
     * @return The particle and its neighbours to the left, to the right, above and below, in this
     *   order, a repeated neighbour only at its first place.
     */
    @Override
    public int[] neighboursOf(final int particle, final int swarmSize) {
        final int rows = numberOfRows(swarmSize);
        final int columns = swarmSize / rows;
        final int row = particle / columns;
        final int column = particle % columns;

        final int left = column > 0 ? particle - 1 : particle + columns - 1;
        final int right = column < columns - 1 ? particle + 1 : particle - columns + 1;
        final int up = row > 0 ? particle - columns : particle + swarmSize - columns;
        final int down = row < rows - 1 ? particle + columns : particle - swarmSize + columns;

        return IntStream.of(particle, left, right, up, down)
                        .distinct()
                        .toArray();
    }

    /**
     * @return The largest divisor of the size of the swarm that is not larger than its square
     *   root.
     */
    private static int numberOfRows(final int swarmSize) {
        int rows = (int) Math.sqrt(swarmSize);
        while(swarmSize % rows != 0 && rows > 1) {
            rows -= 1;
        }

        return rows;
    }
}
