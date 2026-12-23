package de.evoal.surrogate.smile.svr;

import java.io.File;
import java.lang.reflect.Field;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.pipeline.api.cdi.DefinitionModuleLoader;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.ModelFunctionFactory;
import de.evoal.surrogate.api.io.ModelReader;
import de.evoal.surrogate.api.io.ModelStorage;
import de.evoal.surrogate.api.io.ModelStorageFactory;
import de.evoal.surrogate.api.io.ModelWriter;
import de.evoal.surrogate.api.io.pson.PSONModelStorage;
import de.evoal.surrogate.api.io.pson.Parameter;
import de.evoal.surrogate.main.internal.SurrogateModelTransformer;
import de.evoal.surrogate.main.multi.MultiModelFunction;
import de.evoal.surrogate.main.multi.MultiModelPSONReader;
import de.evoal.surrogate.main.multi.MultiModelPSONWriter;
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
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * An ε-SVR model written to a model file and read again: a loaded model keeps its parameters, so it can be written
 *   again and read once more, and a model file of revision 1 asks to train the model again.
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
        public void theFileStoresTheRevisionTwoWithoutAStandardisation() {
            // when
            final PSONModelStorage storage = writtenInMemory(function);

            // then
            final int revision = storage.getConfiguration()
                                        .orElseThrow()
                                        .formatRevisionOrFirst();
            final Map<String, Object> model = modelOf(storage);
            Assertions.assertEquals(SVRPSONReader.FORMAT_REVISION, revision);
            Assertions.assertEquals(2, revision);
            Assertions.assertEquals(Set.of("parameters", "regression"), model.keySet());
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
     *   ..., 1 without preparation steps (see {@link FrozenModelFiles}).
     */
    @Nested
    @DisplayName("given the frozen ε-SVR of revision 2")
    class FrozenModelFile {
        private final FrozenModelFiles files = new FrozenModelFiles();

        @Test
        public void theReaderReadsItsRevision() {
            // when
            final int revision = new SVRPSONReader().getFormatRevision();

            // then: a raised revision needs a new frozen file
            Assertions.assertEquals(2, revision);
        }

        @ParameterizedTest
        @CsvSource({
            "-0.5, -0.4416948049317587",
            "0.0, 0.04971019495689111",
            "0.25, 0.6351918630287563",
            "0.5, 0.9486487642433876",
            "0.8, 0.6345309821693241",
            "1.0, 0.19083020301675857",
            "1.5, -0.3560247269171107"
        })
        public void itPredictsTheStoredValues(final double xValue, final double expected)
                throws URISyntaxException {
            // given
            final ModelFunction function = files.loadPson(new SVRPSONReader(), "svr-revision-2.pson");

            // when
            final double prediction = files.predict(function, xValue);

            // then
            FrozenModelFiles.assertClose(expected, prediction);
        }
    }

    /**
     * The ε-SVR of the frozen file of revision 1, whose SVR standardised its inputs and its output itself.
     */
    @Nested
    @DisplayName("given an ε-SVR of revision 1")
    class FirstRevision {
        private final FrozenModelFiles files = new FrozenModelFiles();

        @Test
        public void itStopsNamingTheFileAndAskingForTheZScoreNormalisation() throws URISyntaxException {
            // given
            final URI location = FrozenModelFiles.class.getResource("svr-revision-1.pson")
                                                       .toURI();
            final File file = new File(location);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> files.loadPson(new SVRPSONReader(), "svr-revision-1.pson"));

            // then
            Assertions.assertEquals("The model file '" + file.getAbsoluteFile() + "' stores the model type "
                                    + "'de.evoal.surrogate.smile.ml.epsilon-svr' in the format revision 1, but EvoAl "
                                    + "reads it in the revision 2. Train the model again. The SVR of the revision 1 "
                                    + "standardised its inputs and its output itself, but the SVR of EvoAl learns on "
                                    + "the data as the preparation steps leave them, so add a 'z-score-normalisation' "
                                    + "of the inputs and the output to the training.", e.getMessage());
        }
    }

    /**
     * A multi-model whose ε-SVR part names the revision 1: the reader of the multi-model appends the advice of the
     *   reader of the part.
     */
    @Nested
    @DisplayName("given a multi-model with an ε-SVR part of revision 1")
    class PartOfTheFirstRevision {
        private static final String SVR = "de.evoal.surrogate.smile.ml.epsilon-svr";

        @TempDir
        private Path folder;

        /**
         * @return The factory of the storages of the parts, all in memory.
         */
        private static ModelStorageFactory storages() {
            final ModelStorageFactory storages = Mockito.mock(ModelStorageFactory.class);
            Mockito.when(storages.createInMemory(ArgumentMatchers.eq("pson"), ArgumentMatchers.any(),
                                                 ArgumentMatchers.any()))
                   .thenAnswer(invocation -> new PSONModelStorage().setSpaces(invocation.getArgument(1),
                                                                              invocation.getArgument(2))
                                                                   .keepInMemory());

            return storages;
        }

        /**
         * @return The factory of the writer and the reader of the ε-SVR.
         */
        @SuppressWarnings({"rawtypes", "unchecked"})
        private static ModelFunctionFactory functions() {
            final ModelFunctionFactory functions = Mockito.mock(ModelFunctionFactory.class);
            Mockito.when(functions.writableFormats(SVR))
                   .thenReturn(List.of("pson"));
            Mockito.when(functions.writer(ArgumentMatchers.any(), ArgumentMatchers.eq(SVR)))
                   .thenAnswer(invocation -> {
                       final ModelWriter writer = new SVRPSONWriter();
                       writer.setStorage(invocation.getArgument(0));

                       return writer;
                   });
            Mockito.when(functions.reader(ArgumentMatchers.any(), ArgumentMatchers.eq(SVR)))
                   .thenAnswer(invocation -> {
                       final ModelStorage storage = invocation.getArgument(0);
                       final ModelReader reader = new SVRPSONReader();
                       reader.setStorage(storage);
                       reader.setSpace(storage.getInputSpace(), storage.getOutputSpace());

                       return Optional.of(reader);
                   });

            return functions;
        }

        private static void inject(final Object bean, final String name, final Object value)
                throws ReflectiveOperationException {
            final Field field = bean.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(bean, value);
        }

        /**
         * Writes a multi-model with the learned ε-SVR as its part and lets the part name the revision 1.
         */
        private File writeWithPartOfTheFirstRevision() throws Exception {
            final File file = folder.resolve("multi-model.pson").toFile();
            final PSONModelStorage storage = new PSONModelStorage();
            storage.setLocation(file.toURI())
                   .setSpaces(inputs, outputs);

            final MultiModelPSONWriter writer = new MultiModelPSONWriter();
            inject(writer, "functionFactory", functions());
            inject(writer, "storageFactory", storages());
            writer.setStorage(storage);
            writer.store(new MultiModelFunction(inputs, outputs, List.of(learned())));

            final JsonMapper mapper = JsonMapper.builder().build();
            final ObjectNode content = (ObjectNode) mapper.readTree(file);
            final ObjectNode part = (ObjectNode) content.get("state").get(0).get("value").get(0);
            ((ObjectNode) part.get("formatRevision")).put("value", 1);
            mapper.writeValue(file, content);

            return file;
        }

        /**
         * Reads the multi-model of the file, with the loader and the transformer of the prediction pipeline mocked.
         */
        private void read(final File file) throws ReflectiveOperationException {
            final SurrogateModelTransformer transformer = Mockito.mock(SurrogateModelTransformer.class);
            Mockito.when(transformer.setSpace(ArgumentMatchers.any()))
                   .thenReturn(transformer);
            final PSONModelStorage storage = new PSONModelStorage(Mockito.mock(DefinitionModuleLoader.class),
                                                                  transformer);
            storage.setLocation(file.toURI())
                   .setSpaces(inputs, outputs);

            final MultiModelPSONReader reader = new MultiModelPSONReader();
            inject(reader, "functionFactory", functions());
            inject(reader, "storageFactory", storages());
            reader.setSpace(inputs, outputs);
            reader.setStorage(storage);
            reader.load();
        }

        @Test
        public void itStopsNamingTheFileOfTheMultiModelAndAskingForTheZScoreNormalisation() throws Exception {
            // given
            final File file = writeWithPartOfTheFirstRevision();

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, () -> read(file));

            // then
            Assertions.assertEquals("The model file '" + file.getAbsoluteFile() + "' stores the model type '" + SVR
                                    + "' in the format revision 1, but EvoAl reads it in the revision 2. Train the "
                                    + "model again. The SVR of the revision 1 standardised its inputs and its output "
                                    + "itself, but the SVR of EvoAl learns on the data as the preparation steps leave "
                                    + "them, so add a 'z-score-normalisation' of the inputs and the output to the "
                                    + "training.", e.getMessage());
        }
    }

    @Nested
    @DisplayName("given an ε-SVR of a later revision")
    class LaterRevision {
        @Test
        public void itStopsNamingTheRevisionThatEvoAlReadsWithoutAdvice() {
            // given
            final PSONModelStorage storage = writtenInMemory(learned());
            storage.getConfiguration()
                   .orElseThrow()
                   .setFormatRevision(3);

            // when
            final String message = readError(storage);

            // then
            Assertions.assertTrue(message.endsWith("in the format revision 3, but EvoAl reads it in the revision 2. "
                                                   + "Train the model again."), message);
        }
    }
}
