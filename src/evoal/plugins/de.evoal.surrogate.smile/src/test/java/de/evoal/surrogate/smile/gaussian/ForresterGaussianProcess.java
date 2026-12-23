package de.evoal.surrogate.smile.gaussian;

import smile.math.kernel.GaussianKernel;
import smile.math.kernel.MercerKernel;
import smile.regression.GaussianProcessRegression;

/**
 * The Gaussian process of the example {@code training.gaussianprocess}: the Forrester
 *   function at 0, 0.1, ..., 0.6, 0.9 and 1.0, i.e. with a gap around its global minimum at
 *   0.757, and a Gaussian kernel. As the {@code 'z-score-normalisation'} of the example, it
 *   standardises the output with the population standard deviation, and Smile does not
 *   normalise it again.
 */
final class ForresterGaussianProcess {
    /**
     * The training points.
     */
    static final double[] TRAINING = {0.0, 0.1, 0.2, 0.3, 0.4, 0.5, 0.6, 0.9, 1.0};

    /**
     * The configured length scale of the Gaussian kernel.
     */
    static final double SIGMA = 0.2;

    /**
     * The configured noise, the starting value of the fit, from which the fit converges.
     */
    static final double NOISE = 0.1;

    private ForresterGaussianProcess() {
    }

    /**
     * @param iterations The iterations of the fit of the hyperparameters, 0 keeps the
     *   configured kernel and noise.
     * @return The fitted Gaussian process.
     */
    static GaussianProcessRegression<double[]> fit(final int iterations) {
        return fit(new GaussianKernel(SIGMA), iterations);
    }

    /**
     * @param kernel The kernel of the Gaussian process.
     * @param iterations The iterations of the fit of the hyperparameters, 0 keeps the
     *   configured kernel and noise.
     * @return The fitted Gaussian process.
     */
    static GaussianProcessRegression<double[]> fit(final MercerKernel<double[]> kernel,
                                                   final int iterations) {
        final double[][] x = new double[TRAINING.length][];
        final double[] y = new double[TRAINING.length];
        for(int i = 0; i < TRAINING.length; ++i) {
            x[i] = new double[] {TRAINING[i]};
            y[i] = forrester(TRAINING[i]);
        }
        zScore(y);

        final GaussianProcessRegression.Options options =
                new GaussianProcessRegression.Options(NOISE, false, 1e-5, iterations);
        return GaussianProcessRegression.fit(x, y, kernel, options);
    }

    /**
     * Standardises the values in place to mean 0 and population standard deviation 1, as
     *   {@code 'z-score-normalisation'} does.
     */
    static void zScore(final double[] values) {
        double mean = 0.0;
        for(final double value : values) {
            mean += value / values.length;
        }

        double variance = 0.0;
        for(final double value : values) {
            variance += (value - mean) * (value - mean) / values.length;
        }

        final double sd = Math.sqrt(variance);
        for(int i = 0; i < values.length; ++i) {
            values[i] = (values[i] - mean) / sd;
        }
    }

    /**
     * @return The Forrester function (Forrester, Sóbester and Keane 2008) at {@code x}.
     */
    static double forrester(final double x) {
        return Math.pow(6 * x - 2, 2) * Math.sin(12 * x - 4);
    }
}
