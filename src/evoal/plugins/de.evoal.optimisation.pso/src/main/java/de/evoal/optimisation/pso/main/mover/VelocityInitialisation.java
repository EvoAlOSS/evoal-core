package de.evoal.optimisation.pso.main.mover;

import java.util.random.RandomGenerator;

import org.eclipse.emf.ecore.EEnumLiteral;

/**
 * The velocity with which a particle starts (DL enumeration {@code 'velocity-initialisation'}), the
 *   three schemes of Helwig 2010 (p. 16). The start velocity is not clamped to the velocity limit of
 *   the mover, which clamps the velocity of every move.
 */
enum VelocityInitialisation {
    /**
     * Half the difference {@code (z - x) / 2} between a position z, drawn uniformly between the
     *   smallest and the largest valid position, and the start position x. It can exceed the velocity
     *   limit of a mover whose {@code 'maximum-velocity-fraction'} is less than 0.5.
     */
    HALF_DIFF("half-diff"),

    /**
     * Uniform between the negative and the positive velocity limit of the mover.
     */
    UNIFORM("uniform"),

    /**
     * The particle starts at rest. Draws no random number.
     */
    ZERO("zero");

    /**
     * The name of the literal in the DL.
     */
    private final String literal;

    VelocityInitialisation(final String literal) {
        this.literal = literal;
    }

    /**
     * Draws one random number. {@code nextDouble(lowest, highest)} would fail for equal bounds.
     *
     * @return A number drawn uniformly between the bounds.
     */
    private static double draw(final double lowest, final double highest, final RandomGenerator random) {
        final double ratio = random.nextDouble();
        final double interpolated = ratio * highest + (1.0 - ratio) * lowest;

        // the rounding of the interpolation may leave the value an ulp outside
        return Math.clamp(interpolated, lowest, highest);
    }

    /**
     * @param literal A literal of the DL enumeration {@code 'velocity-initialisation'}.
     * @return The velocity initialisation of the literal, found by its name in the DL.
     * @throws IllegalArgumentException if the literal is unknown.
     */
    static VelocityInitialisation of(final EEnumLiteral literal) {
        final String name = literal.getName();
        for(final VelocityInitialisation initialisation : values()) {
            if(initialisation.literal.equals(name)) {
                return initialisation;
            }
        }

        throw new IllegalArgumentException("Unknown velocity initialisation '" + name + "'.");
    }

    /**
     * @param position The start position of the particle in the variable.
     * @param minimum The smallest valid position of the variable.
     * @param maximum The largest valid position of the variable.
     * @param limit The velocity limit of the variable, {@code δ (u - l)}.
     * @param random The random numbers of the particle.
     * @return The start velocity of the particle in the variable.
     */
    double velocity(final double position,
                    final double minimum,
                    final double maximum,
                    final double limit,
                    final RandomGenerator random) {
        return switch(this) {
            case HALF_DIFF -> (draw(minimum, maximum, random) - position) / 2.;
            case UNIFORM -> draw(-limit, limit, random);
            case ZERO -> 0.;
        };
    }
}
