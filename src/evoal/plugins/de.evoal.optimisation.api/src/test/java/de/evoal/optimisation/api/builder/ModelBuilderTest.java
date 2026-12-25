package de.evoal.optimisation.api.builder;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.ecore.info.FeatureScales;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.ScaleType;
import de.evoal.languages.v202704.dl.DefinitionModule;

/**
 * The random model trees of the {@link ModelBuilder} and the tables of the {@link ModelTypes}: multiplicities,
 *   boundaries, tree methods, optional attributes and the problems of models that cannot be built.
 */
public class ModelBuilderTest {
    /**
     * The number of models of the statistical tests.
     */
    private static final int MODELS = 400;

    private final DynamicEClassProvider provider = new DynamicEClassProvider();

    private final ModelTypeSource source = new ModelTypeSource() {
        @Override
        public List<EClass> concreteSubtypesOf(final EClass type) {
            return provider.concreteSubclassesOf(type);
        }

        @Override
        public boolean isOptional(final EStructuralFeature feature) {
            return DynamicEClassProvider.isOptional(feature);
        }
    };

    private final ValueDrawer values = new ValueDrawer(new FeatureBoundaries());

    /**
     * Within +-4 standard deviations of the binomial expectation, as the statistical tests of the
     *   operators (#302).
     */
    private static void assertBinomial(final long observed, final long trials, final double p, final String what) {
        final double expected = trials * p;
        final double sigma = Math.sqrt(trials * p * (1.0 - p));
        final double deviation = Math.abs(observed - expected);
        final boolean withinFourSigma = deviation <= 4.0 * sigma;

        Assertions.assertTrue(withinFourSigma,
                              what + ": observed " + observed + " of " + trials + ", expected " + expected + " +- "
                              + 4.0 * sigma);
    }

    private ModelBuilder builder(final ModelTypes types, final TreeMethod method, final long maximumSize,
                                 final Double optionalProbability, final long seed) {
        final BuildSettings settings = new BuildSettings(method, maximumSize, optionalProbability);
        final RandomGenerator random = randomness(seed);

        return new ModelBuilder(types, values, settings, random);
    }

    /**
     * @return The depth of the object in its model, the root has depth 0.
     */
    private static int depthOf(final EObject object) {
        int depth = 0;
        for(EObject container = object.eContainer(); container != null; container = container.eContainer()) {
            depth++;
        }

        return depth;
    }

    private static int depthOfModel(final EObject root) {
        return objectsOf(root).stream()
                              .mapToInt(ModelBuilderTest::depthOf)
                              .max()
                              .orElse(0);
    }

    private static List<EObject> leavesOf(final EObject root) {
        return objectsOf(root).stream()
                              .filter(object -> object.eContents().isEmpty())
                              .toList();
    }

    /**
     * @return The objects of the model, the root first.
     */
    private static List<EObject> objectsOf(final EObject root) {
        final List<EObject> objects = new ArrayList<>();
        objects.add(root);
        root.eAllContents().forEachRemaining(objects::add);

        return objects;
    }

    /**
     * @return The objects of all models whose class has the name.
     */
    private static List<EObject> objectsOfType(final List<EObject> models, final String name) {
        return models.stream()
                     .map(ModelBuilderTest::objectsOf)
                     .flatMap(List::stream)
                     .filter(object -> name.equals(object.eClass().getName()))
                     .toList();
    }

    private static RandomGenerator randomness(final long seed) {
        final RandomService service = RandomService.withSeed(seed);

        return service.random("de.evoal.optimisation.test.builder");
    }

    private static ClassDefinition typeOf(final DefinitionModule module, final String name) {
        return module.getTypes()
                     .stream()
                     .filter(type -> name.equals(type.getName()))
                     .findFirst()
                     .orElseThrow(() -> new AssertionError("The module has no type '" + name + "'."));
    }

    /**
     * @return The value of the feature with the name.
     */
    private static Object valueOf(final EObject object, final String featureName) {
        final EStructuralFeature feature = object.eClass().getEStructuralFeature(featureName);

        return object.eGet(feature);
    }

    @Nested
    @DisplayName("given the policy types of the 2048 example")
    class PolicyTypes {
        private EClass policy;

        private ModelTypes types;

        @Test
        public void concreteSubtypesAreChosenUniformly() {
            // when
            final List<EObject> models = models(new TreeMethod.Grow(5), BuildSettings.NO_SIZE_LIMIT, 11);

            // then
            final long integerComparisons = objectsOfType(models, "IntegerComparison").size();
            final long booleanComparisons = objectsOfType(models, "BooleanComparison").size();
            assertBinomial(integerComparisons, integerComparisons + booleanComparisons, 0.5, "integer comparisons");
        }

