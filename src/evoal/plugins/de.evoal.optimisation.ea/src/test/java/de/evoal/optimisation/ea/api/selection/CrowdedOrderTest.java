package de.evoal.optimisation.ea.api.selection;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import de.evoal.optimisation.api.evaluation.ConfiguredEvaluationStrategy;
import de.evoal.optimisation.api.fitness.Evaluation;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.ea.Candidates;

/**
 * The crowded-comparison operator and the assignment of fronts and crowding distances.
 */
class CrowdedOrderTest {
    private final CrowdedOrder order = new CrowdedOrder();

    private static Candidate ranked(final int front, final double distance) {
        final Candidate candidate = Candidates.withTwoComponents(0, 0);
        candidate.setProperty(CrowdedOrder.FRONT, (long) front);
        candidate.setProperty(CrowdedOrder.CROWDING_DISTANCE, distance);
        return candidate;
    }

    @Nested
    @DisplayName("given candidates with a front and a crowding distance")
    class RankedCandidates {
        @Test
        public void aLowerFrontIsBetterWhateverTheCrowdingDistance() {
            // given
            final Candidate lower = ranked(0, 0.1);
            final Candidate higher = ranked(1, Double.POSITIVE_INFINITY);

            // when
            final boolean lowerIsBetter = order.isBetter(lower, higher);
            final boolean higherIsBetter = order.isBetter(higher, lower);

            // then
            Assertions.assertTrue(lowerIsBetter);
            Assertions.assertFalse(higherIsBetter);
        }

        @Test
        public void inTheSameFrontALargerCrowdingDistanceIsBetterAndEqualDistancesAreEqual() {
            // given
            final Candidate far = ranked(2, 0.5);
            final Candidate near = ranked(2, 0.4);
            final Candidate boundary = ranked(2, Double.POSITIVE_INFINITY);
            final Candidate otherBoundary = ranked(2, Double.POSITIVE_INFINITY);

            // when
            final boolean largerIsBetter = order.isBetter(far, near);
            final boolean infiniteIsBetter = order.isBetter(boundary, near);
            final int boundaries = order.compare(boundary, otherBoundary);

            // then
            Assertions.assertTrue(largerIsBetter);
            Assertions.assertTrue(infiniteIsBetter);
            Assertions.assertEquals(0, boundaries);
        }

        @Test
        public void aMemberOfTheNextPopulationUsesTheFrontOfTheCandidateItIsACopyOf() {
            // given
            final Candidate selected = ranked(0, 1.0);

            // when
            final Candidate survivor = selected.survivor();

            // then
            final Candidate closer = ranked(0, 0.5);
            Assertions.assertTrue(CrowdedOrder.isRanked(survivor));
            Assertions.assertTrue(order.isBetter(survivor, closer));
        }

        @Test
        public void bestFirstSortsByFrontThenByDescendingCrowdingDistanceAndTiesKeepTheirOrder() {
            // given
            final Candidate a = ranked(1, 0.2);
            final Candidate b = ranked(0, 0.3);
            final Candidate c = ranked(0, Double.POSITIVE_INFINITY);
            final Candidate d = ranked(0, 0.3);

            // when
            final List<Candidate> sorted = order.bestFirst(List.of(a, b, c, d));

            // then
            Assertions.assertEquals(List.of(c, b, d, a), sorted);
        }
    }

    @Nested
    @DisplayName("given a candidate without front")
    class Unranked {
        @Test
        public void aCandidateWithoutFrontCannotBeCompared() {
            // given
            final Candidate unranked = Candidates.withTwoComponents(0, 0);
            final Candidate ranked = ranked(0, 1.0);

            // when
            final boolean isRanked = CrowdedOrder.isRanked(unranked);
            final Executable comparison = () -> order.compare(unranked, ranked);

            // then
            Assertions.assertFalse(isRanked);
            Assertions.assertThrows(IllegalStateException.class, comparison);
        }
    }

