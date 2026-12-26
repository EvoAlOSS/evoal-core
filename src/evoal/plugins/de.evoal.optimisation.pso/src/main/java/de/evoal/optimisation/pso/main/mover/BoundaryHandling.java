package de.evoal.optimisation.pso.main.mover;

import de.evoal.optimisation.pso.api.BoundaryType;

/**
 * Keeps a moved coordinate of a particle between the smallest and the largest valid position of
 *   its variable, so never on an excluded bound. The movers limit the velocity to the range of
 *   the variable, so a single reflection or wrap brings the position back. The rounding of the
 *   range can leave the result an ulp outside, so it is clamped at the end.
 * <ul>
 *   <li>{@code BOUNCE}: the position is reflected at the boundary and the velocity
 *     component is negated, so the particle moves away from the boundary.</li>
 *   <li>{@code STICK}: the position is set to the largest or smallest valid position and the
 *     velocity component to 0, so the particle does not keep pushing against the boundary.</li>
 *   <li>{@code WRAP}: the position enters the range from the other side (periodic
 *     boundaries). The velocity component is kept.</li>
 * </ul>
 */
final class BoundaryHandling {
    /**
     * A coordinate of a particle after its move.
     *
     * @param position The position within the boundaries.
     * @param velocity The velocity that continues the move.
     */
    record Moved(double position, double velocity) {
    }

    private BoundaryHandling() {
    }

    /**
     * @param type How the boundaries are handled.
     * @param position The position after the move, possibly outside of the boundaries.
     * @param velocity The velocity of the move.
     * @param minimum The smallest valid position of the variable.
     * @param maximum The largest valid position of the variable.
     * @return The position within the boundaries and the velocity.
     */
    static Moved apply(final BoundaryType type, final double position, final double velocity, final double minimum, final double maximum) {
        final double range = maximum - minimum;

        if(position > maximum) {
            return switch(type) {
                case BOUNCE -> clamped(2. * maximum - position, -velocity, minimum, maximum);
                case STICK  -> new Moved(maximum, 0.);
                case WRAP   -> clamped(position - range, velocity, minimum, maximum);
            };
        } else if(position < minimum) {
            return switch(type) {
                case BOUNCE -> clamped(2. * minimum - position, -velocity, minimum, maximum);
                case STICK  -> new Moved(minimum, 0.);
                case WRAP   -> clamped(position + range, velocity, minimum, maximum);
            };
        }

        return new Moved(position, velocity);
    }

    /**
     * @return The coordinate with its position clamped to the valid positions.
     */
    private static Moved clamped(final double position, final double velocity, final double minimum,
                                 final double maximum) {
        final double within = Math.clamp(position, minimum, maximum);

        return new Moved(within, velocity);
    }
}
