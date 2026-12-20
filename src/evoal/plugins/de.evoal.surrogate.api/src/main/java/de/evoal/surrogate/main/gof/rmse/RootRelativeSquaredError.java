package de.evoal.surrogate.main.gof.rmse;

import java.util.Arrays;
import java.util.OptionalDouble;

import de.evoal.core.api.math.EvoalMath;

import de.evoal.surrogate.main.gof.AssessedValues;

/**
 * The root relative squared error of predicted values (Witten, Frank and Hall 2011):
 *
 * <pre>
 *   rrse = sqrt( Σ (p_i - a_i)² / Σ (a_i - m_i)² )
 * </pre>
 *
 * It compares the squared error of a model with the squared error of always predicting a mean
 *   m_i: 0 is a perfect model, 1 is as good as predicting the mean. The mean is either the mean of
 *   the actual values, as for R² (Alexander, Tropsha and Winkler 2015), so that R² = 1 - rrse²
 *   holds on every data set, or the mean of the training rows of the model that predicted each
 *   value, as in Witten, Frank and Hall.
 */
public final class RootRelativeSquaredError {
    private RootRelativeSquaredError() {
    }

    /**
     * Calculates the root relative squared error with the mean of the actual values.
     *
     * @param actual The actual values.
     * @param predicted The predicted values, in the order of {@code actual}.
     * @return The root relative squared error, or empty if all actual values are equal (the
     *   error of predicting the mean is 0, so the ratio is undefined).
     */
    public static OptionalDouble of(final double[] actual, final double[] predicted) {
        requireSameLength(actual, predicted, "predicted");

        if(AssessedValues.areAllEqual(actual)) {
            return OptionalDouble.empty();
        }

        final double mean = mean(actual);
        final double[] means = new double[actual.length];
        Arrays.fill(means, mean);

        return OptionalDouble.of(ratio(actual, predicted, means));
    }

    /**
     * Calculates the root relative squared error with a mean per value, e.g. the mean of the training
     *   rows of the model that predicted it.
     *
     * @param actual The actual values.
     * @param predicted The predicted values, in the order of {@code actual}.
     * @param means The mean that each actual value is compared with, in the order of {@code actual}.
     * @return The root relative squared error, or empty if every actual value equals its mean apart
     *   from rounding (the error of predicting the means is 0, so the ratio is undefined).
     */
    public static OptionalDouble of(final double[] actual, final double[] predicted, final double[] means) {
        requireSameLength(actual, predicted, "predicted");
        requireSameLength(actual, means, "mean");

        if(AssessedValues.areAllEqualTo(actual, means)) {
            return OptionalDouble.empty();
        }

        return OptionalDouble.of(ratio(actual, predicted, means));
    }

    private static double mean(final double[] values) {
        double sum = 0.0;
        for(final double value : values) {
            sum += value;
        }

        return sum / values.length;
    }

    private static double ratio(final double[] actual, final double[] predicted, final double[] means) {
        double modelError = 0.0;
        double meanError = 0.0;
        for(int i = 0; i < actual.length; ++i) {
            modelError += EvoalMath.square(predicted[i] - actual[i]);
            meanError += EvoalMath.square(actual[i] - means[i]);
        }

        return Math.sqrt(modelError / meanError);
    }

    private static void requireSameLength(final double[] actual, final double[] other, final String kind) {
        if(actual.length != other.length) {
            throw new IllegalArgumentException("Got " + actual.length + " actual but " + other.length + " " + kind
                                               + " values.");
        }
    }
}