        @Test
        public void enumLiteralsAreChosenUniformly() {
            // when
            final List<EObject> models = models(new TreeMethod.Grow(5), BuildSettings.NO_SIZE_LIMIT, 13);
            final List<EObject> comparisons = objectsOfType(models, "IntegerComparison");

            // then
            final long less = comparisons.stream()
                                         .map(comparison -> valueOf(comparison, "operator"))
                                         .map(Object::toString)
                                         .filter("less"::equals)
                                         .count();
            final int numberOfComparisons = comparisons.size();
            assertBinomial(less, numberOfComparisons, 0.5, "operator less");
        }

        @BeforeEach
        public void loadTypes() {
            final DefinitionModule module =
                    LanguageHelper.loadFromClasspath("de/evoal/optimisation/test/models/policy.dl");
            final ClassDefinition definition = typeOf(module, "policy");
            policy = provider.toEClass(definition);
            final List<EClass> roots = List.of(policy);
            types = new ModelTypes(source, values, roots);
        }

        private List<EObject> models(final TreeMethod method, final long maximumSize, final long seed) {
            final ModelBuilder builder = builder(types, method, maximumSize, null, seed);
            final List<EObject> models = new ArrayList<>();
            for(int i = 0; i < MODELS; i++) {
                final EObject model = builder.build(policy, i);
                models.add(model);
            }

            return models;
        }

        @Test
        public void modelsKeepTheMultiplicitiesAndTheBoundaries() {
            // when
            final List<EObject> models = models(new TreeMethod.Grow(5), BuildSettings.NO_SIZE_LIMIT, 42);

            // then
            for(final EObject model : models) {
                final List<?> entries = (List<?>) valueOf(model, "entries");
                final int numberOfEntries = entries.size();
                final boolean entriesWithinMultiplicity = 1 <= numberOfEntries && numberOfEntries <= 4;
                Assertions.assertTrue(entriesWithinMultiplicity, "entries " + numberOfEntries);

                final int action = (int) valueOf(model, "action");
                final boolean actionWithinBoundaries = 0 <= action && action <= 3;
                Assertions.assertTrue(actionWithinBoundaries, "action " + action);
            }

            final List<EObject> ands = objectsOfType(models, "AndExpression");
            for(final EObject and : ands) {
                final List<?> comparisons = (List<?>) valueOf(and, "comparisons");
                final int numberOfComparisons = comparisons.size();
                final boolean comparisonsWithinMultiplicity = 1 <= numberOfComparisons && numberOfComparisons <= 2;
                Assertions.assertTrue(comparisonsWithinMultiplicity, "comparisons " + numberOfComparisons);
            }

            final List<EObject> calls = objectsOfType(models, "scoreGain");
            for(final EObject call : calls) {
                final int direction = (int) valueOf(call, "direction");
                final boolean directionWithinBoundaries = 0 <= direction && direction <= 3;
                Assertions.assertTrue(directionWithinBoundaries, "direction " + direction);
            }
        }

        @Test
        public void theMinimalDepthAndSizeFollowFromTheRequiredAttributes() {
            // when
            final int minimumDepth = types.minimumDepth(policy);
            final long minimumSize = types.minimumSize(policy);
            final int maximumDepth = types.maximumDepth(policy);

            // then: policy > Entry > OrExpression > AndExpression > Comparison > operand
            Assertions.assertEquals(5, minimumDepth);
            Assertions.assertEquals(7, minimumSize);
            Assertions.assertEquals(5, maximumDepth);
        }

        @Test
        public void theObjectsAreContainedInTheirModel() {
            // when
            final List<EObject> models = models(new TreeMethod.Grow(5), BuildSettings.NO_SIZE_LIMIT, 7);
            final EObject model = models.getFirst();

            // then
            final List<?> entries = (List<?>) valueOf(model, "entries");
            final EObject entry = (EObject) entries.getFirst();
            final EObject container = entry.eContainer();
            Assertions.assertSame(model, container);

            final EObject copy = EcoreUtil.copy(model);
            final boolean equal = EcoreUtil.equals(model, copy);
            final int numberOfObjects = objectsOf(model).size();
            final int numberOfCopiedObjects = objectsOf(copy).size();
            Assertions.assertTrue(equal);
            Assertions.assertEquals(numberOfObjects, numberOfCopiedObjects);
        }

