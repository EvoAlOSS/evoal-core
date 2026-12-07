package de.evoal.optimisation.main.initial;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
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
import org.junit.jupiter.api.function.Executable;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.ecore.info.BoundaryExtractor.Bound;
import de.evoal.core.api.ecore.info.BoundaryExtractor.Extracted;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.api.models.ModelCandidates;

/**
 * The random initial candidates ({@link RandomInitialCandidates}): values within the boundaries of the features or
 *   the range of their type, drawn from the population stream, and models of structured data.
 */
public class RandomInitialCandidatesTest {
    private final EClass eClass = EcoreFactory.eINSTANCE.createEClass();

    public RandomInitialCandidatesTest() {
        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers().add(eClass);
    }

    private List<TypedEObject> candidates(final long seed, final int count) throws Exception {
        return provider(seed).create()
                             .limit(count)
                             .toList();
    }

    private EAttribute feature(final String name, final EClassifier type) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(type);
        eClass.getEStructuralFeatures().add(attribute);

        return attribute;
    }

    private static void inject(final Object target, final String name, final Object value) throws Exception {
        final Field field = RandomInitialCandidates.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private RandomInitialCandidates provider(final long seed) throws Exception {
        final DynamicEClassProvider dynamicClasses = new DynamicEClassProvider();

        return provider(seed, dynamicClasses);
    }

    private RandomInitialCandidates provider(final long seed, final DynamicEClassProvider dynamicClasses)
            throws Exception {
        final RandomInitialCandidates provider = new RandomInitialCandidates();
        final Space space = new Space(eClass);
        final RandomService randomService = RandomService.withSeed(seed);
        inject(provider, "searchSpace", space);
        inject(provider, "models", new ModelCandidates(space, new FeatureBoundaries(), dynamicClasses));
        inject(provider, "randomService", randomService);
        inject(provider, "streamName", "de.evoal.optimisation.core.random-population");

        return provider;
    }

    @Nested
    @DisplayName("given a real feature in [-5.12, 5.12], an integer feature in (1, 4] and a boolean feature")
    class BoundedFeatures {
        private EAttribute flag;

        private EAttribute integer;

        private EAttribute real;

        @Test
        public void allFeaturesGetValuesWithinTheirBoundaries() throws Exception {
            // when
            final List<TypedEObject> candidates = candidates(42, 100);

            // then
            for(final TypedEObject candidate : candidates) {
                final double r = (double) candidate.eGet(real);
                final int i = (int) candidate.eGet(integer);
                final Object flagValue = candidate.eGet(flag);
                final boolean realWithinBoundaries = -5.12 <= r && r <= 5.12;
                final boolean integerWithinBoundaries = 2 <= i && i <= 4;

                Assertions.assertTrue(realWithinBoundaries, "real " + r);
                Assertions.assertTrue(integerWithinBoundaries, "integer " + i);
                Assertions.assertInstanceOf(Boolean.class, flagValue);
            }
        }

        @BeforeEach
        public void setUp() {
            real = feature("real", EcorePackage.Literals.EDOUBLE);
            integer = feature("integer", EcorePackage.Literals.EINT);
            flag = feature("flag", EcorePackage.Literals.EBOOLEAN);

            final Optional<Bound> realLower = Optional.of(new Bound(-5.12, true));
            final Optional<Bound> realUpper = Optional.of(new Bound(5.12, true));
            final Optional<Bound> integerLower = Optional.of(new Bound(1, false));
            final Optional<Bound> integerUpper = Optional.of(new Bound(4, true));
            FeatureBoundaries.annotate(real, new Extracted(realLower, realUpper));
            FeatureBoundaries.annotate(integer, new Extracted(integerLower, integerUpper));
        }

        @Test
        public void tabularValuesAreTheDrawsOfThePopulationStream() throws Exception {
            // when
            final List<TypedEObject> candidates = candidates(42, 20);

            // then
            // the draws of the implementation before models were supported
            final RandomGenerator stream = RandomService.withSeed(42)
                                                        .random("de.evoal.optimisation.core.random-population");
            for(final TypedEObject candidate : candidates) {
                final double ratio = stream.nextDouble();
                final double expectedReal = ratio * 5.12 + (1.0 - ratio) * -5.12;
                final Object actualReal = candidate.eGet(real);
                Assertions.assertEquals(expectedReal, actualReal);

                final int expectedInteger = (int) stream.nextLong(2, 5);
                final Object actualInteger = candidate.eGet(integer);
                Assertions.assertEquals(expectedInteger, actualInteger);

                final boolean expectedFlag = stream.nextBoolean();
                final Object actualFlag = candidate.eGet(flag);
                Assertions.assertEquals(expectedFlag, actualFlag);
            }
        }
    }

    @Nested
    @DisplayName("given an unbounded real and an unbounded integer feature")
    class UnboundedFeatures {
        private EAttribute integer;

        private EAttribute real;

        @BeforeEach
        public void setUp() {
            real = feature("real", EcorePackage.Literals.EDOUBLE);
            integer = feature("integer", EcorePackage.Literals.EINT);
        }

        @Test
        public void theFeaturesUseTheRangeOfTheirType() throws Exception {
            // when
            final TypedEObject candidate = candidates(42, 1).getFirst();

            // then
            final double realValue = (double) candidate.eGet(real);
            final Object integerValue = candidate.eGet(integer);
            final boolean realIsFinite = Double.isFinite(realValue);

            Assertions.assertTrue(realIsFinite);
            Assertions.assertInstanceOf(Integer.class, integerValue);
        }
    }

    @Nested
    @DisplayName("given a real feature")
    class RealFeature {
        private EAttribute real;

        @BeforeEach
        public void setUp() {
            real = feature("real", EcorePackage.Literals.EDOUBLE);
        }

        @Test
        public void theSameSeedGivesTheSameCandidates() throws Exception {
            // when
            final List<Object> first = candidates(7, 5).stream()
                                                       .map(c -> c.eGet(real))
                                                       .toList();
            final List<Object> second = candidates(7, 5).stream()
                                                        .map(c -> c.eGet(real))
                                                        .toList();

            // then
            Assertions.assertEquals(first, second);
        }
    }

    @Nested
    @DisplayName("given a long feature")
    class LongFeature {
        @BeforeEach
        public void setUp() {
            feature("big", EcorePackage.Literals.ELONG);
        }

        @Test
        public void theFeatureIsRejected() {
            // when
            final Executable creation = () -> candidates(42, 1);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }
    }

    @Nested
    @DisplayName("given a search space with structured data of the policy types")
    class ModelSearchSpace {
        private final DynamicEClassProvider dynamicClasses = new DynamicEClassProvider();

        private EClass grow;

        private EReference policy;

        private EClass randomPopulation;

        @Test
        public void aDepthLimitBelowTheMinimalDepthIsRejected() throws Exception {
            // given
            final RandomInitialCandidates provider = population(4);

            // when
            final IllegalArgumentException error =
                    Assertions.assertThrows(IllegalArgumentException.class, provider::create);

            // then
            final String message = error.getMessage();
            final boolean namesTheDepths = message.contains("needs a depth of at least 5, but the 'method' allows 4");
            Assertions.assertTrue(namesTheDepths, message);
        }

        @Test
        public void aMissingMethodIsRejected() throws Exception {
            // given
            final RandomInitialCandidates provider = population(null);

            // when
            final IllegalArgumentException error =
                    Assertions.assertThrows(IllegalArgumentException.class, provider::create);

            // then
            final String message = error.getMessage();
            final boolean namesTheMethod = message.contains("needs a 'method'");
            Assertions.assertTrue(namesTheMethod, message);
        }

        @BeforeEach
        public void createSearchSpace() {
            final DefinitionModule types =
                    LanguageHelper.loadFromClasspath("de/evoal/optimisation/test/models/policy.dl");
            final ClassDefinition policyType = typeOf(types, "policy");
            final EClass policyClass = dynamicClasses.toEClass(policyType);

            policy = EcoreFactory.eINSTANCE.createEReference();
            policy.setName("policy");
            policy.setContainment(true);
            policy.setEType(policyClass);
            eClass.getEStructuralFeatures().add(policy);

            final DefinitionModule core = LanguageHelper.loadFromClasspath("de/evoal/optimisation/core.dl");
            final ClassDefinition growType = typeOf(core, "grow");
            final ClassDefinition randomPopulationType = typeOf(core, "random-population");
            grow = dynamicClasses.toEClass(growType);
            randomPopulation = dynamicClasses.toEClass(randomPopulationType);
        }

        @Test
        public void everyCandidateGetsAModel() throws Exception {
            // when
            final List<TypedEObject> candidates = population(5).create()
                                                               .limit(10)
                                                               .toList();

            // then
            for(final TypedEObject candidate : candidates) {
                final Object value = candidate.eGet(policy);
                final EObject model = Assertions.assertInstanceOf(EObject.class, value);
                final EClass modelClass = model.eClass();
                final String modelClassName = modelClass.getName();
                Assertions.assertEquals("policy", modelClassName);

                // the candidate wraps the object of the search space class, which contains the model
                final EObject container = model.eContainer();
                final EClass containerClass = container.eClass();
                Assertions.assertSame(eClass, containerClass);
            }
        }

        /**
         * @return The population configured with grow and the depth limit, or without method.
         */
        private RandomInitialCandidates population(final Integer maximumDepth) throws Exception {
            final RandomInitialCandidates provider = provider(42, dynamicClasses);

            final EObject configuration = EcoreUtil.create(randomPopulation);
            if(maximumDepth != null) {
                final EObject method = EcoreUtil.create(grow);
                final EStructuralFeature depthFeature = grow.getEStructuralFeature("maximum-depth");
                final EStructuralFeature methodFeature = randomPopulation.getEStructuralFeature("method");
                method.eSet(depthFeature, maximumDepth);
                configuration.eSet(methodFeature, method);
            }
            provider.init(configuration);

            return provider;
        }

        private static ClassDefinition typeOf(final DefinitionModule module, final String name) {
            return module.getTypes()
                         .stream()
                         .filter(type -> name.equals(type.getName()))
                         .findFirst()
                         .orElseThrow();
        }
    }
}
