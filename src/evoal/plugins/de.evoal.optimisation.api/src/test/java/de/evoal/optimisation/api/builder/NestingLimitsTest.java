package de.evoal.optimisation.api.builder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.ecore.models.EcoreModels;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;

import de.evoal.optimisation.FormulaTypes;
import de.evoal.optimisation.api.models.EcoreModelTypes;
import de.evoal.optimisation.api.models.ModelCandidates;

/**
 * The nesting limits of the tree methods ({@link NestingLimits}): the models of the random builder, the
 *   tables per place ({@link NestingTables}), the problems reported for limits that do not fit the
 *   models and how the limits are read from the configuration.
 */
public class NestingLimitsTest {
    /**
     * A limit that no model reaches.
     */
    private static final int LARGE = Integer.MAX_VALUE;

    private static final int MODELS = 400;

    private static void assertSameModels(final List<EObject> expected, final List<EObject> actual) {
        for(int i = 0; i < expected.size(); i++) {
            final EObject expectedModel = expected.get(i);
            final EObject actualModel = actual.get(i);
            final boolean equal = EcoreUtil.equals(expectedModel, actualModel);
            Assertions.assertTrue(equal, "model " + i);
        }
    }

    private static List<String> classNamesOf(final List<EObject> models) {
        return models.stream()
                     .map(ModelTrees::objects)
                     .flatMap(List::stream)
                     .map(EObject::eClass)
                     .map(EClass::getName)
                     .distinct()
                     .sorted()
                     .toList();
    }

    private static int largestNestingOf(final List<EObject> models, final String type) {
        return models.stream()
                     .mapToInt(model -> FormulaTypes.nestingOf(model, type))
                     .max()
                     .orElseThrow();
    }

    /**
     * The methods of the tests: each shape and the mixture of both.
     */
    static Stream<TreeMethod> methods() {
        return Stream.of(new TreeMethod.Grow(5), new TreeMethod.Full(5), new TreeMethod.RampedHalfAndHalf(2, 5));
    }

    private static BuildSettings settings(final TreeMethod method, final NestingLimits limits) {
        return settings(method, BuildSettings.NO_SIZE_LIMIT, SubtypeWeights.NONE, limits);
    }

    private static BuildSettings settings(final TreeMethod method, final long maximumSize,
                                          final SubtypeWeights weights, final NestingLimits limits) {
        return new BuildSettings(method, maximumSize, 0.5, weights, limits);
    }

    @Nested
    @DisplayName("given formulas with temporal operators")
    class Building {
        private final FormulaTypes formulas = new FormulaTypes();

        private final String temporal = formulas.name("temporal");

        private List<EObject> build(final String root, final BuildSettings settings, final long seed) {
            // the conjunctions and the arrays make large models, so the size is limited
            return formulas.build(root, settings, MODELS, seed);
        }

        @Test
        public void aClassThatNeedsMoreThanIsLeftIsNotChosen() {
            // given
            final NestingLimits one = formulas.limits("temporal", 1);
            final NestingLimits two = formulas.limits("temporal", 2);
            final TreeMethod method = new TreeMethod.Grow(5);
            final BuildSettings settingsWithOne = settings(method, 60, SubtypeWeights.NONE, one);
            final BuildSettings settingsWithTwo = settings(method, 60, SubtypeWeights.NONE, two);

            // when
            final List<EObject> withOne = build("formula", settingsWithOne, 4);
            final List<EObject> withTwo = build("formula", settingsWithTwo, 5);

            // then: a stabilisation nests two operators, and a convergence needs one
            final List<String> classesWithOne = classNamesOf(withOne);
            final List<String> classesWithTwo = classNamesOf(withTwo);
            final List<String> expectedWithOne = List.of("assumption", "atom", "collection", "conjunction", "globally",
                                                         "invariant", "negation", "until");
            final List<String> expectedWithTwo = List.of("assumption", "atom", "collection", "conjunction",
                                                         "convergence", "globally", "invariant", "negation",
                                                         "stabilisation", "until");
            Assertions.assertEquals(expectedWithOne, classesWithOne);
            Assertions.assertEquals(expectedWithTwo, classesWithTwo);

            for(final EObject model : withOne) {
                for(final EObject object : ModelTrees.objects(model)) {
                    final String name = object.eClass().getName();
                    final boolean isInvariant = "invariant".equals(name);
                    final int nesting = FormulaTypes.nestingOf(object, temporal);
                    Assertions.assertTrue(!isInvariant || nesting == 1, "an invariant has its operator");
                }
            }
        }

