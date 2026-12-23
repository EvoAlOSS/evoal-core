package de.evoal.pipeline.api.split;

import java.util.Arrays;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The rounding of a split ({@link SplitRounding}): the totals of the parts by Hamilton's method, and the counts of
 *   every stratum and part by controlled rounding.
 */
public class SplitRoundingTest {
    private static final double[] FIVE_THREE_TWO = {0.5, 0.3, 0.2};

    private static final int[] IN_ORDER = {0, 1, 2};

    /**
     * Expects that every count is the exact share of its stratum rounded down or up, that the counts of every
     *   stratum add up to its units, and that the counts of every part add up to its total.
     */
    private static void assertControlledRounding(final int[] unitsOfStrata, final double[] shares,
                                                 final int[] totals, final int[][] counts) {
        final double sum = Arrays.stream(shares)
                                 .sum();
        for(int stratum = 0; stratum < unitsOfStrata.length; ++stratum) {
            final int[] row = counts[stratum];
            final int units = IntStream.of(row)
                                       .sum();
            Assertions.assertEquals(unitsOfStrata[stratum], units);
            for(int part = 0; part < shares.length; ++part) {
                final double exact = unitsOfStrata[stratum] * shares[part] / sum;
                final double distance = Math.abs(row[part] - exact);
                Assertions.assertTrue(distance < 1, "stratum " + stratum + ", part " + part);
            }
        }

        for(int part = 0; part < shares.length; ++part) {
            final int column = part;
            final int total = Arrays.stream(counts)
                                    .mapToInt(row -> row[column])
                                    .sum();
            Assertions.assertEquals(totals[column], total, "part " + part);
        }
    }

    private static int[] repeated(final int value, final int times) {
        final int[] values = new int[times];
        Arrays.fill(values, value);

        return values;
    }

    @Nested
    @DisplayName("given the totals of the parts")
    public class GivenTheTotals {
        @Test
        public void everyPartGetsItsShareRoundedDownAndTheLargestRemaindersOneMore() {
            // when
            final int[] totals = SplitRounding.totals(11, FIVE_THREE_TWO, IN_ORDER);

            // then: 5.5, 3.3 and 2.2
            Assertions.assertArrayEquals(new int[] {6, 3, 2}, totals);
        }

        @Test
        public void aShareThatIsWholeOnlyWithinTheToleranceIsNotRoundedDown() {
            // when: 0.29 * 100 is 28.999999999999996
            final int[] totals = SplitRounding.totals(100, new double[] {0.29, 0.71}, new int[] {0, 1});

            // then
            Assertions.assertArrayEquals(new int[] {29, 71}, totals);
        }

        @Test
        public void equalRemaindersGetTheUnitsInTheTieOrder() {
            // when
            final int[] earlier = SplitRounding.totals(3, new double[] {0.5, 0.5}, new int[] {0, 1});
            final int[] later = SplitRounding.totals(3, new double[] {0.5, 0.5}, new int[] {1, 0});

            // then
            Assertions.assertArrayEquals(new int[] {2, 1}, earlier);
            Assertions.assertArrayEquals(new int[] {1, 2}, later);
        }

        @Test
        public void noUnitsGiveNoUnitToAnyPart() {
            // when
            final int[] totals = SplitRounding.totals(0, FIVE_THREE_TWO, IN_ORDER);

            // then
            Assertions.assertArrayEquals(new int[] {0, 0, 0}, totals);
        }
    }

    @Nested
    @DisplayName("given strata of units")
    public class GivenStrata {
        @Test
        public void tenStrataOfNineUnitsGiveTheExactTotals() {
            // given: the example of the concept, exact 45, 27 and 18
            final int[] unitsOfStrata = repeated(9, 10);
            final int[] totals = SplitRounding.totals(90, FIVE_THREE_TWO, IN_ORDER);
            final int[] strataOrder = IntStream.range(0, 10)
                                               .toArray();

            // when
            final int[][] counts = SplitRounding.counts(unitsOfStrata, FIVE_THREE_TWO, totals, strataOrder);

            // then
            Assertions.assertArrayEquals(new int[] {45, 27, 18}, totals);
            assertControlledRounding(unitsOfStrata, FIVE_THREE_TWO, totals, counts);
        }

        @Test
        public void twoUnitsPerStratumStillFillTheSmallPart() {
            // given: rounding every stratum alone gives the test part nothing
            final double[] shares = {0.8, 0.2};
            final int[] unitsOfStrata = repeated(2, 5);
            final int[] totals = SplitRounding.totals(10, shares, new int[] {0, 1});
            final int[] strataOrder = IntStream.range(0, 5)
                                               .toArray();

            // when
            final int[][] counts = SplitRounding.counts(unitsOfStrata, shares, totals, strataOrder);

            // then
            Assertions.assertArrayEquals(new int[] {8, 2}, totals);
            assertControlledRounding(unitsOfStrata, shares, totals, counts);
        }

        @Test
        public void theStrataOrderDecidesWhichStratumGetsTheLeftUnit() {
            // given
            final double[] shares = {0.5, 0.5};
            final int[] unitsOfStrata = {1, 1};
            final int[] totals = {1, 1};

            // when
            final int[][] first = SplitRounding.counts(unitsOfStrata, shares, totals, new int[] {0, 1});
            final int[][] second = SplitRounding.counts(unitsOfStrata, shares, totals, new int[] {1, 0});

            // then
            assertControlledRounding(unitsOfStrata, shares, totals, first);
            assertControlledRounding(unitsOfStrata, shares, totals, second);
            final boolean isSame = Arrays.deepEquals(first, second);
            Assertions.assertFalse(isSame);
        }

        @Test
        public void totalsWithoutAControlledRoundingGiveTotalsBetweenTheRoundedShares() {
            // given: 3, 1, 3, 3 rounds the exact totals 3.5, 1.67, 2.5 and 2.33, but no rounding of the strata has them
            final double[] shares = {7.0 / 20, 1.0 / 6, 1.0 / 4, 7.0 / 30};
            final int[] unitsOfStrata = {4, 6};
            final int[] totals = {3, 1, 3, 3};

            // when
            final int[][] counts = SplitRounding.counts(unitsOfStrata, shares, totals, new int[] {0, 1});

            // then
            final int[] actual = IntStream.range(0, shares.length)
                                          .map(part -> counts[0][part] + counts[1][part])
                                          .toArray();
            assertControlledRounding(unitsOfStrata, shares, actual, counts);
            final double[] exact = {3.5, 10.0 / 6, 2.5, 7.0 / 3};
            for(int part = 0; part < shares.length; ++part) {
                final double distance = Math.abs(actual[part] - exact[part]);
                Assertions.assertTrue(distance < 1, "part " + part);
            }

            final boolean isSame = Arrays.equals(totals, actual);
            Assertions.assertFalse(isSame);
        }
    }
}
