package de.evoal.optimisation.api.builder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;

import de.evoal.optimisation.api.models.ModelCandidates;

/**
 * The subtype weights of the tree methods ({@link SubtypeWeights}): how they change the drawn classes and the
 *   tables of the model types, the problems reported for weights that do not fit the models and how they are
 *   read from the configuration.
 */
public class SubtypeWeightsTest {
    private static final String EXPRESSIONS = "de.evoal.optimisation.test.models.expressions.";

    private static final String CONSTANT = EXPRESSIONS + "constant";

    private static final String LABELLED = EXPRESSIONS + "labelled";

    /**
     * The number of models of the statistical tests.
     */
    private static final int MODELS = 400;

    private static final String NEGATION = "de.evoal.optimisation.test.models.negation.negation";

    private static final String PLUS = EXPRESSIONS + "plus";

    private static final String TERM = EXPRESSIONS + "term";

    private static final String VARIABLE = EXPRESSIONS + "variable";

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

    private EClass term;

    private ModelTypes types;

    private final ValueDrawer values = new ValueDrawer(new FeatureBoundaries());

    /**
     * Within +-4 standard deviations of the binomial expectation, as in {@link ModelBuilderTest}.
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

    private static long countOf(final List<EObject> models, final String name) {
        return models.stream()
                     .map(SubtypeWeightsTest::objectsOf)
                     .flatMap(List::stream)
                     .map(EObject::eClass)
                     .map(DynamicEClassProvider::dlTypeOf)
                     .filter(name::equals)
                     .count();
    }

    @BeforeEach
    public void loadTypes() {
        final DefinitionModule negation =
                LanguageHelper.loadFromClasspath("de/evoal/optimisation/test/models/negation.dl");
        final ClassDefinition termDefinition = negation.getTypes()
                                                       .getFirst()
                                                       .getSuperType();
        term = provider.toEClass(termDefinition);
        final List<EClass> roots = List.of(term);
        types = new ModelTypes(source, values, roots);
    }

    private List<EObject> models(final TreeMethod method, final SubtypeWeights weights, final long seed) {
        final BuildSettings settings = settings(method, weights);
        final RandomGenerator random = randomness(seed);
        final ModelBuilder builder = new ModelBuilder(types, values, settings, random);
        final List<EObject> models = new ArrayList<>();
        for(int i = 0; i < MODELS; i++) {
            final EObject model = builder.build(term, i);
            models.add(model);
        }

        return models;
    }

    private static List<EObject> objectsOf(final EObject root) {
        final List<EObject> objects = new ArrayList<>();
        objects.add(root);
        root.eAllContents().forEachRemaining(objects::add);

        return objects;
    }

    private static RandomGenerator randomness(final long seed) {
        final RandomService service = RandomService.withSeed(seed);

        return service.random("de.evoal.optimisation.test.weights");
    }

    private BuildSettings settings(final TreeMethod method, final SubtypeWeights weights) {
        return new BuildSettings(method, BuildSettings.NO_SIZE_LIMIT, 0.5, weights);
    }

    private static SubtypeWeights weights(final Object... namesAndWeights) {
        final List<String> names = new ArrayList<>();
        final List<Double> weights = new ArrayList<>();
        for(int i = 0; i < namesAndWeights.length; i += 2) {
            final double weight = ((Number) namesAndWeights[i + 1]).doubleValue();
            names.add((String) namesAndWeights[i]);
            weights.add(weight);
        }

        return SubtypeWeights.of(names, weights);
    }

    @Nested
    @DisplayName("given weights for the subtypes of the expressions")
    class Building {
        @Test
        public void anExcludedClassIsNeverCreated() {
            // given
            final SubtypeWeights weights = weights(PLUS, 0);

            // when
            final List<EObject> grown = models(new TreeMethod.Grow(4), weights, 22);
            final List<EObject> full = models(new TreeMethod.Full(4), weights, 23);

            // then
            final long grownPlus = countOf(grown, PLUS);
            final long fullPlus = countOf(full, PLUS);
            final long fullNegations = countOf(full, NEGATION);
            Assertions.assertEquals(0, grownPlus);
            Assertions.assertEquals(0, fullPlus);
            Assertions.assertTrue(fullNegations > 0, "full reaches its depth through the other classes");
        }

        @Test
        public void theClassesAreDrawnInProportionToTheirWeights() {
            // given: only the leaves, constants three times as likely as variables
            final SubtypeWeights weights = weights(CONSTANT, 3, VARIABLE, 1, LABELLED, 0, PLUS, 0, NEGATION, 0);

            // when
            final List<EObject> models = models(new TreeMethod.Grow(4), weights, 21);

            // then
            final long constants = countOf(models, CONSTANT);
            final long variables = countOf(models, VARIABLE);
            assertBinomial(constants, MODELS, 0.75, "constants");
            Assertions.assertEquals(MODELS, constants + variables);
        }

        @Test
        public void theExcludedClassesLeaveTheTables() {
            // given
            final SubtypeWeights weights = weights(CONSTANT, 0, VARIABLE, 0);
            final SubtypeWeights equalWeights = weights(CONSTANT, 0, VARIABLE, 0);
            final SubtypeWeights withoutExclusion = weights(CONSTANT, 2);

            // when
            final ModelTypes weighted = types.withWeights(weights);
            final ModelTypes weightedAgain = types.withWeights(equalWeights);
            final ModelTypes unchanged = types.withWeights(withoutExclusion);

            // then: the smallest tree is now a labelled term without inner term
            final List<String> subtypes = weighted.concreteSubtypesOf(term)
                                                  .stream()
                                                  .map(DynamicEClassProvider::dlTypeOf)
                                                  .toList();
            final List<String> expected = List.of(LABELLED, PLUS, NEGATION);
            Assertions.assertEquals(expected, subtypes);
            Assertions.assertSame(weighted, weightedAgain);
            Assertions.assertSame(types, unchanged);
        }

        @Test
        public void theNearestNamedTypeGivesTheWeight() {
            // given: every term 0 except the constants, whose own weight is nearer
            final SubtypeWeights weights = weights(TERM, 0, CONSTANT, 1);

            // when
            final List<EObject> models = models(new TreeMethod.Grow(4), weights, 24);

            // then
            final long constants = countOf(models, CONSTANT);
            final EClass firstClass = models.getFirst().eClass();
            final double weightOfFirstClass = weights.weightOf(firstClass);
            Assertions.assertEquals(MODELS, constants);
            Assertions.assertEquals(1.0, weightOfFirstClass);
        }

        @Test
        public void theSameSeedGivesTheSameModels() {
            // given
            final SubtypeWeights weights = weights(CONSTANT, 2, PLUS, 0.5);

            // when
            final List<EObject> first = models(new TreeMethod.RampedHalfAndHalf(2, 5), weights, 25);
            final List<EObject> second = models(new TreeMethod.RampedHalfAndHalf(2, 5), weights, 25);

            // then
            for(int i = 0; i < MODELS; i++) {
                final EObject firstModel = first.get(i);
                final EObject secondModel = second.get(i);
                final boolean equal = EcoreUtil.equals(firstModel, secondModel);
                Assertions.assertTrue(equal, "model " + i);
            }
        }

        @Test
        public void withoutWeightsTheBuilderDrawsAsBefore() {
            // given
            final BuildSettings settings = new BuildSettings(new TreeMethod.Grow(4), BuildSettings.NO_SIZE_LIMIT, 0.5);
            final RandomGenerator random = randomness(26);

            // when
            final ModelBuilder before = new ModelBuilder(types, values, settings, random);
            final List<EObject> withoutWeights = models(new TreeMethod.Grow(4), SubtypeWeights.NONE, 26);

            // then
            for(int i = 0; i < MODELS; i++) {
                final EObject model = before.build(term, i);
                final EObject modelWithoutWeights = withoutWeights.get(i);
                final boolean equal = EcoreUtil.equals(model, modelWithoutWeights);
                Assertions.assertTrue(equal, "model " + i);
            }
        }
    }

    @Nested
    @DisplayName("given weights that do not fit the models")
    class Problems {
        @Test
        public void classesThatCannotEndAnyMoreAreReported() {
            // given: without leaves and without the optional labelled term, plus and negation never end
            final SubtypeWeights weights = weights(CONSTANT, 0, VARIABLE, 0, LABELLED, 0);

            // when
            final List<String> problems = problemsOf(weights);

            // then
            final boolean reported = problems.contains("with its 'subtype-weights', a model with an object of plus "
                                                       + "cannot end: its required attributes always need further "
                                                       + "objects");
            final String allProblems = problems.toString();
            Assertions.assertTrue(reported, allProblems);
        }

        @Test
        public void excludedClassesOfTheRepairsAreNamedForTheWarning() {
            // given
            final SubtypeWeights weights = weights(CONSTANT, 0, PLUS, 0);
            final BuildSettings settings = settings(new TreeMethod.Grow(4), weights);

            // when
            final List<String> excludedClasses = ModelCandidates.excludedClassesOfRepairs(settings, types);

            // then: plus is no leaf, the repairs never insert it
            final List<String> expected = List.of(CONSTANT);
            Assertions.assertEquals(expected, excludedClasses);
        }

        @Test
        public void excludingEveryClassIsReported() {
            // given
            final SubtypeWeights weights = weights(TERM, 0);

            // when
            final List<String> problems = problemsOf(weights);

            // then
            final List<String> expected = List.of("with its 'subtype-weights', the type term has no concrete subtype");
            Assertions.assertEquals(expected, problems);
        }

        @Test
        public void fittingWeightsHaveNoProblems() {
            // given
            final SubtypeWeights weights = weights(TERM, 2, PLUS, 0);

            // when
            final List<String> problems = problemsOf(weights);
            final List<String> problemsWithoutWeights = problemsOf(SubtypeWeights.NONE);

            // then
            final List<String> none = List.of();
            Assertions.assertEquals(none, problems);
            Assertions.assertEquals(none, problemsWithoutWeights);
        }

        private List<String> problemsOf(final SubtypeWeights weights) {
            final BuildSettings settings = settings(new TreeMethod.Grow(4), weights);
            final List<EClass> roots = List.of(term);

            return ModelCandidates.problemsOfSettings(settings, types, roots);
        }

        @Test
        public void unknownAndRepeatedNamesAreReported() {
            // given
            final SubtypeWeights weights = weights(CONSTANT, 1, "plus", 0, CONSTANT, 2);

            // when
            final List<String> problems = problemsOf(weights);

            // then
            final List<String> expected =
                    List.of("'subtype-weights' names 'plus', which is no class of the models and no supertype of one",
                            "'subtype-weights' names '" + CONSTANT + "' more than once");
            Assertions.assertEquals(expected, problems);
        }
    }

    @Nested
    @DisplayName("given a configured 'tree-method'")
    class Reading {
        private final DynamicEClassProvider classes = new DynamicEClassProvider();

        private DefinitionModule core;

        private EObject instanceOf(final String typeName) {
            final ClassDefinition definition = typeOf(core, typeName);
            final EClass eClass = classes.toEClass(definition);

            return EcoreUtil.create(eClass);
        }

        private void set(final EObject object, final String featureName, final Object value) {
            final EStructuralFeature feature = object.eClass().getEStructuralFeature(featureName);
            object.eSet(feature, value);
        }

        @BeforeEach
        public void setUp() {
            core = LanguageHelper.loadFromClasspath("de/evoal/optimisation/core.dl");
        }

        @Test
        public void theWeightsAreReadIncludingAWeightOfZero() {
            // given: grow with 'maximum-depth' := 3 and 'subtype-weights' := [ plus 0.0, constant 2.5 ]
            final EObject grow = instanceOf("grow");
            set(grow, "maximum-depth", 3);

            final EStructuralFeature subtypeWeights = grow.eClass().getEStructuralFeature("subtype-weights");
            @SuppressWarnings("unchecked")
            final List<EObject> entries = (List<EObject>) grow.eGet(subtypeWeights);
            final EObject plusWeight = weight(PLUS, 0.0);
            final EObject constantWeight = weight(CONSTANT, 2.5);
            entries.add(plusWeight);
            entries.add(constantWeight);

            // when
            final BuildSettings settings = ModelCandidates.settingsOf(grow);

            // then
            final TreeMethod expectedMethod = new TreeMethod.Grow(3);
            final Map<String, Double> expectedWeights = Map.of(PLUS, 0.0, CONSTANT, 2.5);
            final TreeMethod method = settings.method();
            final Map<String, Double> weights = settings.weights().weights();
            Assertions.assertEquals(expectedMethod, method);
            Assertions.assertEquals(expectedWeights, weights);
        }

        private static ClassDefinition typeOf(final DefinitionModule module, final String name) {
            return module.getTypes()
                         .stream()
                         .filter(type -> name.equals(type.getName()))
                         .findFirst()
                         .orElseThrow(() -> new AssertionError("The module has no type '" + name + "'."));
        }

        private EObject weight(final String subtype, final double value) {
            final EObject weight = instanceOf("subtype-weight");
            set(weight, "subtype", subtype);
            set(weight, "weight", value);

            return weight;
        }

        @Test
        public void withoutWeightsTheSettingsHaveNone() {
            // given
            final EObject full = instanceOf("full");
            set(full, "maximum-depth", 2);

            // when
            final BuildSettings settings = ModelCandidates.settingsOf(full);

            // then
            final SubtypeWeights weights = settings.weights();
            Assertions.assertSame(SubtypeWeights.NONE, weights);
        }
    }

    @Nested
    @DisplayName("given an .ecore class with two named supertypes")
    class MultipleSupertypes {
        private static final String URI = "http://evoal.de/test/weights";

        @Test
        public void differentWeightsAtTheSameDistanceAreReported() {
            // given: C extends A and B
            final EcoreFactory factory = EcoreFactory.eINSTANCE;
            final EPackage ePackage = factory.createEPackage();
            ePackage.setName("weights");
            ePackage.setNsURI(URI);
            final EClass a = factory.createEClass();
            a.setName("A");
            a.setAbstract(true);
            final EClass b = factory.createEClass();
            b.setName("B");
            b.setAbstract(true);
            final EClass c = factory.createEClass();
            c.setName("C");
            final List<EClass> superTypes = List.of(a, b);
            final List<EClass> classifiers = List.of(a, b, c);
            c.getESuperTypes().addAll(superTypes);
            ePackage.getEClassifiers().addAll(classifiers);

            final ModelTypeSource onlyC = new ModelTypeSource() {
                @Override
                public List<EClass> concreteSubtypesOf(final EClass type) {
                    return List.of(c);
                }

                @Override
                public boolean isOptional(final EStructuralFeature feature) {
                    return false;
                }
            };
            final List<EClass> roots = List.of(c);
            final ModelTypes ecoreTypes = new ModelTypes(onlyC, values, roots);
            final SubtypeWeights differentWeights = weights(URI + "#//A", 1, URI + "#//B", 2);
            final SubtypeWeights equalWeights = weights(URI + "#//A", 2, URI + "#//B", 2);

            // when
            final List<String> different = differentWeights.problems(ecoreTypes);
            final List<String> equal = equalWeights.problems(ecoreTypes);

            // then
            final List<String> expected = List.of("the nearest supertypes of " + URI + "#//C named in "
                                                  + "'subtype-weights' have different weights");
            final List<String> none = List.of();
            Assertions.assertEquals(expected, different);
            Assertions.assertEquals(none, equal);
        }
    }
}
