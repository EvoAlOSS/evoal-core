package de.evoal.core.api.random;

import java.util.random.RandomGenerator;

import de.evoal.core.api.math.EvoalMath;

/**
 * Draws standard normally distributed numbers with the basic form of the Box-Muller transform:
 *   two uniform numbers give the cosine value of the paper, the sine value is not used.
 * <p>
 * The default {@link RandomGenerator#nextGaussian()} of the JDK is not used, since its ziggurat
 *   method calls the platform-dependent {@link Math#exp}. {@link EvoalMath} gives the same
 *   numbers on every platform.
 * <p>
 * Box, G. E. P. and Muller, M. E. (1958). A Note on the Generation of Random Normal Deviates.
 *   The Annals of Mathematical Statistics 29(2), 610-611, doi 10.1214/aoms/1177706645.
 */
public final class Gaussian {
    private Gaussian() {
    }

    /**
     * @return A standard normally distributed number, for which it draws two uniform numbers.
     */
    public static double next(final RandomGenerator random) {
        // 1 - u lies in (0, 1], so the logarithm is finite
        final double radius = Math.sqrt(-2.0 * EvoalMath.log(1.0 - random.nextDouble()));
        final double angle = 2.0 * Math.PI * random.nextDouble();

        return radius * EvoalMath.cos(angle);
    }
}
