package de.evoal.pipeline.impl.components.split;

import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.pipeline.api.split.RowDistance;

/**
 * The selection of Kennard and Stone ({@link KennardStone}), with the examples of Kennard and Stone (1969).
 */
public class KennardStoneTest {
    /**
     * @return The distance of the DL type, fitted to the rows.
     */
    private static RowDistance fitted(final String type, final double[][] rows) {
        final RowDistance distance = switch(type) {
            case "euclidean-distance" -> new EuclideanDistance();
            case "standardised-euclidean-distance" -> new StandardisedEuclideanDistance();
            case "range-scaled-euclidean-distance" -> new RangeScaledEuclideanDistance();
            case "mahalanobis-distance" -> new MahalanobisDistance();
            default -> throw new IllegalArgumentException(type);
        };
        final List<String> features = IntStream.range(0, rows[0].length)
                                               .mapToObj(feature -> "f" + feature)
                                               .toList();
        distance.fit(rows, features);

        return distance;
    }

    /**
     * @return The 5² grid of Kennard and Stone (1969, Section 3A, Figure 1): the points numbered row by row from the
     *   top left, the first coordinate from left to right, the second from top to bottom, each the level times the
     *   step plus the offset.
     */
    private static double[][] grid5x5(final double step, final double offset) {
        final double[][] rows = new double[25][];
        for(int row = 0; row < 5; ++row) {
            for(int column = 0; column < 5; ++column) {
                final double first = (column - 2) * step + offset;
                final double second = (2 - row) * step + offset;
                rows[5 * row + column] = new double[] {first, second};
            }
        }

        return rows;
    }

    /**
     * @return The indexes counted from 1, as the paper counts the points.
     */
    private static int[] numbersOf(final int[] order) {
        return IntStream.of(order)
                        .map(index -> index + 1)
                        .toArray();
    }

    private static int[] order(final double[][] rows, final int count, final String distance) {
        final RowDistance fitted = fitted(distance, rows);

        return new KennardStone(fitted, 1).order(rows, count);
    }

    @Nested
    @DisplayName("given the examples of Kennard and Stone (1969)")
    public class GivenThePaper {
        @Test
        public void theGrid5x5GivesTheOrderOfSection3A() {
            // given
            final double[][] rows = grid5x5(1, 0);

            // when
            final int[] order = order(rows, 9, "euclidean-distance");

            // then
            Assertions.assertArrayEquals(new int[] {1, 25, 5, 21, 13, 3, 11, 15, 23}, numbersOf(order));
        }

        @Test
        public void theGrid4x4x4x4GivesTheFirst18PointsOfSection3B() {
            // given: the levels -3, -1, 1 and 3, the fourth factor fastest
            final double[] levels = {-3, -1, 1, 3};
            final double[][] rows = new double[256][];
            for(int index = 0; index < 256; ++index) {
                final double first = levels[index / 64];
                final double second = levels[index / 16 % 4];
                final double third = levels[index / 4 % 4];
                final double fourth = levels[index % 4];
                rows[index] = new double[] {first, second, third, fourth};
            }

            // when
            final int[] order = order(rows, 18, "euclidean-distance");

            // then
            Assertions.assertArrayEquals(new int[] {1, 256, 16, 52, 61, 196, 205, 241, 4, 13, 49, 64, 193, 208, 244,
                                                    253, 86, 171},
                                         numbersOf(order));
        }

        @ParameterizedTest
        @ValueSource(strings = {"euclidean-distance", "standardised-euclidean-distance",
                                "range-scaled-euclidean-distance", "mahalanobis-distance"})
        public void aScaledGridWhoseStepIsNoPowerOfTwoKeepsTheTies(final String distance) {
            // given
            final double[][] rows = grid5x5(3, 7);

            // when
            final int[] order = order(rows, 9, distance);

            // then
            Assertions.assertArrayEquals(new int[] {1, 25, 5, 21, 13, 3, 11, 15, 23}, numbersOf(order));
        }
    }

    @Nested
    @DisplayName("given features of different ranges")
    public class GivenDifferentRanges {
        private final double[][] rows = {{0, 0.0}, {10, 0.4}, {5, 1.0}, {2, 0.9}, {8, 0.1}};

        @Test
        public void theEuclideanDistanceFollowsTheWiderFeature() {
            // when
            final int[] order = order(rows, 5, "euclidean-distance");

            // then
            Assertions.assertArrayEquals(new int[] {0, 1, 2, 3, 4}, order);
        }

        @Test
        public void theStandardisedDistanceWeighsBothFeatures() {
            // when
            final int[] order = order(rows, 5, "standardised-euclidean-distance");

            // then
            Assertions.assertArrayEquals(new int[] {0, 1, 3, 4, 2}, order);
        }
    }

