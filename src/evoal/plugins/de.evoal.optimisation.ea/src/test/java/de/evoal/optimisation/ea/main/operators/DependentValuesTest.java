package de.evoal.optimisation.ea.main.operators;

import java.util.List;
import java.util.random.RandomGenerator;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import de.evoal.core.api.ecore.info.FeatureBoundaries.Boundaries;

import de.evoal.optimisation.api.builder.AttributeSlots.Slot;
import de.evoal.optimisation.api.builder.TreeMethod;
import de.evoal.optimisation.ea.ModelSpace;
import de.evoal.optimisation.ea.Signals;
import de.evoal.optimisation.ea.api.genotype.BoundaryHandling;
import de.evoal.optimisation.ea.api.genotype.ModelChromosome;
import de.evoal.optimisation.ea.api.genotype.ModelGenes;

/**
 * What {@code 'random-reset-mutation'} does with the numbers of an object that gets another signal
 *   ({@link DependentValues}).
 */
public class DependentValuesTest {
    private static Boundaries between(final double lower, final double upper) {
        return new Boundaries(lower, true, upper, true);
    }

    @Nested
    @DisplayName("given a comparison of the speed from 0 to 30 with the numbers 15, 3, 0, 7.5 and 30")
    class ComparisonOfTheSpeed {
        private final EAttribute gear = Signals.data("gear", 0.0, 10.0);

        private final EAttribute load = Signals.data("load", 100.0, 200.0);

        private final EAttribute speed = Signals.data("speed", 0.0, 30.0);

        private final ModelSpace space = new ModelSpace(Signals.REFERENCES, "comparison", false,
                                                        Signals.referencesTo(speed, load, gear));

        private final ModelChromosome chromosome = space.chromosome(BoundaryHandling.STICK);

        private final EObject comparison = comparison();

        private EObject comparison() {
            final EObject built = space.models(new TreeMethod.Grow(1), null, 1, 1)
                                       .getFirst();
            Signals.set(built, "signal", speed);
            Signals.set(built, "threshold", 15.0);
            Signals.set(built, "level", 3);
            Signals.set(built, "samples", List.of(0.0, 7.5, 30.0));

            return built;
        }

        /**
         * Checks that both sources have drawn the same amount of random numbers.
         */
        private static void assertSameState(final RandomGenerator expected, final RandomGenerator random) {
            final long expectedNext = expected.nextLong();
            final long next = random.nextLong();
            Assertions.assertEquals(expectedNext, next);
        }

        /**
         * @return The genes of the comparison with another signal.
         */
        private ModelGenes withSignal(final EAttribute signal, final DependentValues treatment,
                                      final RandomGenerator random) {
            final EObject copy = EcoreUtil.copy(comparison);
            final ModelGenes genes = new ModelGenes(new EObject[] {copy}, chromosome.context());
            final Slot slot = genes.slots(candidate -> "signal".equals(candidate.attribute().getName()))
                                   .getFirst();
            treatment.setReference(slot, signal, chromosome.context(), random);

            return genes;
        }

        @Test
        public void redrawChangesOnlyTheNumbersThatDoNotFit() {
            // given
            final RandomGenerator random = ModelSpace.random(2);

            // when: 15 and 30 are no gears
            final ModelGenes genes = withSignal(gear, DependentValues.REDRAW, random);

            // then
            final EObject mutated = genes.root(0);
            final Object signal = Signals.get(mutated, "signal");
            final List<Double> numbers = Signals.numbersOf(mutated);
            final List<Double> keptNumbers = numbers.subList(1, 4);
            Assertions.assertSame(gear, signal);
            Assertions.assertEquals(List.of(3.0, 0.0, 7.5), keptNumbers);
            final double threshold = numbers.getFirst();
            final double sample = numbers.getLast();
            Assertions.assertTrue(0.0 <= threshold && threshold <= 10.0, "threshold " + threshold);
            Assertions.assertTrue(0.0 <= sample && sample <= 10.0, "sample " + sample);

            // one random number per number that does not fit
            final RandomGenerator expected = ModelSpace.random(2);
            expected.nextDouble();
            expected.nextDouble();
            assertSameState(expected, random);
        }

