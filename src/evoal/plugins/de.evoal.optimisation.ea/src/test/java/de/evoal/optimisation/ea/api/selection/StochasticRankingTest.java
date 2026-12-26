package de.evoal.optimisation.ea.api.selection;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import de.evoal.optimisation.ea.Statistics;

/**
 * The procedure of stochastic ranking (Runarsson and Yao 2000, Fig. 1).
 */
class StochasticRankingTest {
    private static final int TRIALS = 10_000;

    private final RandomGenerator random = RandomGeneratorFactory.of("L64X128MixRandom").create(17);

    @Nested
    @DisplayName("given five candidates of which 1 and 3 are feasible")
    class MixedCandidates {
        private final double[] fitness = {1.0, 5.0, 0.5, 3.0, 2.0};

        private final double[] penalty = {2.0, 0.0, 1.0, 0.0, 3.0};

        @Test
        public void withoutFitnessProbabilityFeasibleCandidatesComeFirstByFitnessThenInfeasibleOnesByPenalty() {
            // when
            final StochasticRanking.Result result = StochasticRanking.rank(fitness, penalty, 0.0, 5, random);

            // then
            Assertions.assertArrayEquals(new int[] {3, 1, 2, 0, 4}, result.order());
            Assertions.assertEquals(0, result.fitnessComparisons());
        }

        @Test
        public void withFitnessProbabilityOneTheConstraintsAreIgnored() {
            // when
            final StochasticRanking.Result result = StochasticRanking.rank(fitness, penalty, 1.0, 5, random);

            // then
            Assertions.assertArrayEquals(new int[] {2, 0, 4, 3, 1}, result.order());
            Assertions.assertEquals(0, result.penaltyComparisons());
        }
    }

    @Nested
    @DisplayName("given only feasible candidates")
    class FeasibleCandidates {
        @Test
        public void feasibleNeighboursAreAlwaysComparedByFitness() {
            // given
            final double[] fitness = {4.0, 2.0, 3.0, 1.0};
            final double[] penalty = {0.0, 0.0, 0.0, 0.0};

            // when
            final StochasticRanking.Result result = StochasticRanking.rank(fitness, penalty, 0.0, 4, random);

            // then
            Assertions.assertArrayEquals(new int[] {3, 1, 2, 0}, result.order());
            Assertions.assertEquals(0, result.fitnessComparisons());
            Assertions.assertEquals(0, result.penaltyComparisons());
        }
    }

    @Nested
    @DisplayName("given a maximum number of sweeps")
    class Sweeps {
        @Test
        public void theRankingStopsAfterASweepWithoutSwap() {
            // given
            final double[] equal = {1.0, 1.0, 1.0, 1.0};

            // when
            final StochasticRanking.Result result = StochasticRanking.rank(equal, new double[4], 0.45, 4, random);

            // then
            Assertions.assertEquals(1, result.sweeps());
        }

        @Test
        public void theRankingStopsAfterTheMaximumNumberOfSweeps() {
            // given: ten distinct values in a random order need more than two sweeps, but only two are allowed
            final double[] fitness = {9.0, 8.0, 7.0, 6.0, 5.0, 4.0, 3.0, 2.0, 1.0, 0.0};

            // when
            final StochasticRanking.Result result = StochasticRanking.rank(fitness, new double[10], 0.45, 2, random);

            // then
            Assertions.assertEquals(2, result.sweeps());
        }
    }

    @Nested
    @DisplayName("given an infeasible pair")
    class InfeasiblePair {
        @Test
        public void anInfeasiblePairIsDecidedByFitnessWithTheFitnessProbability() {
            // given: candidate 0 has the better fitness, candidate 1 the smaller penalty: whatever the
            //   initial order, 0 is first exactly if the single comparison is decided by fitness
            final double[] fitness = {1.0, 2.0};
            final double[] penalty = {2.0, 1.0};

            // when
            final List<StochasticRanking.Result> results = new ArrayList<>();
            for(int trial = 0; trial < TRIALS; ++trial) {
                results.add(StochasticRanking.rank(fitness, penalty, 0.45, 1, random));
            }

            // then
            long first = 0;
            long byFitness = 0;
            for(final StochasticRanking.Result result : results) {
                first += result.order()[0] == 0 ? 1 : 0;
                byFitness += result.fitnessComparisons();
                Assertions.assertEquals(1, result.fitnessComparisons() + result.penaltyComparisons());
            }

            Statistics.assertBinomial(first, TRIALS, 0.45, "candidate 0 first");
            Assertions.assertEquals(first, byFitness);
        }
    }

    @Nested
    @DisplayName("given invalid arguments")
    class InvalidArguments {
        @Test
        public void invalidArgumentsAreRejected() {
            // when
            final Executable differentLengths = () -> StochasticRanking.rank(new double[2], new double[3], 0.45, 1,
                                                                             random);
            final Executable probabilityAboveOne = () -> StochasticRanking.rank(new double[2], new double[2], 1.5, 1,
                                                                                random);
            final Executable noSweep = () -> StochasticRanking.rank(new double[2], new double[2], 0.45, 0, random);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, differentLengths);
            Assertions.assertThrows(IllegalArgumentException.class, probabilityAboveOne);
            Assertions.assertThrows(IllegalArgumentException.class, noSweep);
        }
    }
}
