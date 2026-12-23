package de.evoal.surrogate.smile.svr;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.smile.KernelConfigurations;
import de.evoal.surrogate.smile.api.KernelBasedSVRFunction;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The standardisation of {@link SVRLearner}: a standard deviation of 0 is taken as 1 with a
 *   warning, and the warning about an ε-tube that contains the whole standardised training
 *   output.
 */
public class SVRLearnerTest {
    private final EAttribute x0 = dataAttribute("x:0");
    private final EAttribute x1 = dataAttribute("x:1");
    private final EAttribute y = dataAttribute("y:0");
    private final Space space = space(x0, x1, y);
    private final Space inputs = space.subSpace(Stream.of(x0, x1));
    private final Space outputs = space.subSpace(Stream.of(y));

    private static EAttribute dataAttribute(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);
        attribute.setUnsettable(true);

        return attribute;
    }

    private static Space space(final EAttribute... features) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.getEStructuralFeatures().addAll(List.of(features));
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    private TypedEObject row(final double first, final double second, final double output) {
        final TypedEObject row = space.newEObject();
        row.eSet(x0, first);
        row.eSet(x1, second);
        row.eSet(y, output);

        return row;
    }

    private KernelBasedSVRFunction learn(final List<TypedEObject> rows) {
        final SVRLearner learner = new SVRLearner(0.1, 10.0, 0.001, KernelConfigurations.kernel("gaussian", "σ", 1.0));
        learner.setFeatureSpaces(inputs, outputs);
        rows.forEach(learner::add);
        learner.learn();

        return (KernelBasedSVRFunction) learner.toFunction();
    }

    private double predict(final KernelBasedSVRFunction function, final double first, final double second) {
        final TypedEObject input = space.newEObject();
        input.eSet(x0, first);
        input.eSet(x1, second);
        final TypedEObject output = space.newEObject();
        function.apply(input, output);

        return output.eGetAsDouble(y);
    }

    private static void assertFinite(final double value) {
        Assertions.assertTrue(Double.isFinite(value), "not finite: " + value);
    }

    @Nested
    @DisplayName("given a constant input")
    class ConstantInput {
        /**
         * x:1 is 3 in every row, y:0 = x:0².
         */
        private final KernelBasedSVRFunction function = learn(List.of(
                row(-2.0, 3.0, 4.0), row(-1.0, 3.0, 1.0), row(0.0, 3.0, 0.0), row(1.0, 3.0, 1.0), row(2.0, 3.0, 4.0)));

        @Test
        public void itsStandardDeviationIsTakenAsOne() {
            // when / then
            Assertions.assertArrayEquals(new double[] {Math.sqrt(2.5), 1.0}, function.getSourceSDs(), 1e-12);
        }

        @Test
        public void thePredictionsAreFinite() {
            // when / then
            assertFinite(predict(function, 0.0, 3.0));
            assertFinite(predict(function, 1.5, 3.0));
            assertFinite(predict(function, 1.5, 4.0));
        }

        @Test
        public void theOtherInputStillDecides() {
            // when / then
            Assertions.assertTrue(predict(function, 2.0, 3.0) > predict(function, 0.0, 3.0));
        }

        @Test
        public void aWarningNamesTheFeature() {
            // when
            final String warning = SVRLearner.constantFeatureWarning("x:1", 3.0, 0.0).orElseThrow();

            // then
            Assertions.assertTrue(warning.contains("'x:1'"), warning);
            Assertions.assertTrue(warning.contains("taken as 1"), warning);
        }

        @Test
        public void aVaryingFeatureGivesNoWarning() {
            // when / then
            Assertions.assertTrue(SVRLearner.constantFeatureWarning("x:0", 0.0, Math.sqrt(2.5)).isEmpty());
        }
    }

    @Nested
    @DisplayName("given a single training row")
    class SingleRow {
        private final KernelBasedSVRFunction function = learn(List.of(row(1.0, 2.0, 5.0)));

        @Test
        public void everyStandardDeviationIsTakenAsOne() {
            // when / then
            Assertions.assertArrayEquals(new double[] {1.0, 1.0}, function.getSourceSDs());
            Assertions.assertArrayEquals(new double[] {1.0}, function.getTargetSDs());
        }

        @Test
        public void thePredictionIsTheOutputOfTheRow() {
            // when / then
            Assertions.assertEquals(5.0, predict(function, 1.0, 2.0), 1e-9);
            Assertions.assertEquals(5.0, predict(function, 7.0, -3.0), 1e-9);
        }
    }

    @Nested
    @DisplayName("given a constant output")
    class ConstantOutput {
        private final List<TypedEObject> rows = List.of(row(0.0, 0.0, 7.0), row(1.0, 0.0, 7.0), row(0.0, 1.0, 7.0),
                                                        row(1.0, 1.0, 7.0));

        @Test
        public void thePredictionIsTheConstant() {
            // when
            final KernelBasedSVRFunction function = learn(rows);

            // then
            Assertions.assertEquals(7.0, predict(function, 0.5, 0.5), 1e-9);
            Assertions.assertEquals(7.0, predict(function, 3.0, -2.0), 1e-9);
        }

        @Test
        public void theConstantModelWarningFires() {
            // given: the standardised output is 0 in every row, so its half range is 0 ≤ ε
            final double[] standardised = {0.0, 0.0, 0.0, 0.0};

            // when
            final Optional<String> warning = SVRLearner.constantModelWarning(0.1, standardised, "y:0");

            // then
            Assertions.assertTrue(warning.isPresent());
        }
    }

    @Nested
    @DisplayName("given an ε and a standardised output with range [−1.5, 1.5]")
    class ConstantModelWarning {
        private static final double[] OUTPUT = {-1.5, -0.5, 0.5, 1.5};

        @Test
        public void anEpsilonBelowHalfTheRangeGivesNoWarning() {
            // when / then
            Assertions.assertTrue(SVRLearner.constantModelWarning(1.4, OUTPUT, "y").isEmpty());
        }

        @Test
        public void anEpsilonOfAtLeastHalfTheRangeGivesAWarning() {
            // given
            Assertions.assertTrue(SVRLearner.constantModelWarning(1.5, OUTPUT, "y").isPresent());

            // when / then
            final String warning = SVRLearner.constantModelWarning(2.0, OUTPUT, "y").orElseThrow();
            Assertions.assertTrue(warning.contains("'y'"), warning);
            Assertions.assertTrue(warning.contains("[-1.500, 1.500]"), warning);
            Assertions.assertTrue(warning.contains("constant"), warning);
        }

        @Test
        public void noOutputGivesNoWarning() {
            // when / then
            Assertions.assertTrue(SVRLearner.constantModelWarning(1.0, new double[0], "y").isEmpty());
        }
    }
}
