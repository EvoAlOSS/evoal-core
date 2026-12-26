package de.evoal.optimisation.ea.main;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import de.evoal.optimisation.ea.api.operators.MutationOperator;
import de.evoal.optimisation.ea.api.operators.RecombinationOperator;
import de.evoal.optimisation.ea.main.operators.BitFlipMutation;
import de.evoal.optimisation.ea.main.operators.SinglePointCrossover;

/**
 * The plan of the operators of the chromosomes.
 */
class OperatorPlanTest {
    @Nested
    @DisplayName("given a recombination of chromosome 0 and a mutation of chromosome 2 of four")
    class OperatorsOfTwoChromosomes {
        @Test
        public void aChromosomeWithoutRecombinationsAndMutationsIsReportedAsUnchanged() {
            // given
            final SinglePointCrossover crossover = new SinglePointCrossover(1.0);
            final BitFlipMutation mutation = new BitFlipMutation(1.0, Double.NaN);
            final OperatorUse<RecombinationOperator> recombinationUse =
                    new OperatorUse<>(crossover, 0, "test/recombination");
            final OperatorUse<MutationOperator> mutationUse = new OperatorUse<>(mutation, 2, "test/mutation");
            final OperatorPlan plan = new OperatorPlan(List.of(recombinationUse), List.of(mutationUse));

            // when
            final List<Integer> unchanged = plan.unchangedChromosomes(4);

            // then
            Assertions.assertEquals(List.of(1, 3), unchanged);
        }
    }

    @Nested
    @DisplayName("given a negative chromosome")
    class NegativeChromosome {
        @Test
        public void anOperatorUseNeedsAChromosome() {
            // given
            final SinglePointCrossover crossover = new SinglePointCrossover(1.0);

            // when
            final Executable creation = () -> new OperatorUse<>(crossover, -1, "test/recombination");

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }
    }
}