    @Nested
    @DisplayName("given special rows")
    public class GivenSpecialRows {
        @Test
        public void aConstantFeatureDoesNotChangeTheOrderOfTheStandardisedDistance() {
            // given
            final double[][] withConstant = {{0, 5, 0.0}, {10, 5, 0.4}, {5, 5, 1.0}, {2, 5, 0.9}, {8, 5, 0.1}};

            // when
            final int[] order = order(withConstant, 5, "standardised-euclidean-distance");

            // then
            Assertions.assertArrayEquals(new int[] {0, 1, 3, 4, 2}, order);
        }

        @Test
        public void rowsAtTheSamePointGiveTheOrderOfTheirIndexes() {
            // given
            final double[][] rows = {{1, 2}, {1, 2}, {1, 2}, {1, 2}};

            // when
            final int[] order = order(rows, 3, "euclidean-distance");

            // then
            Assertions.assertArrayEquals(new int[] {0, 1, 2}, order);
        }

        @Test
        public void replicatesOfChosenRowsComeLastAndAreCounted() {
            // given
            final double[][] rows = {{0}, {10}, {0}, {10}, {5}};
            final RowDistance distance = fitted("euclidean-distance", rows);

            // when
            final KennardStone.Selection selection = new KennardStone(distance, 1).select(rows, 3);

            // then
            Assertions.assertArrayEquals(new int[] {0, 1, 4}, selection.order());
            Assertions.assertEquals(2, selection.replicates());
        }

        @Test
        public void tiedStartPairsGoToTheSmallestFirstThenSecondIndex() {
            // given: the pairs (1, 2), (1, 4), (2, 3) and (3, 4) are 2 apart
            final double[][] rows = {{1}, {0}, {2}, {0}, {2}};

            // when
            final int[] order = order(rows, 2, "euclidean-distance");

            // then
            Assertions.assertArrayEquals(new int[] {1, 2}, order);
        }
    }

    @Nested
    @DisplayName("given a number of rows to choose")
    public class GivenACount {
        private final double[][] rows = {{0}, {3}, {10}, {6}};

        @Test
        public void noRowGivesAnEmptyOrder() {
            // when
            final int[] order = order(rows, 0, "euclidean-distance");

            // then
            Assertions.assertArrayEquals(new int[0], order);
        }

        @Test
        public void oneRowIsTheFirstOfTheFarthestPair() {
            // when
            final int[] order = order(rows, 1, "euclidean-distance");

            // then
            Assertions.assertArrayEquals(new int[] {0}, order);
        }

        @Test
        public void allRowsAreAnOrderOfAllRows() {
            // when
            final int[] order = order(rows, 4, "euclidean-distance");

            // then
            Assertions.assertArrayEquals(new int[] {0, 2, 3, 1}, order);
        }

        @Test
        public void aDistanceThatIsNotFiniteStopsTheRun() {
            // given: the difference of the first two rows is larger than the largest double
            final double[][] rows = {{-Double.MAX_VALUE}, {Double.MAX_VALUE}, {0}};
            final RowDistance distance = fitted("euclidean-distance", rows);
            final KennardStone selection = new KennardStone(distance, 1);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> selection.order(rows, 2));

            // then
            Assertions.assertEquals("The distance of the rows 1 and 2 is Infinity, but Kennard-Stone needs a finite "
                                    + "one: the values of the features are too large or too far apart for the "
                                    + "distance.",
                                    e.getMessage());
        }

        @Test
        public void moreRowsThanThereAreAreRejected() {
            // given
            final RowDistance distance = fitted("euclidean-distance", rows);
            final KennardStone selection = new KennardStone(distance, 1);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> selection.order(rows, 5));

            // then
            Assertions.assertEquals("Kennard-Stone can choose from 0 to 4 rows, but not 5.", e.getMessage());
        }
    }

    @Nested
    @DisplayName("given several threads")
    public class GivenThreads {
        @Test
        public void theOrderIsTheSameAsWithOneThread() {
            // given: rounded values, so that some distances are tied
            final Random random = new Random(42);
            final double[][] rows = new double[1500][];
            for(int row = 0; row < rows.length; ++row) {
                final double first = random.nextInt(20);
                final double second = random.nextInt(20);
                final double third = Math.round(random.nextGaussian() * 100) / 10.0;
                rows[row] = new double[] {first, second, third};
            }

            final RowDistance distance = fitted("standardised-euclidean-distance", rows);

            // when
            final KennardStone.Selection serial = new KennardStone(distance, 1).select(rows, 1200);
            final KennardStone.Selection parallel = new KennardStone(distance, 4).select(rows, 1200);
            final KennardStone.Selection odd = new KennardStone(distance, 7).select(rows, 1200);

            // then
            Assertions.assertArrayEquals(serial.order(), parallel.order());
            Assertions.assertArrayEquals(serial.order(), odd.order());
            Assertions.assertEquals(serial.replicates(), parallel.replicates());
        }
    }
}
