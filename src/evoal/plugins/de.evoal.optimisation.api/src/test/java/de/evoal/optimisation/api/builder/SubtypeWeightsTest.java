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
import de.evoal.languages.model.base.definitions.ClassDefinition;
import de.evoal.languages.model.dl.DefinitionModule;
import de.evoal.optimisation.api.models.ModelCandidates;

public class SubtypeWeightsTest {
    /**
     * The number of models of the statistical tests.
     */
    private static final int MODELS = 400;

    private static final String EXPRESSIONS = "de.evoal.optimisation.test.models.expressions.";

    private static final String TERM = EXPRESSIONS + "term";
    private static final String CONSTANT = EXPRESSIONS + "constant";
    private static final String LABELLED = EXPRESSIONS + "labelled";
    private static final String PLUS = EXPRESSIONS + "plus";
    private static final String VARIABLE = EXPRESSIONS + "variable";
    private static final String NEGATION = "de.evoal.optimisation.test.models.negation.negation";

    private final DynamicEClassProvider provider = new DynamicEClassProvider();

    private final ValueDrawer values = new ValueDrawer(new FeatureBoundaries());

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

    /**
     * Within +-4 standard deviations of the binomial expectation, as in {@link ModelBuilderTest}.
     */
    private static void assertBinomial(final long observed, final long trials, final double p, final String what) {
        final double expected = trials * p;
        final double sigma = Math.sqrt(trials * p * (1.0 - p));

        Assertions.assertTrue(Math.abs(observed - expected) <= 4.0 * sigma,
                              what + ": observed " + observed + " of " + trials + ", expected " + expected + " +- " + 4.0 * sigma);
    }

    private static List<EObject> objectsOf(final EObject root) {
        final List<EObject> objects = new ArrayList<>();
        objects.add(root);
        root.eAllContents().forEachRemaining(objects::add);

        return objects;
    }

    private static long countOf(final List<EObject> models, final String name) {
        return models.stream()
                     .flatMap(model -> objectsOf(model).stream())
                     .filter(object -> name.equals(DynamicEClassProvider.dlTypeOf(object.eClass())))
                     .count();
    }

    private static SubtypeWeights weights(final Object... namesAndWeights) {
        final List<String> names = new ArrayList<>();
        final List<Double> weights = new ArrayList<>();
        for(int i = 0; i < namesAndWeights.length; i += 2) {
            names.add((String) namesAndWeights[i]);
            weights.add(((Number) namesAndWeights[i + 1]).doubleValue());
        }

        return SubtypeWeights.of(names, weights);
    }

    private static RandomGenerator randomness(final long seed) {
        return RandomService.withSeed(seed).random("de.evoal.optimisation.test.weights");
    }

    @BeforeEach
    public void loadTypes() {
        final DefinitionModule negation = LanguageHelper.loadFromClasspath("de/evoal/optimisation/test/models/negation.dl");
        term = provider.toEClass(negation.getTypes().getFirst().getSuperType());
        types = new ModelTypes(source, values, List.of(term));
    }

    private BuildSettings settings(final TreeMethod method, final SubtypeWeights weights) {
        return new BuildSettings(method, BuildSettings.NO_SIZE_LIMIT, 0.5, weights);
    }

    private List<EObject> models(final TreeMethod method, final SubtypeWeights weights, final long seed) {
        final ModelBuilder builder = new ModelBuilder(types, values, settings(method, weights), randomness(seed));
        final List<EObject> models = new ArrayList<>();
        for(int i = 0; i < MODELS; i++) {
            models.add(builder.build(term, i));
        }

        return models;
    }

    @Nested
    @DisplayName("given weights for the subtypes of the expressions")
    class Building {
        @Test
        public void theClassesAreDrawnInProportionToTheirWeights() {
            // given: only the leaves, constants three times as likely as variables
            final SubtypeWeights weights = weights(CONSTANT, 3, VARIABLE, 1, LABELLED, 0, PLUS, 0, NEGATION, 0);

            // when
            final List<EObject> models = models(new TreeMethod.Grow(4), weights, 21);

            // then
            assertBinomial(countOf(models, CONSTANT), MODELS, 0.75, "constants");
            Assertions.assertEquals(MODELS, countOf(models, CONSTANT) + countOf(models, VARIABLE));
        }

