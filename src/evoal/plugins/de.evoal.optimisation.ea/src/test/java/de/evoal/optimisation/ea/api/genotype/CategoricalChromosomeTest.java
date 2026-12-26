package de.evoal.optimisation.ea.api.genotype;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.EAttribute;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.ea.Candidates;
import de.evoal.optimisation.ea.api.operators.MutationOperator;
import de.evoal.optimisation.ea.api.operators.RecombinationOperator;
import de.evoal.optimisation.ea.main.operators.CreepMutation;
import de.evoal.optimisation.ea.main.operators.DependentValues;
import de.evoal.optimisation.ea.main.operators.MultiPointCrossover;
import de.evoal.optimisation.ea.main.operators.RandomResetMutation;
import de.evoal.optimisation.ea.main.operators.SinglePointCrossover;
import de.evoal.optimisation.ea.main.operators.UniformCrossover;

/**
 * The chromosome of enums and its operators (#402). Features: c of an enum with three literals,
 *   t of an enum with two and o of an enum with one literal.
 */
public class CategoricalChromosomeTest {
    private static final int TRIALS = 500;

    private final EAttribute c = Candidates.enumeration("c", "red", "green", "blue");

    private final EAttribute t = Candidates.enumeration("t", "on", "off");

    private final EAttribute o = Candidates.enumeration("o", "only");

    private final CategoricalChromosome chromosome = new CategoricalChromosome(List.of(c, t, o));

    private final Random random = new Random(1);

    private final Space space = Candidates.space(c, t, o);

    private TypedEObject candidate(final String colour, final String state) {
        final TypedEObject candidate = space.newEObject();
        candidate.eSet(c, Candidates.literal(c, colour));
        candidate.eSet(t, Candidates.literal(t, state));
        candidate.eSet(o, Candidates.literal(o, "only"));

        return candidate;
    }

    private TypedEObject decoded(final Genes genes) {
        final TypedEObject candidate = space.newEObject();
        chromosome.decode(genes, candidate);

        return candidate;
    }

    @Nested
    @DisplayName("given a candidate")
    class GivenACandidate {
        @Test
        public void decodingItsGenesGivesItsLiterals() {
            // given
            final TypedEObject candidate = candidate("blue", "off");

            // when
            final IntegerGenes genes = chromosome.encode(candidate);
            final TypedEObject decoded = decoded(genes);

            // then
            Assertions.assertEquals("[2, 1, 0]", genes.toString());
            Assertions.assertSame(candidate.eGet(c), decoded.eGet(c));
            Assertions.assertSame(candidate.eGet(t), decoded.eGet(t));
            Assertions.assertSame(candidate.eGet(o), decoded.eGet(o));
        }

        @ParameterizedTest
        @CsvSource({"STICK, blue", "WRAP, red", "BOUNCE, green"})
        public void aGeneBeyondTheLastLiteralIsBroughtBack(final BoundaryHandling handling, final String expected) {
            // given
            final IntegerGenes genes = chromosome.encode(candidate("blue", "off"));
            genes.set(0, 3);

            // when
            chromosome.handleBoundaries(genes, handling);

            // then
            Assertions.assertSame(Candidates.literal(c, expected), decoded(genes).eGet(c));
        }
    }

    @Nested
    @DisplayName("given an operator")
    class GivenAnOperator {
        private static Stream<RecombinationOperator> recombinations() {
            return Stream.of(new SinglePointCrossover(1.0), new MultiPointCrossover(1.0, 2),
                             new UniformCrossover(1.0, 0.5));
        }

        @ParameterizedTest
        @EnumSource
        public void creepGivesOnlyLiterals(final BoundaryHandling handling) {
            assertOnlyLiterals(new CreepMutation(1.0, 1.0, 3), handling);
        }

        @Test
        public void randomResetGivesOnlyLiterals() {
            assertOnlyLiterals(new RandomResetMutation(1.0, 1.0, true, DependentValues.REDRAW), BoundaryHandling.STICK);
        }

        private void assertOnlyLiterals(final MutationOperator mutation, final BoundaryHandling handling) {
            // given
            final IntegerGenes genes = chromosome.encode(candidate("red", "on"));
            final Set<Object> colours = new HashSet<>();

            // when
            for(int trial = 0; trial < TRIALS; ++trial) {
                mutation.mutate(genes, 1.0, random);
                chromosome.handleBoundaries(genes, handling);
                final TypedEObject decoded = decoded(genes);
                colours.add(decoded.eGet(c));
            }

            // then
            final Set<Object> literals = Set.of(Candidates.literal(c, "red"), Candidates.literal(c, "green"),
                                                Candidates.literal(c, "blue"));
            Assertions.assertEquals(literals, colours);
        }

        @ParameterizedTest
        @MethodSource("recombinations")
        public void aRecombinationExchangesTheLiteralsOfTheParents(final RecombinationOperator recombination) {
            for(int trial = 0; trial < TRIALS; ++trial) {
                // given
                final IntegerGenes a = chromosome.encode(candidate("red", "on"));
                final IntegerGenes b = chromosome.encode(candidate("blue", "off"));

                // when
                recombination.recombine(a, b, random);

                // then
                final Set<Object> colours = Set.of(decoded(a).eGet(c), decoded(b).eGet(c));
                final Set<Object> states = Set.of(decoded(a).eGet(t), decoded(b).eGet(t));
                Assertions.assertEquals(Set.of(Candidates.literal(c, "red"), Candidates.literal(c, "blue")), colours);
                Assertions.assertEquals(Set.of(Candidates.literal(t, "on"), Candidates.literal(t, "off")), states);
            }
        }
    }

    @Nested
    @DisplayName("given a reset that does not allow the same value")
    class OtherValuesOnly {
        private final MutationOperator mutation = new RandomResetMutation(1.0, 1.0, false, DependentValues.REDRAW);

        @Test
        public void aGeneNeverKeepsItsValueUnlessItHasOnlyOne() {
            for(int trial = 0; trial < TRIALS; ++trial) {
                // given
                final IntegerGenes before = chromosome.encode(candidate("green", "on"));
                final IntegerGenes after = before.copy();

                // when
                mutation.mutate(after, 1.0, random);

                // then
                Assertions.assertFalse(before.equalAt(after, 0));
                Assertions.assertEquals(1, after.get(1));
                Assertions.assertEquals(0, after.get(2));
            }
        }
    }

    @Nested
    @DisplayName("given a reset that allows the same value")
    class AnyValue {
        @Test
        public void theDefaultDrawsTheSameNumbersAsBefore() {
            // given
            final IntegerGenes genes = chromosome.encode(candidate("green", "on"));
            final Random expected = new Random(7);

            // when
            new RandomResetMutation(1.0, 1.0, true, DependentValues.REDRAW).mutate(genes, 1.0, new Random(7));

            // then
            final long[] literals = {3, 2, 1};
            for(int gene = 0; gene < literals.length; ++gene) {
                expected.nextDouble();
                Assertions.assertEquals(expected.nextLong(0, literals[gene]), genes.get(gene));
            }
        }
    }
}