        @Test
        public void theSameSeedGivesTheSameModels() {
            // when
            final List<EObject> first = models(new TreeMethod.RampedHalfAndHalf(5, 7), BuildSettings.NO_SIZE_LIMIT, 3);
            final List<EObject> second = models(new TreeMethod.RampedHalfAndHalf(5, 7), BuildSettings.NO_SIZE_LIMIT, 3);

            // then
            for(int i = 0; i < MODELS; i++) {
                final EObject firstModel = first.get(i);
                final EObject secondModel = second.get(i);
                final boolean equal = EcoreUtil.equals(firstModel, secondModel);
                Assertions.assertTrue(equal, "model " + i);
            }
        }

        @Test
        public void theSizeLimitIsKept() {
            // when
            final List<EObject> models = models(new TreeMethod.Grow(5), 12, 17);

            // then
            for(final EObject model : models) {
                final int size = objectsOf(model).size();
                final boolean withinLimits = 7 <= size && size <= 12;
                Assertions.assertTrue(withinLimits, "size " + size);
            }

            final boolean hasLargerModels = models.stream()
                                                  .anyMatch(model -> objectsOf(model).size() > 7);
            Assertions.assertTrue(hasLargerModels);
        }

        @Test
        public void theTypesCanBeBuilt() {
            // when
            final List<String> problems = types.problems();
            final boolean hasOptionalFeatures = types.hasOptionalFeatures();

            // then
            final List<String> none = List.of();
            Assertions.assertEquals(none, problems);
            Assertions.assertFalse(hasOptionalFeatures);
        }
    }

    @Nested
    @DisplayName("given recursive expressions in two modules")
    class Expressions {
        private EClass expression;

        private ModelTypes types;

        @Test
        public void fullPutsEveryLeafAtTheDepthLimit() {
            // when
            final List<EObject> models = models(new TreeMethod.Full(3), 0.5, 23);

            // then
            for(final EObject model : models) {
                final List<EObject> leaves = leavesOf(model);
                for(final EObject leaf : leaves) {
                    final int depth = depthOf(leaf);
                    final String name = leaf.eClass().getName();
                    Assertions.assertEquals(3, depth, "leaf " + name);
                }
            }
        }

        @Test
        public void growKeepsTheDepthLimit() {
            // when
            final List<EObject> models = models(new TreeMethod.Grow(4), 0.5, 19);

            // then
            for(final EObject model : models) {
                final int depth = depthOfModel(model);
                Assertions.assertTrue(depth <= 4, "depth " + depth);
            }

            final boolean hasShallowModels = models.stream()
                                                   .anyMatch(model -> depthOfModel(model) < 4);
            Assertions.assertTrue(hasShallowModels);
        }

        /**
         * @return Whether the optional weight of the labelled term is set.
         */
        private boolean hasWeight(final EObject labelled) {
            final EStructuralFeature weight = labelled.eClass().getEStructuralFeature("weight");

            return labelled.eIsSet(weight);
        }

        private List<EObject> labelled(final List<EObject> models) {
            return objectsOfType(models, "labelled");
        }

        @BeforeEach
        public void loadTypes() {
            final DefinitionModule negation =
                    LanguageHelper.loadFromClasspath("de/evoal/optimisation/test/models/negation.dl");
            final ClassDefinition negationType = typeOf(negation, "negation");
            final ClassDefinition superType = negationType.getSuperType();
            expression = provider.toEClass(superType);
            final List<EClass> roots = List.of(expression);
            types = new ModelTypes(source, values, roots);
        }

        private List<EObject> models(final TreeMethod method, final double optionalProbability, final long seed) {
            final ModelBuilder builder = builder(types, method, BuildSettings.NO_SIZE_LIMIT, optionalProbability,
                                                 seed);
            final List<EObject> models = new ArrayList<>();
            for(int i = 0; i < MODELS; i++) {
                final EObject model = builder.build(expression, i);
                models.add(model);
            }

            return models;
        }

