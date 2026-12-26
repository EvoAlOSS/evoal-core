package de.evoal.optimisation.api.models;

import java.net.URISyntaxException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.Diagnostician;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.ecore.info.FeatureScales;
import de.evoal.core.api.ecore.models.EcoreModels;
import de.evoal.core.api.random.RandomService;
import de.evoal.languages.v202704.base.definitions.ScaleType;

import de.evoal.optimisation.api.builder.BuildSettings;
import de.evoal.optimisation.api.builder.ModelBuilder;
import de.evoal.optimisation.api.builder.ModelFeatures;
import de.evoal.optimisation.api.builder.ModelTypes;
import de.evoal.optimisation.api.builder.TreeMethod;
import de.evoal.optimisation.api.builder.ValueDrawer;

/**
 * The random builder on the 2048 policy types as an Ecore metamodel in two files
 *   ({@code policy.ecore} with the policy, {@code conditions.ecore} with the conditions).
 */
public class EcoreModelTypesTest {
    private static final String FOLDER = "/de/evoal/optimisation/test/models/ecore/";

    private static final int MODELS = 200;

    private final FeatureBoundaries boundaries = new FeatureBoundaries();

    private EcoreModels models;

    private EClass policy;

    private ModelTypes types;

    /**
     * Adds the object to the list if its class has the given name.
     */
    private static void addIfOfClass(final List<EObject> objects, final EObject object, final String name) {
        final EClass eClass = object.eClass();
        final String className = eClass.getName();

        if(name.equals(className)) {
            objects.add(object);
        }
    }

    private List<EObject> build(final TreeMethod method, final Double optionalProbability, final long seed) {
        final BuildSettings settings = new BuildSettings(method, BuildSettings.NO_SIZE_LIMIT, optionalProbability);
        final RandomService randomService = RandomService.withSeed(seed);
        final RandomGenerator random = randomService.random("de.evoal.optimisation.test.ecore");
        final ModelBuilder builder = new ModelBuilder(types, new ValueDrawer(boundaries), settings, random);

        final List<EObject> built = new ArrayList<>();
        for(int i = 0; i < MODELS; i++) {
            final EObject model = builder.build(policy, i);
            built.add(model);
        }

        return built;
    }

    private EClass classOf(final String name) {
        final EPackage ePackage = packageOf(name);

        return (EClass) ePackage.getEClassifier(name);
    }

    /**
     * The feature of the class with the given name.
     */
    private EStructuralFeature featureOf(final String className, final String featureName) {
        final EClass eClass = classOf(className);

        return eClass.getEStructuralFeature(featureName);
    }

    private static URI folder() throws URISyntaxException {
        final URL url = EcoreModelTypesTest.class.getResource(FOLDER + "policy.ecore");
        Assertions.assertNotNull(url, "policy.ecore is missing");

        final String location = url.toURI()
                                   .toString();

        return URI.createURI(location);
    }

    /**
     * Loads the policy types from the two files.
     */
    private void loadTypes() throws URISyntaxException {
        models = new EcoreModels(List.of());

        final List<String> files = List.of("policy.ecore", "conditions.ecore");
        final URI folder = folder();
        policy = models.classOf(files, "policy.ecore#//Policy", folder, "the test");

        final List<EClass> roots = List.of(policy);
        types = new ModelTypes(new EcoreModelTypes(models), new ValueDrawer(boundaries), roots);
    }

    private static List<EObject> objectsOf(final List<EObject> roots, final String name) {
        final List<EObject> objects = new ArrayList<>();
        for(final EObject root : roots) {
            addIfOfClass(objects, root, name);
            root.eAllContents()
                .forEachRemaining(object -> addIfOfClass(objects, object, name));
        }

        return objects;
    }

    private EPackage packageOf(final String name) {
        final EPackage policies = policy.getEPackage();
        if(policies.getEClassifier(name) != null) {
            return policies;
        }

        final EStructuralFeature entries = policy.getEStructuralFeature("entries");
        final EClass entry = (EClass) entries.getEType();
        final EStructuralFeature condition = entry.getEStructuralFeature("condition");

        return condition.getEType()
                        .getEPackage();
    }

    @Nested
    @DisplayName("given the policy types of policy.ecore and conditions.ecore")
    class PolicyTypes {
        @Test
        public void containmentsByLowerBoundAndAttributesOnlyWhenUnsettableAreOptional() {
            // given
            final EStructuralFeature literal = featureOf("BooleanComparison", "leftOperand");
            final EStructuralFeature value = featureOf("BooleanLiteral", "value");
            final EStructuralFeature negated = featureOf("BooleanComparison", "negated");
            final EStructuralFeature action = policy.getEStructuralFeature("action");

            // when
            final boolean literalIsOptional = types.isOptional(literal);
            final boolean valueIsOptional = types.isOptional(value);
            final boolean negatedIsOptional = types.isOptional(negated);
            final boolean actionIsOptional = types.isOptional(action);

            // then
            Assertions.assertTrue(literalIsOptional);
            Assertions.assertTrue(valueIsOptional);
            Assertions.assertFalse(negatedIsOptional);
            Assertions.assertFalse(actionIsOptional);
        }

