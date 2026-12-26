package de.evoal.optimisation.ea.api.selection;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 * Non-dominated sorting and crowding distance with hand-calculated fronts.
 */
class ParetoFrontsTest {
    /**
     * Six points (f1, f2), both minimised:
     * <ul>
     *   <li>0 (1, 5), 1 (2, 3), 2 (4, 1) and 5 (2, 3) form the first front (1 and 5 are equal),</li>
     *   <li>3 (3, 4) is dominated by 1 and 5,</li>
     *   <li>4 (5, 5) is dominated by 3.</li>
     * </ul>
     */
    static final List<double[]> POINTS = List.of(new double[] {1, 5}, new double[] {2, 3}, new double[] {4, 1},
                                                 new double[] {3, 4}, new double[] {5, 5}, new double[] {2, 3});

    @Nested
    @DisplayName("given two fitness vectors")
    class Dominance {
        @Test
        public void dominanceNeedsOneBetterAndNoWorseComponent() {
            // given
            final double[] better = {1, 2};
            final double[] worse = {1, 3};
            final double[] equal = {1, 2};
            final double[] incomparable = {2, 2};
            final double[] shorter = {1};

            // when
            final boolean betterDominates = ParetoFronts.dominates(better, worse);
            final boolean worseDominates = ParetoFronts.dominates(worse, better);
            final boolean equalDominates = ParetoFronts.dominates(better, equal);
            final boolean incomparableDominates = ParetoFronts.dominates(worse, incomparable);
            final Executable differentLengths = () -> ParetoFronts.dominates(shorter, better);

            // then
            Assertions.assertTrue(betterDominates);
            Assertions.assertFalse(worseDominates);
            Assertions.assertFalse(equalDominates, "equal vectors");
            Assertions.assertFalse(incomparableDominates, "incomparable");
            Assertions.assertThrows(IllegalArgumentException.class, differentLengths);
        }

        @Test
        public void aFeasiblePointBeatsAnInfeasibleOneAndTheSmallerViolationBeatsTheLarger() {
            // given
            final double[] good = {1.0, 1.0};
            final double[] bad = {2.0, 2.0};

            // when
            final boolean feasibleBeatsInfeasible = ParetoFronts.constrainedDominates(bad, 0.0, good, 0.5);
            final boolean infeasibleBeatsFeasible = ParetoFronts.constrainedDominates(good, 0.5, bad, 0.0);
            final boolean smallerBeatsLarger = ParetoFronts.constrainedDominates(bad, 0.25, good, 0.5);
            final boolean equalViolations = ParetoFronts.constrainedDominates(good, 0.5, bad, 0.5);
            final boolean bothFeasible = ParetoFronts.constrainedDominates(good, 0.0, bad, 0.0);

            // then
            Assertions.assertTrue(feasibleBeatsInfeasible);
            Assertions.assertFalse(infeasibleBeatsFeasible);
            Assertions.assertTrue(smallerBeatsLarger);
            Assertions.assertFalse(equalViolations);
            Assertions.assertTrue(bothFeasible);
        }
    }

    @Nested
    @DisplayName("given points without constraint violations")
    class Fronts {
        @Test
        public void theHandCalculatedExampleGivesItsFrontsWithEqualPointsInTheSameFront() {
            // when
            final List<List<Integer>> fronts = ParetoFronts.fronts(POINTS);

            // then
            Assertions.assertEquals(List.of(List.of(0, 1, 2, 5), List.of(3), List.of(4)), fronts);
        }

        @Test
        public void mutuallyNonDominatedPointsFormOneFront() {
            // given
            final List<double[]> line = List.of(new double[] {0, 3}, new double[] {1, 2}, new double[] {2, 1},
                                                new double[] {3, 0});

            // when
            final List<List<Integer>> fronts = ParetoFronts.fronts(line);

            // then
            Assertions.assertEquals(List.of(List.of(0, 1, 2, 3)), fronts);
        }

        @Test
        public void aChainOfDominatedPointsGivesOneFrontPerPoint() {
            // given
            final List<double[]> chain = List.of(new double[] {3, 3}, new double[] {1, 1}, new double[] {2, 2});

            // when
            final List<List<Integer>> fronts = ParetoFronts.fronts(chain);

            // then
            Assertions.assertEquals(List.of(List.of(1), List.of(2), List.of(0)), fronts);
        }
    }