        @Test
        public void numbersStayWithinTheirBoundariesAndHaveTheirScale() {
            // when
            final List<EObject> models = models(new TreeMethod.Grow(4), 0.5, 37);

            // then
            final List<EObject> constants = objectsOfType(models, "constant");
            for(final EObject object : constants) {
                final double value = (double) valueOf(object, "value");
                final boolean withinBoundaries = -1.0 <= value && value <= 1.0;
                Assertions.assertTrue(withinBoundaries, "value " + value);
            }

            final List<EClass> concreteSubtypes = types.concreteSubtypesOf(expression);
            final EClass constant = concreteSubtypes.getFirst();
            final EClass variable = concreteSubtypes.get(3);
            final EStructuralFeature constantValue = constant.getEStructuralFeature("value");
            final EStructuralFeature variableIndex = variable.getEStructuralFeature("index");
            final ScaleType scaleOfValue = FeatureScales.scaleOf(constantValue);
            final ScaleType scaleOfIndex = FeatureScales.scaleOf(variableIndex);
            Assertions.assertEquals(ScaleType.CARDINAL, scaleOfValue);
            Assertions.assertEquals(ScaleType.NOMINAL, scaleOfIndex);
        }

        @Test
        public void optionalAttributesAreSetWithTheirProbability() {
            // when
            final List<EObject> never = models(new TreeMethod.Grow(4), 0.0, 31);
            final List<EObject> sometimes = models(new TreeMethod.Grow(4), 0.3, 31);

            // then
            final List<EObject> neverLabelled = labelled(never);
            final boolean noneWeighted = neverLabelled.stream()
                                                      .noneMatch(this::hasWeight);
            Assertions.assertTrue(noneWeighted);

            final List<EObject> sometimesLabelled = labelled(sometimes);
            final long weighted = sometimesLabelled.stream()
                                                   .filter(this::hasWeight)
                                                   .count();
            final int numberOfLabelled = sometimesLabelled.size();
            assertBinomial(weighted, numberOfLabelled, 0.3, "weights");
        }

        @Test
        public void rampedHalfAndHalfAlternatesFullAndGrowOverTheDepths() {
            // given
            final TreeMethod method = new TreeMethod.RampedHalfAndHalf(1, 3);

            // when
            final List<EObject> models = models(method, 0.5, 29);

            // then
            for(int i = 0; i < MODELS; i++) {
                final TreeMethod.Plan plan = method.planFor(i);
                final int depthLimit = plan.depthLimit();
                Assertions.assertEquals(1 + (i / 2) % 3, depthLimit);

                final EObject model = models.get(i);
                final int depth = depthOfModel(model);
                if(plan.shape() == TreeMethod.Shape.FULL) {
                    Assertions.assertEquals(depthLimit, depth, "full model " + i);
                } else {
                    Assertions.assertTrue(depth <= depthLimit, "grow model " + i);
                }
            }
        }

        @Test
        public void theSubtypesComeFromAllLoadedModulesOrderedByQualifiedName() {
            // when
            final List<EClass> concreteSubtypes = types.concreteSubtypesOf(expression);
            final List<String> subtypes = concreteSubtypes.stream()
                                                          .map(EClass::getName)
                                                          .toList();
            final boolean hasOptionalFeatures = types.hasOptionalFeatures();
            final EClass plus = concreteSubtypes.get(2);
            final int maximumDepthOfPlus = types.maximumDepth(plus);

            // then
            final List<String> expected = List.of("constant", "labelled", "plus", "variable", "negation");
            Assertions.assertEquals(expected, subtypes);
            Assertions.assertTrue(hasOptionalFeatures);
            Assertions.assertEquals(ModelTypes.UNBOUNDED, maximumDepthOfPlus);
        }
    }

    @Nested
    @DisplayName("given grow models of recursive expressions")
    class GrowRoots {
        private static final Set<String> FUNCTIONS = Set.of("plus", "negation");

        private EClass expression;

        private ModelTypes types;

        @Test
        public void aDepthLimitOfZeroKeepsATerminalRoot() {
            // when
            final List<EObject> models = models(new TreeMethod.Grow(0), BuildSettings.NO_SIZE_LIMIT, 43);

            // then
            for(final EObject model : models) {
                final int size = objectsOf(model).size();
                Assertions.assertEquals(1, size);
            }
        }

        @Test
        public void aSizeLimitThatNoFunctionFitsKeepsATerminalRoot() {
            // when
            final List<EObject> models = models(new TreeMethod.Grow(4), 1, 47);

            // then
            for(final EObject model : models) {
                final int size = objectsOf(model).size();
                Assertions.assertEquals(1, size);
            }
        }

