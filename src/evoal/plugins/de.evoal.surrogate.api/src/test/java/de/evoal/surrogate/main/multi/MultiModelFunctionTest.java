package de.evoal.surrogate.main.multi;

import java.util.List;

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

import lombok.NonNull;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.PredictionInterval;
import de.evoal.surrogate.api.function.PredictiveStandardDeviation;

/**
 * A multi-model predicts every output with its part and passes the standard deviation and the
 *   interval of an output on to its part (#374).
 */
public class MultiModelFunctionTest {
    private static final EPackage PACKAGE = EcoreFactory.eINSTANCE.createEPackage();
    static {
        PACKAGE.setName("test");
        PACKAGE.setNsURI("http://www.evoal.de/test/multi-model");
    }

    private EAttribute x;
    private EAttribute z;
    private EAttribute a;
    private EAttribute b;
    private Space space;
    private Space input;
    private Space output;

    @BeforeEach
    void setUp() {
        final EClass data = EcoreFactory.eINSTANCE.createEClass();
        data.setName("data" + PACKAGE.getEClassifiers().size());
        PACKAGE.getEClassifiers().add(data);
        x = attribute(data, "x");
        z = attribute(data, "z");
        a = attribute(data, "a");
        b = attribute(data, "b");

        space = new Space(data);
        input = space.subSpace(List.of(x, z));
        output = space.subSpace(List.of(a, b));
    }

    private static EAttribute attribute(final EClass type, final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);
        type.getEStructuralFeatures().add(attribute);

        return attribute;
    }

    /**
     * A part that predicts {@code out = factor · in} and gives the standard deviation
     *   {@code factor}.
     */
    private static class Deviating extends ModelFunction implements PredictiveStandardDeviation {
        private final double factor;

        Deviating(final Space input, final Space output, final double factor) {
            super("de.evoal.test.deviating", input, output);
            this.factor = factor;
        }

        @Override
        public void apply(final @NonNull TypedEObject in, final @NonNull TypedEObject out) {
            final double value = in.eGetAsDouble(input.iterator().next());
            for(final EStructuralFeature feature : output) {
                out.eSet(feature, factor * value);
            }
        }

        @Override
        public double standardDeviation(final @NonNull TypedEObject in, final @NonNull EStructuralFeature feature) {
            return factor;
        }

        @Override
        public boolean isThreadSafe() {
            return true;
        }
    }

    /**
     * A part that predicts {@code out = in + 1} with the interval {@code [in, in + 2]}.
     */
    private static class WithInterval extends ModelFunction implements PredictionInterval {
        WithInterval(final Space input, final Space output) {
            super("de.evoal.test.interval", input, output);
        }

        @Override
        public void apply(final @NonNull TypedEObject in, final @NonNull TypedEObject out) {
            out.eSet(output.iterator().next(), in.eGetAsDouble(input.iterator().next()) + 1.0);
        }

        @Override
        public Interval interval(final @NonNull TypedEObject in, final @NonNull EStructuralFeature feature) {
            final double value = in.eGetAsDouble(input.iterator().next());
            return new Interval(value, value + 2.0);
        }

        @Override
        public double coverage(final @NonNull EStructuralFeature feature) {
            return 0.9;
        }
    }

    private TypedEObject point(final double xValue, final double zValue) {
        final TypedEObject point = new TypedEObject(input);
        point.eSet(x, xValue);
        point.eSet(z, zValue);

        return point;
    }

    @Nested
    @DisplayName("given a part with a standard deviation for a and a part with an interval for b")
    class TwoParts {
        private MultiModelFunction model;

        @BeforeEach
        void create() {
            model = new MultiModelFunction(input, output, List.of(
                    new Deviating(space.subSpace(List.of(x)), space.subSpace(List.of(a)), 3.0),
                    new WithInterval(space.subSpace(List.of(z)), space.subSpace(List.of(b)))));
        }

        @Test
        public void everyPartPredictsItsOutputFromItsInput() {
            // given
            final TypedEObject predicted = new TypedEObject(output);

            // when
            model.apply(point(2.0, 5.0), predicted);

            // then
            Assertions.assertEquals(6.0, predicted.eGetAsDouble(a));
            Assertions.assertEquals(6.0, predicted.eGetAsDouble(b));
        }

        @Test
        public void theStandardDeviationComesFromThePartOfTheOutput() {
            Assertions.assertTrue(model.providesStandardDeviation(a));
            Assertions.assertFalse(model.providesStandardDeviation(b));
            Assertions.assertEquals(3.0, model.standardDeviation(point(2.0, 5.0), a));
            Assertions.assertThrows(IllegalStateException.class, () -> model.standardDeviation(point(2.0, 5.0), b));
        }

        @Test
        public void theIntervalComesFromThePartOfTheOutput() {
            Assertions.assertTrue(model.providesInterval(b));
            Assertions.assertFalse(model.providesInterval(a));
            Assertions.assertEquals(new PredictionInterval.Interval(5.0, 7.0), model.interval(point(2.0, 5.0), b));
            Assertions.assertEquals(0.9, model.coverage(b));
            Assertions.assertThrows(IllegalStateException.class, () -> model.interval(point(2.0, 5.0), a));
            Assertions.assertThrows(IllegalStateException.class, () -> model.coverage(a));
        }

        @Test
        public void isThreadSafeOnlyIfAllPartsAre() {
            Assertions.assertFalse(model.isThreadSafe());
            Assertions.assertTrue(new MultiModelFunction(input, output, List.of(new Deviating(input, output, 1.0))).isThreadSafe());
        }

        @Test
        public void hasTheModelNameOfTheMultiModel() {
            Assertions.assertEquals("de.evoal.surrogate.ml.multi-model", model.getModelName());
            Assertions.assertEquals(2, model.getParts().size());
        }
    }

    @Nested
    @DisplayName("given parts that do not cover the outputs exactly once")
    class InvalidParts {
        @Test
        public void anOutputWithoutPartIsRejected() {
            Assertions.assertThrows(IllegalArgumentException.class,
                    () -> new MultiModelFunction(input, output, List.of(new Deviating(input, space.subSpace(List.of(a)), 1.0))));
        }

        @Test
        public void anOutputOfTwoPartsIsRejected() {
            Assertions.assertThrows(IllegalArgumentException.class,
                    () -> new MultiModelFunction(input, output, List.of(new Deviating(input, output, 1.0),
                                                                        new Deviating(input, space.subSpace(List.of(b)), 2.0))));
        }

        @Test
        public void aPartWithAnotherInputIsRejected() {
            Assertions.assertThrows(IllegalArgumentException.class,
                    () -> new MultiModelFunction(space.subSpace(List.of(x)), output, List.of(new Deviating(input, output, 1.0))));
        }
    }
}
