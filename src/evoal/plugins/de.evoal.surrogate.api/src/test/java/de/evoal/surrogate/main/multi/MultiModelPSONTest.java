package de.evoal.surrogate.main.multi;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import lombok.NonNull;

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
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.pipeline.api.cdi.DefinitionModuleLoader;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.ModelFunctionFactory;
import de.evoal.surrogate.api.io.ModelReader;
import de.evoal.surrogate.api.io.ModelStorage;
import de.evoal.surrogate.api.io.ModelStorageFactory;
import de.evoal.surrogate.api.io.ModelWriter;
import de.evoal.surrogate.api.io.pson.AbstractPSONReader;
import de.evoal.surrogate.api.io.pson.AbstractPSONWriter;
import de.evoal.surrogate.api.io.pson.PSONModelStorage;
import de.evoal.surrogate.api.io.pson.Parameter;
import de.evoal.surrogate.api.io.pson.SurrogateConfiguration;
import de.evoal.surrogate.main.internal.SurrogateModelTransformer;

/**
 * A multi-model file names the format revision of each PSON part, which the reader of the multi-model checks before
 *   the state of the file is deserialised.
 */
public class MultiModelPSONTest {
    private static final String PART = "de.evoal.test.ml.constant";

    private final EAttribute x = attribute("x:0");

    private final EAttribute y = attribute("y:0");

    private final Space space = space(x, y);

    private final Space input = space.subSpace(List.of(x));

    private final Space output = space.subSpace(List.of(y));

    @TempDir
    private Path folder;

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
     * A part that predicts a constant, stored as the entry {@code value}.
     */
    private final class Constant extends ModelFunction {
        private final double value;

        Constant(final double value) {
            super(PART, MultiModelPSONTest.this.input, MultiModelPSONTest.this.output);
            this.value = value;
        }

        @Override
        public void apply(final @NonNull TypedEObject in, final @NonNull TypedEObject out) {
            out.eSet(y, value);
        }
    }

    /**
     * The format revision of a writer that writes none.
     */
    private static final int NO_REVISION = 0;

    /**
     * Writes {@link Constant} in the given format revision, or without revision for {@link #NO_REVISION}.
     */
    private static final class ConstantWriter extends AbstractPSONWriter {
        private final int revision;

        ConstantWriter(final int revision) {
            this.revision = revision;
        }

        @Override
        public int getFormatRevision() {
            return revision;
        }

        @Override
        protected void toConfiguration(final @NonNull ModelFunction function,
                                       final @NonNull SurrogateConfiguration configuration) {
            final double value = ((Constant) function).value;
            configuration.getState().add(Parameter.from("value", value));
            if(revision == NO_REVISION) {
                configuration.setFormatRevision(null);
            }
        }
    }

    /**
     * Reads {@link Constant} in the given format revision.
     */
    private final class ConstantReader extends AbstractPSONReader<Constant, PSONModelStorage> {
        private final int revision;

        ConstantReader(final int revision) {
            this.revision = revision;
        }

        @Override
        public int getFormatRevision() {
            return revision;
        }

