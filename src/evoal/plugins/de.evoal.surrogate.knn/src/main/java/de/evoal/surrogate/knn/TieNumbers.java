package de.evoal.surrogate.knn;

import java.util.Arrays;
import java.util.Objects;
import java.util.random.RandomGenerator;

import lombok.NonNull;

/**
 * The uniform numbers of the tie breaking by randomisation ({@link TieBreaking#RANDOMISATION},
 *   after Devroye et al. 1994). They are drawn once at training and stored in the model file, so
 *   the model is deterministic and a loaded model predicts as the trained one. Devroye et al.
 *   draw a new z for every query. Here one z serves all queries.
 *
 * @param query The number z of every query, in [0, 1).
 * @param rows The number Z_i of each complete training row, in [0, 1), in the order of the rows.
 */
public record TieNumbers(double query, double[] rows) {
    /**
     * Checks the numbers and copies the row numbers.
     *
     * @throws IllegalArgumentException if a number is outside [0, 1].
     */
    public TieNumbers {
        rows = Objects.requireNonNull(rows, "rows").clone();
        final boolean queryInside = inUnitInterval(query);
        final boolean rowsInside = Arrays.stream(rows)
                                         .allMatch(TieNumbers::inUnitInterval);
        if(!queryInside || !rowsInside) {
            throw new IllegalArgumentException("The numbers of the tie breaking by randomisation must lie in [0, 1].");
        }
    }

    /**
     * @return The distance |Z_i - z| of the row i, which decides among tied rows.
     */
    double distanceOf(final int row) {
        return Math.abs(rows[row] - query);
    }

    /**
     * Draws the number of the query first, then one number per training row.
     *
     * @param rows The number of complete training rows.
     * @param random The generator to draw from.
     * @return The drawn numbers.
     */
    public static TieNumbers draw(final int rows, final @NonNull RandomGenerator random) {
        final double query = random.nextDouble();
        final double[] numbers = new double[rows];
        for(int i = 0; i < rows; ++i) {
            numbers[i] = random.nextDouble();
        }

        return new TieNumbers(query, numbers);
    }

    @Override
    public boolean equals(final Object other) {
        return other instanceof TieNumbers numbers
               && Double.compare(query, numbers.query) == 0
               && Arrays.equals(rows, numbers.rows);
    }

    @Override
    public int hashCode() {
        return 31 * Double.hashCode(query) + Arrays.hashCode(rows);
    }

    private static boolean inUnitInterval(final double value) {
        return value >= 0.0 && value <= 1.0;
    }

    /**
     * @return A copy of the numbers of the training rows.
     */
    @Override
    public double[] rows() {
        return rows.clone();
    }

    @Override
    public String toString() {
        return "TieNumbers[query=" + query + ", rows=" + rows.length + "]";
    }
}