        @Test
        public void aLargeLimitChangesNoModel() {
            // given
            final NestingLimits large = formulas.limits("temporal", LARGE, "formula", LARGE - 1);

            for(final TreeMethod method : methods().toList()) {
                final BuildSettings without = settings(method, 60, SubtypeWeights.NONE, NestingLimits.NONE);
                final BuildSettings with = settings(method, 60, SubtypeWeights.NONE, large);

                // when
                final List<EObject> modelsWithout = build("formula", without, 6);
                final List<EObject> modelsWith = build("formula", with, 6);

                // then
                assertSameModels(modelsWithout, modelsWith);
            }
        }

        @Test
        public void aLargeLimitKeepsTheClassesThatFullPrefers() {
            // given: the path down to the depth limit and the rest of the tree need counted objects
            final FormulaTypes chains = new FormulaTypes("chains");
            final NestingLimits large = chains.limits("ordered", LARGE);

            for(int depth = 3; depth <= 9; depth++) {
                final TreeMethod method = new TreeMethod.Full(depth);
                final BuildSettings without = settings(method, NestingLimits.NONE);
                final BuildSettings with = settings(method, large);

                // when
                final List<EObject> modelsWithout = chains.build("step", without, MODELS, 7);
                final List<EObject> modelsWith = chains.build("step", with, MODELS, 7);

                // then
                assertSameModels(modelsWithout, modelsWith);
            }
        }

        @Test
        public void aLimitOfZeroExcludesTheTypeAndWhatNeedsIt() {
            // given
            final NestingLimits none = formulas.limits("temporal", 0);
            final BuildSettings settings = settings(new TreeMethod.Grow(5), none);

            // when
            final List<EObject> models = build("formula", settings, 8);

            // then: the arrays and the optional operators stay empty
            final List<String> classes = classNamesOf(models);
            final List<String> expected = List.of("assumption", "atom", "collection", "conjunction", "negation");
            Assertions.assertEquals(expected, classes);
        }

        @Test
        public void anArrayOfCountedElementsStaysEmptyBelowTheLimit() {
            // given
            final NestingLimits limits = formulas.limits("temporal", 1);
            final List<Long> sizes = List.of(BuildSettings.NO_SIZE_LIMIT, 12L);

            for(final long maximumSize : sizes) {
                final BuildSettings settings = settings(new TreeMethod.Full(4), maximumSize, SubtypeWeights.NONE,
                                                        limits);

                // when
                final List<EObject> models = build("globally", settings, 9);

                // then: the root is the only operator
                final int nesting = largestNestingOf(models, temporal);
                final List<String> classes = classNamesOf(models);
                final boolean hasArrays = classes.contains("collection");
                Assertions.assertEquals(1, nesting);
                Assertions.assertTrue(hasArrays);
            }
        }

        @ParameterizedTest
        @MethodSource("de.evoal.optimisation.api.builder.NestingLimitsTest#methods")
        public void noModelExceedsTheLimitAndSomeReachIt(final TreeMethod method) {
            // given
            final NestingLimits limits = formulas.limits("temporal", 2);
            final BuildSettings unlimited = settings(method, 60, SubtypeWeights.NONE, NestingLimits.NONE);
            final BuildSettings settings = settings(method, 60, SubtypeWeights.NONE, limits);

            // when
            final List<EObject> withoutLimits = build("formula", unlimited, 1);
            final List<EObject> models = build("formula", settings, 1);

            // then
            final int nestingWithoutLimits = largestNestingOf(withoutLimits, temporal);
            final int nesting = largestNestingOf(models, temporal);
            final int deepest = models.stream()
                                      .mapToInt(ModelTrees::height)
                                      .max()
                                      .orElseThrow();
            Assertions.assertTrue(nestingWithoutLimits > 2, "without limits " + nestingWithoutLimits);
            Assertions.assertEquals(2, nesting);
            Assertions.assertEquals(5, deepest, "the limit does not shorten the other branches");

            final boolean hasOthersBelow = models.stream()
                                                 .map(ModelTrees::objects)
                                                 .flatMap(List::stream)
                                                 .anyMatch(this::isConnectiveBelowTwoOperators);
            Assertions.assertTrue(hasOthersBelow, "types that do not count appear below the limit");
        }

        private boolean isConnectiveBelowTwoOperators(final EObject object) {
            final String name = object.eClass().getName();
            int above = 0;
            for(EObject container = object.eContainer(); container != null; container = container.eContainer()) {
                final EClass temporalClass = formulas.eClass("temporal");
                above += isSubtype(temporalClass, container) ? 1 : 0;
            }

            return above == 2 && Set.of("negation", "conjunction").contains(name);
        }

        private static boolean isSubtype(final EClass type, final EObject object) {
            final EClass eClass = object.eClass();

            return type.isSuperTypeOf(eClass);
        }

