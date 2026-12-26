package de.evoal.optimisation.ea.main.operators.model;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.random.RandomGenerator;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.core.CorePackage;
import de.evoal.models.v202704.optimisation.model.ModelFactory;
import de.evoal.models.v202704.optimisation.model.Problem;

import de.evoal.optimisation.api.builder.AttributeSlots;
import de.evoal.optimisation.api.builder.AttributeSlots.Slot;
import de.evoal.optimisation.api.builder.BuildSettings;
import de.evoal.optimisation.api.builder.ModelTrees;
import de.evoal.optimisation.api.builder.NestingLimits;
import de.evoal.optimisation.api.builder.SubtypeWeights;
import de.evoal.optimisation.api.builder.TreeMethod;
import de.evoal.optimisation.api.models.AttributeNameMarks;
import de.evoal.optimisation.api.models.AttributeNames;
import de.evoal.optimisation.ea.Candidates;
import de.evoal.optimisation.ea.ModelSpace;
import de.evoal.optimisation.ea.api.genotype.BoundaryHandling;
import de.evoal.optimisation.ea.api.genotype.DoubleChromosome;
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
import de.evoal.optimisation.ea.test.PolicyRotation;

/**
 * The value mutations on models and the structural operators of a model chromosome, on the
 *   policy types of the 2048 example, on recursive terms, on formulas with nesting limits and on
 *   terms whose variables name the inputs of the problem ({@code @AttributeName}).
 */
public class ModelOperatorsTest {
    private static final String FORMULAS = "de/evoal/optimisation/ea/test/models/formulas.dl";

    private static final int MODELS = 300;

    private static final String POLICY = "de/evoal/optimisation/ea/test/models/policy.dl";

    private static final String NAMES = "de/evoal/optimisation/ea/test/models/names.dl";

    private static final String TERMS = "de/evoal/optimisation/ea/test/models/terms.dl";

    /**
     * Within +-4 standard deviations of the binomial expectation, as the statistical tests of the
     *   operators (#302).
     */
    private static void assertBinomial(final long observed, final long trials, final double p, final String what) {
        final double expected = trials * p;
        final double sigma = Math.sqrt(trials * p * (1.0 - p));

        Assertions.assertTrue(Math.abs(observed - expected) <= 4.0 * sigma,
                              what + ": observed " + observed + " of " + trials + ", expected " + expected + " +- "
                              + 4.0 * sigma);
    }

    /**
     * @return The genes of the models, one model per genes.
     */
    private static List<ModelGenes> genes(final ModelChromosome chromosome, final List<EObject> models) {
        return models.stream()
                     .map(model -> new ModelGenes(new EObject[] {EcoreUtil.copy(model)}, chromosome.context()))
                     .toList();
    }

    /**
     * @return The values of the model in slot order.
     */
    private static List<Object> values(final EObject root, final ModelChromosome chromosome) {
        return AttributeSlots.of(root, chromosome.context().types()::isOptional)
                             .stream()
                             .map(Slot::get)
                             .toList();
    }

    /**
     * @return Whether every object of the model fits the type of its place.
     */
    private static boolean fitsItsPlaces(final EObject root) {
        return ModelTrees.objects(root)
                         .stream()
                         .skip(1)
                         .allMatch(object -> ModelTrees.typeOfPlace(object).isSuperTypeOf(object.eClass()));
    }

    /**
     * @return The number of elements of all arrays of the model.
     */
    private static int arrayElements(final EObject root) {
        return ModelArray.of(root).stream().mapToInt(array -> array.elements().size()).sum();
    }

    @Nested
    @DisplayName("given the policy types of the 2048 example")
    class PolicyTypes {
        private final ModelSpace space = new ModelSpace(POLICY, "policy", false);

        private final ModelChromosome chromosome = space.chromosome(BoundaryHandling.STICK);

        private final List<EObject> models = space.models(new TreeMethod.RampedHalfAndHalf(5, 5), null, MODELS, 1);

        @Test
        public void aNewElementThatNoClassFitsWithinTheDepthLimitIsDrawnAmongTheSmallestClasses() {
            // given: no element type of the policies fits the depth limit 0, which counts from the new element
            final BuildSettings settings = new BuildSettings(new TreeMethod.Grow(0), BuildSettings.NO_SIZE_LIMIT, null);
            final ArraySizeMutation mutation = new ArraySizeMutation(1.0, settings);
            final RandomGenerator random = ModelSpace.random(9);

            // when
            final Set<String> newComparisons = new HashSet<>();
            for(final ModelGenes genes : genes(chromosome, models)) {
                final EObject root = genes.root(0);
                final List<EObject> objectsBefore = ModelTrees.objects(root);
                mutation.mutate(genes, 1.0, random);

                final EObject mutated = genes.root(0);
                final List<EObject> objectsAfter = ModelTrees.objects(mutated);
                objectsAfter.stream()
                            .filter(object -> !objectsBefore.contains(object))
                            .map(object -> object.eClass().getName())
                            .filter(name -> name.endsWith("Comparison"))
                            .forEach(newComparisons::add);
            }

            // then: both comparisons have the smallest minimal depth 1, and the default weights draw both
            final Set<String> smallestClasses = Set.of("BooleanComparison", "IntegerComparison");
            Assertions.assertEquals(smallestClasses, newComparisons);
        }

        @Test
        public void aPluginOperatorRotatesAllDirectionsTogether() {
            // given: the DL type of the plugin operator
            final DefinitionModule rotation =
                    LanguageHelper.loadFromClasspath("de/evoal/optimisation/ea/test/rotation.dl");
            Assertions.assertEquals("policy-rotation", rotation.getTypes().getFirst().getName());

            final MutationOperator mutation = new PolicyRotation(1.0, Set.of("direction", "action"));
            final RandomGenerator random = ModelSpace.random(8);

            // when / then
            for(final ModelGenes genes : genes(chromosome, models)) {
                final List<Slot> before = genes.slots(slot -> Set.of("direction", "action")
                                                                 .contains(slot.attribute().getName()));
                final List<Integer> old = before.stream().map(slot -> (Integer) slot.get()).toList();
                mutation.mutate(genes, 1.0, random);
                final List<Integer> rotated = genes.slots(slot -> Set.of("direction", "action")
                                                                     .contains(slot.attribute().getName()))
                                                   .stream()
                                                   .map(slot -> (Integer) slot.get())
                                                   .toList();

                final int r = Math.floorMod(rotated.getFirst() - old.getFirst(), 4);
                Assertions.assertTrue(1 <= r && r <= 3);
                for(int i = 0; i < old.size(); ++i) {
                    Assertions.assertEquals((old.get(i) + r) % 4, rotated.get(i));
                }
            }
            Assertions.assertDoesNotThrow(() -> mutation.check(chromosome));
        }

