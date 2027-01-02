package de.evoal.optimisation.pso.api.optimiser;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import de.evoal.optimisation.pso.api.swarm.Particle;

/**
 * The positions a mover used for one move besides the particle's current state: whether it
 *   used the particle's personal best, and the neighbours whose personal bests it used, by role.
 *   The memory model records them as influences of the moved particle.
 *
 * @param usesPersonalBest Whether the move used the particle's own personal best as a term of
 *   its own.
 * @param neighbours The neighbours whose personal bests the move used, by role
 *   ({@link #NEIGHBOURHOOD_BEST}, {@link #NEIGHBOUR}), in insertion order, each neighbour once.
 *   With several roles, pass a map with a fixed order (e.g., a {@link java.util.LinkedHashMap}):
 *   the memory model records the roles in that order, and {@code Map.of} would change it from
 *   one JVM to the next.
 */
public record MoveInfluences(boolean usesPersonalBest, Map<String, List<Particle>> neighbours) {
    /**
     * The role of the personal bests of all neighbours, e.g., in FIPS.
     */
    public static final String NEIGHBOUR = "neighbour";

    /**
     * The role of the best personal best in the particle's neighbourhood.
     */
    public static final String NEIGHBOURHOOD_BEST = "neighbourhood-best";

    /**
     * The neighbours of no move.
     */
    private static final Map<String, List<Particle>> NO_NEIGHBOURS = Map.of();

    /**
     * No move, e.g., before the first move or after an undone one.
     */
    public static final MoveInfluences NONE = new MoveInfluences(false, NO_NEIGHBOURS);

    /**
     * The role of the particle's own personal best.
     */
    public static final String PERSONAL_BEST = "personal-best";

    /**
     * @throws IllegalArgumentException if a role has no particles.
     */
    public MoveInfluences {
        final Map<String, List<Particle>> copy = new LinkedHashMap<>();
        neighbours.forEach((role, particles) -> {
            if(particles.isEmpty()) {
                throw new IllegalArgumentException("The role '" + role + "' has no particles.");
            }

            final List<Particle> distinct = particles.stream().distinct().toList();
            copy.put(role, distinct);
        });
        neighbours = Collections.unmodifiableMap(copy);
    }

    /**
     * @param neighbours All neighbours of the particle. The particle itself is one of them only if the
     *   topology includes it ({@code 'self-included'}). A topology lists every neighbour once. A
     *   neighbour that the array repeats is still recorded once.
     * @return The influences of a move towards the personal bests of all neighbours.
     */
    public static MoveInfluences allNeighbours(final Particle[] neighbours) {
        final List<Particle> all = Arrays.asList(neighbours);
        final Map<String, List<Particle>> byRole = Map.of(NEIGHBOUR, all);

        return new MoveInfluences(false, byRole);
    }

    /**
     * @param neighbourhoodBest The neighbour with the best personal best.
     * @return The influences of a move towards the personal best and the neighbourhood best.
     */
    public static MoveInfluences personalAndNeighbourhoodBest(final Particle neighbourhoodBest) {
        final List<Particle> best = List.of(neighbourhoodBest);
        final Map<String, List<Particle>> byRole = Map.of(NEIGHBOURHOOD_BEST, best);

        return new MoveInfluences(true, byRole);
    }
}