        @Test
        public void aSubtreeAtDepthZeroCanBeATerminal() {
            // given
            final TreeMethod.Plan plan = new TreeMethod.Plan(TreeMethod.Shape.GROW, 4);
            final ModelBuilder builder = builder(types, new TreeMethod.Grow(4), BuildSettings.NO_SIZE_LIMIT, 0.5, 53);

            // when
            final List<EObject> subtrees = new ArrayList<>();
            for(int i = 0; i < MODELS; i++) {
                final EObject subtree = builder.build(expression, 0, plan, BuildSettings.NO_SIZE_LIMIT);
                subtrees.add(subtree);
            }

            // then
            final boolean hasTerminals = subtrees.stream()
                                                 .anyMatch(subtree -> subtree.eContents().isEmpty());
            Assertions.assertTrue(hasTerminals);
        }

        @BeforeEach
        public void loadTypes() {
            final DefinitionModule negation =
                    LanguageHelper.loadFromClasspath("de/evoal/optimisation/test/models/negation.dl");
            final ClassDefinition negationType = typeOf(negation, "negation");
            final ClassDefinition superType = negationType.getSuperType();
            expression = provider.toEClass(superType);
            final List<EClass> roots = List.of(expression);
            types = new ModelTypes(source, values, roots);
        }

        private List<EObject> models(final TreeMethod method, final long maximumSize, final long seed) {
            final ModelBuilder builder = builder(types, method, maximumSize, 0.5, seed);
            final List<EObject> models = new ArrayList<>();
            for(int i = 0; i < MODELS; i++) {
                final EObject model = builder.build(expression, i);
                models.add(model);
            }

            return models;
        }

        @Test
        public void rampedHalfAndHalfGrowsAFunctionAtTheRoot() {
            // given
            final TreeMethod method = new TreeMethod.RampedHalfAndHalf(1, 3);

            // when
            final List<EObject> models = models(method, BuildSettings.NO_SIZE_LIMIT, 59);

            // then
            for(int i = 1; i < MODELS; i += 2) {
                final EObject model = models.get(i);
                final String root = model.eClass().getName();
                Assertions.assertTrue(FUNCTIONS.contains(root), "grow model " + i + " has the root " + root);
            }
        }

        @Test
        public void theRootOfAGrowModelIsAFunction() {
            // when
            final List<EObject> models = models(new TreeMethod.Grow(4), BuildSettings.NO_SIZE_LIMIT, 41);

            // then
            final Set<String> roots = models.stream()
                                            .map(EObject::eClass)
                                            .map(EClass::getName)
                                            .collect(Collectors.toSet());
            Assertions.assertEquals(FUNCTIONS, roots);
        }
    }

    @Nested
    @DisplayName("given a place of recursive expressions deeper than the depth limit")
    class DeepPlace {
        private static final String EXPRESSIONS = "de.evoal.optimisation.test.models.expressions.";

        private static final TreeMethod.Plan PLAN = new TreeMethod.Plan(TreeMethod.Shape.GROW, 4);

        private EClass expression;

        private ModelTypes types;

        @Test
        public void aSingleSmallestClassTakesNoRandomNumber() {
            // given: only the constant has the smallest minimal depth
            final SubtypeWeights weights = weights(EXPRESSIONS + "labelled", 0.0, EXPRESSIONS + "variable", 0.0);

            // when
            final int numbersOfTheFallback = randomNumbersOf(weights, 5);
            final int numbersOfTheOnlyFittingClass = randomNumbersOf(weights, 4);

            // then
            Assertions.assertEquals(numbersOfTheOnlyFittingClass, numbersOfTheFallback);
        }

        private ModelBuilder builder(final SubtypeWeights weights, final RandomGenerator random) {
            final BuildSettings settings = new BuildSettings(new TreeMethod.Grow(4), BuildSettings.NO_SIZE_LIMIT, 0.5,
                                                             weights);

            return new ModelBuilder(types, values, settings, random);
        }

        /**
         * @return The classes of the trees built at depth 5, one tree per draw.
         */
        private List<String> classesAtDepthFive(final SubtypeWeights weights, final long seed) {
            final RandomGenerator random = randomness(seed);
            final ModelBuilder builder = builder(weights, random);
            final List<String> classes = new ArrayList<>();
            for(int i = 0; i < MODELS; i++) {
                final EObject tree = builder.build(expression, 5, PLAN, BuildSettings.NO_SIZE_LIMIT);
                final String name = tree.eClass().getName();
                classes.add(name);
            }

            return classes;
        }

        @Test
        public void everyClassOfTheSmallestMinimalDepthIsDrawn() {
            // when
            final List<String> classes = classesAtDepthFive(SubtypeWeights.NONE, 67);

            // then
            final Set<String> drawn = Set.copyOf(classes);
            final Set<String> terminals = Set.of("constant", "labelled", "variable");
            Assertions.assertEquals(terminals, drawn);
        }