        @Test
        public void arrayReorderSwapsTwoElements() {
            // given
            final ArrayReorderMutation mutation = new ArrayReorderMutation(1.0);
            final RandomGenerator random = ModelSpace.random(7);

            // when / then
            int changed = 0;
            for(final ModelGenes genes : genes(chromosome, models)) {
                final EObject before = EcoreUtil.copy(genes.root(0));
                mutation.mutate(genes, 1.0, random);

                Assertions.assertEquals(ModelTrees.size(before), ModelTrees.size(genes.root(0)));
                Assertions.assertEquals(arrayElements(before), arrayElements(genes.root(0)));
                final boolean hasLongArray = ModelArray.of(before)
                                                       .stream()
                                                       .anyMatch(array -> array.elements().size() >= 2);
                final boolean isChanged = !EcoreUtil.equals(before, genes.root(0));
                Assertions.assertTrue(isChanged || !hasLongArray || hasEqualElements(before));
                changed += isChanged ? 1 : 0;
            }
            Assertions.assertTrue(changed > 0);
        }

        @Test
        public void arraySizeMutationChangesOneArrayByOneWithinItsMultiplicity() {
            // given
            final BuildSettings settings = new BuildSettings(new TreeMethod.Grow(5), BuildSettings.NO_SIZE_LIMIT, null);
            final ArraySizeMutation mutation = new ArraySizeMutation(1.0, settings);
            final RandomGenerator random = ModelSpace.random(6);

            // when / then
            for(final ModelGenes genes : genes(chromosome, models)) {
                final EObject before = EcoreUtil.copy(genes.root(0));
                mutation.mutate(genes, 1.0, random);

                // every policy has the resizable array of its entries, so every model changes
                Assertions.assertFalse(EcoreUtil.equals(before, genes.root(0)));
                Assertions.assertTrue(fitsItsPlaces(genes.root(0)));

                for(final ModelArray array : ModelArray.of(genes.root(0))) {
                    final EStructuralFeature feature = array.feature();
                    final int count = array.elements().size();
                    Assertions.assertTrue(feature.getLowerBound() <= count && count <= feature.getUpperBound(),
                                          feature.getName() + " " + count);
                }
            }
            Assertions.assertThrows(InitializationException.class,
                                    () -> new ArraySizeMutation(1.0, null).check(chromosome));
        }

        @Test
        public void aValueMutationNeedsAnAttributeOfItsKind() {
            // then: the policy types have no real attribute, but booleans, ints and an ordinal enum
            Assertions.assertThrows(InitializationException.class,
                                    () -> new GaussianMutation(1.0, Double.NaN, 0.1).check(chromosome));
            Assertions.assertThrows(InitializationException.class,
                                    () -> new PolynomialMutation(1.0, Double.NaN, 20.0).check(chromosome));
            Assertions.assertDoesNotThrow(() -> new CreepMutation(1.0, Double.NaN, 1).check(chromosome));
            Assertions.assertDoesNotThrow(() -> new BitFlipMutation(1.0, Double.NaN).check(chromosome));
            Assertions.assertDoesNotThrow(() -> new RandomResetMutation(1.0, Double.NaN, true, DependentValues.REDRAW)
                    .check(chromosome));
        }

        @Test
        public void bitFlipInvertsOnlyBooleansWithTheGeneProbability() {
            // given
            final BitFlipMutation mutation = new BitFlipMutation(1.0, 0.3);
            final RandomGenerator random = ModelSpace.random(2);

            // when / then
            long booleans = 0;
            long flipped = 0;
            for(final ModelGenes genes : genes(chromosome, models)) {
                final EObject before = EcoreUtil.copy(genes.root(0));
                final List<Slot> slotsBefore = AttributeSlots.of(before, chromosome.context().types()::isOptional);
                mutation.mutate(genes, 0.3, random);
                final List<Slot> slotsAfter = AttributeSlots.of(genes.root(0),
                                                                chromosome.context().types()::isOptional);

                Assertions.assertEquals(slotsBefore.size(), slotsAfter.size());
                for(int i = 0; i < slotsBefore.size(); ++i) {
                    final boolean isBoolean = slotsBefore.get(i).get() instanceof Boolean;
                    final boolean changed = !slotsBefore.get(i).get().equals(slotsAfter.get(i).get());
                    Assertions.assertTrue(isBoolean || !changed, "only booleans change");
                    booleans += isBoolean ? 1 : 0;
                    flipped += changed ? 1 : 0;
                }
                Assertions.assertEquals(genes.slots(slot -> slot.get() instanceof Boolean).size(),
                                        mutation.geneCount(genes));
            }
            assertBinomial(flipped, booleans, 0.3, "flipped booleans");
        }

        @Test
        public void creepMovesTheOrdinalEnumAlongItsLiterals() {
            // given: the integers are nominal, the operator of a comparison is ordinal (less, greater)
            final CreepMutation mutation = new CreepMutation(1.0, 1.0, 1);
            final RandomGenerator random = ModelSpace.random(3);

            // when / then
            for(final ModelGenes genes : genes(chromosome, models)) {
                final EObject before = EcoreUtil.copy(genes.root(0));
                mutation.mutate(genes, 1.0, random);
                chromosome.handleBoundaries(genes, BoundaryHandling.STICK);

                final List<Slot> slotsBefore = AttributeSlots.of(before, chromosome.context().types()::isOptional);
                final List<Slot> slotsAfter = AttributeSlots.of(genes.root(0),
                                                                chromosome.context().types()::isOptional);
                for(int i = 0; i < slotsBefore.size(); ++i) {
                    final boolean isOperator = "operator".equals(slotsBefore.get(i).attribute().getName());
                    if(!isOperator) {
                        Assertions.assertEquals(slotsBefore.get(i).get(), slotsAfter.get(i).get());
                    } else {
                        // one step from less is greater, from greater the boundary handling sticks or steps back
                        final String after = slotsAfter.get(i).get().toString();
                        Assertions.assertTrue(Set.of("less", "greater").contains(after), after);
                    }
                }
            }
        }

        private static int entriesOf(final EObject policy) {
            final EStructuralFeature entries = policy.eClass().getEStructuralFeature("entries");

            return ((List<?>) policy.eGet(entries)).size();
        }

