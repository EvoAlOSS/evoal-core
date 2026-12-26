package de.evoal.pipeline.impl.components.benchmarks;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

/**
 * The Forrester function at points with known values.
 */
class ForresterTest {
    private final List<EStructuralFeature> xs = new ArrayList<>();

    private final List<EStructuralFeature> ys = new ArrayList<>();

    private static EAttribute attribute(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);

        return attribute;
    }

    private Forrester createBenchmark(final Space space) {
        final Forrester forrester = new Forrester();
        forrester.setFeatures(space, space.subSpace(xs), space.subSpace(ys));

        return forrester;
    }

    private double evaluate(final double x) {
        final Space space = space(1, 1);
        final TypedEObject point = new TypedEObject(space);
        point.eSet(xs.getFirst(), x);
        final Forrester forrester = createBenchmark(space);

        return forrester.apply(point)
                        .eGetAsDouble(ys.getFirst());
    }

    private Space space(final int variables, final int values) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.setName("Space");
        xs.clear();
        ys.clear();
        for(int i = 0; i < variables; ++i) {
            final EAttribute x = attribute("x:" + i);
            xs.add(x);
            eClass.getEStructuralFeatures().add(x);
        }
        for(int i = 0; i < values; ++i) {
            final EAttribute y = attribute("y:" + i);
            ys.add(y);
            eClass.getEStructuralFeatures().add(y);
        }
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    @Nested
    @DisplayName("given one variable and one value")
    class OneVariableAndOneValue {
        @Test
        @DisplayName("the benchmark starts")
        void theBenchmarkStarts() {
            // given
            final Forrester forrester = createBenchmark(space(1, 1));

            // when, then
            Assertions.assertDoesNotThrow(() -> forrester.init(OneValueRows.configuration("forrester")));
        }

        @Test
        @DisplayName("at the borders: f(0) = 4 sin(-4), f(1) = 16 sin(8)")
        void theBordersHaveTheirKnownValues() {
            // when
            final double atZero = evaluate(0.0);
            final double atOne = evaluate(1.0);

            // then
            Assertions.assertEquals(4.0 * Math.sin(-4.0), atZero, 1e-12);
            Assertions.assertEquals(16.0 * Math.sin(8.0), atOne, 1e-12);
            Assertions.assertEquals(3.02720998, atZero, 1e-8);
            Assertions.assertEquals(15.82973195, atOne, 1e-8);
        }

        @Test
        @DisplayName("the squared factor vanishes at x = 1/3")
        void theSquaredFactorVanishesAtOneThird() {
            // when
            final double value = evaluate(1.0 / 3.0);

            // then
            Assertions.assertEquals(0.0, value, 1e-15);
        }

        @Test
        @DisplayName("the global minimum f(0.757249) = -6.02074")
        void theGlobalMinimumHasItsKnownValue() {
            // when
            final double minimum = evaluate(0.757249);
            final double left = evaluate(0.757249 - 1e-3);
            final double right = evaluate(0.757249 + 1e-3);

            // then
            Assertions.assertEquals(-6.02074, minimum, 1e-5);
            Assertions.assertTrue(left > minimum);
            Assertions.assertTrue(right > minimum);
        }
    }

    @Nested
    @DisplayName("given a step built in Java with two variables, which evoal-lang reports before the run")
    class GivenAStepBuiltInJava {
        @Test
        @DisplayName("the benchmark is rejected at its start")
        void theBenchmarkIsRejectedAtItsStart() {
            // given
            final Forrester forrester = createBenchmark(space(2, 1));

            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                    () -> forrester.init(OneValueRows.configuration("forrester")));

            // then
            Assertions.assertEquals("'forrester' reads 1 data and writes 1 data, but it reads 2 and writes 1.",
                                    e.getMessage());
        }
    }
}
