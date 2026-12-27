package de.evoal.optimisation.main.fitness;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.MockSettings;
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

    private final EStructuralFeature y0 = space.find("y0").orElseThrow();

    private final EStructuralFeature y1 = space.find("y1").orElseThrow();

    /**
     * @return A function that returns the given outputs and records its call in the order.
     */
    private OptimisationFunction function(final double y0Value, final double y1Value, final List<String> order,
                                          final String name) {
        final OptimisationFunction function = Mockito.mock(OptimisationFunction.class);
        Mockito.when(function.evaluate(Mockito.any())).thenAnswer(invocation -> {
            order.add(name);
            return output(y0Value, y1Value);
        });
        Mockito.when(function.isThreadSafe()).thenReturn(true);
        return function;
    }

    private TypedEObject output(final double y0Value, final double y1Value) {
        final TypedEObject output = space.newEObject();
        output.eSet(y0, y0Value);
        output.eSet(y1, y1Value);
        return output;
    }

    private static Space space(final String... names) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.setName("Optimisation");
        for(final String name : names) {
            final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
            attribute.setName(name);
            attribute.setEType(EcorePackage.Literals.EDOUBLE);
            eClass.getEStructuralFeatures().add(attribute);
        }
        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    private static OptimisationFunction surrogate() {
        final MockSettings settings = Mockito.withSettings()
                                             .extraInterfaces(EvaluationSourceProvider.class);
        final OptimisationFunction function = Mockito.mock(OptimisationFunction.class, settings);
        final Set<EvaluationSource> sources = Set.of(EvaluationSource.SURROGATE);
        Mockito.when(((EvaluationSourceProvider) function).getEvaluationSources()).thenReturn(sources);
        return function;
    }

    @Nested
    @DisplayName("given two parts that write one output each")
    class TwoParts {
        private OptimisationFunction first;

        private MixedFunction function;

        private final List<String> order = new ArrayList<>();

        private OptimisationFunction second;

        @Test
        public void eachPartDeliversOnlyTheOutputsItWrites() {
            // when
            final TypedEObject result = function.evaluate(candidate);

            // then
            final double y0Value = result.eGetAsDouble(y0);
            final double y1Value = result.eGetAsDouble(y1);

            Assertions.assertEquals(1.0, y0Value);
            Assertions.assertEquals(2.0, y1Value);
        }

        @BeforeEach
        public void setUp() {
            first = function(1.0, 100.0, order, "first");
            second = function(50.0, 2.0, order, "second");
            final List<MixedFunction.Part> parts = List.of(new MixedFunction.Part(first, List.of("y0")),
                                                           new MixedFunction.Part(second, List.of("y1")));
            function = new MixedFunction(space, parts);
        }

        @Test
        public void theDelegatesAreTheFunctionsOfThePartsInTheirOrder() {
            // when
            final List<OptimisationFunction> delegates = function.delegates();

            // then
            final List<OptimisationFunction> expected = List.of(first, second);

            Assertions.assertEquals(expected, delegates);
        }

        @Test
        public void theFunctionIsThreadSafeIffAllPartsAre() {
            // given
            final OptimisationFunction threadSafe = function(1.0, 1.0, order, "a");
            final OptimisationFunction notThreadSafe = Mockito.mock(OptimisationFunction.class);
            final List<MixedFunction.Part> parts = List.of(new MixedFunction.Part(threadSafe, List.of("y0")),
                                                           new MixedFunction.Part(notThreadSafe, List.of("y1")));
            final MixedFunction mixed = new MixedFunction(space, parts);

            // when
            final boolean allThreadSafe = function.isThreadSafe();
            final boolean oneNotThreadSafe = mixed.isThreadSafe();

            // then
            Assertions.assertTrue(allThreadSafe);
            Assertions.assertFalse(oneNotThreadSafe);
        }

        @Test
        public void thePartsRunInTheirOrder() {
            // when
            function.evaluate(candidate);

            // then
            final List<String> expected = List.of("first", "second");

            Assertions.assertEquals(expected, order);
        }
    }

    @Nested
    @DisplayName("given parts with sources")
    class Sources {
        private final OptimisationFunction real = Mockito.mock(OptimisationFunction.class);

        @Test
        public void aPartCountedAsNoneAddsNoSource() {
            // given
            final Set<EvaluationSource> none = MixedFunction.toSources("none");
            final OptimisationFunction surrogate = surrogate();
            final List<MixedFunction.Part> parts = List.of(new MixedFunction.Part(real, List.of("y0"), none),
                                                           new MixedFunction.Part(surrogate, List.of("y1")));
            final MixedFunction mixed = new MixedFunction(space, parts);

            // when
            final Set<EvaluationSource> sources = mixed.getEvaluationSources();

            // then
            final Set<EvaluationSource> expected = Set.of(EvaluationSource.SURROGATE);

            Assertions.assertEquals(expected, sources);
        }

        @Test
        public void aPartCountsAsTheSourceItsFunctionReports() {
            // given
            final OptimisationFunction surrogate = surrogate();
            final MixedFunction.Part realPart = new MixedFunction.Part(real, List.of("y0"));
            final MixedFunction.Part surrogatePart = new MixedFunction.Part(surrogate, List.of("y0"));

            // when
            final Set<EvaluationSource> realSources = realPart.sources();
            final Set<EvaluationSource> surrogateSources = surrogatePart.sources();

            // then
            final Set<EvaluationSource> expectedReal = Set.of(EvaluationSource.REAL);
            final Set<EvaluationSource> expectedSurrogate = Set.of(EvaluationSource.SURROGATE);

            Assertions.assertEquals(expectedReal, realSources);
            Assertions.assertEquals(expectedSurrogate, surrogateSources);
        }

        @Test
        public void countedAsOverridesTheReportedSource() {
            // when
            final Set<EvaluationSource> real = MixedFunction.toSources("real");
            final Set<EvaluationSource> surrogate = MixedFunction.toSources("surrogate");
            final Set<EvaluationSource> none = MixedFunction.toSources("none");

            // then
            final Set<EvaluationSource> expectedReal = Set.of(EvaluationSource.REAL);
            final Set<EvaluationSource> expectedSurrogate = Set.of(EvaluationSource.SURROGATE);
            final Set<EvaluationSource> expectedNone = Set.of();

            Assertions.assertEquals(expectedReal, real);
            Assertions.assertEquals(expectedSurrogate, surrogate);
            Assertions.assertEquals(expectedNone, none);
        }

        @Test
        public void theFunctionReportsTheSourcesOfAllParts() {
            // given
            final OptimisationFunction surrogate = surrogate();
            final List<MixedFunction.Part> parts = List.of(new MixedFunction.Part(real, List.of("y0")),
                                                           new MixedFunction.Part(surrogate, List.of("y1")));
            final MixedFunction mixed = new MixedFunction(space, parts);

            // when
            final Set<EvaluationSource> sources = mixed.getEvaluationSources();

            // then
            final Set<EvaluationSource> expected = Set.of(EvaluationSource.REAL, EvaluationSource.SURROGATE);

            Assertions.assertEquals(expected, sources);
        }
    }

    @Nested
    @DisplayName("given parts that do not fit the optimisation space")
    class InvalidParts {
        private final OptimisationFunction real = Mockito.mock(OptimisationFunction.class);

        @Test
        public void aNestedMixedFunctionIsRejected() {
            // given
            final List<MixedFunction.Part> innerParts = List.of(new MixedFunction.Part(real, List.of("y0", "y1")));
            final MixedFunction inner = new MixedFunction(space, innerParts);
            final List<MixedFunction.Part> parts = List.of(new MixedFunction.Part(inner, List.of("y0")),
                                                           new MixedFunction.Part(real, List.of("y1")));

            // when
            final IllegalArgumentException e = rejected(parts);

            // then
            final String message = e.getMessage();
            final boolean namesThePart = message.contains("Part 1 is a 'mixed-function' itself");

            Assertions.assertTrue(namesThePart, message);
        }

        @Test
        public void anOutputWrittenByNoPartIsRejected() {
            // given
            final List<MixedFunction.Part> parts = List.of(new MixedFunction.Part(real, List.of("y0")));

            // when
            final IllegalArgumentException e = rejected(parts);

            // then
            final String message = e.getMessage();
            final boolean namesTheOutput = message.contains("No part writes 'y1'.");

            Assertions.assertTrue(namesTheOutput, message);
        }

        @Test
        public void anOutputWrittenTwiceIsRejected() {
            // given
            final List<MixedFunction.Part> parts = List.of(new MixedFunction.Part(real, List.of("y0", "y1")),
                                                           new MixedFunction.Part(real, List.of("y1")));

            // when
            final IllegalArgumentException e = rejected(parts);

            // then
            final String message = e.getMessage();
            final boolean namesTheParts = message.contains("'y1' is written by part 1 and part 2.");

            Assertions.assertTrue(namesTheParts, message);
        }

        @Test
        public void anUnknownOutputIsRejected() {
            // given
            final List<MixedFunction.Part> parts = List.of(new MixedFunction.Part(real, List.of("y0", "y1", "z")));

            // when
            final IllegalArgumentException e = rejected(parts);

            // then
            final String message = e.getMessage();
            final boolean namesTheOutput = message.contains(
                    "Part 1 writes 'z', which is no output of the optimisation space.");

            Assertions.assertTrue(namesTheOutput, message);
        }

        private IllegalArgumentException rejected(final List<MixedFunction.Part> parts) {
            return Assertions.assertThrows(IllegalArgumentException.class, () -> new MixedFunction(space, parts));
        }
    }
}