        /**
         * @return Whether an array of the model has two equal elements, so a swap may not change it.
         */
        private boolean hasEqualElements(final EObject root) {
            for(final ModelArray array : ModelArray.of(root)) {
                final List<Object> elements = array.elements();
                for(int i = 0; i < elements.size(); ++i) {
                    for(int j = i + 1; j < elements.size(); ++j) {
                        final Object first = elements.get(i);
                        final Object second = elements.get(j);
                        final boolean equal = first instanceof EObject a && second instanceof EObject b
                                              ? EcoreUtil.equals(a, b)
                                              : first.equals(second);
                        if(equal) {
                            return true;
                        }
                    }
                }
            }

            return false;
        }

        @Test
        public void randomResetKeepsTheBoundaries() {
            // given
            final RandomResetMutation mutation = new RandomResetMutation(1.0, 1.0, true, DependentValues.REDRAW);
            final RandomGenerator random = ModelSpace.random(4);

            // when / then
            for(final ModelGenes genes : genes(chromosome, models)) {
                mutation.mutate(genes, 1.0, random);
                for(final Slot slot : genes.slots(slot -> slot.get() instanceof Integer)) {
                    final int value = (Integer) slot.get();
                    Assertions.assertTrue(0 <= value && value <= 3, slot.attribute().getName() + " " + value);
                }
            }
        }

        @Test
        public void subtreeCrossoverExchangesFittingSubtreesAndKeepsTheTotalCounts() {
            // given
            final SubtreeCrossover crossover = new SubtreeCrossover(1.0, NodeSelection.UNIFORM);
            final RandomGenerator random = ModelSpace.random(5);
            final List<ModelGenes> genes = genes(chromosome, models);

            // when / then: the objects and the entries of both children together stay
            int changed = 0;
            for(int i = 0; i + 1 < genes.size(); i += 2) {
                final ModelGenes a = genes.get(i);
                final ModelGenes b = genes.get(i + 1);
                final EObject rootOfA = a.root(0);
                final EObject rootOfB = b.root(0);
                final int objects = ModelTrees.size(rootOfA) + ModelTrees.size(rootOfB);
                final int entries = entriesOf(rootOfA) + entriesOf(rootOfB);
                final EObject beforeA = EcoreUtil.copy(rootOfA);

                crossover.recombine(a, b, random);

                final EObject childA = a.root(0);
                final EObject childB = b.root(0);
                final boolean fitTheirPlaces = fitsItsPlaces(childA) && fitsItsPlaces(childB);
                final int objectsOfTheChildren = ModelTrees.size(childA) + ModelTrees.size(childB);
                final int entriesOfTheChildren = entriesOf(childA) + entriesOf(childB);
                Assertions.assertTrue(fitTheirPlaces);
                Assertions.assertEquals(objects, objectsOfTheChildren, "no object is lost");
                Assertions.assertEquals(entries, entriesOfTheChildren);
                changed += EcoreUtil.equals(beforeA, childA) ? 0 : 1;
            }
            Assertions.assertTrue(changed > 0);
            Assertions.assertDoesNotThrow(() -> crossover.check(chromosome));
            Assertions.assertThrows(InitializationException.class,
                                    () -> crossover.check(new DoubleChromosome(List.of(Candidates.real("x")),
                                                                               new double[] {0.0},
                                                                               new double[] {1.0})));
        }

        @Test
        public void twoRootsThatAreContainedNowhereFormTheOnlyPairWithARoot() {
            // given
            final SubtreeCrossover crossover = new SubtreeCrossover(1.0, NodeSelection.UNIFORM);
            final RandomGenerator random = ModelSpace.random(7);
            final List<ModelGenes> genes = genes(chromosome, models);

            // when / then
            int rootsExchanged = 0;
            for(int i = 0; i + 1 < genes.size(); i += 2) {
                final ModelGenes a = genes.get(i);
                final ModelGenes b = genes.get(i + 1);
                final EObject rootOfA = a.root(0);
                final EObject rootOfB = b.root(0);
                final EObject beforeA = EcoreUtil.copy(rootOfA);
                final EObject beforeB = EcoreUtil.copy(rootOfB);

                crossover.recombine(a, b, random);

                final EObject childA = a.root(0);
                final EObject childB = b.root(0);
                final boolean exchangedA = childA != rootOfA;
                final boolean exchangedB = childB != rootOfB;
                Assertions.assertEquals(exchangedA, exchangedB, "a root is exchanged only with the other root");
                if(exchangedA) {
                    final boolean childAIsACopyOfB = EcoreUtil.equals(beforeB, childA);
                    final boolean childBIsACopyOfA = EcoreUtil.equals(beforeA, childB);
                    Assertions.assertTrue(childAIsACopyOfB, "the children are copies of the parents");
                    Assertions.assertTrue(childBIsACopyOfA, "the children are copies of the parents");
                    ++rootsExchanged;
                }
            }
            Assertions.assertTrue(rootsExchanged > 0);
        }
    }

    @Nested
    @DisplayName("given recursive terms")
    class Terms {
        private final ModelSpace space = new ModelSpace(TERMS, "plus", true);

        private final ModelChromosome chromosome = space.chromosome(BoundaryHandling.BOUNCE);

        private final List<EObject> models = space.models(new TreeMethod.RampedHalfAndHalf(2, 6), null, MODELS, 11);

        @Test
        public void aNewElementOfDepthLimitZeroIsATerminal() {
            // given: the depth limit 0 counts from the new operand
            final BuildSettings settings = new BuildSettings(new TreeMethod.Grow(0), BuildSettings.NO_SIZE_LIMIT, null);
            final ArraySizeMutation mutation = new ArraySizeMutation(1.0, settings);
            final RandomGenerator random = ModelSpace.random(18);

            // when
            final Set<String> newOperands = new HashSet<>();
            for(int i = 0; i < MODELS; ++i) {
                final EObject constant = object("constant");
                final EObject sum = object("sum", constant);
                final ModelGenes genes = genesOf(sum);
                mutation.mutate(genes, 1.0, random);

                final EReference operands = (EReference) sum.eClass().getEStructuralFeature("operands");
                final List<?> elements = (List<?>) genes.root(0).eGet(operands);
                elements.stream()
                        .map(EObject.class::cast)
                        .filter(element -> element != constant)
                        .map(element -> element.eClass().getName())
                        .forEach(newOperands::add);
            }

            // then: constant and variable are the classes of depth 0
            final Set<String> terminals = Set.of("constant", "variable");
            Assertions.assertEquals(terminals, newOperands);
        }