    @Nested
    @DisplayName("given a front of finite points")
    class CrowdingDistances {
        @Test
        public void theCrowdingDistanceIsInfiniteAtTheEndsAndTheNormalisedNeighbourGapsInside() {
            // when
            final double[] distances = ParetoFronts.crowdingDistances(POINTS, List.of(0, 1, 2, 5));

            // then: f1 sorted: 0 (1), 1 (2), 5 (2), 2 (4), range 3, and f2 sorted: 2 (1), 1 (3), 5 (3), 0 (5),
            //   range 4
            Assertions.assertEquals(Double.POSITIVE_INFINITY, distances[0]);
            Assertions.assertEquals((2.0 - 1.0) / 3.0 + (3.0 - 1.0) / 4.0, distances[1], 1e-12);
            Assertions.assertEquals(Double.POSITIVE_INFINITY, distances[2]);
            Assertions.assertEquals((4.0 - 2.0) / 3.0 + (5.0 - 3.0) / 4.0, distances[3], 1e-12);
        }

        @Test
        public void frontsOfOneOrTwoMembersHaveInfiniteCrowdingDistances() {
            // when
            final double[] single = ParetoFronts.crowdingDistances(POINTS, List.of(3));
            final double[] pair = ParetoFronts.crowdingDistances(POINTS, List.of(0, 2));

            // then
            Assertions.assertArrayEquals(new double[] {Double.POSITIVE_INFINITY}, single);
            Assertions.assertArrayEquals(new double[] {Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY}, pair);
        }

        @Test
        public void aComponentWithoutRangeAddsNothingToTheInnerMembers() {
            // given
            final List<double[]> points = List.of(new double[] {0, 1}, new double[] {1, 1}, new double[] {2, 1});

            // when
            final double[] distances = ParetoFronts.crowdingDistances(points, List.of(0, 1, 2));

            // then
            Assertions.assertEquals(Double.POSITIVE_INFINITY, distances[0]);
            Assertions.assertEquals((2.0 - 0.0) / 2.0, distances[1], 1e-12);
            Assertions.assertEquals(Double.POSITIVE_INFINITY, distances[2]);
        }
    }

    @Nested
    @DisplayName("given points with constraint violations")
    class Violations {
        @Test
        public void theFeasiblePointsFormTheFirstFrontsAndTheInfeasibleOnesFollowByViolation() {
            // given
            final List<double[]> fitness = List.of(new double[] {1, 1}, new double[] {2, 2}, new double[] {3, 0},
                                                   new double[] {0, 0}, new double[] {0, 3});
            final double[] violations = {0.0, 0.0, 0.0, 0.5, 0.25};

            // when
            final List<List<Integer>> fronts = ParetoFronts.fronts(fitness, violations);

            // then
            Assertions.assertEquals(List.of(List.of(0, 2), List.of(1), List.of(4), List.of(3)), fronts);
        }

        @Test
        public void violationsOfZeroGiveThePlainParetoFronts() {
            // given
            final List<double[]> fitness = List.of(new double[] {1, 1}, new double[] {2, 2}, new double[] {0, 3});

            // when
            final List<List<Integer>> plain = ParetoFronts.fronts(fitness);
            final List<List<Integer>> constrained = ParetoFronts.fronts(fitness, new double[3]);

            // then
            Assertions.assertEquals(plain, constrained);
        }
    }

    @Nested
    @DisplayName("given a front with infinite fitness components")
    class InfiniteComponents {
        @Test
        public void aComponentWithPlusAndMinusInfinityGivesNoNaNDistanceAndInfinityAtTheEnds() {
            // given: f1 is finite with range 3, f2 runs from -Infinity to +Infinity
            final List<double[]> points = List.of(new double[] {0, Double.POSITIVE_INFINITY}, new double[] {1, 2},
                                                  new double[] {2, 1}, new double[] {3, Double.NEGATIVE_INFINITY});
            final List<Integer> front = List.of(0, 1, 2, 3);

            // when
            final List<List<Integer>> fronts = ParetoFronts.fronts(points);
            final double[] distances = ParetoFronts.crowdingDistances(points, front);

            // then: only f1 adds to the inner members
            Assertions.assertEquals(List.of(front), fronts);
            Assertions.assertArrayEquals(new double[] {Double.POSITIVE_INFINITY, 2.0 / 3.0, 2.0 / 3.0,
                                                       Double.POSITIVE_INFINITY},
                                         distances, 1e-12);
        }

        @Test
        public void aComponentThatIsInfiniteForEveryMemberGivesNoNaNDistance() {
            // given: f1 and f2 have range 2, f3 is +Infinity everywhere
            final double infinity = Double.POSITIVE_INFINITY;
            final List<double[]> points = List.of(new double[] {0, 2, infinity}, new double[] {1, 1, infinity},
                                                  new double[] {2, 0, infinity});
            final List<Integer> front = List.of(0, 1, 2);

            // when
            final List<List<Integer>> fronts = ParetoFronts.fronts(points);
            final double[] distances = ParetoFronts.crowdingDistances(points, front);

            // then: the NaN range of f3 adds nothing
            Assertions.assertEquals(List.of(front), fronts);
            Assertions.assertArrayEquals(new double[] {infinity, 2.0, infinity}, distances, 1e-12);
        }
    }
}
