package de.evoal.core.api.ecore.info;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The values within the boundaries of {@link FeatureBoundaries.Boundaries}.
 */
public class BoundariesTest {
    @Nested
    @DisplayName("given included real bounds [1.5, 2.5]")
    class IncludedRealBounds {
        private final FeatureBoundaries.Boundaries boundaries = new FeatureBoundaries.Boundaries(1.5, true, 2.5, true);

        @Test
        public void theBoundsAreTheLowestAndHighestValues() {
            // when
            final double lowest = boundaries.lowest();
            final double highest = boundaries.highest();

            // then
            Assertions.assertEquals(1.5, lowest);
            Assertions.assertEquals(2.5, highest);
        }

        @Test
        public void theWholeNumbersAreRoundedInwards() {
            // when
            final long lowest = boundaries.lowestWhole();
            final long highest = boundaries.highestWhole();

            // then
            Assertions.assertEquals(2, lowest);
            Assertions.assertEquals(2, highest);
        }

        @Test
        public void theBoundsAreAlsoTheLowestAndHighestFloats() {
            // when
            final float lowest = boundaries.lowestFloat();
            final float highest = boundaries.highestFloat();

            // then
            Assertions.assertEquals(1.5f, lowest);
            Assertions.assertEquals(2.5f, highest);
        }

        @Test
        public void theBoundsAreContained() {
            // then
            Assertions.assertTrue(boundaries.contains(1.5));
            Assertions.assertTrue(boundaries.contains(2.5));
            Assertions.assertFalse(boundaries.contains(Math.nextDown(1.5)));
            Assertions.assertFalse(boundaries.contains(Double.NaN));
        }
    }

    @Nested
    @DisplayName("given excluded real bounds (0, 1)")
    class ExcludedRealBounds {
        private final FeatureBoundaries.Boundaries boundaries =
                new FeatureBoundaries.Boundaries(0.0, false, 1.0, false);

        @Test
        public void theNextDoublesInsideAreTheLowestAndHighestValues() {
            // when
            final double lowest = boundaries.lowest();
            final double highest = boundaries.highest();

            // then
            Assertions.assertEquals(Math.nextUp(0.0), lowest);
            Assertions.assertEquals(Math.nextDown(1.0), highest);
        }

        @Test
        public void theNextFloatsInsideAreTheLowestAndHighestFloats() {
            // when
            final float lowest = boundaries.lowestFloat();
            final float highest = boundaries.highestFloat();

            // then
            Assertions.assertEquals(Math.nextUp(0.0f), lowest);
            Assertions.assertEquals(Math.nextDown(1.0f), highest);
        }

        @Test
        public void theBoundsAreNotContained() {
            // then
            Assertions.assertFalse(boundaries.contains(0.0));
            Assertions.assertFalse(boundaries.contains(1.0));
            Assertions.assertTrue(boundaries.contains(0.5));
        }

        @Test
        public void clampMovesAValueOntoTheNearestValueWithin() {
            // when
            final double belowLower = boundaries.clamp(-3.0);
            final double onUpper = boundaries.clamp(1.0);
            final double inside = boundaries.clamp(0.25);

            // then
            Assertions.assertEquals(Math.nextUp(0.0), belowLower);
            Assertions.assertEquals(Math.nextDown(1.0), onUpper);
            Assertions.assertEquals(0.25, inside);
        }

        @Test
        public void noWholeNumberLiesWithin() {
            // when
            final long lowest = boundaries.lowestWhole();
            final long highest = boundaries.highestWhole();

            // then
            Assertions.assertTrue(lowest > highest);
        }
    }

    @Nested
    @DisplayName("given included bounds [0.1, 0.3] that are no floats")
    class BoundsBetweenFloats {
        private final FeatureBoundaries.Boundaries boundaries =
                new FeatureBoundaries.Boundaries(0.1, true, 0.3, true);

        @Test
        public void theFloatsAreTheNearestOnesWithin() {
            // when
            final float lowest = boundaries.lowestFloat();
            final float highest = boundaries.highestFloat();

            // then
            final boolean lowestIsWithin = lowest >= 0.1 && Math.nextDown(lowest) < 0.1;
            final boolean highestIsWithin = highest <= 0.3 && Math.nextUp(highest) > 0.3;
            Assertions.assertTrue(lowestIsWithin, "lowest " + lowest);
            Assertions.assertTrue(highestIsWithin, "highest " + highest);
        }
    }

    @Nested
    @DisplayName("given non-whole bounds (-0.5, 2.5]")
    class NonWholeBounds {
        private final FeatureBoundaries.Boundaries boundaries =
                new FeatureBoundaries.Boundaries(-0.5, false, 2.5, true);

        @Test
        public void theWholeNumbersAreZeroAndTwo() {
            // when
            final long lowest = boundaries.lowestWhole();
            final long highest = boundaries.highestWhole();

            // then
            Assertions.assertEquals(0, lowest);
            Assertions.assertEquals(2, highest);
        }
    }

    @Nested
    @DisplayName("given an integer feature with an excluded 3 and an included 7")
    class ExcludedWholeBound {
        private final FeatureBoundaries.Boundaries boundaries = new FeatureBoundaries.Boundaries(3, false, 7, true);

        @Test
        public void theLowestWholeNumberIsFour() {
            // when
            final long lowest = boundaries.lowestWhole();
            final long highest = boundaries.highestWhole();

            // then
            Assertions.assertEquals(4, lowest);
            Assertions.assertEquals(7, highest);
        }
    }

    @Nested
    @DisplayName("given the range of a long feature")
    class RangeOfAType {
        private final FeatureBoundaries.Boundaries boundaries = new FeatureBoundaries.Boundaries(Long.MIN_VALUE, true,
                                                                                                 Long.MAX_VALUE, true);

        @Test
        public void theWholeNumbersAreExact() {
            // when
            final long lowest = boundaries.lowestWhole();
            final long highest = boundaries.highestWhole();

            // then
            Assertions.assertEquals(Long.MIN_VALUE, lowest);
            Assertions.assertEquals(Long.MAX_VALUE, highest);
        }
    }

    @Nested
    @DisplayName("given real bounds without a value between them")
    class WithoutValue {
        private final FeatureBoundaries.Boundaries boundaries = new FeatureBoundaries.Boundaries(1.0, false, 1.0, true);

        @Test
        public void theLowestValueIsAboveTheHighest() {
            // when
            final double lowest = boundaries.lowest();
            final double highest = boundaries.highest();

            // then
            Assertions.assertTrue(lowest > highest);
            Assertions.assertFalse(boundaries.contains(1.0));
        }
    }

    @Nested
    @DisplayName("given a single bound")
    class SingleBound {
        @Test
        public void theStaticFormsGiveTheValuesWithinIt() {
            // then
            Assertions.assertEquals(4.0, FeatureBoundaries.Boundaries.lowestWhole(3.0, false));
            Assertions.assertEquals(3.0, FeatureBoundaries.Boundaries.lowestWhole(2.1, false));
            Assertions.assertEquals(2.0, FeatureBoundaries.Boundaries.highestWhole(3.0, false));
            Assertions.assertEquals(3.0, FeatureBoundaries.Boundaries.highestWhole(3.0, true));
            Assertions.assertEquals(Math.nextUp(3.0), FeatureBoundaries.Boundaries.lowest(3.0, false));
            Assertions.assertEquals(3.0, FeatureBoundaries.Boundaries.highest(3.0, true));
        }
    }
}
