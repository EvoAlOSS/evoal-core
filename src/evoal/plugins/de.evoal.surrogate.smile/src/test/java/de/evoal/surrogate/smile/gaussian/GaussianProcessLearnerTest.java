package de.evoal.surrogate.smile.gaussian;

import java.util.List;
import java.util.stream.Stream;

import de.evoal.models.core.ecore.Space;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The check of {@link GaussianProcessLearner} that a Gaussian process with a Hellinger kernel is
 *   trained on non-negative inputs only.
 */
public class GaussianProcessLearnerTest {
    private final GaussianProcessLearner learner = new GaussianProcessLearner();

    GaussianProcessLearnerTest() {
        final EAttribute x0 = attribute("x:0");
        final EAttribute x1 = attribute("x:1");
        final EAttribute y = attribute("y:0");
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.getEStructuralFeatures().addAll(List.of(x0, x1, y));
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);
        final Space space = new Space(eClass);

        learner.setFeatureSpaces(space.subSpace(Stream.of(x0, x1)), space.subSpace(Stream.of(y)));
    }

    private static EAttribute attribute(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);

        return attribute;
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
        }
    }
}
