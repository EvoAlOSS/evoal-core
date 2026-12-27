package de.evoal.optimisation.main.fitness;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.mockito.MockSettings;
import org.mockito.Mockito;

import de.evoal.core.api.random.EvaluationTask;
import de.evoal.core.api.random.RandomService;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;

import de.evoal.optimisation.api.evaluation.EvaluationSource;
import de.evoal.optimisation.api.evaluation.EvaluationSourceProvider;

/**
 * The noisy function ({@link NoisyFunction}) around a function that returns the objective {@code y = 10}.
 */
public class NoisyFunctionTest {
    private OptimisationFunction delegate;

    private final NoisyFunction function = new NoisyFunction();

    private TypedEObject output;

    private Space space;

    private EAttribute y;

    /**
     * @return The objective of the evaluation with the index.
     */
    private double evaluateAs(final long index) {
        final EvaluationTask task = new EvaluationTask(0, index);
        final TypedEObject candidate = Mockito.mock(TypedEObject.class);
        final TypedEObject result = task.call(() -> function.evaluate(candidate));

        return (Double) result.eGet(y);
    }

    private void inject(final String name, final Object value) throws ReflectiveOperationException {
        final Field field = NoisyFunction.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(function, value);
    }

    @BeforeEach
    public void setUp() throws ReflectiveOperationException {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.setName("Objectives");
        y = EcoreFactory.eINSTANCE.createEAttribute();
        y.setName("y");
        y.setEType(EcorePackage.Literals.EDOUBLE);
        eClass.getEStructuralFeatures().add(y);
        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers().add(eClass);
        space = new Space(eClass);

        final MockSettings settings = Mockito.withSettings()
                                             .extraInterfaces(EvaluationSourceProvider.class);
        delegate = Mockito.mock(OptimisationFunction.class, settings);
        output = space.newEObject();
        output.eSet(y, 10.0);
        Mockito.when(delegate.evaluate(Mockito.any())).thenReturn(output);

        final RandomService randomService = RandomService.withSeed(42);
        inject("delegate", delegate);
        inject("randomService", randomService);
        inject("standardDeviation", 0.5);
        inject("streamName", "de.evoal.optimisation.core.noisy-function");
    }

    @Nested
    @DisplayName("given a function that returns the objective y = 10")
    class TenAsObjective {
        @Test
        public void itsOnlyDelegateIsTheWrappedFunction() {
            // when
            final List<OptimisationFunction> delegates = function.delegates();

            // then
            Assertions.assertEquals(List.of(delegate), delegates);
        }

        @Test
        public void multiplicativeNoiseScalesTheObjective() throws ReflectiveOperationException {
            // given
            final double additive = evaluateAs(3) - 10.0;
            inject("multiplicative", true);

            // when
            final double multiplicative = evaluateAs(3);

            // then: the same normal sample e gives 10 + e and 10 * (1 + e)
            Assertions.assertEquals(10.0 * (1.0 + additive), multiplicative, 1e-12);
        }

        @Test
        public void theNoiseDependsOnlyOnTheEvaluation() {
            // when
            final double first = evaluateAs(3);
            final double again = evaluateAs(3);
            final double other = evaluateAs(4);

            // then
            final Object unchanged = output.eGet(y);

            Assertions.assertEquals(first, again);
            Assertions.assertNotEquals(first, other);
            Assertions.assertNotEquals(10.0, first);
            Assertions.assertEquals(10.0, unchanged, "the result of the wrapped function stays unchanged");
        }

        @Test
        public void theNoiseNeedsAnEvaluation() {
            // given
            final TypedEObject candidate = Mockito.mock(TypedEObject.class);

            // when
            final Executable evaluation = () -> function.evaluate(candidate);

            // then
            Assertions.assertThrows(IllegalStateException.class, evaluation);
        }
    }

    @Nested
    @DisplayName("given a thread-safe function that maps with a surrogate")
    class ThreadSafeSurrogate {
        private final Set<EvaluationSource> surrogate = Set.of(EvaluationSource.SURROGATE);

        @BeforeEach
        public void setUp() {
            Mockito.when(((EvaluationSourceProvider) delegate).getEvaluationSources()).thenReturn(surrogate);
            Mockito.when(delegate.isThreadSafe()).thenReturn(true);
        }

        @Test
        public void theFunctionForwardsTheSourceAndTheThreadSafety() {
            // when
            final Set<EvaluationSource> sources = function.getEvaluationSources();
            final boolean threadSafe = function.isThreadSafe();

            // then
            Assertions.assertEquals(surrogate, sources);
            Assertions.assertTrue(threadSafe);
        }
    }

    @Nested
    @DisplayName("given a function that returns a float objective")
    class FloatObjective {
        private final EAttribute objective = EcoreFactory.eINSTANCE.createEAttribute();

        @BeforeEach
        public void setUp() {
            final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
            eClass.setName("FloatObjectives");
            objective.setName("f");
            objective.setEType(EcorePackage.Literals.EFLOAT);
            eClass.getEStructuralFeatures().add(objective);
            final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
            ePackage.getEClassifiers().add(eClass);
            final Space floatSpace = new Space(eClass);

            final TypedEObject floatOutput = floatSpace.newEObject();
            floatOutput.eSet(objective, 10.0f);
            Mockito.when(delegate.evaluate(Mockito.any()))
                   .thenReturn(floatOutput);
        }

        @Test
        public void theNoisyObjectiveKeepsItsType() {
            // given
            final EvaluationTask task = new EvaluationTask(0, 3);
            final TypedEObject candidate = Mockito.mock(TypedEObject.class);

            // when
            final TypedEObject result = task.call(() -> function.evaluate(candidate));

            // then
            final Object value = result.eGet(objective);
            Assertions.assertInstanceOf(Float.class, value);
            Assertions.assertNotEquals(10.0f, value);
        }
    }
}