        @Override
        protected @NonNull Constant read(final int revision) {
            final double value = readStateEntry(storage, "value", Double.class);

            return new Constant(value);
        }
    }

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
     * @return The factory of the writer and the reader of the part, in the given revisions.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private ModelFunctionFactory functions(final int writtenRevision, final int readRevision) {
        final ModelFunctionFactory functions = Mockito.mock(ModelFunctionFactory.class);
        Mockito.when(functions.writableFormats(PART))
               .thenReturn(List.of("pson"));
        Mockito.when(functions.writer(ArgumentMatchers.any(), ArgumentMatchers.eq(PART)))
               .thenAnswer(invocation -> {
                   final ModelWriter writer = new ConstantWriter(writtenRevision);
                   writer.setStorage(invocation.getArgument(0));

                   return writer;
               });
        Mockito.when(functions.reader(ArgumentMatchers.any(), ArgumentMatchers.eq(PART)))
               .thenAnswer(invocation -> {
                   final ModelStorage storage = invocation.getArgument(0);
                   final ModelReader reader = new ConstantReader(readRevision);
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
     * Writes a multi-model with one part of the given revision to a file.
     */
    private File write(final int partRevision) throws ReflectiveOperationException {
        final File file = folder.resolve("multi-model.pson").toFile();
        final PSONModelStorage storage = new PSONModelStorage();
        storage.setLocation(file.toURI())
               .setSpaces(input, output);

        final MultiModelPSONWriter writer = new MultiModelPSONWriter();
        inject(writer, "functionFactory", functions(partRevision, partRevision));
        inject(writer, "storageFactory", storages());
        writer.setStorage(storage);
        writer.store(new MultiModelFunction(input, output, List.of(new Constant(7.0))));

        return file;
    }

    /**
     * @return The storage of the file, with the loader and the transformer of the pipeline mocked.
     */
    private PSONModelStorage storageOf(final File file) {
        final SurrogateModelTransformer transformer = Mockito.mock(SurrogateModelTransformer.class);
        Mockito.when(transformer.setSpace(ArgumentMatchers.any()))
               .thenReturn(transformer);
        final DefinitionModuleLoader loader = Mockito.mock(DefinitionModuleLoader.class);
        final PSONModelStorage storage = new PSONModelStorage(loader, transformer);
        storage.setLocation(file.toURI())
               .setSpaces(input, output);

        return storage;
    }

    /**
     * Replaces a part of the content of a file.
     */
    private static void replace(final File file, final String original, final String replacement)
            throws IOException {
        final String content = Files.readString(file.toPath());
        final String changed = content.replace(original, replacement);
        Assertions.assertNotEquals(content, changed);
        Files.writeString(file.toPath(), changed);
    }

    /**
     * Reads the multi-model of a file with a reader of the part of the given revision.
     */
    private MultiModelFunction read(final File file, final int partRevision) throws ReflectiveOperationException {
        final PSONModelStorage storage = storageOf(file);

        return read(storage, partRevision);
    }

    /**
     * Reads the multi-model of a storage with a reader of the part of the given revision.
     */
    private MultiModelFunction read(final PSONModelStorage storage, final int partRevision)
            throws ReflectiveOperationException {
        final MultiModelPSONReader reader = new MultiModelPSONReader();
        inject(reader, "functionFactory", functions(partRevision, partRevision));
        inject(reader, "storageFactory", storages());
        reader.setSpace(input, output);
        reader.setStorage(storage);

        return (MultiModelFunction) reader.load();
    }

    @Nested
    @DisplayName("given a multi-model with a part of a raised revision")
    class RaisedRevisionOfAPart {
        @Test
        public void theFileNamesTheRevisionOfTheMultiModelAndOfThePart() throws Exception {
            // when
            final File file = write(2);

            // then
            final JsonNode content = JsonMapper.builder().build().readTree(file);
            final JsonNode part = content.get("state")
                                         .get(0)
                                         .get("value")
                                         .get(0);
            Assertions.assertEquals(1, content.get("formatRevision").asInt());
            Assertions.assertEquals(PART, part.get("model").get("value").asString());
            Assertions.assertEquals(2, part.get("formatRevision").get("value").asInt());
        }

        @Test
        public void theReaderOfTheRevisionReadsThePart() throws Exception {
            // given
            final File file = write(2);

            // when
            final MultiModelFunction model = read(file, 2);

            // then
            final TypedEObject row = space.newEObject();
            row.eSet(x, 1.0);
            model.apply(row, row);
            Assertions.assertEquals(7.0, row.eGetAsDouble(y));
        }

        @Test
        public void aReaderOfAnotherRevisionStopsNamingTheFileOfTheMultiModel() throws Exception {
            // given
            final File file = write(2);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> read(file, 3));

            // then
            Assertions.assertEquals("The model file '" + file.getAbsoluteFile() + "' stores the model type '" + PART
                                    + "' in the format revision 2, but EvoAl reads it in the revision 3. Train the "
                                    + "model again.", e.getMessage());
        }
    }

    @Nested
    @DisplayName("given a multi-model file whose part names no revision")
    class PartWithoutRevision {
        @Test
        public void thePartHasTheFirstRevision() throws Exception {
            // given: the part of a file written before the revisions
            final File file = write(1);
            final String content = Files.readString(file.toPath());
            final String withoutRevision = content.replace("\"formatRevision\":{\"type\":\"integer\",\"value\":1},",
                                                           "");
            Assertions.assertNotEquals(content, withoutRevision);
            Files.writeString(file.toPath(), withoutRevision);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> read(file, 2));

            // then
            Assertions.assertTrue(e.getMessage().contains("in the format revision 1, but EvoAl reads it in the "
                                                          + "revision 2."), e.getMessage());
        }
    }

    @Nested
    @DisplayName("given a multi-model file with a part of another revision whose state cannot be read")
    class PartWithUnreadableState {
        @Test
        public void theReaderStopsOnTheRevisionOfThePartWithoutReadingTheState() throws Exception {
            // given: a state entry of an unknown type, which the deserialiser of the state would reject
            final File file = write(2);
            replace(file, "{\"type\":\"double\",\"value\":7.0}", "{\"type\":\"no-such-type\"}");
            final PSONModelStorage storage = storageOf(file);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> read(storage, 3));

            // then
            Assertions.assertEquals("The model file '" + file.getAbsoluteFile() + "' stores the model type '" + PART
                                    + "' in the format revision 2, but EvoAl reads it in the revision 3. Train the "
                                    + "model again.", e.getMessage());
            Assertions.assertTrue(storage.getConfiguration().isEmpty());
        }
    }

