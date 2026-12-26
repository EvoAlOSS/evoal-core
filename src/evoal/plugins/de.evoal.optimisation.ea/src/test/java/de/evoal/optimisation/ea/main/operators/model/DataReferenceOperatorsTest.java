package de.evoal.optimisation.ea.main.operators.model;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.optimisation.api.builder.BuildSettings;
import de.evoal.optimisation.api.builder.TreeMethod;
import de.evoal.optimisation.ea.ModelSpace;
import de.evoal.optimisation.ea.Signals;
import de.evoal.optimisation.ea.api.genotype.BoundaryHandling;
import de.evoal.optimisation.ea.api.genotype.ModelChromosome;
import de.evoal.optimisation.ea.api.genotype.ModelGenes;
import de.evoal.optimisation.ea.api.operators.MutationOperator;
import de.evoal.optimisation.ea.api.operators.NodeSelection;
import de.evoal.optimisation.ea.main.operators.BitFlipMutation;
import de.evoal.optimisation.ea.main.operators.CreepMutation;
import de.evoal.optimisation.ea.main.operators.DependentValues;
import de.evoal.optimisation.ea.main.operators.GaussianMutation;
import de.evoal.optimisation.ea.main.operators.PolynomialMutation;
import de.evoal.optimisation.ea.main.operators.RandomResetMutation;

/**
 * The operators on models that refer to data of the problem ({@code @OneOf}) and whose numbers keep the
 *   boundaries of this data ({@code @WithinBoundariesOf}).
 */
public class DataReferenceOperatorsTest {
    private static final int MODELS = 300;

    @Nested
    @DisplayName("given formulas about the speed, the load and the height")
    class Formulas {
        private final EAttribute height = Signals.data("height", -5.0, -3.0);

        private final EAttribute load = Signals.data("load", 100.0, 200.0);

        private final EAttribute speed = Signals.data("speed", 0.0, 30.0);

        private final ModelSpace space = new ModelSpace(Signals.REFERENCES, "conjunction", true,
                                                        Signals.referencesTo(speed, load, height));

        private final List<EObject> models = space.models(new TreeMethod.RampedHalfAndHalf(1, 4), null, MODELS, 1);

        /**
         * Checks that every number of the model keeps the boundaries of the signal of its object.
         */
        private void assertWithinBoundaries(final EObject root, final String what) {
            for(final EObject comparison : Signals.comparisonsOf(root)) {
                final double[] bounds = boundsOf(comparison);
                for(final double number : Signals.numbersOf(comparison)) {
                    Assertions.assertTrue(bounds[0] <= number && number <= bounds[1],
                                          what + ": " + number + " of " + bounds[0] + " to " + bounds[1]);
                }
            }
        }

        private static double[] boundsOf(final EObject comparison) {
            final EStructuralFeature signal = (EStructuralFeature) Signals.get(comparison, "signal");

            return switch(signal.getName()) {
                case "speed" -> new double[] {0.0, 30.0};
                case "load" -> new double[] {100.0, 200.0};
                default -> new double[] {-5.0, -3.0};
            };
        }

        private ModelGenes genes(final ModelChromosome chromosome, final EObject model) {
            return new ModelGenes(new EObject[] {EcoreUtil.copy(model)}, chromosome.context());
        }

