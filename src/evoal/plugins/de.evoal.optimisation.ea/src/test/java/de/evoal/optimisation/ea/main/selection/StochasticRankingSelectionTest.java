package de.evoal.optimisation.ea.main.selection;

import java.util.List;
import java.util.OptionalInt;
import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.ea.Candidates;
import de.evoal.optimisation.ea.api.selection.CandidateOrder;

/**
 * The selection {@code 'stochastic-ranking-selection'}.
 */
class StochasticRankingSelectionTest {
    private final RandomGenerator random = RandomGeneratorFactory.of("L64X128MixRandom").create(23);

    private static StochasticRankingSelection selection(final double fitnessProbability,
                                                        final StochasticRankingSelection.Penalty penalty) {
        return new StochasticRankingSelection(Candidates.GROUP, fitnessProbability, OptionalInt.empty(), penalty);
    }

    @Nested
    @DisplayName("given a stochastic ranking selection of the constraint group 'g'")
    class Selection {
        @Test
        @DisplayName("it selects the first candidates of the ranking and records every place")
        void itSelectsTheFirstCandidatesOfTheRankingAndRecordsEveryPlace() {
            // given: feasible: f 3 and f 1, and infeasible: violation 1 and 2
            final Candidate feasibleWorse = Candidates.withViolation(3.0, 0.0);
            final Candidate feasibleBetter = Candidates.withViolation(1.0, 0.0);
            final Candidate slightlyInfeasible = Candidates.withViolation(0.0, 1.0);
            final Candidate infeasible = Candidates.withViolation(-1.0, 2.0);
            final List<Candidate> candidates = List.of(infeasible, feasibleWorse, slightlyInfeasible, feasibleBetter);
            final StochasticRankingSelection selection = selection(0.0,
                                                                   StochasticRankingSelection.Penalty.SQUARED_SUM);

            // when
            final List<Candidate> selected = selection.select(candidates, 2, CandidateOrder.BY_VALUE, random);

            // then
            Assertions.assertEquals(List.of(feasibleBetter, feasibleWorse), selected);
            Assertions.assertEquals(0L, feasibleBetter.properties().get(StochasticRankingSelection.RANK));
            Assertions.assertEquals(1L, feasibleWorse.properties().get(StochasticRankingSelection.RANK));
            Assertions.assertEquals(2L, slightlyInfeasible.properties().get(StochasticRankingSelection.RANK));
            Assertions.assertEquals(3L, infeasible.properties().get(StochasticRankingSelection.RANK));
        }

        @Test
        @DisplayName("it selects without replacement")
        void itSelectsWithoutReplacement() {
            // given
            final List<Candidate> candidates = Candidates.withFitness(1.0, 2.0);
            final StochasticRankingSelection selection = selection(0.45, StochasticRankingSelection.Penalty.SUM);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> selection.select(candidates, 3, CandidateOrder.BY_VALUE, random));

            // then
            Assertions.assertTrue(e.getMessage().contains("without replacement"), e.getMessage());
        }

        @Test
        @DisplayName("it ranks stochastically, also nested in elitism")
        void itRanksStochastically() {
            // given
            final StochasticRankingSelection selection = selection(0.45, StochasticRankingSelection.Penalty.SUM);
            final EliteSelection elitism = new EliteSelection(1,
                                                              selection(0.45, StochasticRankingSelection.Penalty.SUM));

            // when
            final boolean selectionRanksStochastically = selection.ranksStochastically();
            final boolean elitismRanksStochastically = elitism.ranksStochastically();

            // then
            Assertions.assertTrue(selectionRanksStochastically);
            Assertions.assertTrue(elitismRanksStochastically);
        }
    }

    @Nested
    @DisplayName("given the names of the penalties")
    class PenaltyNames {
        @Test
        @DisplayName("the penalties have the names of the DL")
        void thePenaltiesHaveTheNamesOfTheDl() {
            // when
            final StochasticRankingSelection.Penalty sum = StochasticRankingSelection.Penalty.of("sum");
            final StochasticRankingSelection.Penalty squaredSum = StochasticRankingSelection.Penalty.of("squared-sum");
            final Executable other = () -> StochasticRankingSelection.Penalty.of("other");

            // then
            Assertions.assertEquals(StochasticRankingSelection.Penalty.SUM, sum);
            Assertions.assertEquals(StochasticRankingSelection.Penalty.SQUARED_SUM, squaredSum);
            Assertions.assertThrows(IllegalArgumentException.class, other);
        }
    }

    @Nested
    @DisplayName("given the DL of the optimisation")
    class DefinitionLanguage {
        @Test
        @DisplayName("the DL states the defaults of the paper")
        void theDlStatesTheDefaultsOfThePaper() {
            // given
            final DefinitionModule module =
                    LanguageHelper.loadFromClasspath("de/evoal/optimisation/ea/optimisation.dl");
            final String name = "stochastic-ranking-selection";

            // when
            final ClassDefinition type = module.getTypes()
                                               .stream()
                                               .filter(definition -> name.equals(definition.getName()))
                                               .findFirst()
                                               .orElseThrow();
            final AttributeDefinition group = type.findAttribute("group");

            // then
            Assertions.assertFalse(group.isOptional());
            Assertions.assertNull(group.getInitialisation());

            Assertions.assertNotNull(type.findAttribute("fitness-probability").getInitialisation());
            Assertions.assertTrue(type.findAttribute("sweeps").isOptional());
            Assertions.assertNotNull(type.findAttribute("penalty").getInitialisation());
        }
    }
}
