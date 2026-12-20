package de.evoal.surrogate.main.gof;

import java.util.Arrays;
import java.util.DoubleSummaryStatistics;

import lombok.NonNull;

/**
 * Properties of the actual values that a goodness-of-fit measure assesses.
 */
public final class AssessedValues {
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
}
