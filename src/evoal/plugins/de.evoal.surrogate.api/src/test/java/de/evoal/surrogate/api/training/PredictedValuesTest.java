package de.evoal.surrogate.api.training;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import lombok.NonNull;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.ecore.EObjectPair;
import de.evoal.core.api.ecore.stream.EObjectPairStreamSupplier;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.ModelFunctionData;
import de.evoal.surrogate.api.function.PredictionInterval;

/**
 * The goodness of fit predicts every row of the data with the model and, for a model with a prediction interval,
 *   gives the model the prepared inputs. An input that is not a finite number stops it with an error that names the
 *   model, the input and the value instead of a measure of NaN.
 */
public class PredictedValuesTest {
    private static final String MODEL = "de.evoal.test.ml.bounded";

    private final EAttribute x = attribute("x:0");

    private final EAttribute y = attribute("y:0");

    private final Space space = space(x, y);

    /**
     * @return An attribute as {@code EClassProvider} creates it for a data description.
     */
    private static EAttribute attribute(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);
        attribute.setUnsettable(true);

        return attribute;
    }

    private static Space space(final EAttribute... attributes) {
        final EClass type = EcoreFactory.eINSTANCE.createEClass();
        type.setName("data");
        type.getEStructuralFeatures().addAll(List.of(attributes));
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(type);

        return new Space(type);
    }

    /**
     * A model that predicts y = 2x with the interval [x, 3x].
     */
    private final class Bounded extends ModelFunction implements PredictionInterval {
        private Bounded() {
            super(MODEL, space.subSpace(List.of(x)), space.subSpace(List.of(y)));
        }

        @Override
        public void apply(final @NonNull TypedEObject input, final @NonNull TypedEObject output) {
            output.eSet(y, 2.0 * input.eGetAsDouble(x));
        }

        @Override
        public Interval interval(final @NonNull TypedEObject input, final @NonNull EStructuralFeature output) {
            final double value = input.eGetAsDouble(x);

            return new Interval(value, 3.0 * value);
        }

        @Override
        public double coverage(final @NonNull EStructuralFeature output) {
            return 0.9;
        }
    }

    private TypedEObject point(final double xValue, final double yValue) {
        final TypedEObject point = new TypedEObject(space);
        point.eSet(x, xValue);
        point.eSet(y, yValue);

        return point;
    }

    /**
     * @return The rows as pairs of input and expected output.
     */
    private static EObjectPairStreamSupplier data(final TypedEObject... points) {
        final List<TypedEObject> rows = List.of(points);

        return () -> rows.stream()
                         .map(point -> new EObjectPair(point, point));
    }

    @Nested
    @DisplayName("given a row whose input is not a finite number")
    class NonFiniteInput {
        @Test
        public void theGoodnessOfFitStopsNamingTheModelTheInputAndTheValue() {
            // given
            final ModelFunctionData function = new ModelFunctionData(new Bounded(), Optional.empty(), Optional.empty());
            final EObjectPairStreamSupplier data = data(point(1.0, 2.0), point(Double.NaN, 4.0));

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> PredictedValues.collect(function, data));

            // then
            Assertions.assertEquals("The input 'x:0' of the model '" + MODEL + "' is NaN, but the model needs a finite "
                                    + "number. This may be a result of the data preparation.", e.getMessage());
        }
    }

    @Nested
    @DisplayName("given rows with finite inputs")
    class FiniteInputs {
        @Test
        public void theValuesAndTheBoundsAreCollected() {
            // given
            final ModelFunctionData function = new ModelFunctionData(new Bounded(), Optional.empty(), Optional.empty());
            final EObjectPairStreamSupplier data = data(point(1.0, 2.0), point(2.0, 3.5));

            // when
            final Map<EStructuralFeature, PredictedValues> values = PredictedValues.collect(function, data);

            // then
            final PredictedValues ofY = values.get(y);
            Assertions.assertArrayEquals(new double[] {2.0, 3.5}, ofY.actual());
            Assertions.assertArrayEquals(new double[] {2.0, 4.0}, ofY.predicted());
            Assertions.assertArrayEquals(new double[] {1.0, 2.0}, ofY.bounds().orElseThrow().lower());
            Assertions.assertArrayEquals(new double[] {3.0, 6.0}, ofY.bounds().orElseThrow().upper());
        }
    }
}