        @Test
        public void overlappingLimitsHoldTogether() {
            // given: a 'globally' counts for both limits
            final NestingLimits limits = formulas.limits("temporal", 3, "globally", 1);
            final BuildSettings settings = settings(new TreeMethod.Full(5), 60, SubtypeWeights.NONE, limits);

            // when
            final List<EObject> models = build("formula", settings, 2);

            // then
            final String globally = formulas.name("globally");
            final int nestingOfTemporal = largestNestingOf(models, temporal);
            final int nestingOfGlobally = largestNestingOf(models, globally);
            Assertions.assertEquals(3, nestingOfTemporal);
            Assertions.assertEquals(1, nestingOfGlobally);
        }

        @Test
        public void theLimitsHoldTogetherWithWeights() {
            // given
            final NestingLimits limits = formulas.limits("temporal", 2);
            final SubtypeWeights weights = formulas.weights("until", 0.0, "globally", 3.0);
            final BuildSettings settings = settings(new TreeMethod.Grow(6), 60, weights, limits);

            // when
            final List<EObject> models = build("formula", settings, 3);

            // then
            final int nesting = largestNestingOf(models, temporal);
            final boolean hasUntil = classNamesOf(models).contains("until");
            Assertions.assertEquals(2, nesting);
            Assertions.assertFalse(hasUntil);
        }

        @Test
        public void withoutLimitsAllPlacesHaveTheSameTables() {
            // given
            final ModelTypes types = formulas.types("formula");
            final EClass globally = formulas.eClass("globally");

            // when
            final ModelTypes withoutLimits = types.withNestingLimits(NestingLimits.NONE, 5);
            final ModelTypes inside = types.inside(globally);

            // then
            Assertions.assertSame(types, withoutLimits);
            Assertions.assertSame(types, inside);
        }
    }

    /**
     * The height and the size of a tree.
     */
    private record Shape(int height, int size) {
    }

    @Nested
    @DisplayName("given the tables of a place")
    class Tables {
        /**
         * The largest height of the searched trees.
         */
        private static final int HEIGHT = 5;

        /**
         * The largest size of the searched trees.
         */
        private static final int SIZE = 9;

        private final FormulaTypes formulas = new FormulaTypes();

        private final FormulaTypes functions = new FormulaTypes("functions");

        private final ModelTypes types = formulas.types("formula");

        private final ModelTypes typesOfFunctions = functions.types("term");

        private void compareWithTheSearch(final ModelTypes place, final NestingLimits limits,
                                          final List<Integer> left) {
            final Map<String, Set<Shape>> known = new HashMap<>();
            for(final EClass eClass : types.classes()) {
                final Set<Shape> shapes = shapesOf(eClass, limits, left, HEIGHT, known);
                final String what = eClass.getName() + " with " + left;

                final int expectedDepth = shapes.stream()
                                                .mapToInt(Shape::height)
                                                .min()
                                                .orElse(ModelTypes.UNBOUNDED);
                final int depth = place.minimumDepth(eClass);
                final boolean canBuild = place.canBuild(eClass);
                Assertions.assertEquals(expectedDepth, depth, what);
                final boolean hasTrees = !shapes.isEmpty();
                Assertions.assertEquals(hasTrees, canBuild, what);
                if(!hasTrees) {
                    continue;
                }

                final long expectedSize = shapes.stream()
                                                .mapToInt(Shape::size)
                                                .min()
                                                .orElseThrow();
                final long size = place.minimumSize(eClass);
                Assertions.assertEquals(expectedSize, size, what);

                final int expectedMaximum = shapes.stream()
                                                  .mapToInt(Shape::height)
                                                  .max()
                                                  .orElseThrow();
                final int maximum = place.maximumDepth(eClass);
                final int boundedMaximum = Math.min(maximum, HEIGHT);
                Assertions.assertEquals(expectedMaximum, boundedMaximum, what);
            }
        }

        private Set<Shape> childrenOf(final EReference containment, final NestingLimits limits,
                                      final List<Integer> left, final int height,
                                      final Map<String, Set<Shape>> known) {
            final Set<Shape> shapes = new HashSet<>();
            final EClass type = containment.getEReferenceType();
            for(final EClass child : types.concreteSubtypesOf(type)) {
                final Set<Shape> shapesOfChild = shapesOf(child, limits, left, height, known);
                shapes.addAll(shapesOfChild);
            }

            return shapes;
        }

