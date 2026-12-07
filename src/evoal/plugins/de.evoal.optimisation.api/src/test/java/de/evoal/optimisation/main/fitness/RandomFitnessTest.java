package de.evoal.optimisation.main.fitness;

import java.lang.reflect.Field;
import java.util.Optional;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import de.evoal.core.api.ecore.info.BoundaryExtractor.Bound;
import de.evoal.core.api.ecore.info.BoundaryExtractor.Extracted;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.random.EvaluationTask;
import de.evoal.core.api.random.RandomService;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

/**
 * The random fitness ({@link RandomFitness}): values within the boundaries of each feature or the
 *   range of its type, drawn from the index of the evaluation.
 */
public class RandomFitnessTest {
    /**
     * Creates an attribute with the given name and type in the class.
     */
    private static EAttribute attribute(final EClass eClass, final String name, final EClassifier type) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(type);
        eClass.getEStructuralFeatures().add(attribute);

        return attribute;
    }

    /**
     * Evaluates the function as the evaluation with the given index.
     */
    private static TypedEObject evaluate(final RandomFitness fitness, final long index) {
        final EvaluationTask task = new EvaluationTask(0, index);

        return task.call(() -> fitness.evaluate(null));
    }

    /**
     * Creates and initialises a random fitness over the space, with seed 42 and without boundaries
     *   of its own.
     */
    private static RandomFitness fitnessOver(final Space space) throws ReflectiveOperationException {
        final RandomFitness fitness = new RandomFitness();
        final RandomService randomService = RandomService.withSeed(42);
        final EObject configuration = EcoreFactory.eINSTANCE.createEObject();

        inject(fitness, "optimisationSpace", space);
        inject(fitness, "boundaries", new FeatureBoundaries());
        inject(fitness, "randomService", randomService);
        fitness.init(configuration);

        return fitness;
    }

    /**
     * Sets the injected field of the function.
     */
    private static void inject(final RandomFitness fitness, final String name, final Object value)
            throws ReflectiveOperationException {
        final Field field = RandomFitness.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(fitness, value);
    }

    /**
     * Creates a class in a package of its own.
     */
    private static EClass newClass() {
        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.setName("test");
        ePackage.setNsPrefix("tst");
        ePackage.setNsURI("urn:test");

        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        ePackage.getEClassifiers().add(eClass);

        return eClass;
    }

    @Nested
    @DisplayName("given an integer feature in [-10, 10) and a real feature in [0, 1)")
    class BoundedFeatures {
        private EAttribute integerFeature;

        private EAttribute realFeature;

        private Space space;

        private RandomFitness testee;

        @Test
        public void allFeaturesGetValuesWithinTheirBoundaries() {
            // when
            final TypedEObject result = evaluate(testee, 0);

            // then
            Assertions.assertNotNull(result);

            final Object integerValue = result.eGet(integerFeature);
            final Object realValue = result.eGet(realFeature);

            Assertions.assertInstanceOf(Integer.class, integerValue);
            final int integer = (int) integerValue;
            final boolean integerWithinBoundaries = integer >= -10 && integer < 10;
            Assertions.assertTrue(integerWithinBoundaries);

            Assertions.assertInstanceOf(Double.class, realValue);
            final double real = (double) realValue;
            final boolean realWithinBoundaries = real >= 0.0 && real < 1.0;
            Assertions.assertTrue(realWithinBoundaries);
        }

        @Test
        public void differentEvaluationsGetDifferentValues() {
            // when
            final TypedEObject first = evaluate(testee, 0);
            final TypedEObject second = evaluate(testee, 1);

            // then
            boolean areDifferent = false;
            for(final EStructuralFeature feature : space) {
                final Object firstValue = first.eGet(feature);
                final Object secondValue = second.eGet(feature);

                if(!firstValue.equals(secondValue)) {
                    areDifferent = true;
                    break;
                }
            }

            Assertions.assertTrue(areDifferent, "Random values should differ between evaluations.");
        }

        @Test
        public void evaluatingOutsideAnEvaluationFails() {
            // when
            final Executable evaluation = () -> testee.evaluate(null);

            // then
            Assertions.assertThrows(IllegalStateException.class, evaluation);
        }

        @BeforeEach
        public void setUp() throws ReflectiveOperationException {
            final EClass eClass = newClass();
            final EClassifier integerType = EcorePackage.eINSTANCE.getEInt();
            final EClassifier realType = EcorePackage.eINSTANCE.getEDouble();
            integerFeature = attribute(eClass, "feature1", integerType);
            realFeature = attribute(eClass, "feature2", realType);

            final Optional<Bound> integerLower = Optional.of(new Bound(-10, true));
            final Optional<Bound> integerUpper = Optional.of(new Bound(10, false));
            final Optional<Bound> realLower = Optional.of(new Bound(0.0, true));
            final Optional<Bound> realUpper = Optional.of(new Bound(1.0, false));
            FeatureBoundaries.annotate(integerFeature, new Extracted(integerLower, integerUpper));
            FeatureBoundaries.annotate(realFeature, new Extracted(realLower, realUpper));

            space = new Space(eClass);
            testee = fitnessOver(space);
        }

        @Test
        public void theValuesDependOnlyOnTheIndexOfTheEvaluation() {
            // given
            final TypedEObject expected = evaluate(testee, 5);

            // when
            // other evaluations before it do not change the values of evaluation 5
            evaluate(testee, 0);
            evaluate(testee, 7);
            final TypedEObject again = evaluate(testee, 5);

            // then
            for(final EStructuralFeature feature : space) {
                final Object expectedValue = expected.eGet(feature);
                final Object actualValue = again.eGet(feature);

                Assertions.assertEquals(expectedValue, actualValue);
            }
        }
    }

    @Nested
    @DisplayName("given unbounded features of the types double, long and boolean")
    class UnboundedFeatures {
        private EAttribute flag;

        private EAttribute integer;

        private EAttribute real;

        private RandomFitness testee;

        @BeforeEach
        public void setUp() throws ReflectiveOperationException {
            final EClass eClass = newClass();
            final EClassifier realType = EcorePackage.eINSTANCE.getEDouble();
            final EClassifier integerType = EcorePackage.eINSTANCE.getELong();
            final EClassifier flagType = EcorePackage.eINSTANCE.getEBoolean();
            real = attribute(eClass, "real", realType);
            integer = attribute(eClass, "integer", integerType);
            flag = attribute(eClass, "flag", flagType);

            final Space space = new Space(eClass);
            testee = fitnessOver(space);
        }

        @Test
        public void theFeaturesUseTheRangeOfTheirType() {
            // when
            final TypedEObject result = evaluate(testee, 0);

            // then
            final double realValue = (double) result.eGet(real);
            final Object integerValue = result.eGet(integer);
            final Object flagValue = result.eGet(flag);
            final boolean realIsFinite = Double.isFinite(realValue);

            Assertions.assertTrue(realIsFinite);
            Assertions.assertInstanceOf(Long.class, integerValue);
            Assertions.assertInstanceOf(Boolean.class, flagValue);
        }
    }
}
