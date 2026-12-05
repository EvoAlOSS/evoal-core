package de.evoal.surrogate.simple.identity;

import java.util.List;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.io.FeatureNames;
import de.evoal.surrogate.api.io.pson.PSONModelStorage;

/**
 * The model {@code identity} predicts the i-th output as the i-th input of the learning task.
 */
public class IdentityFunctionTest {
    private final EAttribute a = attribute("a", EcorePackage.Literals.EDOUBLE);
    private final EAttribute b = attribute("b", EcorePackage.Literals.EDOUBLE);
    private final EAttribute p = attribute("p", EcorePackage.Literals.EDOUBLE);
    private final EAttribute q = attribute("q", EcorePackage.Literals.EDOUBLE);
    private final EAttribute n = attribute("n", EcorePackage.Literals.EINT);
    private final Space data = space(a, b, p, q, n);

    /**
     * @return An attribute as {@code EClassProvider} creates it for a data description.
     */
    private static EAttribute attribute(final String name, final EDataType type) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(type);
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

    private Space spaceOf(final EStructuralFeature... features) {
        return data.subSpace(List.of(features));
    }

    /**
     * @return A row as the callers pass it, with the inputs set and the outputs unset.
     */
    private TypedEObject row(final double aValue, final double bValue) {
        final TypedEObject row = data.newEObject();
        row.eSet(a, aValue);
        row.eSet(b, bValue);

        return row;
    }

    @Nested
    @DisplayName("given two inputs and two outputs")
    class TwoFeatures {
        // the outputs are listed q before p, against the order of the data description
        private final IdentityFunction identity = new IdentityFunction(spaceOf(a, b), spaceOf(q, p));

        @Test
        public void theIthOutputIsTheIthInput() {
            // given: one row for input and output, as the prediction step passes it
            final TypedEObject row = row(1.0, 2.0);

            // when
            identity.apply(row, row);

            // then
            Assertions.assertEquals(1.0, row.eGetAsDouble(q));
            Assertions.assertEquals(2.0, row.eGetAsDouble(p));
            Assertions.assertEquals(1.0, row.eGetAsDouble(a));
            Assertions.assertEquals(2.0, row.eGetAsDouble(b));
        }

        @Test
        public void aPredictedZeroIsCopied() {
            // given
            final TypedEObject row = row(0.0, -3.0);

            // when
            identity.apply(row, row);

            // then
            Assertions.assertTrue(row.eIsSet(q));
            Assertions.assertEquals(0.0, row.eGetAsDouble(q));
            Assertions.assertEquals(-3.0, row.eGetAsDouble(p));
        }

        @Test
        public void theIdentityIsThreadSafe() {
            // when / then
            Assertions.assertTrue(identity.isThreadSafe());
        }
    }

    @Nested
    @DisplayName("given inputs and outputs that cannot be mapped")
    class NotMappable {
        @Test
        public void differentNumbersOfFeaturesNameTheFeatures() {
            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> new IdentityFunction(spaceOf(a, b), spaceOf(q)));

            // then
            Assertions.assertTrue(e.getMessage().contains("[a, b]"), e.getMessage());
            Assertions.assertTrue(e.getMessage().contains("[q]"), e.getMessage());
        }

        @Test
        public void differentTypesNameThePair() {
            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> new IdentityFunction(spaceOf(a, b), spaceOf(q, n)));

            // then
            Assertions.assertTrue(e.getMessage().contains("'b'"), e.getMessage());
            Assertions.assertTrue(e.getMessage().contains("'n'"), e.getMessage());
            Assertions.assertTrue(e.getMessage().contains("EInt"), e.getMessage());
        }

        @Test
        public void theLearnerRejectsThemWhenItGetsTheSpaces() {
            // given
            final IdentityFunctionLearner learner = new IdentityFunctionLearner();

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> learner.setFeatureSpaces(spaceOf(a, b), spaceOf(q)));

            // then
            Assertions.assertTrue(e.getMessage().contains("'identity'"), e.getMessage());
        }
    }

    @Nested
    @DisplayName("given a model written and read again")
    class RoundTrip {
        @Test
        public void theMappingIsKept() {
            // given: the learned model is written to a model file in memory
            final IdentityFunctionLearner learner = new IdentityFunctionLearner();
            learner.setFeatureSpaces(spaceOf(a, b), spaceOf(q, p));
            final PSONModelStorage storage = new PSONModelStorage().keepInMemory();
            final IdentityFunctionPSONWriter writer = new IdentityFunctionPSONWriter();
            writer.setStorage(storage);
            writer.store(learner.toFunction());

            // when: it is loaded with the spaces in the order of the model file
            final FeatureNames names = storage.readFeatureNames().orElseThrow();
            final Space input = data.subSpace(names.inputs()
                                                   .stream()
                                                   .map(name -> data.find(name).orElseThrow())
                                                   .toList());
            final Space output = data.subSpace(names.outputs()
                                                    .stream()
                                                    .map(name -> data.find(name).orElseThrow())
                                                    .toList());
            storage.setSpaces(input, output);
            final IdentityFunctionPSONReader reader = new IdentityFunctionPSONReader();
            reader.setSpace(input, output);
            reader.setStorage(storage);
            final ModelFunction restored = reader.load();
            final TypedEObject row = row(1.0, 2.0);
            restored.apply(row, row);

            // then
            Assertions.assertEquals(1.0, row.eGetAsDouble(q));
            Assertions.assertEquals(2.0, row.eGetAsDouble(p));
        }
    }
}