        @Test
        public void aSingleNodeChildExchangesItsRootWithAFittingNode() {
            // given
            final SubtreeCrossover crossover = new SubtreeCrossover(1.0, NodeSelection.UNIFORM);
            final RandomGenerator random = ModelSpace.random(19);

            for(int i = 0; i < 20; ++i) {
                final EObject constant = object("constant");
                final EObject left = object("variable");
                final EObject right = object("variable");
                final EObject plus = object("plus", left, right);
                final ModelGenes a = genesOf(constant);
                final ModelGenes b = genesOf(plus);

                // when
                crossover.recombine(a, b, random);

                // then
                final EObject childA = a.root(0);
                final EObject childB = b.root(0);
                final int objects = ModelTrees.size(childA) + ModelTrees.size(childB);
                final boolean fitTheirPlaces = fitsItsPlaces(childA) && fitsItsPlaces(childB);
                Assertions.assertNotSame(constant, childA);
                Assertions.assertEquals(4, objects);
                Assertions.assertTrue(fitTheirPlaces);
            }
        }

        @Test
        public void aSingleNodeRootIsALeafForTheNodeSelection() {
            // given: only leaves are chosen
            final OptionalDouble noInnerNodes = OptionalDouble.of(0.0);
            final NodeSelection leaves = new NodeSelection(noInnerNodes);
            final SubtreeCrossover crossover = new SubtreeCrossover(1.0, leaves);
            final RandomGenerator random = ModelSpace.random(20);
            final EObject left = object("variable");
            final EObject right = object("variable");
            final EObject plus = object("plus", left, right);
            final EObject constant = object("constant");
            final ModelGenes a = genesOf(constant);
            final ModelGenes b = genesOf(plus);

            // when
            crossover.recombine(a, b, random);

            // then: the root of a is a leaf and exchanged with a leaf of b
            final EObject childA = a.root(0);
            final EObject childB = b.root(0);
            final String classOfTheRootOfA = childA.eClass().getName();
            final long constants = countOf(childB, "de.evoal.optimisation.ea.test.models.terms.constant");
            Assertions.assertSame(plus, childB);
            Assertions.assertEquals("variable", classOfTheRootOfA);
            Assertions.assertEquals(1, constants);
        }

        /**
         * @return A chain of sums whose innermost constant lies at the depth.
         */
        private EObject chainOfDepth(final int depth) {
            EObject chain = object("constant");
            for(int i = 0; i < depth; ++i) {
                final EObject variable = object("variable");
                chain = object("plus", chain, variable);
            }

            return chain;
        }

        private static long countOf(final EObject root, final String type) {
            return ModelTrees.objects(root)
                             .stream()
                             .filter(object -> type.equals(DynamicEClassProvider.dlTypeOf(object.eClass())))
                             .count();
        }

        @Test
        public void creepChangesTheOrdinalIntegersWithinTheirBoundaries() {
            // given
            final CreepMutation mutation = new CreepMutation(1.0, 1.0, 2);
            final RandomGenerator random = ModelSpace.random(13);

            // when / then
            for(final ModelGenes genes : genes(chromosome, models)) {
                mutation.mutate(genes, 1.0, random);
                chromosome.handleBoundaries(genes, BoundaryHandling.BOUNCE);
                for(final Slot slot : genes.slots(slot -> "index".equals(slot.attribute().getName()))) {
                    final int index = (Integer) slot.get();
                    Assertions.assertTrue(0 <= index && index <= 2, "index " + index);
                }
                for(final Slot slot : genes.slots(slot -> "weights".equals(slot.attribute().getName()))) {
                    // weights are nominal: creep leaves them alone, but they stay within their boundaries
                    final int weight = (Integer) slot.get();
                    Assertions.assertTrue(0 <= weight && weight <= 5, "weight " + weight);
                }
            }
        }

        @Test
        public void aDrawEqualToTheGeneProbabilityChangesARealInPolynomialMutationOnly() {
            // given: a model with reals, and draws that equal the gene probability 0.5 for every value
            final ModelGenes polynomialGenes = genes(chromosome, models).stream()
                                                                        .filter(genes -> !realsOf(genes).isEmpty())
                                                                        .findFirst()
                                                                        .orElseThrow();
            final ModelGenes gaussianGenes = polynomialGenes.copy();
            final List<Object> before = realsOf(polynomialGenes);
            final PolynomialMutation polynomial = new PolynomialMutation(1.0, 0.5, 20.0);
            final GaussianMutation gaussian = new GaussianMutation(1.0, 0.5, 0.1);
            // polynomial mutation draws a value u of 0.25 after each draw of 0.5, which moves the value down
            final RandomGenerator polynomialDraws = doublesInTurn(0.5, 0.25);
            final RandomGenerator gaussianDraws = doublesInTurn(0.5);

            // when
            polynomial.mutate(polynomialGenes, 0.5, polynomialDraws);
            gaussian.mutate(gaussianGenes, 0.5, gaussianDraws);

            // then
            final List<Object> afterPolynomial = realsOf(polynomialGenes);
            final List<Object> afterGaussian = realsOf(gaussianGenes);
            Assertions.assertNotEquals(before, afterPolynomial);
            Assertions.assertEquals(before, afterGaussian);
        }

        /**
         * @return Random numbers whose {@code nextDouble()} gives the values in turn.
         */
        private static RandomGenerator doublesInTurn(final double... values) {
            return new RandomGenerator() {
                private int next;

                @Override
                public double nextDouble() {
                    final double value = values[next % values.length];
                    ++next;

                    return value;
                }

                @Override
                public long nextLong() {
                    throw new UnsupportedOperationException("only nextDouble() is drawn");
                }
            };
        }

        /**
         * @return The values of the cardinal reals of the model, in slot order.
         */
        private static List<Object> realsOf(final ModelGenes genes) {
            return genes.slots(slot -> "value".equals(slot.attribute().getName()))
                        .stream()
                        .map(Slot::get)
                        .toList();
        }

