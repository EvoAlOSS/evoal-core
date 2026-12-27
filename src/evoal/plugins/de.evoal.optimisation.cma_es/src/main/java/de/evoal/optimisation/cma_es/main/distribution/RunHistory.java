package de.evoal.optimisation.cma_es.main.distribution;

import java.util.Arrays;

/**
 * The function values of the iterations of one CMA-ES run (from its start or its last
 *   restart) that the termination criteria read: the best and the median value of every
 *   iteration and all values of the last one. The values are in the canonical direction,
 *   smaller is better.
 * <p>
 * The history counts every recorded iteration ({@link #iterations()}) but keeps the best and
 *   median values of the last {@link #MAXIMUM_LENGTH} iterations only, in two ring buffers.
 *   It answers the questions of the criteria without copying all kept values: the extremes of
 *   the last best values and the median of a part of them, which sorts only that part.
 */
public final class RunHistory {
    /**
     * The largest number of iterations the criterion 'stagnation' looks at, and the number of
     *   iterations whose values are kept.
     */
    public static final int MAXIMUM_LENGTH = 20_000;

    /**
     * The best value of every kept iteration.
     */
    private final RingBuffer bestValues = new RingBuffer();

    /**
     * The number of recorded iterations, also those that are no longer kept.
     */
    private int iterations;

    /**
     * The values of the last iteration, sorted in ascending order.
     */
    private double[] lastValues = new double[0];

    /**
     * The median value of every kept iteration.
     */
    private final RingBuffer medianValues = new RingBuffer();

    /**
     * @return The number of recorded iterations, also those that are no longer kept.
     */
    public int iterations() {
        return iterations;
    }

    /**
     * @param count The number of the last iterations, from 1 to {@link #size()}.
     * @return The largest best value of the last {@code count} iterations.
     */
    public double largestBest(final int count) {
        return Arrays.stream(bestValues.part(count, count))
                     .max()
                     .orElseThrow();
    }

    /**
     * @return The values of the last iteration, sorted in ascending order.
     */
    public double[] lastValues() {
        return lastValues.clone();
    }

    /**
     * @return The median of the sorted values, the mean of the middle two for an even number.
     */
    private static double median(final double[] sorted) {
        final int middle = sorted.length / 2;
        if(sorted.length % 2 == 1) {
            return sorted[middle];
        }

        return (sorted[middle - 1] + sorted[middle]) / 2.0;
    }

    /**
     * @return The median of a part of the values, see {@link #medianOfBestValues(int, int)}.
     */
    private static double medianOf(final RingBuffer values, final int start, final int length) {
        final double[] part = values.part(start, length);
        Arrays.sort(part);

        return median(part);
    }

    /**
     * @param start The number of iterations before the next one at which the part starts:
     *   the part begins with iteration {@code iterations() - start}. At most {@link #size()}.
     * @param length The number of iterations of the part, from 1 to {@code start}.
     * @return The median of the best values of the part.
     */
    public double medianOfBestValues(final int start, final int length) {
        return medianOf(bestValues, start, length);
    }

    /**
     * @param start The number of iterations before the next one at which the part starts:
     *   the part begins with iteration {@code iterations() - start}. At most {@link #size()}.
     * @param length The number of iterations of the part, from 1 to {@code start}.
     * @return The median of the median values of the part.
     */
    public double medianOfMedianValues(final int start, final int length) {
        return medianOf(medianValues, start, length);
    }

    /**
     * Records the values of an iteration.
     *
     * @param values The values of the candidates of the iteration, in any order, at least one.
     * @throws IllegalArgumentException if no value is given.
     */
    public void record(final double[] values) {
        if(values.length == 0) {
            throw new IllegalArgumentException("An iteration needs at least one value.");
        }

        final double[] sorted = values.clone();
        Arrays.sort(sorted);

        final double median = median(sorted);
        bestValues.add(sorted[0]);
        medianValues.add(median);
        lastValues = sorted;
        ++iterations;
    }

    /**
     * @return The number of kept iterations, the smaller of {@link #iterations()} and
     *   {@link #MAXIMUM_LENGTH}.
     */
    public int size() {
        return Math.min(iterations, MAXIMUM_LENGTH);
    }

    /**
     * @param count The number of the last iterations, from 1 to {@link #size()}.
     * @return The smallest best value of the last {@code count} iterations.
     */
    public double smallestBest(final int count) {
        return Arrays.stream(bestValues.part(count, count))
                     .min()
                     .orElseThrow();
    }

    /**
     * The values of the last {@link #MAXIMUM_LENGTH} iterations, the oldest is overwritten
     *   first.
     */
    private static final class RingBuffer {
        /**
         * The index of the next value.
         */
        private int next;

        /**
         * The values. The newest value is at the index before {@link #next}.
         */
        private final double[] values = new double[MAXIMUM_LENGTH];

        /**
         * Adds a value and overwrites the oldest one if the buffer is full.
         */
        private void add(final double value) {
            values[next] = value;
            next = (next + 1) % MAXIMUM_LENGTH;
        }

        /**
         * @param start The age of the first value of the part, 1 for the newest value.
         * @param length The number of values of the part.
         * @return A copy of the part, the oldest value first.
         */
        private double[] part(final int start, final int length) {
            final double[] part = new double[length];
            for(int i = 0; i < length; ++i) {
                final int age = start - i;
                final int index = Math.floorMod(next - age, MAXIMUM_LENGTH);
                part[i] = values[index];
            }

            return part;
        }
    }
}
