package de.evoal.optimisation.ea.main.selection;

import java.util.List;
import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.ea.Candidates;
import de.evoal.optimisation.ea.api.selection.CandidateOrder;
import de.evoal.optimisation.ea.api.selection.CrowdedOrder;

/**
 * The survivor selection of NSGA-II with the hand-calculated example of
 *   {@code ParetoFrontsTest}: first front 0, 1, 2, 5 (crowding distances infinite, 5/6,
 *   infinite, 7/6), then 3, then 4.
 */
class Nsga2SelectionTest {
    private final RandomGenerator random = RandomGeneratorFactory.of("L64X128MixRandom").create(42);

    private static List<Candidate> candidates() {
        return List.of(Candidates.withTwoComponents(1, 5), Candidates.withTwoComponents(2, 3),
                       Candidates.withTwoComponents(4, 1), Candidates.withTwoComponents(3, 4),
                       Candidates.withTwoComponents(5, 5), Candidates.withTwoComponents(2, 3));
    }

    @Nested
    @DisplayName("given the six candidates of the hand-calculated example")
    class HandCalculatedExample {
        private final List<Candidate> candidates = candidates();

        @Test
        public void completeFrontsAreSelectedInTheirOrder() {
            // given
            final Nsga2Selection selection = new Nsga2Selection();

            // when
            final List<Candidate> selected = selection.select(candidates, 5, CandidateOrder.BY_VALUE, random);

            // then
            Assertions.assertEquals(List.of(candidates.get(0), candidates.get(1), candidates.get(2), candidates.get(5),
                                            candidates.get(3)),
                                    selected);
        }

        @Test
        public void theFrontThatDoesNotFitIsCutByDescendingCrowdingDistance() {
            // given
            final Nsga2Selection selection = new Nsga2Selection();

            // when
            final List<Candidate> selected = selection.select(candidates, 3, CandidateOrder.BY_VALUE, random);

            // then: infinite (0), infinite (2), 7/6 (5), and 5/6 (1) is left out
            Assertions.assertEquals(List.of(candidates.get(0), candidates.get(2), candidates.get(5)), selected);
        }

        @Test
        public void everyCandidateGetsItsFrontAndCrowdingDistanceAlsoTheOnesNotSelected() {
            // given
            final Nsga2Selection selection = new Nsga2Selection();

            // when
            selection.select(candidates, 3, CandidateOrder.BY_VALUE, random);

            // then
            Assertions.assertEquals(2L, candidates.get(4).properties().get(CrowdedOrder.FRONT));
            Assertions.assertEquals(5.0 / 6.0,
                                    (double) candidates.get(1).properties().get(CrowdedOrder.CROWDING_DISTANCE),
                                    1e-12);
        }

        @Test
        public void itSelectsWithoutReplacement() {
            // given
            final Nsga2Selection selection = new Nsga2Selection();

            // when
            final Executable selectionOfSeven = () -> selection.select(candidates, 7, CandidateOrder.BY_VALUE, random);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, selectionOfSeven);
        }
    }

    @Nested
    @DisplayName("given a constraint group")
    class ConstraintGroup {
        @Test
        public void aDominatedFeasibleCandidateComesBeforeADominatingInfeasibleOne() {
            // given
            final Candidate dominatingInfeasible = Candidates.withTwoComponents(0, 0, 1.0);
            final Candidate lessViolating = Candidates.withTwoComponents(1, 1, 0.5);
            final Candidate feasible = Candidates.withTwoComponents(5, 5, 0.0);
            final List<Candidate> candidates = List.of(dominatingInfeasible, lessViolating, feasible);
            final Nsga2Selection selection = new Nsga2Selection(Candidates.GROUP);

            // when
            final List<Candidate> selected = selection.select(candidates, 2, CandidateOrder.BY_VALUE, random);

            // then
            Assertions.assertEquals(List.of(feasible, lessViolating), selected);
            Assertions.assertEquals(2L, dominatingInfeasible.properties().get(CrowdedOrder.FRONT));
        }
    }
}
