package de.evoal.optimisation.cma_es.main.distribution;

import java.util.Arrays;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Tests {@link RunHistory}, the values of the iterations of a CMA-ES run in ring buffers.
 */
public class RunHistoryTest {
    /**
     * @return The median of the given values, computed on a sorted copy.
     */
    private static double plainMedian(final double[] values) {
        final double[] sorted = values.clone();
        Arrays.sort(sorted);
        final int middle = sorted.length / 2;
        if(sorted.length % 2 == 1) {
            return sorted[middle];
        }

        return (sorted[middle - 1] + sorted[middle]) / 2.0;
    }

    /**
     * @return The value of iteration i, an irregular sequence.
     */
    private static double valueOf(final int i) {
        return (i * 7919L % 1000) / 10.0;
    }

    @Nested
    @DisplayName("given one iteration")
    class OneIteration {
        @Test
        public void bestMedianAndLastValuesAreKept() {
            // given
            final RunHistory history = new RunHistory();

            // when
            history.record(new double[] {3.0, 1.0, 2.0, 4.0});

            // then
            Assertions.assertEquals(1, history.iterations());
            Assertions.assertEquals(1.0, history.smallestBest(1));
            Assertions.assertEquals(2.5, history.medianOfMedianValues(1, 1));
            Assertions.assertArrayEquals(new double[] {1.0, 2.0, 3.0, 4.0}, history.lastValues());
        }
    }

    @Nested
    @DisplayName("given 30 000 recorded iterations")
    class LongHistory {
        private final RunHistory history = new RunHistory();

        /**
         * The best values of all iterations, the oldest first.
         */
        private final double[] best = new double[30_000];

        LongHistory() {
            for(int i = 0; i < best.length; ++i) {
                best[i] = valueOf(i);
                history.record(new double[] {best[i] + 2.0, best[i], best[i] + 1.0});
            }
        }

        @Test
        public void twentyThousandIterationsAreKeptAndAllAreCounted() {
            // when
            final int kept = history.size();
            final int counted = history.iterations();

            // then
            Assertions.assertEquals(RunHistory.MAXIMUM_LENGTH, kept);
            Assertions.assertEquals(30_000, counted);
        }

        @Test
        public void theExtremesOfTheLastBestValuesEqualThoseOfAPlainList() {
            // given
            final double[] last = Arrays.copyOfRange(best, 30_000 - 1_234, 30_000);

            // when
            final double smallest = history.smallestBest(1_234);
            final double largest = history.largestBest(1_234);

            // then
            Assertions.assertEquals(Arrays.stream(last).min().orElseThrow(), smallest);
            Assertions.assertEquals(Arrays.stream(last).max().orElseThrow(), largest);
        }

        @Test
        public void theMedianOfAPartEqualsThatOfAPlainList() {
            // given: the part of 1 801 iterations that starts 6 000 iterations before the next one
            final double[] part = Arrays.copyOfRange(best, 24_000, 25_801);
            final double[] medians = Arrays.stream(part)
                                           .map(value -> value + 1.0)
                                           .toArray();

            // when
            final double medianOfBest = history.medianOfBestValues(6_000, 1_801);
            final double medianOfMedians = history.medianOfMedianValues(6_000, 1_801);

            // then
            Assertions.assertEquals(plainMedian(part), medianOfBest);
            Assertions.assertEquals(plainMedian(medians), medianOfMedians);
        }

        @Test
        public void theOldestKeptIterationIsTheTenThousandth() {
            // when
            final double oldest = history.medianOfBestValues(RunHistory.MAXIMUM_LENGTH, 1);

            // then
            Assertions.assertEquals(best[10_000], oldest);
        }
    }
}