        @BeforeEach
        public void loadTypes() {
            final DefinitionModule negation =
                    LanguageHelper.loadFromClasspath("de/evoal/optimisation/test/models/negation.dl");
            final ClassDefinition negationType = typeOf(negation, "negation");
            final ClassDefinition superType = negationType.getSuperType();
            expression = provider.toEClass(superType);
            final List<EClass> roots = List.of(expression);
            types = new ModelTypes(source, values, roots);
        }

        /**
         * @return The number of random numbers that a tree of the plan takes at the depth.
         */
        private int randomNumbersOf(final SubtypeWeights weights, final int depth) {
            final RandomGenerator seeded = randomness(61);
            final CountingRandomness random = new CountingRandomness(seeded);
            final ModelBuilder builder = builder(weights, random);
            builder.build(expression, depth, PLAN, BuildSettings.NO_SIZE_LIMIT);

            return random.count();
        }

        @Test
        public void theWeightsChooseAmongTheSmallestClasses() {
            // given
            final SubtypeWeights weights = weights(EXPRESSIONS + "constant", 3.0, EXPRESSIONS + "variable", 0.0);

            // when
            final List<String> classes = classesAtDepthFive(weights, 71);

            // then: constant 3 against labelled 1, variable never
            final long constants = classes.stream()
                                          .filter("constant"::equals)
                                          .count();
            final boolean hasVariables = classes.contains("variable");
            assertBinomial(constants, MODELS, 0.75, "constants");
            Assertions.assertFalse(hasVariables);
        }

        private static SubtypeWeights weights(final String firstName, final double firstWeight,
                                              final String secondName, final double secondWeight) {
            final List<String> names = List.of(firstName, secondName);
            final List<Double> weights = List.of(firstWeight, secondWeight);

            return SubtypeWeights.of(names, weights);
        }
    }

    /**
     * Counts the random numbers that the builder takes: every draw of the default methods of
     *   {@link RandomGenerator} goes through {@link #nextLong()}.
     */
    private static final class CountingRandomness implements RandomGenerator {
        private int count;

        private final RandomGenerator randomness;

        private CountingRandomness(final RandomGenerator randomness) {
            this.randomness = randomness;
        }

        private int count() {
            return count;
        }

        @Override
        public long nextLong() {
            count++;

            return randomness.nextLong();
        }
    }

    @Nested
    @DisplayName("given models that cannot be built")
    class BrokenModels {
        private DefinitionModule module;

        @Test
        public void abstractTypesWithoutConcreteSubtypeAreReported() {
            // when
            final String problems = problemsOf("holder");

            // then
            final boolean reported = problems.contains("the type nothing has no concrete subtype");
            Assertions.assertTrue(reported, problems);
        }

        @Test
        public void arraysWithoutMaximumAreReported() {
            // when
            final String problems = problemsOf("unbounded");

            // then
            final boolean reported = problems.contains("'unbounded.values' is an array without "
                                                       + "@MaximumNumberOfElements");
            Assertions.assertTrue(reported, problems);
        }

        @Test
        public void attributesWithoutRandomValuesAreReported() {
            // when
            final String problems = problemsOf("named");

            // then
            final boolean reported = problems.contains("'named.name' has the type EString");
            Assertions.assertTrue(reported, problems);
        }

        @BeforeEach
        public void loadTypes() {
            module = LanguageHelper.loadFromClasspath("de/evoal/optimisation/test/models/broken.dl");
        }

        @Test
        public void multiDimensionalArraysAreReported() {
            // when
            final String problems = problemsOf("matrix");

            // then
            final boolean reported = problems.contains("'matrix.rows' is a multi-dimensional array");
            Assertions.assertTrue(reported, problems);
        }

        private String problemsOf(final String name) {
            final ClassDefinition definition = typeOf(module, name);
            final EClass root = provider.toEClass(definition);
            final List<EClass> roots = List.of(root);
            final ModelTypes types = new ModelTypes(source, values, roots);
            final List<String> problems = types.problems();

            return String.join("; ", problems);
        }

        @Test
        public void typesThatCannotEndAreReported() {
            // when
            final String problems = problemsOf("endless");

            // then
            final boolean reported = problems.contains("an object of endless cannot end");
            Assertions.assertTrue(reported, problems);
        }
    }
}
