package de.evoal.optimisation.main.stopping;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.models.v202704.optimisation.memory.IndividualRecord;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;
import de.evoal.models.v202704.optimisation.memory.Rank;

/**
 * The fitness measures of the stagnation criterion: {@link BestFitnessMeasure} and {@link MeanFitnessMeasure}.
 */
public class FitnessMeasuresTest {
    private static IndividualRecord individual(final double... fitness) {
        final IndividualRecord individual = MemoryFactory.eINSTANCE.createIndividualRecord();
        for(final double value : fitness) {
            individual.getFitness().add(value);
        }

        return individual;
    }

    private static Rank rank(final IndividualRecord... members) {
        final Rank rank = MemoryFactory.eINSTANCE.createRank();
        for(final IndividualRecord member : members) {
            rank.getMembers().add(member);
        }

        return rank;
    }

    @Nested
    @DisplayName("given rank 0 with fitness 3 and 2 (chosen by the comparator) and rank 1 with fitness 1 and 6")
    class TwoRanks {
        private final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();

        @Test
        public void bestFitnessIsTheSmallestFitnessOfRankZero() {
            // when
            final double best = new BestFitnessMeasure().measure(iteration);

            // then
            Assertions.assertEquals(2.0, best);
        }

        @Test
        public void meanFitnessIsTheMeanOfAllMembers() {
            // when
            final double mean = new MeanFitnessMeasure().measure(iteration);

            // then
            Assertions.assertEquals(3.0, mean);
        }

        @BeforeEach
        public void setUp() {
            // rank 1 holds the smallest fitness, for example of an infeasible individual
            final IndividualRecord three = individual(3.0);
            final IndividualRecord two = individual(2.0);
            final IndividualRecord one = individual(1.0);
            final IndividualRecord six = individual(6.0);
            final Rank first = rank(three, two);
            final Rank second = rank(one, six);

            iteration.getRanks().add(first);
            iteration.getRanks().add(second);
        }
    }

    @Nested
    @DisplayName("given iterations whose individuals have no fitness")
    class WithoutFitness {
        @Test
        public void individualsWithoutFitnessAreIgnoredAndNoneGiveNaN() {
            // given
            final Iteration withoutFitness = MemoryFactory.eINSTANCE.createIteration();
            final IndividualRecord unevaluated = individual();
            final Rank unevaluatedRank = rank(unevaluated);
            withoutFitness.getRanks().add(unevaluatedRank);

            final Iteration mixed = MemoryFactory.eINSTANCE.createIteration();
            final IndividualRecord unevaluatedMember = individual();
            final IndividualRecord four = individual(4.0);
            final Rank mixedRank = rank(unevaluatedMember, four);
            mixed.getRanks().add(mixedRank);

            final Iteration empty = MemoryFactory.eINSTANCE.createIteration();
            final BestFitnessMeasure best = new BestFitnessMeasure();
            final MeanFitnessMeasure mean = new MeanFitnessMeasure();

            // when
            final double bestWithoutFitness = best.measure(withoutFitness);
            final double meanWithoutFitness = mean.measure(withoutFitness);
            final double bestOfEmpty = best.measure(empty);
            final double bestOfMixed = best.measure(mixed);
            final double meanOfMixed = mean.measure(mixed);

            // then
            final boolean bestWithoutFitnessIsNaN = Double.isNaN(bestWithoutFitness);
            final boolean meanWithoutFitnessIsNaN = Double.isNaN(meanWithoutFitness);
            final boolean bestOfEmptyIsNaN = Double.isNaN(bestOfEmpty);

            Assertions.assertTrue(bestWithoutFitnessIsNaN);
            Assertions.assertTrue(meanWithoutFitnessIsNaN);
            Assertions.assertTrue(bestOfEmptyIsNaN);
            Assertions.assertEquals(4.0, bestOfMixed);
            Assertions.assertEquals(4.0, meanOfMixed);
        }
    }
}