        @BeforeEach
        public void setUp() throws URISyntaxException {
            loadTypes();
        }

        @Test
        public void theBoundariesComeFromTheFacetsAlongTheBaseTypes() {
            // given
            final EStructuralFeature actionFeature = policy.getEStructuralFeature("action");
            final EStructuralFeature directionFeature = featureOf("ScoreGain", "direction");

            // when
            final FeatureBoundaries.Boundaries action = boundaries.get(actionFeature);
            final FeatureBoundaries.Boundaries direction = boundaries.get(directionFeature);

            // then
            Assertions.assertEquals(new FeatureBoundaries.Boundaries(0, true, 3, true), action);
            Assertions.assertEquals(new FeatureBoundaries.Boundaries(0, true, 4, false), direction);
        }

        @Test
        public void theContainerAndDerivedFeaturesAreNotSearched() {
            // given
            final EClass entryClass = classOf("Entry");

            // when
            final List<String> entry = ModelFeatures.of(entryClass)
                                                    .stream()
                                                    .map(EStructuralFeature::getName)
                                                    .toList();
            final List<String> root = ModelFeatures.of(policy)
                                                   .stream()
                                                   .map(EStructuralFeature::getName)
                                                   .toList();

            // then
            final List<String> expectedEntry = List.of("action", "condition");
            final List<String> expectedRoot = List.of("entries", "action");
            Assertions.assertEquals(expectedEntry, entry);
            Assertions.assertEquals(expectedRoot, root);
        }

        @Test
        public void theMinimalDepthAndSizeFollowFromTheRequiredFeatures() {
            // when
            final int depth = types.minimumDepth(policy);
            final long size = types.minimumSize(policy);

            // then
            // Policy > Entry > OrExpression > AndExpression > Comparison > operand, the smallest
            // comparison is a BooleanComparison with its required right operand only
            Assertions.assertEquals(5, depth);
            Assertions.assertEquals(6, size);
        }

        @Test
        public void theScaleComesFromTheAnnotationOfTheAttribute() {
            // given
            final EStructuralFeature directionFeature = featureOf("ScoreGain", "direction");
            final EStructuralFeature actionFeature = policy.getEStructuralFeature("action");

            // when
            final ScaleType direction = FeatureScales.scaleOf(directionFeature);
            final ScaleType action = FeatureScales.scaleOf(actionFeature);

            // then
            Assertions.assertEquals(ScaleType.ORDINAL, direction);
            Assertions.assertEquals(ScaleType.NOMINAL, action);
        }

        @Test
        public void theSubtypesComeFromBothFilesInTheOrderOfTheirTypeNames() {
            // given
            final EClass comparison = classOf("Comparison");

            // when
            final List<String> comparisons = models.concreteSubclassesOf(comparison)
                                                   .stream()
                                                   .map(EcoreModels::typeNameOf)
                                                   .toList();

            // then
            final List<String> expected = List.of("http://evoal.de/test/conditions#//BooleanComparison",
                                                  "http://evoal.de/test/conditions#//IntegerComparison");
            Assertions.assertEquals(expected, comparisons);
        }

        @Test
        public void theTypesCanBeBuilt() {
            // when
            final List<String> problems = types.problems();
            final boolean hasOptionalFeatures = types.hasOptionalFeatures();

            // then
            final List<String> expected = List.of();
            Assertions.assertEquals(expected, problems);
            Assertions.assertTrue(hasOptionalFeatures);
        }
    }

    @Nested
    @DisplayName("given models built randomly from the policy types")
    class BuiltModels {
        @Test
        public void builtModelsAreValidForTheMetamodel() {
            // given
            final TreeMethod method = new TreeMethod.RampedHalfAndHalf(5, 7);

            // when
            final List<EObject> built = build(method, 0.5, 42);

            // then
            for(final EObject model : built) {
                final Diagnostic diagnostic = Diagnostician.INSTANCE.validate(model);
                final int severity = diagnostic.getSeverity();

                Assertions.assertEquals(Diagnostic.OK, severity, () -> diagnostic.getChildren().toString());
            }
        }

        @Test
        public void entriesKnowTheirPolicy() {
            // given
            final TreeMethod method = new TreeMethod.Grow(5);
            final EStructuralFeature entriesFeature = policy.getEStructuralFeature("entries");
            final EStructuralFeature policyFeature = featureOf("Entry", "policy");

            // when
            final List<EObject> built = build(method, 0.5, 7);

            // then
            for(final EObject model : built) {
                final List<?> entries = (List<?>) model.eGet(entriesFeature);

                for(final Object entry : entries) {
                    final Object container = ((EObject) entry).eGet(policyFeature);

                    Assertions.assertSame(model, container);
                }
            }
        }