        /**
         * Searches all trees up to the height and the size, on its own: an object takes one from every
         *   limit it counts for.
         */
        private Set<Shape> shapesOf(final EClass eClass, final NestingLimits limits, final List<Integer> left,
                                    final int height, final Map<String, Set<Shape>> known) {
            final List<Integer> inside = new ArrayList<>();
            for(int i = 0; i < left.size(); i++) {
                final String limited = limits.names().get(i);
                final EObject object = EcoreUtil.create(eClass);
                final int own = FormulaTypes.nestingOf(object, limited);
                final int leftInside = left.get(i) - own;
                inside.add(leftInside);
            }
            if(height < 0 || inside.stream().anyMatch(number -> number < 0)) {
                return Set.of();
            }

            final String key = eClass.getName() + left + height;
            final Set<Shape> alreadyKnown = known.get(key);
            if(alreadyKnown != null) {
                return alreadyKnown;
            }

            Set<Shape> shapes = Set.of(new Shape(0, 1));
            for(final EReference containment : eClass.getEAllContainments()) {
                final int minimum = types.minimumCount(containment);
                final int maximum = types.maximumCount(containment);
                final Set<Shape> children = childrenOf(containment, limits, inside, height - 1, known);
                Set<Shape> withElements = shapes;
                final Set<Shape> complete = new HashSet<>();
                for(int count = 0; count <= maximum; count++) {
                    if(count >= minimum) {
                        complete.addAll(withElements);
                    }
                    withElements = withOneMore(withElements, children);
                }
                shapes = complete;
            }
            known.put(key, shapes);

            return shapes;
        }

        private ModelTypes typesWithLimit(final int limit) {
            final NestingLimits limits = formulas.limits("temporal", limit);

            return types.withNestingLimits(limits);
        }

        private static Set<Shape> withOneMore(final Set<Shape> shapes, final Set<Shape> children) {
            final Set<Shape> result = new HashSet<>();
            for(final Shape shape : shapes) {
                for(final Shape child : children) {
                    final int ownHeight = shape.height();
                    final int heightWithChild = child.height() + 1;
                    final int height = Math.max(ownHeight, heightWithChild);
                    final int size = shape.size() + child.size();
                    if(size <= SIZE) {
                        result.add(new Shape(height, size));
                    }
                }
            }

            return result;
        }

        @Test
        public void aLargeLimitNeedsNoMoreTablesThanTheCap() {
            // given: three temporal classes are concrete
            final NestingLimits limits = formulas.limits("temporal", LARGE);
            final NestingTables tables = new NestingTables(types, limits, 4);

            // when
            final List<ModelTypes> places = tables.places();

            // then: three temporal classes and the depth limit 4, so 0 to 7 objects can be left
            final int numberOfPlaces = places.size();
            final int numberOfTables = tables.numberOfTables();
            Assertions.assertEquals(8, numberOfPlaces);
            Assertions.assertEquals(8, numberOfTables);
        }

        @Test
        public void theContentsThatNeedNoTablesOfTheirOwnGetNone() {
            // given: every term can end and nest without the limited functions, but some places only take
            // temporal operators
            final NestingLimits settled = functions.limits("sine", LARGE, "power", LARGE);
            final NestingLimits unsettled = formulas.limits("temporal", LARGE, "globally", 2, "until", 1);
            final NestingTables few = new NestingTables(typesOfFunctions, settled, 4);
            final NestingTables many = new NestingTables(types, unsettled, 4);

            // when
            few.root();
            many.root();

            // then
            final int numberOfFew = few.numberOfTables();
            final int numberOfMany = many.numberOfTables();
            Assertions.assertEquals(2, numberOfFew, "the root, and the place where nothing is left");
            Assertions.assertTrue(numberOfMany > 2, "tables " + numberOfMany);
            Assertions.assertTrue(numberOfMany <= 8 * 3 * 2, "tables " + numberOfMany);
        }

        @Test
        public void theObjectsAboveAPlaceAreSubtractedBeforeTheCap() {
            // given: five nested operators, and more are left of the large limit than the cap
            final EObject atom = formulas.object("atom");
            EObject root = formulas.object("globally", atom);
            for(int i = 0; i < 4; i++) {
                root = formulas.object("globally", root);
            }
            final EObject innermost = atom.eContainer();
            final EClass convergence = formulas.eClass("convergence");
            final EClass invariant = formulas.eClass("invariant");
            final EClass negation = formulas.eClass("negation");

            final ModelTypes large = typesWithLimit(LARGE);
            final ModelTypes seven = typesWithLimit(7);
            final ModelTypes six = typesWithLimit(6);
            final ModelTypes two = typesWithLimit(2);

            // when
            final ModelTypes belowLarge = large.below(innermost, root);
            final ModelTypes belowSeven = seven.below(innermost, root);
            final ModelTypes belowSix = six.below(innermost, root);
            final ModelTypes belowTwo = two.below(innermost, root);
            final ModelTypes placeOfTheRoot = six.below(null, root);

            // then
            final boolean largeTakesTwo = belowLarge.canBuild(convergence);
            final boolean sevenTakesTwo = belowSeven.canBuild(convergence);
            final boolean sixTakesTwo = belowSix.canBuild(convergence);
            final boolean sixTakesOne = belowSix.canBuild(invariant);
            final boolean twoTakesOne = belowTwo.canBuild(invariant);
            final boolean twoTakesNone = belowTwo.canBuild(negation);
            Assertions.assertTrue(largeTakesTwo);
            Assertions.assertTrue(sevenTakesTwo);
            Assertions.assertFalse(sixTakesTwo);
            Assertions.assertTrue(sixTakesOne);
            Assertions.assertFalse(twoTakesOne);
            Assertions.assertTrue(twoTakesNone, "an exceeded limit leaves the types that do not count");
            Assertions.assertSame(six, placeOfTheRoot);
        }