    /**
     * A format revision that is no integer, in the file and in a loaded file, whose parts are deserialised.
     */
    @Nested
    @DisplayName("given a multi-model file whose part has a format revision that is no integer")
    class PartWithRevisionThatIsNoInteger {
        private static final String REVISION = "\"formatRevision\":{\"type\":\"integer\",\"value\":2}";

        private File file(final String revision) throws ReflectiveOperationException, IOException {
            final File file = write(2);
            replace(file, REVISION, "\"formatRevision\":" + revision);

            return file;
        }

        private String expected(final File file) {
            return "Failed to read the format revision of the part 1 ('" + PART + "') of the multi-model in the "
                   + "model file '" + file.getAbsoluteFile() + "'.";
        }

        @ParameterizedTest
        @ValueSource(strings = {"{\"type\":\"double\",\"value\":2.0}", "{\"type\":\"string\",\"value\":\"2\"}"})
        public void theFileStopsNamingTheFileAndThePart(final String revision) throws Exception {
            // given
            final File file = file(revision);
            final PSONModelStorage storage = storageOf(file);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> read(storage, 2));

            // then
            Assertions.assertEquals(expected(file), e.getMessage());
            Assertions.assertTrue(e.getCause().getMessage().contains("is no integer"), e.getCause().getMessage());
            Assertions.assertTrue(storage.getConfiguration().isEmpty());
        }

        @ParameterizedTest
        @ValueSource(strings = {"{\"type\":\"double\",\"value\":2.0}", "{\"type\":\"string\",\"value\":\"2\"}"})
        public void theLoadedFileStopsNamingTheFileAndThePart(final String revision) throws Exception {
            // given
            final File file = file(revision);
            final PSONModelStorage storage = storageOf(file);
            storage.load();

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> read(storage, 2));

            // then
            Assertions.assertEquals(expected(file), e.getMessage());
            Assertions.assertTrue(e.getCause().getMessage().contains("is no integer"), e.getCause().getMessage());
        }
    }

    @Nested
    @DisplayName("given a part whose writer writes no revision")
    class PartWriterWithoutRevision {
        @Test
        public void theMultiModelIsNotStored() {
            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> write(NO_REVISION));

            // then
            Assertions.assertEquals("The writer of the model type '" + PART + "' wrote no format revision, so its "
                                    + "part of a multi-model cannot be stored.", e.getMessage());
        }
    }
}
