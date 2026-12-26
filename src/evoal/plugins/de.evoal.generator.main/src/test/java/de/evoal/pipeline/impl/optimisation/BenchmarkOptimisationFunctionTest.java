package de.evoal.pipeline.impl.optimisation;

import java.lang.reflect.Field;
import java.util.List;

import lombok.NonNull;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.pipeline.api.model.CalculatingComponent;
import de.evoal.pipeline.api.model.PipelineComponent;
import de.evoal.pipeline.api.model.PipelineComposite;
import de.evoal.pipeline.impl.components.benchmarks.Rosenbrock;
import de.evoal.pipeline.impl.components.benchmarks.WeightedSphere;

/**
 * The optimisation function {@code 'benchmark-function'} with benchmarks set as {@code init} sets them.
 */
class BenchmarkOptimisationFunctionTest {
    private final Space merged;

    private final Space optimisation;

    private final EAttribute rosenbrock = attribute("rosenbrock");

    private final Space search;

    private final EAttribute sphere = attribute("sphere");

    private final EAttribute x0 = attribute("x0");

    private final EAttribute x1 = attribute("x1");

    BenchmarkOptimisationFunctionTest() {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.setName("Space");
        eClass.getEStructuralFeatures().addAll(List.of(x0, x1, sphere, rosenbrock));
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

        merged = new Space(eClass);
        search = merged.subSpace(List.of(x0, x1));
        optimisation = merged.subSpace(List.of(sphere, rosenbrock));
    }

    private static EAttribute attribute(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);

        return attribute;
    }

    private <T extends CalculatingComponent> T bound(final T benchmark, final EAttribute value) {
        benchmark.setFeatures(merged, search, merged.subSpace(List.of(value)));

        return benchmark;
    }

    private BenchmarkOptimisationFunction function(final PipelineComponent... benchmarks)
            throws ReflectiveOperationException {
        final BenchmarkOptimisationFunction function = new BenchmarkOptimisationFunction();
        set(function, "benchmarkPipeline", new PipelineComposite(List.of(benchmarks)));
        set(function, "mergedSpace", merged);
        set(function, "optimisationSpace", optimisation);
        set(function, "searchSpace", search);

        return function;
    }

    private static void set(final BenchmarkOptimisationFunction function, final String name, final Object value)
            throws ReflectiveOperationException {
        final Field field = BenchmarkOptimisationFunction.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(function, value);
    }

    @Nested
    @DisplayName("given the benchmarks of EvoAl")
    class BenchmarksOfEvoal {
        @Test
        @DisplayName("a candidate gets the objectives that the benchmarks compute from its search data")
        void aCandidateIsEvaluated() throws ReflectiveOperationException {
            // given
            final BenchmarkOptimisationFunction function = function(bound(new WeightedSphere(), sphere),
                                                                    bound(new Rosenbrock(), rosenbrock));
            final TypedEObject candidate = search.newEObject();
            candidate.eSet(x0, 0.0);
            candidate.eSet(x1, 2.0);

            // when
            final TypedEObject result = function.evaluate(candidate);

            // then
            Assertions.assertEquals(8.0, result.eGetAsDouble(sphere), 1e-12);
            Assertions.assertEquals(401.0, result.eGetAsDouble(rosenbrock), 1e-12);
        }

        @Test
        @DisplayName("the function is thread-safe")
        void theFunctionIsThreadSafe() throws ReflectiveOperationException {
            // when
            final BenchmarkOptimisationFunction function = function(bound(new WeightedSphere(), sphere),
                                                                    bound(new Rosenbrock(), rosenbrock));

            // then
            Assertions.assertTrue(function.isThreadSafe());
        }
    }

    @Nested
    @DisplayName("given a benchmark of a plugin that does not say that it is thread-safe")
    class BenchmarkOfAPlugin {
        @Test
        @DisplayName("the function is not thread-safe")
        void theFunctionIsNotThreadSafe() throws ReflectiveOperationException {
            // given
            final CalculatingComponent plugin = new CalculatingComponent() {
                @Override
                public @NonNull TypedEObject apply(final @NonNull TypedEObject object) {
                    return object;
                }
            };

            // when
            final BenchmarkOptimisationFunction function = function(bound(new WeightedSphere(), sphere),
                                                                    bound(plugin, rosenbrock));

            // then
            Assertions.assertFalse(function.isThreadSafe());
        }
    }
}