        @Test
        public void theTablesAgreeWithASearchOverAllSmallTrees() {
            // given
            final List<Object[]> configurations = List.of(new Object[] {"temporal", 0},
                                                          new Object[] {"temporal", 1},
                                                          new Object[] {"temporal", 2},
                                                          new Object[] {"temporal", 3},
                                                          new Object[] {"formula", 3},
                                                          new Object[] {"formula", 4, "temporal", 2},
                                                          new Object[] {"temporal", 2, "globally", 1},
                                                          new Object[] {"atom", 0, "globally", 1, "until", 1});
            final EClass formula = formulas.eClass("formula");

            for(final Object[] configuration : configurations) {
                final NestingLimits limits = formulas.limits(configuration);

                // when: the tables of the root, and of the contents of every class that the root allows
                final ModelTypes root = types.withNestingLimits(limits, HEIGHT);
                final List<Integer> left = limits.limits();

                // then
                compareWithTheSearch(root, limits, left);
                for(final EClass eClass : root.concreteSubtypesOf(formula)) {
                    final ModelTypes contents = root.inside(eClass);
                    final List<Integer> leftInside = limits.leftInside(left, eClass);
                    compareWithTheSearch(contents, limits, leftInside);
                }
            }
        }
    }

    @Nested
    @DisplayName("given limits that do not fit the models")
    class Problems {
        private final FormulaTypes formulas = new FormulaTypes();

        private List<String> problemsOf(final String root, final BuildSettings settings) {
            final ModelTypes types = formulas.types(root);
            final EClass rootType = formulas.eClass(root);
            final List<EClass> roots = List.of(rootType);

            return ModelCandidates.problemsOfSettings(settings, types, roots);
        }

        private List<String> problemsOf(final String root, final NestingLimits limits) {
            final BuildSettings settings = settings(new TreeMethod.Grow(4), limits);

            return problemsOf(root, settings);
        }

        @Test
        public void aDepthLimitBelowTheNestingOfATypeIsNamed() {
            // given: a convergence nests two operators at the depths 1 and 2, above a formula
            final NestingLimits limits = formulas.limits("temporal", LARGE);
            final BuildSettings settings = settings(new TreeMethod.Grow(1), limits);

            // when
            final List<String> problems = problemsOf("convergence", settings);

            // then
            final List<String> expected =
                    List.of("a model of convergence needs a depth of at least 3, but the 'method' allows 1");
            Assertions.assertEquals(expected, problems);
        }

        @Test
        public void aModelThatCannotKeepTheLimitsIsReported() {
            // given
            final NestingLimits one = formulas.limits("temporal", 1);
            final NestingLimits two = formulas.limits("temporal", 2);

            // when
            final List<String> withOne = problemsOf("convergence", one);
            final List<String> withTwo = problemsOf("convergence", two);

            // then
            final List<String> expected = List.of("a model of convergence cannot keep the 'nesting-limits'");
            final List<String> none = List.of();
            Assertions.assertEquals(expected, withOne);
            Assertions.assertEquals(none, withTwo);
        }

        @Test
        public void aModelThatCannotKeepTheLimitsWithTheDepthAndTheSizeIsReported() {
            // given: without the direct measure, a goal needs two objects more below it
            final NestingLimits limits = formulas.limits("direct", 0);
            final BuildSettings tooShallow = settings(new TreeMethod.Grow(1), limits);
            final BuildSettings tooSmall = settings(new TreeMethod.Grow(2), 2, SubtypeWeights.NONE, limits);
            final BuildSettings fitting = settings(new TreeMethod.Grow(2), 3, SubtypeWeights.NONE, limits);

            // when
            final List<String> problemsOfDepth = problemsOf("goal", tooShallow);
            final List<String> problemsOfSize = problemsOf("goal", tooSmall);
            final List<String> problemsOfFitting = problemsOf("goal", fitting);

            // then
            final List<String> expectedOfDepth = List.of("with its 'nesting-limits', a model of goal needs a depth of "
                                                         + "at least 2, but the 'method' allows 1");
            final List<String> expectedOfSize = List.of("with its 'nesting-limits', a model of goal needs at least 3 "
                                                        + "objects, but 'maximum-size' is 2");
            final List<String> none = List.of();
            Assertions.assertEquals(expectedOfDepth, problemsOfDepth);
            Assertions.assertEquals(expectedOfSize, problemsOfSize);
            Assertions.assertEquals(none, problemsOfFitting);
        }

