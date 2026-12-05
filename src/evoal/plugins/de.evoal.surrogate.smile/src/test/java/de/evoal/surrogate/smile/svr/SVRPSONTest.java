package de.evoal.surrogate.smile.svr;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.io.pson.PSONModelStorage;
import de.evoal.surrogate.smile.KernelConfigurations;
import de.evoal.surrogate.smile.KernelFactory;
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
 * An ε-SVR model written to a model file and read again: a loaded model keeps its parameters,
 *   so it can be written again and read once more.
 */
public class SVRPSONTest {
    private final EAttribute x = dataAttribute("x:0");
    private final EAttribute y = dataAttribute("y:0");
    private final Space space = space(x, y);
    private final Space inputs = space.subSpace(Stream.of(x));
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

    private TypedEObject row(final double xValue, final double yValue) {
        final TypedEObject row = space.newEObject();
        row.eSet(x, xValue);
        row.eSet(y, yValue);

        return row;
    }

    private KernelBasedSVRFunction learned() {
        final SVRLerner learner = new SVRLerner(0.05, 10.0, 0.001, KernelConfigurations.kernel("gaussian", "σ", 0.5));
        learner.setFeatureSpaces(inputs, outputs);
        for(int i = 0; i <= 10; ++i) {
            final double value = i / 10.0;
            learner.add(row(value, Math.sin(3.0 * value)));
        }
        learner.learn();

        return (KernelBasedSVRFunction) learner.toFunction();
    }

    /**
     * Writes the model to a model file in memory and reads it again.
     */
    private KernelBasedSVRFunction writeAndRead(final KernelBasedSVRFunction function) {
        final PSONModelStorage storage = new PSONModelStorage().keepInMemory();
        storage.setSpaces(inputs, outputs);

        final SVRPSONWriter writer = new SVRPSONWriter();
        writer.setStorage(storage);
        writer.store(function);

        final SVRPSONReader reader = new SVRPSONReader();
        reader.setSpace(inputs, outputs);
        reader.setStorage(storage);

        return reader.load();
    }

    private double predict(final KernelBasedSVRFunction function, final double xValue) {
        final TypedEObject input = space.newEObject();
        input.eSet(x, xValue);
        final TypedEObject output = space.newEObject();
        function.apply(input, output);

        return output.eGetAsDouble(y);
    }

    @Nested
    @DisplayName("given a learned model written and read again")
    class Loaded {
        private final KernelBasedSVRFunction function = learned();
        private final KernelBasedSVRFunction loaded = writeAndRead(function);

        @Test
        public void itKeepsTheParameters() {
            // when / then
            Assertions.assertEquals(function.getParameters(), loaded.getParameters());
            Assertions.assertEquals(10.0, loaded.getParameters().get(KernelFactory.MLL_SOFT_MARGIN_PARAMETER));
        }

        @Test
        public void itKeepsTheSoftMargin() {
            // when / then
            Assertions.assertEquals(10.0, loaded.getSoftMargin());
        }

        @Test
        public void itPredictsTheSame() {
            // when / then
            for(int i = 0; i <= 20; ++i) {
                Assertions.assertEquals(predict(function, i / 20.0), predict(loaded, i / 20.0));
            }
        }
    }

    @Nested
    @DisplayName("given a loaded model written and read once more")
    class LoadedTwice {
        private final KernelBasedSVRFunction function = learned();
        private final KernelBasedSVRFunction loadedTwice = writeAndRead(writeAndRead(function));

        @Test
        public void itKeepsTheKernel() {
            // when
            @SuppressWarnings("unchecked")
            final Map<String, Object> kernel = (Map<String, Object>) loadedTwice.getParameters()
                                                                                .get(KernelFactory.KERNEL_PARAMETER);

            // then
            Assertions.assertEquals(KernelConfigurations.kernel("gaussian", "σ", 0.5), kernel);
            final Class<?> trained = function.getRegression().kernel().getClass();
            final Class<?> loaded = loadedTwice.getRegression().kernel().getClass();
            Assertions.assertEquals(trained, loaded);
        }

        @Test
        public void itPredictsTheSame() {
            // when / then
            for(int i = 0; i <= 20; ++i) {
                Assertions.assertEquals(predict(function, i / 20.0), predict(loadedTwice, i / 20.0));
            }
        }
    }
}
