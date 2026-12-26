package de.evoal.optimisation.ea.main.selection;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.math.EvoalMath;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.ea.api.selection.CandidateOrder;
import de.evoal.optimisation.ea.Candidates;
import de.evoal.optimisation.ea.Statistics;
import de.evoal.optimisation.ea.api.selection.SelectionMethod;

/**
 * Statistical tests of the selections: with a fixed seed and many selections, every candidate
 *   is selected as often as its selection probability says, within +-4 standard deviations.
 *   The candidates have the fitness 0 (best) to 4 (worst).
 */
public class SelectionStatisticsTest {
    private static final int SELECTIONS = 50_000;

    /**
     * The candidates, worst first, so the selections cannot rely on the order.
     */
    private final List<Candidate> candidates = Candidates.withFitness(4.0, 3.0, 2.0, 1.0, 0.0);

    private final RandomGenerator random = RandomGeneratorFactory.of("L64X128MixRandom").create(7);

    /**
     * @param counts The number of selections of each candidate.
     * @param name The name of the selection, for the messages.
     * @param probabilities The selection probability of the candidates with the fitness 0 to 4.
     */
    private void assertFrequencies(final Map<Candidate, Long> counts, final String name,
                                   final double... probabilities) {
        for(int fitness = 0; fitness < probabilities.length; ++fitness) {
            final Candidate candidate = candidates.get(4 - fitness);
            Statistics.assertBinomial(counts.getOrDefault(candidate, 0L), SELECTIONS, probabilities[fitness],
                                      name + ", fitness " + fitness);
        }
    }

    /**
     * @return The number of selections of each candidate in {@value #SELECTIONS} selections.
     */
    private Map<Candidate, Long> counts(final SelectionMethod selection, final List<Candidate> population) {
        final Map<Candidate, Long> counts = new IdentityHashMap<>();
        selection.select(population, SELECTIONS, CandidateOrder.BY_VALUE, random)
                 .forEach(candidate -> counts.merge(candidate, 1L, Long::sum));

        return counts;
    }

    @Nested
    @DisplayName("given five candidates with the fitness 0 to 4")
    class DifferentFitness {
        @Test
        @DisplayName("a tournament selects the best of its competitors")
        public void tournamentSelectsTheBestOfItsCompetitors() {
            // given: P(position j) = ((n - j)^s - (n - j - 1)^s) / n^s with n = 5, s = 2
            final SelectionMethod selection = new TournamentSelection(2);

            // when
            final Map<Candidate, Long> counts = counts(selection, candidates);

            // then
            assertFrequencies(counts, selection.name(), 9 / 25.0, 7 / 25.0, 5 / 25.0, 3 / 25.0, 1 / 25.0);
        }

        @Test
        @DisplayName("truncation selects uniformly from the best")
        public void truncationSelectsUniformlyFromTheBest() {
            // given: ceil(0.5 * 5) = 3
            final SelectionMethod selection = new TruncationSelection(0.5);

            // when
            final Map<Candidate, Long> counts = counts(selection, candidates);

            // then
            assertFrequencies(counts, selection.name(), 1 / 3.0, 1 / 3.0, 1 / 3.0, 0.0, 0.0);
        }

        @Test
        @DisplayName("random selection is uniform")
        public void randomSelectionIsUniform() {
            // given
            final SelectionMethod selection = new RandomSelection();

            // when
            final Map<Candidate, Long> counts = counts(selection, candidates);

            // then
            assertFrequencies(counts, selection.name(), 0.2, 0.2, 0.2, 0.2, 0.2);
        }

        @Test
        @DisplayName("linear ranking follows the ranks")
        public void linearRankingFollowsTheRanks() {
            // given: eta- = 0.5, eta+ = 1.5: (0.5 + (i - 1) / 4) / 5 for the ranks i = 5 (best) to 1
            final SelectionMethod selection = new LinearRankingSelection(0.5);

            // when
            final Map<Candidate, Long> counts = counts(selection, candidates);

            // then
            assertFrequencies(counts, selection.name(), 0.3, 0.25, 0.2, 0.15, 0.1);
        }

        @Test
        @DisplayName("exponential ranking follows the powers of c")
        public void exponentialRankingFollowsThePowersOfC() {
            // given
            final double c = 0.5;
            final double total = 1 + c + c * c + c * c * c + c * c * c * c;
            final SelectionMethod selection = new ExponentialRankingSelection(c);

            // when
            final Map<Candidate, Long> counts = counts(selection, candidates);

            // then
            assertFrequencies(counts, selection.name(), 1 / total, c / total, c * c / total, c * c * c / total,
                              c * c * c * c / total);
        }

