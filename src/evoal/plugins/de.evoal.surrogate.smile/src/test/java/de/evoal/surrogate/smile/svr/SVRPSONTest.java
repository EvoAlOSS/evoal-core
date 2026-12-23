package de.evoal.surrogate.smile.svr;

import java.io.File;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.io.pson.PSONModelStorage;
import de.evoal.surrogate.api.io.pson.Parameter;
import de.evoal.surrogate.smile.FrozenModelFiles;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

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
        final Map<String, Object> kernel = KernelConfigurations.kernel("gaussian", "σ", 0.5);
        final SVRLearner learner = new SVRLearner(0.05, 10.0, 0.001, kernel);
        learner.setFeatureSpaces(inputs, outputs);
        for(int i = 0; i <= 10; ++i) {
            final double value = i / 10.0;
            learner.add(row(value, Math.sin(3.0 * value)));
        }
        learner.learn();

        return (KernelBasedSVRFunction) learner.toFunction();
    }

    /**
     * Writes the model to a model file in memory, which names the file {@code broken.pson} in messages.
     */
    private PSONModelStorage writtenInMemory(final KernelBasedSVRFunction function) {
        final File file = new File("broken.pson");
        final PSONModelStorage storage = new PSONModelStorage().keepInMemory();
        storage.setLocation(file.toURI())
               .setSpaces(inputs, outputs);

        final SVRPSONWriter writer = new SVRPSONWriter();
        writer.setStorage(storage);
        writer.store(function);

        return storage;
    }

    /**
     * @return The state entry {@code model} of the model file.
     */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> modelOf(final PSONModelStorage storage) {
        final Object value = storage.getConfiguration()
                                    .orElseThrow()
                                    .getState()
                                    .stream()
                                    .filter(parameter -> "model".equals(parameter.getName()))
                                    .map(Parameter::getValue)
                                    .findFirst()
                                    .orElseThrow();

        return (Map<String, Object>) value;
    }

    /**
     * @return The message of the error of the reader.
     */
    private String readError(final PSONModelStorage storage) {
        final SVRPSONReader reader = new SVRPSONReader();
        reader.setSpace(inputs, outputs);
        reader.setStorage(storage);

        final IllegalStateException thrown = Assertions.assertThrows(IllegalStateException.class, reader::load);

        return thrown.getMessage();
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

        return (KernelBasedSVRFunction) reader.load();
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
            Assertions.assertEquals(10.0, loaded.getParameters().get(SVRLearner.SOFT_MARGIN_PARAMETER));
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

    @Nested
    @DisplayName("given a broken model file")
    class BrokenModelFile {
        private final PSONModelStorage storage = writtenInMemory(learned());

        @Test
        public void aFileWithoutTheModelNamesTheFileAndTheEntry() {
            // given
            storage.getConfiguration()
                   .orElseThrow()
                   .getState()
                   .removeIf(parameter -> "model".equals(parameter.getName()));

            // when
            final String message = readError(storage);

            // then
            Assertions.assertTrue(message.contains("broken.pson'"), message);
            Assertions.assertTrue(message.contains("'model'"), message);
        }

        @Test
        public void aFileWithoutTheRegressionNamesTheFileAndThePath() {
            // given
            modelOf(storage).remove("regression");

            // when
            final String message = readError(storage);

            // then
            Assertions.assertTrue(message.contains("broken.pson'"), message);
            Assertions.assertTrue(message.contains("'model/regression'"), message);
        }

        @Test
        @SuppressWarnings("unchecked")
        public void anEntryOfTheWrongTypeNamesTheFileAndThePath() {
            // given
            final Map<String, Object> regression = (Map<String, Object>) modelOf(storage).get("regression");
            regression.put("weights", "no weights");

            // when
            final String message = readError(storage);

            // then
            Assertions.assertTrue(message.contains("broken.pson'"), message);
            Assertions.assertTrue(message.contains("'model/regression/weights'"), message);
            Assertions.assertTrue(message.contains("String"), message);
        }
    }

    /**
     * The frozen ε-SVR (ε 0.05, soft margin 10, Gaussian kernel with σ 0.5) learned from y = sin(3x) at x = 0, 0.1,
     *   ..., 1 (see {@link FrozenModelFiles}).
     */
    @Nested
    @DisplayName("given the frozen ε-SVR of revision 1")
    class FrozenModelFile {
        private final FrozenModelFiles files = new FrozenModelFiles();

        @Test
        public void theReaderReadsItsRevision() {
            // when / then: a raised revision needs a new frozen file
            Assertions.assertEquals(1, new SVRPSONReader().getFormatRevision());
        }

        @ParameterizedTest
        @CsvSource({
            "-0.5, 0.4324385587921143",
            "0.0, 0.01722753950178668",
            "0.25, 0.6898105550299845",
            "0.5, 0.9802674471022675",
            "0.8, 0.675077399886278",
            "1.0, 0.1586227153561972",
            "1.5, 0.43376913606259787"
        })
        public void itPredictsTheStoredValues(final double xValue, final double expected)
                throws URISyntaxException {
            // given
            final ModelFunction function = files.loadPson(new SVRPSONReader(), "svr-revision-1.pson");

            // when
            final double prediction = files.predict(function, xValue);

            // then
            FrozenModelFiles.assertClose(expected, prediction);
        }
    }
}