        @Test
        public void aModelThatCannotKeepTheLimitsWithTheWeightsIsReported() {
            // given: the limits leave only the composed measure, which the weights exclude
            final NestingLimits limits = formulas.limits("direct", 0);
            final SubtypeWeights weights = formulas.weights("composed", 0.0);
            final BuildSettings settings = settings(new TreeMethod.Grow(4), BuildSettings.NO_SIZE_LIMIT, weights,
                                                    limits);

            // when
            final List<String> problems = problemsOf("goal", settings);

            // then
            final List<String> expected =
                    List.of("with its 'subtype-weights', a model of goal cannot keep the 'nesting-limits'");
            Assertions.assertEquals(expected, problems);
        }

        @Test
        public void excludedClassesThatTheNestingRepairCanInsertAreNamed() {
            // given: within the limit, the composed measure is the smallest one although it is no leaf
            final SubtypeWeights weights = formulas.weights("composed", 0.0);
            final BuildSettings withoutLimits = settings(new TreeMethod.Grow(4), BuildSettings.NO_SIZE_LIMIT, weights,
                                                         NestingLimits.NONE);
            final NestingLimits limits = formulas.limits("direct", 0);
            final BuildSettings withLimits = settings(new TreeMethod.Grow(4), BuildSettings.NO_SIZE_LIMIT, weights,
                                                      limits);
            final ModelTypes types = formulas.types("goal");

            // when
            final List<String> without = ModelCandidates.excludedClassesOfRepairs(withoutLimits, types);
            final List<String> with = ModelCandidates.excludedClassesOfRepairs(withLimits, types);

            // then
            final String composed = formulas.name("composed");
            final List<String> none = List.of();
            final List<String> expected = List.of(composed);
            Assertions.assertEquals(none, without);
            Assertions.assertEquals(expected, with);
        }

        @Test
        public void unknownAndRepeatedNamesAreReported() {
            // given
            final String temporal = formulas.name("temporal");
            final List<String> names = List.of(temporal, "temporal", temporal);
            final List<Integer> numbers = List.of(2, 1, 1);
            final NestingLimits limits = NestingLimits.of(names, numbers);

            // when
            final List<String> problems = problemsOf("formula", limits);

            // then
            final List<String> expected =
                    List.of("'nesting-limits' names 'temporal', which is no class of the models and no "
                            + "supertype of one",
                            "'nesting-limits' names '" + temporal + "' more than once");
            Assertions.assertEquals(expected, problems);
        }
    }

    @Nested
    @DisplayName("given a model with nested operators")
    class Counting {
        private final FormulaTypes formulas = new FormulaTypes();

        @Test
        public void theFirstExceededLimitIsReportedWithTheLargestNesting() {
            // given: two branches with one and with three nested operators, other objects between them
            final EObject leftAtom = formulas.object("atom");
            final EObject rightAtom = formulas.object("atom");
            final EObject left = formulas.object("globally", leftAtom);
            final EObject always = formulas.object("globally", rightAtom);
            final EObject inner = formulas.object("stabilisation", always);
            final EObject negation = formulas.object("negation", inner);
            final EObject right = formulas.object("globally", negation);
            final EObject model = formulas.object("conjunction", left, right);
            final NestingLimits exceeded = formulas.limits("atom", 1, "temporal", 2, "globally", 1);
            final NestingLimits kept = formulas.limits("temporal", 3, "globally", 2);

            // when
            final Optional<NestingLimits.Excess> excess = exceeded.excessOf(model);
            final Optional<NestingLimits.Excess> none = kept.excessOf(model);

            // then
            final String temporal = formulas.name("temporal");
            final NestingLimits.Excess expected = new NestingLimits.Excess(temporal, 3, 2);
            final NestingLimits.Excess actual = excess.orElseThrow();
            final boolean keepsLimits = none.isEmpty();
            Assertions.assertEquals(expected, actual);
            Assertions.assertTrue(keepsLimits);
        }
    }

    @Nested
    @DisplayName("given a configured 'tree-method'")
    class Reading {
        private final DynamicEClassProvider classes = new DynamicEClassProvider();

        private DefinitionModule core;

        private EObject instanceOf(final String typeName) {
            final ClassDefinition definition = core.getTypes()
                                                   .stream()
                                                   .filter(type -> typeName.equals(type.getName()))
                                                   .findFirst()
                                                   .orElseThrow();
            final EClass eClass = classes.toEClass(definition);

            return EcoreUtil.create(eClass);
        }

