package de.evoal.surrogate.main.gof.rsquare;

import java.util.OptionalDouble;

import de.evoal.core.api.math.EvoalMath;

import de.evoal.surrogate.main.gof.AssessedValues;

/**
 * The coefficient of determination R² of predicted values (Kvålseth 1985, Alexander, Tropsha and
 *   Winkler 2015):
 *
 * <pre>
 *   R² = 1 - Σ (a_i - p_i)² / Σ (a_i - mean(a))²
 * </pre>
 *
 * 1 is a perfect model, 0 is as good as predicting the mean of the actual values, and worse
 *   models give negative values. On the same values, R² = 1 - rrse².
 */
public final class CoefficientOfDetermination {
    private CoefficientOfDetermination() {
    }

    /**
     * Calculates R².
     *
     * @param actual The actual values.
     * @param predicted The predicted values, in the order of {@code actual}.
     * @return R², or empty if all actual values are equal (there is no variation to explain).
     */
    public static OptionalDouble of(final double[] actual, final double[] predicted) {
        if (actual.length != predicted.length) {
            throw new IllegalArgumentException("Got " + actual.length + " actual but " + predicted.length
                                               + " predicted values.");
        }

        if (AssessedValues.areAllEqual(actual)) {
            return OptionalDouble.empty();
        }

        double sum = 0.0;
        for (final double value : actual) {
            sum += value;
        }
        final double mean = sum / actual.length;

        double unexplainedVariation = 0.0;
        double totalVariation = 0.0;
        for (int i = 0; i < actual.length; ++i) {
            unexplainedVariation += EvoalMath.square(actual[i] - predicted[i]);
            totalVariation += EvoalMath.square(actual[i] - mean);
        }

        return OptionalDouble.of(1.0 - unexplainedVariation / totalVariation);
    }
}
