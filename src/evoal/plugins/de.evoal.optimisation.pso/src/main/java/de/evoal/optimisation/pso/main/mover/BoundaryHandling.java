package de.evoal.optimisation.pso.main.mover;

import org.eclipse.emf.ecore.EEnumLiteral;

/**
 * How a mover keeps a moved coordinate of a particle between the smallest and the largest valid
 *   position of its variable, so never on an excluded bound (DL enumeration
 *   {@code 'boundary-handling'}). Each is a repair of the position with an update of the velocity
 *   in the terms of Helwig 2010 (pp. 29-31, 87). The movers limit the velocity to at most the
 *   range of the variable, so a single reflection or wrap brings the position back. The rounding
 *   of the range can leave the result an ulp outside, so it is clamped at the end.
 */
enum BoundaryHandling {
    /**
     * The position enters the range from the other side, a periodic repair, and the velocity is
     *   kept (Unmodified in Helwig 2010, p. 30). Helwig 2010 has no term for this repair of the
     *   position, and it is not the Periodic mode of Zhang and Xie 2003 (analysed by Zhang, Xie
     *   and Bi 2004), which evaluates the mapped position and leaves the particle outside.
     *   Padhye, Deb and Mittal 2012 (section 2.1.2) call this repair "Periodic" and test it with the
     *   velocity unchanged and with a recomputed velocity. This is the variant with the velocity
     *   unchanged.
     */
    WRAP("wrap"),

    /**
     * The position is reflected at the boundary and the velocity component is negated (Reflect
     *   with Invert, z = 1, in Helwig 2010, pp. 30-31), so the particle moves away from the
     *   boundary.
     */
    BOUNCE("bounce"),

    /**
     * The position is set to the largest or smallest valid position and the velocity component
     *   to 0 (Nearest with Zero, "Nearest-Z", in Helwig 2010, pp. 29-30, 87), so the particle does
     *   not keep pushing against the boundary.
     */
    STICK("stick");

    /**
     * The name of the literal in the DL.
     */
    private final String literal;

    BoundaryHandling(final String literal) {
        this.literal = literal;
    }

    /**
     * @param position The position after the move, possibly outside of the boundaries.
     * @param velocity The velocity of the move.
     * @param minimum The smallest valid position of the variable.
     * @param maximum The largest valid position of the variable.
     * @return The position within the boundaries and the velocity.
     */
    Moved apply(final double position, final double velocity, final double minimum, final double maximum) {
        final double range = maximum - minimum;

        if(position > maximum) {
            return switch(this) {
                case BOUNCE -> clamped(2. * maximum - position, -velocity, minimum, maximum);
                case STICK -> new Moved(maximum, 0.);
                case WRAP -> clamped(position - range, velocity, minimum, maximum);
            };
        } else if(position < minimum) {
            return switch(this) {
                case BOUNCE -> clamped(2. * minimum - position, -velocity, minimum, maximum);
                case STICK -> new Moved(minimum, 0.);
                case WRAP -> clamped(position + range, velocity, minimum, maximum);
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

    /**
     * @param literal A literal of the DL enumeration {@code 'boundary-handling'}.
     * @return The boundary handling of the literal, found by its name in the DL.
     * @throws IllegalArgumentException if the literal is unknown.
     */
    static BoundaryHandling of(final EEnumLiteral literal) {
        final String name = literal.getName();
        for(final BoundaryHandling handling : values()) {
            if(handling.literal.equals(name)) {
                return handling;
            }
        }

        throw new IllegalArgumentException("Unknown boundary handling '" + name + "'.");
    }

    /**
     * A coordinate of a particle after its move.
     *
     * @param position The position within the boundaries.
     * @param velocity The velocity that continues the move.
     */
    record Moved(double position, double velocity) {
    }
}
