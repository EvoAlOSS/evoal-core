package de.evoal.surrogate.main.gof;

import java.util.Arrays;
import java.util.DoubleSummaryStatistics;
import java.util.stream.IntStream;

import lombok.NonNull;

/**
 * Properties of the actual values that a goodness-of-fit measure assesses.
 */
public final class AssessedValues {
    /**
     * The largest distance of a value from its reference, relative to the largest magnitude of all
     *   values and references, that counts as rounding. The mean of the training rows is rounded, and
     *   so is a value that a preparation step restores to the original unit. Both errors are a few
     *   units in the last place, far below this tolerance.
     */
    static final double RELATIVE_TOLERANCE = 1e-12;

    private AssessedValues() {
    }

    /**
     * Compares the smallest and the largest value. The sum of the squared deviations from the mean does
     *   not tell it: the mean of three times 0.1 is rounded, so the sum is greater than 0.
     *
     * @param values The actual values of an output feature.
     * @return {@code true} if all values are equal or there is none.
     */
    public static boolean areAllEqual(final double @NonNull [] values) {
        if(values.length == 0) {
            return true;
        }

        final DoubleSummaryStatistics statistics = Arrays.stream(values)
                                                         .summaryStatistics();

        return statistics.getMin() == statistics.getMax();
    }

    /**
     * Compares every value with its reference, e.g. with the mean of the training rows of the model
     *   that predicted it. A reference is rounded, so a value counts as equal to it if their distance
     *   is at most {@value #RELATIVE_TOLERANCE} times the largest magnitude of all values and
     *   references. Comparing the sum of the squared distances with 0 would miss them.
     *
     * @param values The actual values of an output feature.
     * @param references The reference of each value, in the order of {@code values}.
     * @return {@code true} if every value equals its reference apart from rounding, or there is no value.
     * @throws IllegalArgumentException if the arrays differ in length.
     */
    public static boolean areAllEqualTo(final double @NonNull [] values, final double @NonNull [] references) {
        if(values.length != references.length) {
            throw new IllegalArgumentException("Got " + values.length + " values but " + references.length
                                               + " references.");
        }

        final double largestValue = largestMagnitude(values);
        final double largestReference = largestMagnitude(references);
        final double scale = Math.max(largestValue, largestReference);
        final double tolerance = RELATIVE_TOLERANCE * scale;

        return IntStream.range(0, values.length)
                        .allMatch(i -> Math.abs(values[i] - references[i]) <= tolerance);
    }

    private static double largestMagnitude(final double[] values) {
        return Arrays.stream(values)
                     .map(Math::abs)
                     .max()
                     .orElse(0.0);
    }
}