        @ParameterizedTest
        @EnumSource
        public void everyValueMutationKeepsTheBoundariesOfTheObject(final BoundaryHandling handling) throws Exception {
            // given
            final ModelChromosome chromosome = space.chromosome(handling);
            final List<MutationOperator> mutations =
                    List.of(new GaussianMutation(1.0, 1.0, 0.5), new PolynomialMutation(1.0, 1.0, 2.0),
                            new CreepMutation(1.0, 1.0, 20),
                            new RandomResetMutation(1.0, 0.5, true, DependentValues.REDRAW),
                            new RandomResetMutation(1.0, 0.5, false, DependentValues.RESCALE),
                            new RandomResetMutation(1.0, 0.5, true, DependentValues.BOUNDARY_HANDLING));

            for(final MutationOperator mutation : mutations) {
                mutation.check(chromosome);
                final RandomGenerator random = ModelSpace.random(2);
                int changed = 0;
                for(final EObject model : models) {
                    final ModelGenes genes = genes(chromosome, model);

                    // when: as the algorithm applies them
                    mutation.mutate(genes, 0.5, random);
                    chromosome.handleBoundaries(genes, handling);

                    // then
                    final EObject mutated = genes.root(0);
                    final String name = mutation.name();
                    assertWithinBoundaries(mutated, name);
                    changed += EcoreUtil.equals(model, mutated) ? 0 : 1;
                }
                Assertions.assertTrue(changed > 0, mutation.name() + " changes models");
            }
        }

        @Test
        public void theNumberMutationsKeepTheSignals() {
            // given
            final ModelChromosome chromosome = space.chromosome(BoundaryHandling.BOUNCE);
            final List<MutationOperator> mutations =
                    List.of(new GaussianMutation(1.0, 1.0, 0.5), new PolynomialMutation(1.0, 1.0, 2.0),
                            new CreepMutation(1.0, 1.0, 20));
            final RandomGenerator random = ModelSpace.random(3);

            for(final MutationOperator mutation : mutations) {
                for(final EObject model : models) {
                    final ModelGenes genes = genes(chromosome, model);
                    mutation.mutate(genes, 1.0, random);

                    final EObject mutated = genes.root(0);
                    final List<Object> signalsBefore = Signals.signalsOf(model);
                    final List<Object> signalsAfter = Signals.signalsOf(mutated);
                    final String name = mutation.name();
                    Assertions.assertEquals(signalsBefore, signalsAfter, name);
                }
            }
        }

        @Test
        public void randomResetWithoutTheSameValueChangesEverySignal() {
            // given
            final ModelChromosome chromosome = space.chromosome(BoundaryHandling.STICK);
            final RandomGenerator random = ModelSpace.random(4);
            final Set<Object> drawn = new HashSet<>();

            for(final DependentValues treatment : DependentValues.values()) {
                final RandomResetMutation mutation = new RandomResetMutation(1.0, 1.0, false, treatment);
                for(final EObject model : models) {
                    final List<Object> before = Signals.signalsOf(model);
                    final ModelGenes genes = genes(chromosome, model);

                    // when
                    mutation.mutate(genes, 1.0, random);
                    chromosome.handleBoundaries(genes, BoundaryHandling.STICK);

                    // then
                    final EObject mutated = genes.root(0);
                    final List<Object> after = Signals.signalsOf(mutated);
                    for(int i = 0; i < before.size(); i++) {
                        final Object signalBefore = before.get(i);
                        final Object signalAfter = after.get(i);
                        Assertions.assertNotSame(signalBefore, signalAfter);
                    }
                    drawn.addAll(after);
                    final String name = treatment.toString();
                    assertWithinBoundaries(mutated, name);
                }
            }
            Assertions.assertEquals(Set.of(speed, load, height), drawn);
        }

        @Test
        public void arraySizeMutationDrawsANewElementWithinTheBoundariesOfTheObject() {
            // given
            final ModelChromosome chromosome = space.chromosome(BoundaryHandling.STICK);
            final BuildSettings settings = new BuildSettings(new TreeMethod.Grow(4), BuildSettings.NO_SIZE_LIMIT, null);
            final ArraySizeMutation mutation = new ArraySizeMutation(1.0, settings);
            final RandomGenerator random = ModelSpace.random(6);

            int grown = 0;
            for(final EObject model : models) {
                final ModelGenes genes = genes(chromosome, model);

                // when
                mutation.mutate(genes, 1.0, random);

                // then: without the boundary handling of the algorithm
                final EObject mutated = genes.root(0);
                assertWithinBoundaries(mutated, "array size");
                grown += numberOfNumbers(mutated) > numberOfNumbers(model) ? 1 : 0;
            }
            Assertions.assertTrue(grown > 0);
        }