        private EObject limit(final String subtype, final int value) {
            final EObject limit = instanceOf("nesting-limit");
            set(limit, "subtype", subtype);
            set(limit, "limit", value);

            return limit;
        }

        private static void set(final EObject object, final String featureName, final Object value) {
            final EStructuralFeature feature = object.eClass().getEStructuralFeature(featureName);
            object.eSet(feature, value);
        }

        @BeforeEach
        public void setUp() {
            core = LanguageHelper.loadFromClasspath("de/evoal/optimisation/core.dl");
        }

        @Test
        public void theLimitsAreReadIncludingALimitOfZero() {
            // given: grow with 'maximum-depth' := 3 and 'nesting-limits' := [ b 0, a 2 ]
            final EObject grow = instanceOf("grow");
            set(grow, "maximum-depth", 3);
            final EObject zero = limit("b", 0);
            final EObject two = limit("a", 2);
            final List<EObject> limitsOfGrow = List.of(zero, two);
            set(grow, "nesting-limits", limitsOfGrow);

            // when
            final BuildSettings settings = ModelCandidates.settingsOf(grow);

            // then
            final NestingLimits limits = settings.nestingLimits();
            final List<String> names = limits.names();
            final List<Integer> numbers = limits.limits();
            final List<String> expectedNames = List.of("b", "a");
            final List<Integer> expectedNumbers = List.of(0, 2);
            Assertions.assertEquals(expectedNames, names);
            Assertions.assertEquals(expectedNumbers, numbers);
        }

        @Test
        public void withoutLimitsTheSettingsHaveNone() {
            // given
            final EObject full = instanceOf("full");
            set(full, "maximum-depth", 2);

            // when
            final BuildSettings settings = ModelCandidates.settingsOf(full);

            // then
            final NestingLimits limits = settings.nestingLimits();
            Assertions.assertSame(NestingLimits.NONE, limits);
        }
    }

    @Nested
    @DisplayName("given the classes of an Ecore metamodel")
    class EcoreClasses {
        private static final String URI = "http://evoal.de/test/nesting";

        private static final String TEMPORAL = URI + "#//Temporal";

        private EClass formula;

        private EPackage ePackage;

        private ModelTypes types;

        private EClass createClass(final String name, final EClass superType, final boolean isAbstract) {
            final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
            eClass.setName(name);
            eClass.setAbstract(isAbstract);
            if(superType != null) {
                eClass.getESuperTypes().add(superType);
            }
            ePackage.getEClassifiers().add(eClass);

            return eClass;
        }

        private void createInner(final EClass eClass) {
            final EReference inner = EcoreFactory.eINSTANCE.createEReference();
            inner.setName("inner");
            inner.setContainment(true);
            inner.setLowerBound(1);
            inner.setEType(formula);
            eClass.getEStructuralFeatures().add(inner);
        }

        @Test
        public void anUnknownNameIsReported() {
            // given
            final List<String> names = List.of(URI + "#//Until");
            final List<Integer> values = List.of(1);
            final NestingLimits limits = NestingLimits.of(names, values);

            // when
            final List<String> problems = limits.problems(types);

            // then
            final List<String> expected = List.of("'nesting-limits' names '" + URI + "#//Until', which is no class of "
                                                  + "the models and no supertype of one");
            Assertions.assertEquals(expected, problems);
        }

        @BeforeEach
        public void setUp() {
            ePackage = EcoreFactory.eINSTANCE.createEPackage();
            ePackage.setName("nesting");
            ePackage.setNsURI(URI);
            formula = createClass("Formula", null, true);
            final EClass atom = createClass("Atom", formula, false);
            final EAttribute holds = EcoreFactory.eINSTANCE.createEAttribute();
            holds.setName("holds");
            holds.setLowerBound(1);
            holds.setEType(EcorePackage.Literals.EBOOLEAN);
            atom.getEStructuralFeatures().add(holds);
            final EClass not = createClass("Not", formula, false);
            final EClass temporal = createClass("Temporal", formula, true);
            final EClass next = createClass("Next", temporal, false);
            final EClass globally = createClass("Globally", temporal, false);
            createInner(not);
            createInner(next);
            createInner(globally);

            final EcoreModels ecoreModels = new EcoreModels(List.of());
            final ValueDrawer values = new FormulaTypes().values();
            final List<EClass> roots = List.of(formula);
            types = new ModelTypes(new EcoreModelTypes(ecoreModels), values, roots);
        }