        @Test
        public void optionalFeaturesAreSetWithTheProbability() {
            // given
            final TreeMethod method = new TreeMethod.Grow(5);
            final EStructuralFeature literal = featureOf("BooleanComparison", "leftOperand");

            // when
            final List<EObject> built = build(method, 0.5, 13);
            final List<EObject> comparisons = objectsOf(built, "BooleanComparison");

            // then
            final long set = comparisons.stream()
                                        .filter(comparison -> comparison.eIsSet(literal))
                                        .count();
            final int count = comparisons.size();
            final double share = (double) set / count;
            final boolean enoughComparisons = count > 50;
            final boolean aboutHalfAreSet = 0.3 < share && share < 0.7;

            Assertions.assertTrue(enoughComparisons, "comparisons " + count);
            Assertions.assertTrue(aboutHalfAreSet, "share " + share);
        }

        @Test
        public void restrictedIntegersAreDrawnWithinTheirFacets() {
            // given
            final TreeMethod method = new TreeMethod.Grow(5);
            final EStructuralFeature direction = featureOf("ScoreGain", "direction");

            // when
            final List<EObject> built = build(method, 0.5, 11);
            final List<EObject> calls = objectsOf(built, "ScoreGain");

            // then
            final boolean noCalls = calls.isEmpty();
            Assertions.assertFalse(noCalls);

            final boolean[] seen = new boolean[4];
            for(final EObject call : calls) {
                final int value = (int) call.eGet(direction);
                final boolean withinFacets = 0 <= value && value < 4;

                Assertions.assertTrue(withinFacets, "direction " + value);
                seen[value] = true;
            }

            final boolean[] expected = {true, true, true, true};
            Assertions.assertArrayEquals(expected, seen);
        }

        @BeforeEach
        public void setUp() throws URISyntaxException {
            loadTypes();
        }
    }

    @Nested
    @DisplayName("given the unique arrays of unique.ecore")
    class UniqueArrays {
        private EClass sets;

        private EClass tooManyFlags;

        private ModelTypes uniqueTypes(final EClass root) {
            final List<EClass> roots = List.of(root);

            return new ModelTypes(new EcoreModelTypes(models), new ValueDrawer(boundaries), roots);
        }

        @BeforeEach
        public void setUp() throws URISyntaxException {
            models = new EcoreModels(List.of());

            final List<String> files = List.of("unique.ecore");
            final URI folder = folder();
            sets = models.classOf(files, "unique.ecore#//Sets", folder, "the test");
            tooManyFlags = models.classOf(files, "unique.ecore#//TooManyFlags", folder, "the test");
        }

        @Test
        public void anArrayThatNeedsMoreValuesThanItsTypeHasIsAProblem() {
            // when
            final List<String> problems = uniqueTypes(tooManyFlags).problems();

            // then
            final String expected = "'TooManyFlags.flags' is a unique array that needs at least 3 different values, "
                                    + "but its type has only 2 within its boundaries";
            Assertions.assertEquals(List.of(expected), problems);
        }

        @Test
        public void arraysWhoseMinimumTheTypesReachAreNoProblem() {
            // when
            final List<String> problems = uniqueTypes(sets).problems();

            // then
            Assertions.assertEquals(List.of(), problems);
        }

        @Test
        public void theBuilderFillsEveryArrayWithDifferentValues() {
            // given
            final ModelTypes setTypes = uniqueTypes(sets);
            final BuildSettings settings = new BuildSettings(new TreeMethod.Grow(1), BuildSettings.NO_SIZE_LIMIT, null);
            final RandomGenerator random = RandomService.withSeed(12)
                                                        .random("de.evoal.optimisation.test.unique");
            final ModelBuilder builder = new ModelBuilder(setTypes, new ValueDrawer(boundaries), settings, random);
            final List<EStructuralFeature> arrays = sets.getEStructuralFeatures();

            for(int i = 0; i < MODELS; i++) {
                // when
                final EObject model = builder.build(sets, i);

                // then
                for(final EStructuralFeature array : arrays) {
                    final List<?> values = (List<?>) model.eGet(array);
                    final int size = values.size();
                    final long distinct = values.stream()
                                                .distinct()
                                                .count();
                    final boolean withinMultiplicity = array.getLowerBound() <= size && size <= array.getUpperBound();
                    Assertions.assertTrue(withinMultiplicity, array.getName() + " " + values);
                    Assertions.assertEquals(size, distinct, array.getName() + " " + values);
                }
            }
        }
    }
}