        @Test
        public void gaussianMutationChangesOnlyTheCardinalRealsWithOneOverN() {
            // given
            final GaussianMutation mutation = new GaussianMutation(1.0, Double.NaN, 0.2);
            final RandomGenerator random = ModelSpace.random(12);

            // when / then
            long changed = 0;
            long trials = 0;
            double expected = 0.0;
            for(final ModelGenes genes : genes(chromosome, models)) {
                final List<Object> before = values(genes.root(0), chromosome);
                final int n = mutation.geneCount(genes);
                Assertions.assertEquals(genes.slots(slot -> "value".equals(slot.attribute().getName())).size(), n);
                if(n == 0) {
                    continue;
                }

                mutation.mutate(genes, 1.0 / n, random);
                chromosome.handleBoundaries(genes, BoundaryHandling.BOUNCE);
                final List<Object> after = values(genes.root(0), chromosome);
                for(int i = 0; i < before.size(); ++i) {
                    final boolean isChanged = !before.get(i).equals(after.get(i));
                    Assertions.assertTrue(!isChanged || before.get(i) instanceof Double, "only reals change");
                    if(after.get(i) instanceof Double value) {
                        Assertions.assertTrue(-1.0 <= value && value <= 1.0, "value " + value);
                    }
                    changed += isChanged ? 1 : 0;
                }
                trials += n;
                expected += 1.0;
            }
            // one changed value per model on average
            assertBinomial(changed, trials, expected / trials, "changed reals");
        }

        private ModelGenes genesOf(final EObject root) {
            final ModelGenes.Context context = chromosome.context();

            return new ModelGenes(new EObject[] {root}, context);
        }

        /**
         * @return The innermost sum of the chain.
         */
        private static EObject innermostSum(final EObject chain) {
            return ModelTrees.objects(chain)
                             .stream()
                             .filter(object -> "plus".equals(object.eClass().getName()))
                             .reduce((first, second) -> second)
                             .orElseThrow();
        }

        /**
         * @return An object whose containments hold the children in the order of the class. An array takes
         *   all remaining children.
         */
        private EObject object(final String type, final EObject... children) {
            final EClass eClass = chromosome.context()
                                            .types()
                                            .classes()
                                            .stream()
                                            .filter(candidate -> type.equals(candidate.getName()))
                                            .findFirst()
                                            .orElseThrow();
            final EObject object = EcoreUtil.create(eClass);
            final List<EReference> containments = eClass.getEAllContainments();
            for(int i = 0; i < children.length; i++) {
                final int last = containments.size() - 1;
                final int index = Math.min(i, last);
                final EReference containment = containments.get(index);
                if(containment.isMany()) {
                    @SuppressWarnings("unchecked")
                    final List<EObject> elements = (List<EObject>) object.eGet(containment);
                    elements.add(children[i]);
                } else {
                    object.eSet(containment, children[i]);
                }
            }

            return object;
        }

        @Test
        public void subtreeCrossoverCanExchangeTheRootOfOneChild() {
            // given
            final SubtreeCrossover crossover = new SubtreeCrossover(1.0, NodeSelection.UNIFORM);
            final RandomGenerator random = ModelSpace.random(21);
            final List<ModelGenes> genes = genes(chromosome, models);
            final EClass rootType = chromosome.context().rootTypes().getFirst();

            // when / then
            int oneRoot = 0;
            for(int i = 0; i + 1 < genes.size(); i += 2) {
                final ModelGenes a = genes.get(i);
                final ModelGenes b = genes.get(i + 1);
                final EObject rootOfA = a.root(0);
                final EObject rootOfB = b.root(0);
                final EObject beforeA = EcoreUtil.copy(rootOfA);
                final EObject beforeB = EcoreUtil.copy(rootOfB);
                final int objects = ModelTrees.size(rootOfA) + ModelTrees.size(rootOfB);

                crossover.recombine(a, b, random);

                final EObject childA = a.root(0);
                final EObject childB = b.root(0);
                final boolean exchangedA = childA != rootOfA;
                final boolean exchangedB = childB != rootOfB;
                final int objectsOfTheChildren = ModelTrees.size(childA) + ModelTrees.size(childB);
                final boolean fitTheirPlaces = fitsItsPlaces(childA) && fitsItsPlaces(childB);
                final EClass classOfA = childA.eClass();
                final EClass classOfB = childB.eClass();
                final boolean rootsFitTheRootType = rootType.isSuperTypeOf(classOfA)
                                                    && rootType.isSuperTypeOf(classOfB);
                Assertions.assertEquals(objects, objectsOfTheChildren, "no object is lost");
                Assertions.assertTrue(fitTheirPlaces);
                Assertions.assertTrue(rootsFitTheRootType);
                if(exchangedA && exchangedB) {
                    final boolean areCopies = EcoreUtil.equals(beforeB, childA) && EcoreUtil.equals(beforeA, childB);
                    Assertions.assertTrue(areCopies, "two roots give copies of the parents");
                } else if(exchangedA || exchangedB) {
                    ++oneRoot;
                }
            }
            Assertions.assertTrue(oneRoot > 0, "one root");
        }

        @Test
        public void subtreeMutationDoesNotCreateTheClassesItsWeightsExclude() {
            // given
            final String sum = "de.evoal.optimisation.ea.test.models.terms.sum";
            final SubtypeWeights weights = SubtypeWeights.of(List.of(sum), List.of(0.0));
            final BuildSettings settings = new BuildSettings(new TreeMethod.Grow(6), 40, null, weights);
            final SubtreeMutation mutation = new SubtreeMutation(1.0, NodeSelection.UNIFORM, settings);
            final RandomGenerator random = ModelSpace.random(17);

            // when / then: a mutation can remove sums, but never adds one
            for(final ModelGenes genes : genes(chromosome, models)) {
                final long before = countOf(genes.root(0), sum);
                mutation.mutate(genes, 1.0, random);

                Assertions.assertTrue(countOf(genes.root(0), sum) <= before);
                Assertions.assertTrue(fitsItsPlaces(genes.root(0)));
            }
            Assertions.assertDoesNotThrow(() -> mutation.check(chromosome));
        }

        @Test
        public void subtreeMutationReplacesANodeByATreeOfItsPlace() {
            // given
            final BuildSettings settings = new BuildSettings(new TreeMethod.Grow(6), 40, null);
            final SubtreeMutation mutation = new SubtreeMutation(1.0, NodeSelection.UNIFORM, settings);
            final RandomGenerator random = ModelSpace.random(14);
            final EClass rootType = chromosome.context().rootTypes().getFirst();

            // when / then
            int rootReplaced = 0;
            for(final ModelGenes genes : genes(chromosome, models)) {
                final EObject root = genes.root(0);
                mutation.mutate(genes, 1.0, random);

                final EObject mutated = genes.root(0);
                final boolean objectsFitTheirPlaces = fitsItsPlaces(mutated);
                final EClass classOfTheRoot = mutated.eClass();
                final boolean fitsTheRootType = rootType.isSuperTypeOf(classOfTheRoot);
                Assertions.assertTrue(objectsFitTheirPlaces);
                Assertions.assertTrue(fitsTheRootType);
                rootReplaced += mutated == root ? 0 : 1;
            }
            Assertions.assertTrue(rootReplaced > 0, "the root is a node, too");
            Assertions.assertDoesNotThrow(() -> mutation.check(chromosome));
        }