        @Test
        public void rescaleKeepsTheRelativePositionWithoutRandomNumbers() {
            // given
            final RandomGenerator random = ModelSpace.random(3);

            // when
            final ModelGenes genes = withSignal(load, DependentValues.RESCALE, random);

            // then
            final EObject mutated = genes.root(0);
            final List<Double> numbers = Signals.numbersOf(mutated);
            final RandomGenerator untouched = ModelSpace.random(3);
            Assertions.assertEquals(List.of(150.0, 110.0, 100.0, 125.0, 200.0), numbers);
            assertSameState(untouched, random);
        }

        @Test
        public void boundaryHandlingLeavesTheNumbersToTheAlgorithm() {
            // given
            final RandomGenerator random = ModelSpace.random(4);

            // when
            final ModelGenes genes = withSignal(load, DependentValues.BOUNDARY_HANDLING, random);
            final EObject model = genes.root(0);
            final List<Double> mutated = Signals.numbersOf(model);
            chromosome.handleBoundaries(genes, BoundaryHandling.STICK);

            // then
            final EObject handled = genes.root(0);
            final Object signal = Signals.get(handled, "signal");
            final List<Double> numbers = Signals.numbersOf(handled);
            final List<Double> original = Signals.numbersOf(comparison);
            Assertions.assertSame(load, signal);
            Assertions.assertEquals(original, mutated);
            Assertions.assertEquals(List.of(100.0, 100.0, 100.0, 100.0, 100.0), numbers);
        }

        @ParameterizedTest
        @EnumSource
        public void theSameSignalChangesNothing(final DependentValues treatment) {
            // given
            final RandomGenerator random = ModelSpace.random(5);

            // when
            final ModelGenes genes = withSignal(speed, treatment, random);

            // then
            final EObject mutated = genes.root(0);
            final boolean isUnchanged = EcoreUtil.equals(comparison, mutated);
            final RandomGenerator untouched = ModelSpace.random(5);
            Assertions.assertTrue(isUnchanged);
            assertSameState(untouched, random);
        }
    }

    @Nested
    @DisplayName("given boundaries that rescaling could leave")
    class ExtremeBoundaries {
        private static final double LARGEST = Double.MAX_VALUE;

        @Test
        public void aVeryLargeRangeDoesNotOverflow() {
            final Boundaries all = between(-LARGEST, LARGEST);
            final Boundaries small = between(0.0, 10.0);

            Assertions.assertEquals(0.0, DependentValues.rescaled(5.0, small, all));
            Assertions.assertEquals(LARGEST, DependentValues.rescaled(10.0, small, all));
            Assertions.assertEquals(-LARGEST, DependentValues.rescaled(0.0, small, all));
            Assertions.assertEquals(5.0, DependentValues.rescaled(0.0, all, small));
            Assertions.assertEquals(10.0, DependentValues.rescaled(LARGEST, all, small));
        }

        @Test
        public void aSingleOldValueGivesTheMiddle() {
            final Boundaries single = between(1.0, 1.0);
            final Boundaries range = between(10.0, 20.0);

            Assertions.assertEquals(15.0, DependentValues.rescaled(1.0, single, range));
        }

        @Test
        public void theResultStaysWithinTheNewBoundaries() {
            final double lower = 0.1;
            final double upper = 0.3;
            final Boundaries before = between(0.0, 1000.0);
            final Boundaries after = between(lower, upper);
            for(int i = 0; i <= 1000; i++) {
                final double rescaled = DependentValues.rescaled(i, before, after);
                Assertions.assertTrue(lower <= rescaled && rescaled <= upper, i + ": " + rescaled);
            }
        }
    }

    @Nested
    @DisplayName("given the literals of the DL")
    class Literals {
        @Test
        public void everyLiteralHasATreatment() {
            Assertions.assertSame(DependentValues.REDRAW, DependentValues.of("redraw"));
            Assertions.assertSame(DependentValues.RESCALE, DependentValues.of("rescale"));
            Assertions.assertSame(DependentValues.BOUNDARY_HANDLING, DependentValues.of("boundary-handling"));
            Assertions.assertThrows(IllegalArgumentException.class, () -> DependentValues.of("other"));
        }
    }
}
