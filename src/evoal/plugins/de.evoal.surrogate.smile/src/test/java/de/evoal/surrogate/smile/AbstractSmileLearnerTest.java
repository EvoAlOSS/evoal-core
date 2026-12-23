package de.evoal.surrogate.smile;

import java.util.List;
import java.util.stream.Stream;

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
import de.evoal.surrogate.api.function.ModelFunction;

/**
 * The training rows of {@link AbstractSmileLearner}, its check of the features and its check of the inputs of a
 *   Hellinger kernel.
 */
public class AbstractSmileLearnerTest {
    private final EAttribute x0 = attribute("x:0");
    private final EAttribute x1 = attribute("x:1");
    private final EAttribute y0 = attribute("y:0");
    private final EAttribute y1 = attribute("y:1");
    private final Space space = space(x0, x1, y0, y1);
    private final Learner learner = new Learner();

    AbstractSmileLearnerTest() {
        final Space inputs = space.subSpace(Stream.of(x0, x1));
        final Space outputs = space.subSpace(Stream.of(y0));
        learner.setFeatureSpaces(inputs, outputs);
    }

    private static EAttribute attribute(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);

        return attribute;
    }

    private TypedEObject row(final double first, final double second, final double output) {
        final TypedEObject row = space.newEObject();
        row.eSet(x0, first);
        row.eSet(x1, second);
        row.eSet(y0, output);

        return row;
    }

    private static Space space(final EAttribute... features) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.getEStructuralFeatures().addAll(List.of(features));
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    /**
     * A learner that only collects its rows.
     */
    private static final class Learner extends AbstractSmileLearner {
        Learner() {
            super("the test model");
        }

        @Override
        public void learn() {
        }

        @Override
        public @NonNull ModelFunction toFunction() {
            throw new UnsupportedOperationException();
        }
    }

    @Nested
    @DisplayName("given two training rows")
    class TwoRows {
        private final TypedEObject first = row(1.0, 2.0, 3.0);
        private final TypedEObject second = row(4.0, 5.0, 6.0);

        TwoRows() {
            learner.add(first);
            learner.add(second);
        }

        @Test
        public void theInputsAreAMatrixInTheOrderOfTheRowsAndTheFeatures() {
            // when
            final double[][] inputs = learner.toInputMatrix();

            // then
            Assertions.assertArrayEquals(new double[][] {{1.0, 2.0}, {4.0, 5.0}}, inputs);
        }

        @Test
        public void theOutputIsAVectorInTheOrderOfTheRows() {
            // when
            final double[] output = learner.toOutputVector();

            // then
            Assertions.assertArrayEquals(new double[] {3.0, 6.0}, output);
            Assertions.assertEquals(2, learner.getNumberOfRows());
        }

        @Test
        public void aRowChangedAfterAddDoesNotChangeTheTrainingData() {
            // given
            first.eSet(x0, 10.0);
            second.eSet(y0, 60.0);

            // when
            final double[][] inputs = learner.toInputMatrix();
            final double[] output = learner.toOutputVector();

            // then
            Assertions.assertArrayEquals(new double[] {1.0, 2.0}, inputs[0]);
            Assertions.assertArrayEquals(new double[] {3.0, 6.0}, output);
        }
    }

    @Nested
    @DisplayName("given the features of the model")
    class Features {
        @Test
        public void oneOutputAndTwoInputsPass() {
            // when / then
            Assertions.assertDoesNotThrow(learner::requireFeatures);
        }

        @Test
        public void twoOutputsAreRejectedNamingTheModel() {
            // given
            final Space inputs = space.subSpace(Stream.of(x0));
            final Space outputs = space.subSpace(Stream.of(y0, y1));
            learner.setFeatureSpaces(inputs, outputs);

            // when
            final IllegalArgumentException thrown = Assertions.assertThrows(IllegalArgumentException.class,
                                                                            learner::requireFeatures);

            // then
            Assertions.assertTrue(thrown.getMessage().startsWith("The test model predicts exactly one output"),
                                  thrown.getMessage());
            Assertions.assertTrue(thrown.getMessage().contains("y:1"), thrown.getMessage());
        }

        @Test
        public void noInputIsRejectedNamingTheModel() {
            // given
            final Space inputs = space.subSpace(Stream.of());
            final Space outputs = space.subSpace(Stream.of(y0));
            learner.setFeatureSpaces(inputs, outputs);

            // when
            final IllegalArgumentException thrown = Assertions.assertThrows(IllegalArgumentException.class,
                                                                            learner::requireFeatures);

            // then
            Assertions.assertTrue(thrown.getMessage().contains("the test model"), thrown.getMessage());
        }
    }

    @Nested
    @DisplayName("given prepared training inputs for a Hellinger kernel")
    class HellingerInputs {
        @Test
        public void nonNegativeInputsPass() {
            // given
            final double[][] inputs = {{0.0, 1.0}, {2.0, 0.5}};

            // when / then
            Assertions.assertDoesNotThrow(() -> learner.requireNonNegativeInputs(inputs));
        }

        @Test
        public void aNegativeInputStopsTheTrainingNamingTheFeatureAndTheRow() {
            // given
            final double[][] inputs = {{0.0, 1.0}, {2.0, -0.5}};

            // when
            final IllegalArgumentException thrown = Assertions.assertThrows(
                    IllegalArgumentException.class, () -> learner.requireNonNegativeInputs(inputs));

            // then
            Assertions.assertTrue(thrown.getMessage().contains("'x:1'"), thrown.getMessage());
            Assertions.assertTrue(thrown.getMessage().contains("training row 2"), thrown.getMessage());
            Assertions.assertTrue(thrown.getMessage().contains("of the test model"), thrown.getMessage());
        }
    }
}