        @Test
        public void theDepthLimitOfTheMethodCountsFromTheNewSubtree() {
            // given: the new subtrees lie at depth 6, below the depth limit 2 of the method
            final BuildSettings settings = new BuildSettings(new TreeMethod.Grow(2), BuildSettings.NO_SIZE_LIMIT, null);
            final SubtreeFactory subtrees = new SubtreeFactory(settings);
            final RandomGenerator random = ModelSpace.random(23);
            final EObject chain = chainOfDepth(6);
            final EObject container = innermostSum(chain);
            final ModelGenes.Context context = chromosome.context();
            final EClass rootType = context.rootTypes().getFirst();

            // when
            final List<Integer> heights = new ArrayList<>();
            for(int i = 0; i < MODELS; ++i) {
                final EObject subtree = subtrees.build(context, rootType, chain, container, random);
                final int height = ModelTrees.height(subtree);
                heights.add(height);
            }

            // then
            final int largest = heights.stream()
                                       .mapToInt(Integer::intValue)
                                       .max()
                                       .orElseThrow();
            Assertions.assertEquals(2, largest);
        }

        @Test
        public void theGenesAndTheCandidatesShareNoObjects() {
            // given
            final EObject model = models.getFirst();
            final ModelGenes genes = chromosome.encode(space.input(EcoreUtil.copy(model)));

            // when
            new SubtreeMutation(1.0, NodeSelection.UNIFORM, new BuildSettings(new TreeMethod.Full(3), 20, null))
                    .mutate(genes, 1.0, ModelSpace.random(16));
            final List<EObject> decoded = new ArrayList<>();
            final TypedEObject target = space.space().newEObject();
            chromosome.decode(genes, target);
            decoded.add((EObject) target.eGet(space.model()));

            // then
            Assertions.assertNotSame(genes.root(0), decoded.getFirst());
            Assertions.assertTrue(EcoreUtil.equals(genes.root(0), decoded.getFirst()));
        }

        @Test
        public void theInternalNodeProbabilityPrefersInnerNodes() {
            // given
            final NodeSelection selection = new NodeSelection(OptionalDouble.of(0.9));
            final RandomGenerator random = ModelSpace.random(15);

            // when
            long inner = 0;
            long trials = 0;
            for(final EObject model : models) {
                final List<EObject> nodes = ModelTrees.objects(model);
                final boolean hasBoth = nodes.stream().anyMatch(ModelTrees::isInner)
                                        && nodes.stream().anyMatch(node -> !ModelTrees.isInner(node));
                if(!hasBoth) {
                    continue;
                }
                inner += ModelTrees.isInner(selection.choose(nodes, random)) ? 1 : 0;
                ++trials;
            }

            // then
            assertBinomial(inner, trials, 0.9, "inner nodes");
        }

        @Test
        public void theNodeSelectionCountsARootWithChildrenAsAnInnerNode() {
            // given: only inner nodes are chosen, and each child has only its root as inner node
            final OptionalDouble onlyInnerNodes = OptionalDouble.of(1.0);
            final NodeSelection innerNodes = new NodeSelection(onlyInnerNodes);
            final SubtreeCrossover crossover = new SubtreeCrossover(1.0, innerNodes);
            final RandomGenerator random = ModelSpace.random(22);
            final EObject constant = object("constant");
            final EObject firstVariable = object("variable");
            final EObject rootOfA = object("plus", constant, firstVariable);
            final EObject secondVariable = object("variable");
            final EObject thirdVariable = object("variable");
            final EObject rootOfB = object("plus", secondVariable, thirdVariable);
            final ModelGenes a = genesOf(rootOfA);
            final ModelGenes b = genesOf(rootOfB);
            final EObject beforeA = EcoreUtil.copy(rootOfA);
            final EObject beforeB = EcoreUtil.copy(rootOfB);

            // when
            crossover.recombine(a, b, random);

            // then: the two roots are exchanged
            final EObject childA = a.root(0);
            final EObject childB = b.root(0);
            final boolean childAIsACopyOfB = EcoreUtil.equals(beforeB, childA);
            final boolean childBIsACopyOfA = EcoreUtil.equals(beforeA, childB);
            Assertions.assertTrue(childAIsACopyOfB);
            Assertions.assertTrue(childBIsACopyOfA);
        }

        @Test
        public void theSizeLimitOfTheMethodCountsTheNewSubtreeAlone() {
            // given: a model of 21 objects and a size limit of 7 for the new subtrees
            final BuildSettings settings = new BuildSettings(new TreeMethod.Grow(6), 7, null);
            final SubtreeFactory subtrees = new SubtreeFactory(settings);
            final RandomGenerator random = ModelSpace.random(24);
            final EObject chain = chainOfDepth(10);
            final EObject container = innermostSum(chain);
            final ModelGenes.Context context = chromosome.context();
            final EClass rootType = context.rootTypes().getFirst();

            // when
            final List<Integer> sizes = new ArrayList<>();
            for(int i = 0; i < MODELS; ++i) {
                final EObject subtree = subtrees.build(context, rootType, chain, container, random);
                final int size = ModelTrees.size(subtree);
                sizes.add(size);
            }

            // then
            final int largest = sizes.stream()
                                     .mapToInt(Integer::intValue)
                                     .max()
                                     .orElseThrow();
            final int sizeOfTheModel = ModelTrees.size(chain);
            Assertions.assertEquals(21, sizeOfTheModel);
            Assertions.assertTrue(largest > 1, "largest " + largest);
            Assertions.assertTrue(largest <= 7, "largest " + largest);
        }
    }

    @Nested
    @DisplayName("given formulas with temporal operators and nesting limits")
    class NestedOperators {
        private static final int REPETITIONS = 60;

        private static final String TEMPORAL = "de.evoal.optimisation.ea.test.models.formulas.temporal";

        private final ModelSpace space = new ModelSpace(FORMULAS, "atom", true);

        private final ModelChromosome chromosome = space.chromosome(BoundaryHandling.STICK);

        private final List<EObject> models = space.models(new TreeMethod.RampedHalfAndHalf(2, 5), null, MODELS, 31);

