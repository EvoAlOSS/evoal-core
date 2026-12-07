package de.evoal.optimisation.main.fitness;

import java.util.Set;
import java.lang.reflect.Field;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import de.evoal.core.api.random.EvaluationTask;
import de.evoal.core.api.random.RandomService;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;
import de.evoal.optimisation.api.evaluation.EvaluationSource;
import de.evoal.optimisation.api.evaluation.EvaluationSourceProvider;

/**
 * The noisy function around a function that returns the objective {@code y = 10}.
 */
public class NoisyFunctionTest {
    private Space space;

    private EAttribute y;

    private final OptimisationFunction delegate = Mockito.mock(OptimisationFunction.class,
            Mockito.withSettings().extraInterfaces(EvaluationSourceProvider.class));

    private final NoisyFunction function = new NoisyFunction();

    private TypedEObject output;

    @BeforeEach
    public void wrapTheFunction() throws Exception {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.setName("Objectives");
        y = EcoreFactory.eINSTANCE.createEAttribute();
        y.setName("y");
        y.setEType(EcorePackage.Literals.EDOUBLE);
        eClass.getEStructuralFeatures().add(y);
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);
        space = new Space(eClass);

        output = space.newEObject();
        output.eSet(y, 10.0);
        Mockito.when(delegate.evaluate(Mockito.any())).thenReturn(output);

        inject("delegate", delegate);
        inject("randomService", RandomService.withSeed(42));
        inject("standardDeviation", 0.5);
        inject("streamName", "de.evoal.optimisation.core.noisy-function");
    }

    private void inject(final String name, final Object value) throws ReflectiveOperationException {
        final Field field = NoisyFunction.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(function, value);
    }

    /**
     * @return The objective of the evaluation with the index.
     */
    private double evaluateAs(final long index) {
        return new EvaluationTask(0, index).call(() -> (Double) function.evaluate(Mockito.mock(TypedEObject.class)).eGet(y));
    }

    @Test
    public void theNoiseDependsOnlyOnTheEvaluation() {
        // when
        final double first = evaluateAs(3);
        final double again = evaluateAs(3);
        final double other = evaluateAs(4);

        // then
        Assertions.assertEquals(first, again);
        Assertions.assertNotEquals(first, other);
        Assertions.assertNotEquals(10.0, first);
        Assertions.assertEquals(10.0, output.eGet(y), "the result of the wrapped function stays unchanged");
    }

    @Test
    public void multiplicativeNoiseScalesTheObjective() throws Exception {
        // given
        final double additive = evaluateAs(3) - 10.0;
        inject("multiplicative", true);

        // when
        final double multiplicative = evaluateAs(3);

        // then: the same normal sample e gives 10 + e and 10 * (1 + e)
        Assertions.assertEquals(10.0 * (1.0 + additive), multiplicative, 1e-12);
    }

    @Test
    public void theFunctionForwardsTheSourceAndTheThreadSafety() {
        // given
        Mockito.when(((EvaluationSourceProvider) delegate).getEvaluationSources()).thenReturn(Set.of(EvaluationSource.SURROGATE));
        Mockito.when(delegate.isThreadSafe()).thenReturn(true);

        // then
        Assertions.assertEquals(Set.of(EvaluationSource.SURROGATE), function.getEvaluationSources());
        Assertions.assertTrue(function.isThreadSafe());
    }

    @Test
    public void theNoiseNeedsAnEvaluation() {
        Assertions.assertThrows(IllegalStateException.class, () -> function.evaluate(Mockito.mock(TypedEObject.class)));
    }

    @Nested
    @DisplayName("given a function that returns a float objective")
    class FloatObjective {
        private final EAttribute objective = EcoreFactory.eINSTANCE.createEAttribute();

        @BeforeEach
        public void returnAFloatObjective() {
            final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
            eClass.setName("FloatObjectives");
            objective.setName("f");
            objective.setEType(EcorePackage.Literals.EFLOAT);
            eClass.getEStructuralFeatures().add(objective);
            EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);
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
