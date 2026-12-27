package de.evoal.optimisation.pso.main.mover;

/**
 * The inertia weight of a mover over the moves. The weight changes linearly from {@code start}
 *   to {@code end} within the first {@code iterations} moves and then stays at {@code end}:
 *   {@code w(k) = start + min(k, iterations) / iterations * (end - start)} for the move
 *   {@code k >= 1}. This is the usual linear decrease (Engelbrecht 2007, eq. 16.26, p. 307) with
 *   the moves counted from 1: {@code start} is the weight w(0) before the first move, the first
 *   move uses w(1), one step after it, and the move {@code iterations} is the first with
 *   {@code end}. Eberhart and Shi 2000 (p. 85) let the weight fall from 0.9 "at the beginning of
 *   the run" to 0.4 "at the maximum number of iterations" without saying which move uses which
 *   weight.
 *
 * @param start The weight w(0) before the first move.
 * @param end The weight from the move {@code iterations} on.
 * @param iterations The number of moves until the weight reaches {@code end}.
 */
record InertiaSchedule(double start, double end, int iterations) {
    InertiaSchedule {
        if(iterations < 1) {
            throw new IllegalArgumentException("The inertia schedule needs at least one iteration, got "
                                               + iterations + ".");
        }
    }

    /**
     * @param iteration The iteration of the move, starting at 1.
     * @return The inertia weight w(iteration) of the move.
     */
    double weight(final int iteration) {
        final double progress = Math.min(iteration, iterations) / (double) iterations;

        return start + progress * (end - start);
    }
}