        private static int numberOfNumbers(final EObject root) {
            return Signals.comparisonsOf(root).stream()
                                      .mapToInt(comparison -> Signals.numbersOf(comparison).size())
                                      .sum();
        }

        @Test
        public void subtreeCrossoverBetweenComparisonsOfDifferentSignalsKeepsTheBoundaries() {
            // given
            final ModelChromosome chromosome = space.chromosome(BoundaryHandling.STICK);
            final SubtreeCrossover crossover = new SubtreeCrossover(1.0, NodeSelection.UNIFORM);
            final RandomGenerator random = ModelSpace.random(7);

            int changed = 0;
            for(int i = 0; i + 1 < models.size(); i += 2) {
                final EObject firstModel = models.get(i);
                final EObject secondModel = models.get(i + 1);
                final ModelGenes first = genes(chromosome, firstModel);
                final ModelGenes second = genes(chromosome, secondModel);

                // when
                crossover.recombine(first, second, random);

                // then
                final EObject firstChild = first.root(0);
                final EObject secondChild = second.root(0);
                assertWithinBoundaries(firstChild, "crossover");
                assertWithinBoundaries(secondChild, "crossover");
                final List<Object> signalsBefore = Signals.signalsOf(firstModel);
                final List<Object> signalsAfter = Signals.signalsOf(firstChild);
                changed += signalsBefore.equals(signalsAfter) ? 0 : 1;
            }
            Assertions.assertTrue(changed > 0);
        }

        @Test
        public void subtreeMutationBuildsFormulasWithinTheBoundaries() {
            // given
            final ModelChromosome chromosome = space.chromosome(BoundaryHandling.STICK);
            final BuildSettings settings = new BuildSettings(new TreeMethod.Grow(4), 40, null);
            final SubtreeMutation mutation = new SubtreeMutation(1.0, NodeSelection.UNIFORM, settings);
            final RandomGenerator random = ModelSpace.random(8);

            for(final EObject model : models) {
                final ModelGenes genes = genes(chromosome, model);
                mutation.mutate(genes, 1.0, random);

                assertWithinBoundaries(genes.root(0), "subtree mutation");
            }
        }
    }

    @Nested
    @DisplayName("given models whose only value is a reference")
    class OnlyAReference {
        private final EAttribute load = Signals.data("load", 100.0, 200.0);

        private final EAttribute speed = Signals.data("speed", 0.0, 30.0);

        private final ModelSpace space = new ModelSpace(Signals.REFERENCES, "choice", false,
                Signals.referencesTo(speed, load));

        private final ModelChromosome chromosome = space.chromosome(BoundaryHandling.STICK);

        @Test
        public void randomResetAppliesAndChangesIt() {
            // given
            final RandomResetMutation mutation = new RandomResetMutation(1.0, Double.NaN, false,
                                                                         DependentValues.REDRAW);
            final RandomGenerator random = ModelSpace.random(9);

            // then
            Assertions.assertDoesNotThrow(() -> mutation.check(chromosome));
            for(final EObject model : space.models(new TreeMethod.Grow(1), null, 20, 10)) {
                final ModelGenes genes = new ModelGenes(new EObject[] {EcoreUtil.copy(model)}, chromosome.context());
                Assertions.assertEquals(1, mutation.geneCount(genes));
                mutation.mutate(genes, 1.0, random);
                final EObject mutated = genes.root(0);
                final Object signalBefore = Signals.get(model, "signal");
                final Object signalAfter = Signals.get(mutated, "signal");
                Assertions.assertNotSame(signalBefore, signalAfter);
            }
        }

        @Test
        public void theOtherMutationsWouldChangeNothing() {
            for(final MutationOperator mutation : List.of(new BitFlipMutation(1.0, Double.NaN),
                                                          new CreepMutation(1.0, Double.NaN, 1),
                                                          new GaussianMutation(1.0, Double.NaN, 0.1))) {
                Assertions.assertThrows(InitializationException.class, () -> mutation.check(chromosome));
            }
        }
    }
}
