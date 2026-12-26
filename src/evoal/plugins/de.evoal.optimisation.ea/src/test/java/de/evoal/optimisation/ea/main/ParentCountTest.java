package de.evoal.optimisation.ea.main;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.optimisation.ea.main.selection.EliteSelection;
import de.evoal.optimisation.ea.main.selection.StochasticRankingSelection;
import de.evoal.optimisation.ea.main.selection.TournamentSelection;

/**
 * The start-up check that the parent selection can choose 2 * ceil(lambda / 2) parents from
 *   the mu candidates of the population.
 */
class ParentCountTest {
    @Nested
    @DisplayName("given a selection with replacement")
    class WithReplacement {
        @Test
        public void aSelectionWithReplacementChoosesAnyNumberOfParents() {
            // given
            final TournamentSelection selection = new TournamentSelection(2);

            // when
            final Executable check = () -> EvolutionaryAlgorithm.checkParentCount(selection, 4, 101);

            // then
            Assertions.assertDoesNotThrow(check);
        }
    }

    @Nested
    @DisplayName("given a selection without replacement")
    class WithoutReplacement {
        @Test
        public void aSelectionWithoutReplacementChoosesAtMostMuParents() {
            // given
            final StochasticRankingSelection selection = new StochasticRankingSelection();

            // when: 11 offspring need 12 parents
            final Executable nineOffspring = () -> EvolutionaryAlgorithm.checkParentCount(selection, 10, 9);
            final Executable elevenOffspring = () -> EvolutionaryAlgorithm.checkParentCount(selection, 10, 11);

            // then
            Assertions.assertDoesNotThrow(nineOffspring);
            final InitializationException exception = Assertions.assertThrows(InitializationException.class,
                                                                              elevenOffspring);
            final String message = exception.getMessage();
            Assertions.assertTrue(message.contains("'stochastic-ranking-selection' can choose at most 10"), message);
        }
    }

    @Nested
    @DisplayName("given elitism")
    class Elitism {
        @Test
        public void elitismAddsItsEliteToWhatTheNestedSelectionCanChoose() {
            // given: 2 elite + at most 10 of the rest
            final EliteSelection withoutReplacement = new EliteSelection(2, new StochasticRankingSelection());
            final EliteSelection withReplacement = new EliteSelection(2, new TournamentSelection(2));

            // when
            final Executable twelveOffspring = () -> EvolutionaryAlgorithm.checkParentCount(withoutReplacement, 10, 12);
            final Executable thirteenOffspring =
                    () -> EvolutionaryAlgorithm.checkParentCount(withoutReplacement, 10, 13);
            final Executable manyOffspring = () -> EvolutionaryAlgorithm.checkParentCount(withReplacement, 10, 99);

            // then
            Assertions.assertDoesNotThrow(twelveOffspring);
            Assertions.assertThrows(InitializationException.class, thirteenOffspring);
            Assertions.assertDoesNotThrow(manyOffspring);
        }
    }
}
