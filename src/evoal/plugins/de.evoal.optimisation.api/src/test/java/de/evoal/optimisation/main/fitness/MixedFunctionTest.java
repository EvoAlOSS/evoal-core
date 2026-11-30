package de.evoal.optimisation.main.fitness;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;
import de.evoal.optimisation.api.evaluation.EvaluationSource;
import de.evoal.optimisation.api.evaluation.EvaluationSourceProvider;

/**
 * The 'mixed-function' ({@link MixedFunction}) on an optimisation space with the outputs
 *   {@code y0} and {@code y1}.
 */
public class MixedFunctionTest {
    private final Space space = space("y0", "y1");

    private final TypedEObject candidate = space.newEObject();

    private static Space space(final String... names) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.setName("Optimisation");
        for(final String name : names) {
            final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
            attribute.setName(name);
            attribute.setEType(EcorePackage.Literals.EDOUBLE);
            eClass.getEStructuralFeatures().add(attribute);
        }
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    private TypedEObject output(final double y0, final double y1) {
        final TypedEObject output = space.newEObject();
        output.eSet(space.find("y0").orElseThrow(), y0);
        output.eSet(space.find("y1").orElseThrow(), y1);
        return output;
    }

    /**
     * @return A function that returns the given outputs and records its call in the order.
     */
    private OptimisationFunction function(final double y0, final double y1, final List<String> order, final String name) {
        final OptimisationFunction function = Mockito.mock(OptimisationFunction.class);
        Mockito.when(function.evaluate(Mockito.any())).thenAnswer(invocation -> {
            order.add(name);
            return output(y0, y1);
        });
        Mockito.when(function.isThreadSafe()).thenReturn(true);
        return function;
    }

    private static OptimisationFunction surrogate() {
        final OptimisationFunction function = Mockito.mock(OptimisationFunction.class,
                Mockito.withSettings().extraInterfaces(EvaluationSourceProvider.class));
        Mockito.when(((EvaluationSourceProvider) function).getEvaluationSources()).thenReturn(Set.of(EvaluationSource.SURROGATE));
        return function;
    }

    @Nested
    @DisplayName("given two parts that write one output each")
    class TwoParts {
        private final List<String> order = new ArrayList<>();

        private final MixedFunction function = new MixedFunction(space, List.of(
                new MixedFunction.Part(function(1.0, 100.0, order, "first"), List.of("y0")),
                new MixedFunction.Part(function(50.0, 2.0, order, "second"), List.of("y1"))));

        @Test
        public void eachPartDeliversOnlyTheOutputsItWrites() {
            final TypedEObject result = function.evaluate(candidate);

            Assertions.assertEquals(1.0, result.eGetAsDouble(space.find("y0").orElseThrow()));
            Assertions.assertEquals(2.0, result.eGetAsDouble(space.find("y1").orElseThrow()));
        }

        @Test
        public void thePartsRunInTheirOrder() {
            function.evaluate(candidate);

            Assertions.assertEquals(List.of("first", "second"), order);
        }

        @Test
        public void theFunctionIsThreadSafeIffAllPartsAre() {
            Assertions.assertTrue(function.isThreadSafe());

            final OptimisationFunction notThreadSafe = Mockito.mock(OptimisationFunction.class);
            final MixedFunction mixed = new MixedFunction(space, List.of(
                    new MixedFunction.Part(function(1.0, 1.0, order, "a"), List.of("y0")),
                    new MixedFunction.Part(notThreadSafe, List.of("y1"))));

            Assertions.assertFalse(mixed.isThreadSafe());
        }
    }

    @Nested
    @DisplayName("given parts with sources")
    class Sources {
        private final OptimisationFunction real = Mockito.mock(OptimisationFunction.class);

        @Test
        public void aPartCountsAsTheSourceItsFunctionReports() {
            Assertions.assertEquals(Set.of(EvaluationSource.REAL), new MixedFunction.Part(real, List.of("y0")).sources());
            Assertions.assertEquals(Set.of(EvaluationSource.SURROGATE), new MixedFunction.Part(surrogate(), List.of("y0")).sources());
        }

        @Test
        public void theFunctionReportsTheSourcesOfAllParts() {
            final MixedFunction mixed = new MixedFunction(space, List.of(new MixedFunction.Part(real, List.of("y0")),
                                                                         new MixedFunction.Part(surrogate(), List.of("y1"))));

            Assertions.assertEquals(Set.of(EvaluationSource.REAL, EvaluationSource.SURROGATE), mixed.getEvaluationSources());
        }

        @Test
        public void aPartCountedAsNoneAddsNoSource() {
            final MixedFunction mixed = new MixedFunction(space, List.of(
                    new MixedFunction.Part(real, List.of("y0"), MixedFunction.toSources("none")),
                    new MixedFunction.Part(surrogate(), List.of("y1"))));

            Assertions.assertEquals(Set.of(EvaluationSource.SURROGATE), mixed.getEvaluationSources());
        }

        @Test
        public void countedAsOverridesTheReportedSource() {
            Assertions.assertEquals(Set.of(EvaluationSource.REAL), MixedFunction.toSources("real"));
            Assertions.assertEquals(Set.of(EvaluationSource.SURROGATE), MixedFunction.toSources("surrogate"));
            Assertions.assertEquals(Set.of(), MixedFunction.toSources("none"));
        }
    }

    @Nested
    @DisplayName("given parts that do not fit the optimisation space")
    class InvalidParts {
        private final OptimisationFunction real = Mockito.mock(OptimisationFunction.class);

        private IllegalArgumentException rejected(final List<MixedFunction.Part> parts) {
            return Assertions.assertThrows(IllegalArgumentException.class, () -> new MixedFunction(space, parts));
        }

        @Test
        public void anOutputWrittenTwiceIsRejected() {
            final IllegalArgumentException e = rejected(List.of(new MixedFunction.Part(real, List.of("y0", "y1")),
                                                                new MixedFunction.Part(real, List.of("y1"))));

            Assertions.assertTrue(e.getMessage().contains("'y1' is written by part 1 and part 2."), e.getMessage());
        }

        @Test
        public void anOutputWrittenByNoPartIsRejected() {
            final IllegalArgumentException e = rejected(List.of(new MixedFunction.Part(real, List.of("y0"))));

            Assertions.assertTrue(e.getMessage().contains("No part writes 'y1'."), e.getMessage());
        }

        @Test
        public void anUnknownOutputIsRejected() {
            final IllegalArgumentException e = rejected(List.of(new MixedFunction.Part(real, List.of("y0", "y1", "z"))));

            Assertions.assertTrue(e.getMessage().contains("Part 1 writes 'z', which is no output of the optimisation space."),
                                  e.getMessage());
        }

        @Test
        public void aNestedMixedFunctionIsRejected() {
            final MixedFunction inner = new MixedFunction(space, List.of(new MixedFunction.Part(real, List.of("y0", "y1"))));

            final IllegalArgumentException e = rejected(List.of(new MixedFunction.Part(inner, List.of("y0")),
                                                                new MixedFunction.Part(real, List.of("y1"))));

            Assertions.assertTrue(e.getMessage().contains("Part 1 is a 'mixed-function' itself"), e.getMessage());
        }
    }
}