        @Test
        public void aLimitThatNothingReachesChangesNoMutation() {
            // given
            final BuildSettings unlimited = new BuildSettings(new TreeMethod.RampedHalfAndHalf(2, 5), 60, null);
            final BuildSettings limited = settings(1000);
            final List<MutationOperator> withoutLimits = mutations(unlimited);
            final List<MutationOperator> withLimits = mutations(limited);

            for(int i = 0; i < withoutLimits.size(); i++) {
                final MutationOperator first = withoutLimits.get(i);
                final MutationOperator second = withLimits.get(i);
                final String name = first.name();
                final RandomGenerator firstRandom = ModelSpace.random(32);
                final RandomGenerator secondRandom = ModelSpace.random(32);
                for(final EObject model : models) {
                    // when
                    final EObject expected = mutate(first, model, firstRandom);
                    final EObject actual = mutate(second, model, secondRandom);

                    // then
                    final boolean equal = EcoreUtil.equals(expected, actual);
                    Assertions.assertTrue(equal, name);
                }
            }
        }

        @Test
        public void anArrayWithoutTreeForANewElementIsNotChosenAtItsMinimum() {
            // given: no operator is left inside 'globally', so its arrays at their minimum cannot change
            final EObject collection = object("collection");
            final EObject empty = object("globally", collection);
            final EObject group = groupWithOneOperator();
            final EObject minimal = object("globally", group);
            final BuildSettings settings = settings(1);
            final ArraySizeMutation mutation = new ArraySizeMutation(1.0, settings);
            final RandomGenerator random = ModelSpace.random(33);

            for(int i = 0; i < REPETITIONS; i++) {
                // when
                final EObject emptyAfter = mutate(mutation, empty, random);
                final EObject minimalAfter = mutate(mutation, minimal, random);

                // then
                final boolean emptyStays = EcoreUtil.equals(empty, emptyAfter);
                final boolean minimalStays = EcoreUtil.equals(minimal, minimalAfter);
                Assertions.assertTrue(emptyStays);
                Assertions.assertTrue(minimalStays);
            }
        }

        @Test
        public void anArrayWithoutTreeForANewElementOnlyLosesOne() {
            // given: the operators inside 'globally' are there already, as after a crossover
            final EObject first = operator();
            final EObject second = operator();
            final EObject collection = object("collection", first, second);
            final EObject model = object("globally", collection);
            final BuildSettings settings = settings(1);
            final ArraySizeMutation mutation = new ArraySizeMutation(1.0, settings);
            final RandomGenerator random = ModelSpace.random(34);

            for(int i = 0; i < REPETITIONS; i++) {
                // when
                final EObject mutated = mutate(mutation, model, random);

                // then
                final int elements = arrayElements(mutated);
                Assertions.assertEquals(1, elements);
            }
        }

        @Test
        public void onlyTheArraysThatCanChangeAreChosen() {
            // given: the left collection can take an operator, the right one cannot
            final EObject left = object("collection");
            final EObject collection = object("collection");
            final EObject right = object("globally", collection);
            final EObject model = object("conjunction", left, right);
            final BuildSettings settings = settings(1);
            final ArraySizeMutation mutation = new ArraySizeMutation(1.0, settings);
            final RandomGenerator random = ModelSpace.random(35);

            for(int i = 0; i < REPETITIONS; i++) {
                // when
                final EObject mutated = mutate(mutation, model, random);

                // then
                final EObject leftAfter = mutated.eContents().getFirst();
                final EObject rightAfter = mutated.eContents().getLast();
                final int elementsOfLeft = leftAfter.eContents().size();
                final boolean rightStays = EcoreUtil.equals(right, rightAfter);
                Assertions.assertEquals(1, elementsOfLeft);
                Assertions.assertTrue(rightStays);
            }
        }

        @Test
        public void subtreeMutationChoosesOnlyNodesWhosePlaceCanTakeATree() {
            // given: the operator in the array is there already, and no tree is left for its place
            final EObject group = groupWithOneOperator();
            final EObject model = object("globally", group);
            final BuildSettings settings = settings(1);
            final SubtreeMutation mutation = new SubtreeMutation(1.0, NodeSelection.UNIFORM, settings);
            final RandomGenerator random = ModelSpace.random(36);

            // when
            int keptElements = 0;
            for(int i = 0; i < REPETITIONS; i++) {
                final EObject mutated = mutate(mutation, model, random);

                // then: the element stays, unless an object above it is replaced within the limit
                final int operators = nestingOf(mutated);
                final EObject child = mutated.eContents().stream().findFirst().orElse(null);
                final boolean hasGroup = child != null && operators == 2;
                Assertions.assertTrue(operators <= 1 || hasGroup, "temporal operators " + operators);
                if(hasGroup) {
                    final EObject operator = child.eContents().getFirst();
                    final EObject operand = operator.eContents().getFirst();
                    final int operatorsInside = nestingOf(operand);
                    Assertions.assertEquals(0, operatorsInside, "the new tree has no operator");
                    keptElements++;
                }
            }
            Assertions.assertTrue(keptElements > 0);
        }

        @Test
        public void theMutationsKeepTheLimitBelowTheObjectsThatCount() {
            // given: models within the limit
            final List<EObject> kept = models.stream()
                                             .filter(model -> nestingOf(model) <= 2)
                                             .toList();
            final BuildSettings settings = settings(2);

            for(final MutationOperator mutation : mutations(settings)) {
                final String name = mutation.name();
                final RandomGenerator random = ModelSpace.random(37);
                int grown = 0;
                for(final EObject model : kept) {
                    final int before = nestingOf(model);

                    // when
                    final EObject mutated = mutate(mutation, model, random);

                    // then
                    final int after = nestingOf(mutated);
                    final boolean fits = fitsItsPlaces(mutated);
                    Assertions.assertTrue(after <= 2, name + ": temporal operators " + after);
                    Assertions.assertTrue(fits);
                    grown += after == 2 && before < 2 ? 1 : 0;
                }
                Assertions.assertTrue(grown > 0, name + " reaches the limit");
                Assertions.assertDoesNotThrow(() -> mutation.check(chromosome));
            }
        }

        /**
         * @return A group with the smallest number of operators.
         */
        private EObject groupWithOneOperator() {
            final EObject operator = operator();

            return object("group", operator);
        }

        /**
         * @return A mutated copy of the model.
         */
        private EObject mutate(final MutationOperator mutation, final EObject model, final RandomGenerator random) {
            final List<EObject> one = List.of(model);
            final ModelGenes genes = genes(chromosome, one).getFirst();
            mutation.mutate(genes, 1.0, random);

            return genes.root(0);
        }