        @Test
        @DisplayName("the roulette wheel uses the windowed fitness")
        public void rouletteWheelUsesTheWindowedFitness() {
            // given: f_max - f = 4, 3, 2, 1, 0
            final SelectionMethod selection = new RouletteWheelSelection();

            // when
            final Map<Candidate, Long> counts = counts(selection, candidates);

            // then
            assertFrequencies(counts, selection.name(), 0.4, 0.3, 0.2, 0.1, 0.0);
        }

        @Test
        @DisplayName("Boltzmann selection uses the exponential weights")
        public void boltzmannUsesTheExponentialWeights() {
            // given
            final double temperature = 2.0;
            final double[] weights = new double[5];
            double total = 0.0;
            for(int f = 0; f < 5; ++f) {
                weights[f] = EvoalMath.exp(-f / temperature);
                total += weights[f];
            }
            final SelectionMethod selection = new BoltzmannSelection(temperature);

            // when
            final Map<Candidate, Long> counts = counts(selection, candidates);

            // then
            assertFrequencies(counts, selection.name(), weights[0] / total, weights[1] / total, weights[2] / total,
                              weights[3] / total, weights[4] / total);
        }

        @Test
        @DisplayName("stochastic universal sampling selects the floor or the ceiling of the expectation")
        public void stochasticUniversalSamplingSelectsTheFloorOrCeilingOfTheExpectation() {
            // given: 7 selections with the roulette probabilities 0.4, 0.3, 0.2, 0.1, 0: expected 2.8, 2.1, 1.4,
            //   0.7, 0
            final double[] expected = {2.8, 2.1, 1.4, 0.7, 0.0};
            final SelectionMethod selection = new StochasticUniversalSampling();
            final int spins = 10_000;

            // when
            final List<List<Candidate>> samples = new ArrayList<>();
            for(int spin = 0; spin < spins; ++spin) {
                samples.add(selection.select(candidates, 7, CandidateOrder.BY_VALUE, random));
            }

            // then
            final long[] totals = new long[5];
            for(final List<Candidate> sample : samples) {
                final Map<Candidate, Integer> counts = new IdentityHashMap<>();
                sample.forEach(candidate -> counts.merge(candidate, 1, Integer::sum));

                for(int fitness = 0; fitness < 5; ++fitness) {
                    final int count = counts.getOrDefault(candidates.get(4 - fitness), 0);
                    Assertions.assertTrue(count == Math.floor(expected[fitness])
                                          || count == Math.ceil(expected[fitness]),
                                          "fitness " + fitness + " selected " + count + " times");
                    totals[fitness] += count;
                }
            }

            // the fractional part decides between floor and ceiling: one binomial draw per spin
            for(int fitness = 0; fitness < 5; ++fitness) {
                final double fraction = expected[fitness] - Math.floor(expected[fitness]);
                final long ceilings = totals[fitness] - (long) Math.floor(expected[fitness]) * spins;
                Statistics.assertBinomial(ceilings, spins, fraction, "fitness " + fitness);
            }
        }

        @Test
        @DisplayName("elitism selects the best first")
        public void elitismSelectsTheBestFirst() {
            // given
            final EliteSelection selection = new EliteSelection(2, new RandomSelection());

            // when
            final List<Candidate> selected = selection.select(candidates, 4, CandidateOrder.BY_VALUE, random);

            // then
            Assertions.assertSame(candidates.get(4), selected.get(0));
            Assertions.assertSame(candidates.get(3), selected.get(1));
            Assertions.assertEquals(4, selected.size());
        }
    }

    @Nested
    @DisplayName("given candidates of equal fitness")
    class EqualFitness {
        @Test
        @DisplayName("fitness-proportional selections with equal fitness are uniform")
        public void fitnessProportionalSelectionsWithEqualFitnessAreUniform() {
            // given
            final List<Candidate> equal = Candidates.withFitness(1.0, 1.0, 1.0, 1.0);
            final SelectionMethod selection = new RouletteWheelSelection();

            // when
            final Map<Candidate, Long> counts = counts(selection, equal);

            // then
            for(final Candidate candidate : equal) {
                Statistics.assertBinomial(counts.getOrDefault(candidate, 0L), SELECTIONS, 0.25, "equal fitness");
            }
        }
    }
}
