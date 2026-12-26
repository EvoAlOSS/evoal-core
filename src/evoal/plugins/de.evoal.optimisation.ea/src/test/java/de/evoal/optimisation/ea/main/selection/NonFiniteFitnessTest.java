package de.evoal.optimisation.ea.main.selection;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.ea.Candidates;
import de.evoal.optimisation.ea.Statistics;
import de.evoal.optimisation.ea.api.selection.CandidateOrder;
import de.evoal.optimisation.ea.api.selection.SelectionMethod;

/**
 * The fitness-proportional selections with a fitness that is not finite: +Infinity is the
 *   worst value, -Infinity the best, NaN an error.
 */
class NonFiniteFitnessTest {
    /**
     * The source of the selections, for the nested classes.
     */
    private static final String SELECTION_METHODS =
            "de.evoal.optimisation.ea.main.selection.NonFiniteFitnessTest#selections";

    private static final int SELECTIONS = 20_000;

    private final RandomGenerator random = RandomGeneratorFactory.of("L64X128MixRandom").create(11);

    private Map<Candidate, Long> counts(final SelectionMethod selection, final List<Candidate> candidates) {
        final Map<Candidate, Long> counts = new IdentityHashMap<>();
        selection.select(candidates, SELECTIONS, CandidateOrder.BY_VALUE, random)
                 .forEach(candidate -> counts.merge(candidate, 1L, Long::sum));

        return counts;
    }

    static Stream<SelectionMethod> selections() {
        return Stream.of(new RouletteWheelSelection(),
                         new StochasticUniversalSampling(),
                         new BoltzmannSelection(2.0));
    }

    @Nested
    @DisplayName("given a fitness of +Infinity")
    class PositiveInfinity {
        @ParameterizedTest
        @MethodSource(SELECTION_METHODS)
        @DisplayName("+Infinity among finite values is never selected")
        void positiveInfinityIsNeverSelected(final SelectionMethod selection) {
            // given
            final List<Candidate> candidates = Candidates.withFitness(Double.POSITIVE_INFINITY, 0.0, 1.0, 2.0);

            // when
            final Map<Candidate, Long> counts = counts(selection, candidates);

            // then
            Assertions.assertEquals(0L, counts.getOrDefault(candidates.get(0), 0L), selection.name());
            Assertions.assertTrue(counts.getOrDefault(candidates.get(1), 0L) > 0L, selection.name());
        }

        @ParameterizedTest
        @MethodSource(SELECTION_METHODS)
        @DisplayName("+Infinity is not part of the uniform fallback")
        void positiveInfinityIsNotPartOfTheUniformFallback(final SelectionMethod selection) {
            // given: windowing gives the equal finite fitness the weight 0
            final List<Candidate> candidates = Candidates.withFitness(1.0, Double.POSITIVE_INFINITY, 1.0);

            // when
            final Map<Candidate, Long> counts = counts(selection, candidates);

            // then
            Assertions.assertEquals(0L, counts.getOrDefault(candidates.get(1), 0L), selection.name());
            Statistics.assertBinomial(counts.getOrDefault(candidates.get(0), 0L), SELECTIONS, 0.5, selection.name());
        }

        @ParameterizedTest
        @MethodSource(SELECTION_METHODS)
        @DisplayName("candidates that are all +Infinity are selected uniformly")
        void onlyPositiveInfinityIsSelectedUniformly(final SelectionMethod selection) {
            // given
            final List<Candidate> candidates = Candidates.withFitness(Double.POSITIVE_INFINITY,
                                                                      Double.POSITIVE_INFINITY);

            // when
            final Map<Candidate, Long> counts = counts(selection, candidates);

            // then
            Statistics.assertBinomial(counts.getOrDefault(candidates.get(0), 0L), SELECTIONS, 0.5, selection.name());
        }
    }

    @Nested
    @DisplayName("given a fitness of -Infinity")
    class NegativeInfinity {
        @ParameterizedTest
        @MethodSource(SELECTION_METHODS)
        @DisplayName("only the candidates with -Infinity are selected")
        void onlyNegativeInfinityIsSelected(final SelectionMethod selection) {
            // given
            final List<Candidate> candidates = Candidates.withFitness(Double.NEGATIVE_INFINITY, 0.0,
                                                                      Double.NEGATIVE_INFINITY, 5.0);

            // when
            final Map<Candidate, Long> counts = counts(selection, candidates);

            // then
            Assertions.assertEquals(0L, counts.getOrDefault(candidates.get(1), 0L), selection.name());
            Assertions.assertEquals(0L, counts.getOrDefault(candidates.get(3), 0L), selection.name());
            Statistics.assertBinomial(counts.getOrDefault(candidates.get(0), 0L), SELECTIONS, 0.5, selection.name());
        }
    }

    @Nested
    @DisplayName("given a fitness that is NaN")
    class NotANumber {
        @ParameterizedTest
        @MethodSource(SELECTION_METHODS)
        @DisplayName("NaN is rejected with the name of the selection")
        void notANumberIsRejected(final SelectionMethod selection) {
            // given
            final List<Candidate> candidates = Candidates.withFitness(1.0, Double.NaN, 2.0);

            // when
            final IllegalStateException exception = Assertions.assertThrows(IllegalStateException.class,
                    () -> selection.select(candidates, 2, CandidateOrder.BY_VALUE, random));

            // then
            final String message = exception.getMessage();
            Assertions.assertTrue(message.contains("'" + selection.name() + "'"), message);
            Assertions.assertTrue(message.contains("NaN"), message);
        }
    }
}