        @Test
        public void theBuilderKeepsTheLimitOfASupertype() {
            // given
            final List<String> names = List.of(TEMPORAL);
            final List<Integer> numbers = List.of(2);
            final NestingLimits limits = NestingLimits.of(names, numbers);
            final BuildSettings settings = settings(new TreeMethod.Full(6), limits);
            final RandomGenerator random = FormulaTypes.random(10);
            final ValueDrawer values = new FormulaTypes().values();
            final ModelBuilder builder = new ModelBuilder(types, values, settings, random);

            // when
            final List<EObject> models = new ArrayList<>();
            for(int i = 0; i < MODELS; i++) {
                final EObject model = builder.build(formula, i);
                models.add(model);
            }

            // then
            final int nesting = largestNestingOf(models, TEMPORAL);
            Assertions.assertEquals(2, nesting);
            for(final EObject model : models) {
                final int height = ModelTrees.height(model);
                Assertions.assertEquals(6, height, "full reaches its depth through the negations");
            }
        }
    }

    /**
     * Two objects of 'Ac' use up the limit of 'A'. They take two objects from the limit of 'C', of which
     *   many are left, but also from its cap of three. Only classes with several supertypes can count for
     *   limits that overlap like this.
     */
    @Nested
    @DisplayName("given classes that count for three overlapping limits")
    class OverlappingLimits {
        private static final String URI = "http://evoal.de/test/overlaps";

        private final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();

        private void addContainment(final EClass eClass, final String name, final EClass type, final int lowerBound) {
            final EReference containment = EcoreFactory.eINSTANCE.createEReference();
            containment.setName(name);
            containment.setContainment(true);
            containment.setLowerBound(lowerBound);
            containment.setEType(type);
            eClass.getEStructuralFeatures().add(containment);
        }

        private EClass createClass(final String name, final EClass... superTypes) {
            final List<EClass> allSuperTypes = List.of(superTypes);
            final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
            eClass.setName(name);
            eClass.getESuperTypes().addAll(allSuperTypes);
            ePackage.getEClassifiers().add(eClass);

            return eClass;
        }

        private EClass createType(final String name) {
            final EClass type = createClass(name);
            type.setAbstract(true);

            return type;
        }

        @Test
        public void excludedClassesThatTheRepairInsertsBelowACapAreNamed() {
            // given: where no 'A' is left, a 'B1' with two nested 'C' is the smallest node
            ePackage.setNsURI(URI);
            final EClass node = createType("Node");
            final EClass a = createType("A");
            final EClass b = createType("B");
            final EClass c = createType("C");
            final EClass ac = createClass("Ac", node, a, c);
            addContainment(ac, "next", node, 0);
            createClass("Ab", node, a, b);
            final EClass c2 = createClass("C2", c);
            final EClass c1 = createClass("C1", c);
            addContainment(c1, "next", c2, 1);
            final EClass b1 = createClass("B1", node, b);
            addContainment(b1, "next", c1, 1);
            final EClass part = createClass("Part");
            final EClass wide = createClass("Wide", node);
            addContainment(wide, "first", part, 1);
            addContainment(wide, "second", part, 1);
            addContainment(wide, "third", part, 1);

            final EcoreModels ecoreModels = new EcoreModels(List.of());
            final EcoreModelTypes source = new EcoreModelTypes(ecoreModels);
            final ValueDrawer values = new FormulaTypes().values();
            final List<EClass> roots = List.of(node);
            final ModelTypes types = new ModelTypes(source, values, roots);

            final List<String> names = List.of(URI + "#//A", URI + "#//B", URI + "#//C");
            final List<Integer> numbers = List.of(2, 1, LARGE);
            final NestingLimits limits = NestingLimits.of(names, numbers);
            final List<String> excluded = List.of(URI + "#//B1");
            final List<Double> zero = List.of(0.0);
            final SubtypeWeights weights = SubtypeWeights.of(excluded, zero);
            final BuildSettings settings = settings(new TreeMethod.Grow(4), BuildSettings.NO_SIZE_LIMIT, weights,
                                                    limits);

            final EObject model = EcoreUtil.create(ac);
            final EStructuralFeature next = ac.getEStructuralFeature("next");
            final EObject second = EcoreUtil.create(ac);
            final EObject third = EcoreUtil.create(ac);
            model.eSet(next, second);
            second.eSet(next, third);
            final RandomGenerator random = FormulaTypes.random(21);
            final ModelBuilder minimal = ModelBuilder.minimal(types, values, random);

            // when
            final List<String> excludedClasses = ModelCandidates.excludedClassesOfRepairs(settings, types);
            final boolean repaired = LimitRepairs.repairNesting(model, limits, types, minimal);

            // then: the warning names what the repair inserts
            final String structure = FormulaTypes.structureOf(model);
            Assertions.assertTrue(repaired);
            Assertions.assertEquals("Ac(Ac(B1(C1(C2))))", structure);
            Assertions.assertEquals(excluded, excludedClasses);
        }
    }
}