    @Nested
    @DisplayName("given the six points of the hand-calculated example")
    class HandCalculatedExample {
        @Test
        public void assignSetsFrontAndCrowdingDistanceOfEveryCandidate() {
            // given
            final List<double[]> points = ParetoFrontsTest.POINTS;
            final List<Candidate> candidates = points.stream()
                                                     .map(point -> Candidates.withTwoComponents(point[0], point[1]))
                                                     .toList();

            // when
            final List<List<Integer>> fronts = CrowdedOrder.assign(candidates);

            // then
            Assertions.assertEquals(List.of(List.of(0, 1, 2, 5), List.of(3), List.of(4)), fronts);
            Assertions.assertEquals(List.of(0L, 0L, 0L, 1L, 2L, 0L),
                                    candidates.stream()
                                              .map(candidate -> candidate.properties().get(CrowdedOrder.FRONT))
                                              .toList());
            Assertions.assertEquals(Double.POSITIVE_INFINITY,
                                    candidates.get(4).properties().get(CrowdedOrder.CROWDING_DISTANCE));
            Assertions.assertEquals(1.0 / 3.0 + 0.5,
                                    (double) candidates.get(1).properties().get(CrowdedOrder.CROWDING_DISTANCE),
                                    1e-12);
        }
    }

    @Nested
    @DisplayName("given a fitness that is NaN or infinite")
    class NotANumber {
        @Test
        public void assignStopsAndNamesTheCandidateAndTheComponent() {
            // given
            final Candidate nan = Candidates.withTwoComponents(1.0, Double.NaN);
            final List<Candidate> candidates = List.of(Candidates.withTwoComponents(0.0, 0.0), nan);

            // when
            final IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                                                                        () -> CrowdedOrder.assign(candidates));

            // then
            Assertions.assertEquals("NSGA-II needs a fitness of numbers, but component 2 of 2 of the fitness of " + nan
                                    + " is NaN.",
                                    error.getMessage());
        }

        @Test
        public void anInfiniteComponentIsAllowed() {
            // given
            final List<Candidate> candidates = List.of(Candidates.withTwoComponents(0.0, Double.POSITIVE_INFINITY),
                                                       Candidates.withTwoComponents(1.0, 0.0));

            // when
            final List<List<Integer>> fronts = CrowdedOrder.assign(candidates);

            // then
            Assertions.assertEquals(List.of(List.of(0, 1)), fronts);
        }
    }

    @Nested
    @DisplayName("given a member of the next population that was re-evaluated")
    class ReEvaluated {
        private static Candidate reEvaluated(final Candidate member, final Candidate values) {
            final Evaluation evaluation = values.evaluation();

            return member.reEvaluated(evaluation, ConfiguredEvaluationStrategy.RE_EVALUATED);
        }

        @Test
        public void itsFrontWasSortedOnItsCurrentValuesIfTheReEvaluationKeptThem() {
            // given
            final Candidate selected = Candidates.withTwoComponents(1.0, 2.0, 0.5);
            CrowdedOrder.assign(List.of(selected), Candidates.GROUP);
            final Candidate member = selected.survivor();

            // when
            final Candidate same = reEvaluated(member, Candidates.withTwoComponents(1.0, 2.0, 0.5));

            // then
            Assertions.assertTrue(CrowdedOrder.isRankedOnCurrentValues(same, Candidates.GROUP));
            Assertions.assertTrue(CrowdedOrder.isRankedOnCurrentValues(same, null));
        }

        @Test
        public void itsFrontIsOutOfDateIfTheReEvaluationChangedTheFitnessOrTheViolation() {
            // given
            final Candidate selected = Candidates.withTwoComponents(1.0, 2.0, 0.5);
            CrowdedOrder.assign(List.of(selected), Candidates.GROUP);
            final Candidate member = selected.survivor();

            // when
            final Candidate otherFitness = reEvaluated(member, Candidates.withTwoComponents(1.0, 3.0, 0.5));
            final Candidate otherViolation = reEvaluated(member, Candidates.withTwoComponents(1.0, 2.0, 0.25));

            // then
            Assertions.assertFalse(CrowdedOrder.isRankedOnCurrentValues(otherFitness, Candidates.GROUP));
            Assertions.assertFalse(CrowdedOrder.isRankedOnCurrentValues(otherViolation, Candidates.GROUP));
            Assertions.assertTrue(CrowdedOrder.isRankedOnCurrentValues(otherViolation, null));
        }

        @Test
        public void aCandidateWithoutFrontWasNeverSorted() {
            // given
            final Candidate unranked = Candidates.withTwoComponents(0.0, 0.0);

            // when
            final boolean current = CrowdedOrder.isRankedOnCurrentValues(unranked, null);

            // then
            Assertions.assertFalse(current);
        }
    }
}