        @Test
        public void anExcludedClassIsNeverCreated() {
            // given
            final SubtypeWeights weights = weights(PLUS, 0);

            // when
            final List<EObject> grown = models(new TreeMethod.Grow(4), weights, 22);
            final List<EObject> full = models(new TreeMethod.Full(4), weights, 23);

            // then
            Assertions.assertEquals(0, countOf(grown, PLUS));
            Assertions.assertEquals(0, countOf(full, PLUS));
            Assertions.assertTrue(countOf(full, NEGATION) > 0, "full reaches its depth through the other classes");
        }

        @Test
        public void theNearestNamedTypeGivesTheWeight() {
            // given: every term 0 except the constants, whose own weight is nearer
            final SubtypeWeights weights = weights(TERM, 0, CONSTANT, 1);

            // when
            final List<EObject> models = models(new TreeMethod.Grow(4), weights, 24);

            // then
            Assertions.assertEquals(MODELS, countOf(models, CONSTANT));
            Assertions.assertEquals(1.0, weights.weightOf(models.getFirst().eClass()));
        }

        @Test
        public void theExcludedClassesLeaveTheTables() {
            // given
            final SubtypeWeights weights = weights(CONSTANT, 0, VARIABLE, 0);

            // when
            final ModelTypes weighted = types.withWeights(weights);

            // then: the smallest tree is now a labelled term without inner term
            Assertions.assertEquals(List.of(LABELLED, PLUS, NEGATION),
                                    weighted.concreteSubtypesOf(term).stream().map(DynamicEClassProvider::dlTypeOf).toList());
            Assertions.assertSame(weighted, types.withWeights(weights(CONSTANT, 0, VARIABLE, 0)));
            Assertions.assertSame(types, types.withWeights(weights(CONSTANT, 2)));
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
                Assertions.assertTrue(EcoreUtil.equals(first.get(i), second.get(i)), "model " + i);
            }
        }

