package de.evoal.surrogate.adaption.density;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import de.evoal.core.api.ecore.EObjectPair;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.io.pson.Parameter;

/**
 * The training values that the density estimations read.
 */
public class AbstractDensityEstimationTest {
    private final EAttribute x0 = attribute("x:0");

    private final EAttribute x1 = attribute("x:1");

    private final EAttribute y = attribute("y:0");

    private final Space space = space(x0, x1, y);

    private static EAttribute attribute(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);
        attribute.setUnsettable(true);

        return attribute;
    }

    private EObjectPair row(final double first, final double second, final double output) {
        final TypedEObject row = space.newEObject();
        row.eSet(x0, first);
        row.eSet(x1, second);
        row.eSet(y, output);

        return new EObjectPair(row, row);
    }

    private static Space space(final EAttribute... features) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.getEStructuralFeatures().addAll(List.of(features));
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    @Nested
    @DisplayName("given training rows with two inputs and one output")
    class Rows {
        private final List<EObjectPair> rows = List.of(row(1.0, 10.0, 100.0), row(2.0, 20.0, 200.0),
                                                       row(3.0, 30.0, 300.0));

        @Test
        public void eachInputGetsItsOwnValuesInTheOrderOfTheRows() {
            // when
            final double[] first = AbstractDensityEstimation.valuesOf(rows, EObjectPair::getFirst, x0);
            final double[] second = AbstractDensityEstimation.valuesOf(rows, EObjectPair::getFirst, x1);

            // then
            Assertions.assertArrayEquals(new double[] {1.0, 2.0, 3.0}, first);
            Assertions.assertArrayEquals(new double[] {10.0, 20.0, 30.0}, second);
        }

        @Test
        public void theOutputIsReadFromTheSecondObject() {
            // when
            final double[] values = AbstractDensityEstimation.valuesOf(rows, EObjectPair::getSecond, y);

            // then
            Assertions.assertArrayEquals(new double[] {100.0, 200.0, 300.0}, values);
        }
    }

    @Nested
    @DisplayName("given a Gaussian density estimation")
    class GaussianEstimation {
        @Test
        public void theMinimumAndMaximumOfTheTrainingValuesAreStored() {
            // given
            final double[] values = {2.0, -1.0, 3.0};

            // when
            final GaussianDensityData density = new GaussianDensityEstimation().calculateDensityData(values);

            // then
            final List<Parameter> information = new ArrayList<>();
            density.attachTo(information::add);
            final Map<String, Object> stored = information.stream()
                                                          .collect(Collectors.toMap(Parameter::getName,
                                                                                    Parameter::getValue));
            Assertions.assertEquals(-1.0, stored.get(GaussianDensityData.MINIMUM));
            Assertions.assertEquals(3.0, stored.get(GaussianDensityData.MAXIMUM));
            Assertions.assertEquals(4.0, density.range());
        }
    }

    @Nested
    @DisplayName("given fewer than two training values")
    class TooFewValues {
        @Test
        public void oneValueNamesTheFeatureAndTheEstimation() {
            // given
            final double[] values = {1.0};

            // when
            final Executable check = () -> AbstractDensityEstimation.requireTwoValues(values, "x:0",
                                                                                      "kernel-density-estimation");

            // then
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, check);
            final String message = e.getMessage();

            Assertions.assertTrue(message.contains("'x:0'"), message);
            Assertions.assertTrue(message.contains("'kernel-density-estimation'"), message);
            Assertions.assertTrue(message.contains("there is one"), message);
        }

        @Test
        public void noValueIsAnErrorToo() {
            // given
            final double[] values = {};

            // when
            final Executable check = () -> AbstractDensityEstimation.requireTwoValues(values, "x:0",
                                                                                      "gaussian-density-estimation");

            // then
            Assertions.assertThrows(IllegalStateException.class, check);
        }

        @Test
        public void twoValuesAreEnough() {
            // given
            final double[] values = {1.0, 1.0};

            // when
            final Executable check = () -> AbstractDensityEstimation.requireTwoValues(values, "x:0",
                                                                                      "gaussian-density-estimation");

            // then
            Assertions.assertDoesNotThrow(check);
        }
    }
}