        private static List<MutationOperator> mutations(final BuildSettings settings) {
            final SubtreeMutation subtreeMutation = new SubtreeMutation(1.0, NodeSelection.UNIFORM, settings);
            final ArraySizeMutation arraySizeMutation = new ArraySizeMutation(1.0, settings);

            return List.of(subtreeMutation, arraySizeMutation);
        }

        /**
         * @return The largest number of temporal operators on a path of the model, counted by the names of
         *   the classes.
         */
        private static int nestingOf(final EObject object) {
            final String name = object.eClass().getName();
            final int own = "globally".equals(name) ? 1 : 0;

            return own + object.eContents()
                               .stream()
                               .mapToInt(NestedOperators::nestingOf)
                               .max()
                               .orElse(0);
        }

        /**
         * @return An object whose containments hold the children in the order of the class. An array takes
         *   all remaining children.
         */
        private EObject object(final String type, final EObject... children) {
            final EClass eClass = chromosome.context()
                                            .types()
                                            .classes()
                                            .stream()
                                            .filter(candidate -> type.equals(candidate.getName()))
                                            .findFirst()
                                            .orElseThrow();
            final EObject object = EcoreUtil.create(eClass);
            final List<EReference> containments = eClass.getEAllContainments();
            for(int i = 0; i < children.length; i++) {
                final int last = containments.size() - 1;
                final int index = Math.min(i, last);
                final EReference containment = containments.get(index);
                if(containment.isMany()) {
                    @SuppressWarnings("unchecked")
                    final List<EObject> elements = (List<EObject>) object.eGet(containment);
                    elements.add(children[i]);
                } else {
                    object.eSet(containment, children[i]);
                }
            }

            return object;
        }

        /**
         * @return The smallest temporal operator.
         */
        private EObject operator() {
            final EObject atom = object("atom");

            return object("globally", atom);
        }

        /**
         * @return Ramped half-and-half with the limit of the temporal operators.
         */
        private static BuildSettings settings(final int limit) {
            final List<String> names = List.of(TEMPORAL);
            final List<Integer> values = List.of(limit);
            final NestingLimits limits = NestingLimits.of(names, values);

            return new BuildSettings(new TreeMethod.RampedHalfAndHalf(2, 5), 60, null, SubtypeWeights.NONE, limits);
        }
    }

    @Nested
    @DisplayName("given terms whose variables name the inputs x0, x1 and x2 of the problem")
    class NamedInputs {
        private static final Set<Object> INPUTS = Set.of("x0", "x1", "x2");

        private final ModelSpace space = new ModelSpace(NAMES, "plus", true, namesOfTheInputs());

        private final ModelChromosome chromosome = space.chromosome(BoundaryHandling.STICK);

        private final List<EObject> models = space.models(new TreeMethod.RampedHalfAndHalf(2, 4), null, MODELS, 21);

        /**
         * @return The names of the problem whose data gives 'test-inputs' as its inputs.
         */
        private static AttributeNames namesOfTheInputs() {
            final DynamicEClassProvider dynamicClasses = new DynamicEClassProvider();
            dynamicClasses.registerPackage(CorePackage.eINSTANCE);
            final DefinitionModule module = LanguageHelper.loadFromClasspath(NAMES);
            final EClass regression = dynamicClasses.toEClass(module.getTypes().getFirst());
            final EClass inputsType = dynamicClasses.toEClass(module.getTypes().get(1));

            final EReference inputs = EcoreFactory.eINSTANCE.createEReference();
            inputs.setName("inputs");
            inputs.setEType(inputsType);
            inputs.setContainment(true);
            final Configuration data = (Configuration) EcoreUtil.create(regression);
            data.eSet(regression.getEStructuralFeature("inputs"), inputs);

            final Problem problem = ModelFactory.eINSTANCE.createProblem();
            problem.setName("regression");
            problem.setProblemData(data);

            return new AttributeNames(problem, new AttributeNameMarks());
        }

        private static List<Slot> inputSlots(final ModelGenes genes) {
            return genes.slots(slot -> "input".equals(slot.attribute().getName()));
        }

        @Test
        public void randomResetAppliesToTheMarkedAttribute() {
            // then
            Assertions.assertDoesNotThrow(() -> new RandomResetMutation(1.0, Double.NaN, true, DependentValues.REDRAW)
                    .check(chromosome));
        }

        @Test
        public void randomResetRedrawsTheNamesFromTheInputs() {
            // given
            final RandomResetMutation mutation = new RandomResetMutation(1.0, 1.0, true, DependentValues.REDRAW);
            final RandomGenerator random = ModelSpace.random(22);

            // when / then
            final Set<Object> drawn = new HashSet<>();
            long changed = 0;
            for(final ModelGenes genes : genes(chromosome, models)) {
                final List<Object> before = inputSlots(genes).stream()
                                                             .map(Slot::get)
                                                             .toList();
                Assertions.assertTrue(INPUTS.containsAll(before), "built " + before);

                mutation.mutate(genes, 1.0, random);
                final List<Object> after = inputSlots(genes).stream()
                                                            .map(Slot::get)
                                                            .toList();
                Assertions.assertTrue(INPUTS.containsAll(after), "mutated " + after);
                drawn.addAll(after);
                for(int i = 0; i < before.size(); ++i) {
                    changed += before.get(i).equals(after.get(i)) ? 0 : 1;
                }
            }
            Assertions.assertEquals(INPUTS, drawn);
            Assertions.assertTrue(changed > 0, "no name changed");
        }

        @Test
        public void randomResetWithoutTheSameValueChangesEveryName() {
            // given
            final RandomResetMutation mutation = new RandomResetMutation(1.0, 1.0, false, DependentValues.REDRAW);
            final RandomGenerator random = ModelSpace.random(23);

            // when / then
            for(final ModelGenes genes : genes(chromosome, models)) {
                final List<Object> before = inputSlots(genes).stream()
                                                             .map(Slot::get)
                                                             .toList();
                mutation.mutate(genes, 1.0, random);
                final List<Object> after = inputSlots(genes).stream()
                                                            .map(Slot::get)
                                                            .toList();
                for(int i = 0; i < before.size(); ++i) {
                    Assertions.assertNotEquals(before.get(i), after.get(i));
                    Assertions.assertTrue(INPUTS.contains(after.get(i)), "mutated " + after.get(i));
                }
            }
        }
    }
}