        @Test
        public void withoutWeightsTheBuilderDrawsAsBefore() {
            // when
            final ModelBuilder before = new ModelBuilder(types, values, new BuildSettings(new TreeMethod.Grow(4), BuildSettings.NO_SIZE_LIMIT, 0.5), randomness(26));
            final List<EObject> withoutWeights = models(new TreeMethod.Grow(4), SubtypeWeights.NONE, 26);

            // then
            for(int i = 0; i < MODELS; i++) {
                Assertions.assertTrue(EcoreUtil.equals(before.build(term, i), withoutWeights.get(i)), "model " + i);
            }
        }
    }

    @Nested
    @DisplayName("given weights that do not fit the models")
    class Problems {
        private List<String> problemsOf(final SubtypeWeights weights) {
            return ModelCandidates.problemsOfSettings(settings(new TreeMethod.Grow(4), weights), types, List.of(term));
        }

        @Test
        public void unknownAndRepeatedNamesAreReported() {
            // when
            final List<String> problems = problemsOf(weights(CONSTANT, 1, "plus", 0, CONSTANT, 2));

            // then
            Assertions.assertEquals(List.of("'subtype-weights' names 'plus', which is no class of the models and no supertype of one",
                                            "'subtype-weights' names '" + CONSTANT + "' more than once"),
                                    problems);
        }

        @Test
        public void excludingEveryClassIsReported() {
            // when
            final List<String> problems = problemsOf(weights(TERM, 0));

            // then
            Assertions.assertEquals(List.of("with its 'subtype-weights', the type term has no concrete subtype"), problems);
        }

        @Test
        public void classesThatCannotEndAnyMoreAreReported() {
            // when: without leaves and without the optional labelled term, plus and negation never end
            final List<String> problems = problemsOf(weights(CONSTANT, 0, VARIABLE, 0, LABELLED, 0));

            // then
            Assertions.assertTrue(problems.contains("with its 'subtype-weights', a model with an object of plus cannot end: its required attributes always need further objects"),
                                  problems.toString());
        }

        @Test
        public void fittingWeightsHaveNoProblems() {
            // then
            Assertions.assertEquals(List.of(), problemsOf(weights(TERM, 2, PLUS, 0)));
            Assertions.assertEquals(List.of(), problemsOf(SubtypeWeights.NONE));
        }

        @Test
        public void excludedLeavesAreNamedForTheWarning() {
            // when
            final BuildSettings settings = settings(new TreeMethod.Grow(4), weights(CONSTANT, 0, PLUS, 0));

            // then: plus is no leaf, the repairs never insert it
            Assertions.assertEquals(List.of(CONSTANT), ModelCandidates.excludedLeavesOf(settings, types));
        }
    }

    @Nested
    @DisplayName("given a configured 'tree-method'")
    class Reading {
        @Test
        public void theWeightsAreReadIncludingAWeightOfZero() {
            // given: grow { 'maximum-depth' := 3; 'subtype-weights' := [ plus 0.0, constant 2.5 ]; }
            final DynamicEClassProvider classes = new DynamicEClassProvider();
            final DefinitionModule core = LanguageHelper.loadFromClasspath("de/evoal/optimisation/core.dl");
            final EObject grow = EcoreUtil.create(classes.toEClass(typeOf(core, "grow")));
            grow.eSet(grow.eClass().getEStructuralFeature("maximum-depth"), 3);

            @SuppressWarnings("unchecked")
            final List<EObject> entries = (List<EObject>) grow.eGet(grow.eClass().getEStructuralFeature("subtype-weights"));
            entries.add(weight(classes, core, PLUS, 0.0));
            entries.add(weight(classes, core, CONSTANT, 2.5));

            // when
            final BuildSettings settings = ModelCandidates.settingsOf(grow);

            // then
            Assertions.assertEquals(new TreeMethod.Grow(3), settings.method());
            Assertions.assertEquals(Map.of(PLUS, 0.0, CONSTANT, 2.5), settings.weights().weights());
        }

        @Test
        public void withoutWeightsTheSettingsHaveNone() {
            // given
            final DynamicEClassProvider classes = new DynamicEClassProvider();
            final DefinitionModule core = LanguageHelper.loadFromClasspath("de/evoal/optimisation/core.dl");
            final EObject full = EcoreUtil.create(classes.toEClass(typeOf(core, "full")));
            full.eSet(full.eClass().getEStructuralFeature("maximum-depth"), 2);

            // then
            Assertions.assertSame(SubtypeWeights.NONE, ModelCandidates.settingsOf(full).weights());
        }

        private static EObject weight(final DynamicEClassProvider classes, final DefinitionModule core, final String subtype, final double value) {
            final EObject weight = EcoreUtil.create(classes.toEClass(typeOf(core, "subtype-weight")));
            weight.eSet(weight.eClass().getEStructuralFeature("subtype"), subtype);
            weight.eSet(weight.eClass().getEStructuralFeature("weight"), value);

            return weight;
        }

        private static ClassDefinition typeOf(final DefinitionModule module, final String name) {
            return module.getTypes()
                         .stream()
                         .filter(type -> name.equals(type.getName()))
                         .findFirst()
                         .orElseThrow(() -> new AssertionError("The module has no type '" + name + "'."));
        }
    }

    @Nested
    @DisplayName("given an .ecore class with two named supertypes")
    class MultipleSupertypes {
        @Test
        public void differentWeightsAtTheSameDistanceAreReported() {
            // given: C extends A and B
            final EcoreFactory factory = EcoreFactory.eINSTANCE;
            final EPackage ePackage = factory.createEPackage();
            ePackage.setName("weights");
            ePackage.setNsURI("http://evoal.de/test/weights");
            final EClass a = factory.createEClass();
            a.setName("A");
            a.setAbstract(true);
            final EClass b = factory.createEClass();
            b.setName("B");
            b.setAbstract(true);
            final EClass c = factory.createEClass();
            c.setName("C");
            c.getESuperTypes().addAll(List.of(a, b));
            ePackage.getEClassifiers().addAll(List.of(a, b, c));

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
            final ModelTypes ecoreTypes = new ModelTypes(onlyC, values, List.of(c));

            // when
            final List<String> different = weights("http://evoal.de/test/weights#//A", 1, "http://evoal.de/test/weights#//B", 2).problems(ecoreTypes);
            final List<String> equal = weights("http://evoal.de/test/weights#//A", 2, "http://evoal.de/test/weights#//B", 2).problems(ecoreTypes);

            // then
            Assertions.assertEquals(List.of("the nearest supertypes of http://evoal.de/test/weights#//C named in 'subtype-weights' have different weights"), different);
            Assertions.assertEquals(List.of(), equal);
        }
    }
}
