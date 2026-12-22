package de.evoal.surrogate.api.io.pson;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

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

import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.pipeline.api.cdi.DefinitionModuleLoader;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.main.internal.SurrogateModelTransformer;

/**
 * How a reader checks the format revision of a model file and reads the entries of the state of a model.
 */
public class AbstractPSONReaderTest {
    private static final Parameter DEGREE = new Parameter("degree", 2);

    private static SurrogateConfiguration configuration() {
        final SurrogateConfiguration configuration = new SurrogateConfiguration();
        configuration.setState(List.of(DEGREE));

        return configuration;
    }

    @Nested
    @DisplayName("given a model file with the entry 'degree'")
    class ModelFile {
        private final File file = new File("/models/model.pson");
        private final PSONModelStorage storage = Mockito.mock(PSONModelStorage.class);

        ModelFile() {
            final Optional<SurrogateConfiguration> configuration = Optional.of(configuration());
            Mockito.when(storage.getConfiguration()).thenReturn(configuration);
            Mockito.when(storage.getFile()).thenReturn(Optional.of(file));
        }

        @Test
        public void theFileIsLoadedAndTheEntryIsRead() {
            // when
            final int degree = AbstractPSONReader.readStateEntry(storage, "degree", Integer.class);

            // then
            Assertions.assertEquals(2, degree);
            Mockito.verify(storage).load();
        }

        @Test
        public void aMissingEntryIsNamedWithTheFile() {
            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> AbstractPSONReader.readStateEntry(storage, "slope", Double.class));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The model file '" + file + "' has no entry 'slope' in its state. Train the model "
                                    + "again.", message);
        }

        @Test
        public void anEntryOfAnotherTypeIsNamedWithTheFile() {
            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> AbstractPSONReader.readStateEntry(storage, "degree", double[].class));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The entry 'degree' in the state of the model file '" + file + "' has the type "
                                    + "Integer, but needs double[]. Train the model again.", message);
        }
    }

    @Nested
    @DisplayName("given a model in memory")
    class ModelInMemory {
        @Test
        public void aMissingEntryIsNamed() {
            // given
            final PSONModelStorage storage = new PSONModelStorage().keepInMemory();
            storage.store(configuration());

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> AbstractPSONReader.readStateEntry(storage, "slope", Double.class));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The model in memory has no entry 'slope' in its state. Train the model again.",
                                    message);
        }
    }

    /**
     * Every PSON model file names the format revision of the state of its model type next to its name. A file
     *   without it has the first revision, and a reader stops on a revision that it does not read, before it reads
     *   the state.
     */
    @Nested
    @DisplayName("given model files that name a format revision")
    class FormatRevisions {
        private static final String MODEL = "de.evoal.test.ml.constant";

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
         * A model that predicts a constant, stored as the entry {@code value}.
         */
        private final class Constant extends ModelFunction {
            private final double value;

            Constant(final double value) {
                super(MODEL, FormatRevisions.this.input, FormatRevisions.this.output);
                this.value = value;
            }

            @Override
            public void apply(final @NonNull TypedEObject in, final @NonNull TypedEObject out) {
                out.eSet(y, value);
            }
        }

        /**
         * Writes {@link Constant} in the given format revision.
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
            }
        }

        /**
         * Reads {@link Constant} in the given format revision and, if stated, also in an older one. It records the
         *   revision that it got.
         */
        private final class ConstantReader extends AbstractPSONReader<Constant, PSONModelStorage> {
            private final int revision;

            private final int oldestRevision;

            private int readRevision;

            ConstantReader(final int revision, final int oldestRevision) {
                this.revision = revision;
                this.oldestRevision = oldestRevision;
            }

            @Override
            public int getFormatRevision() {
                return revision;
            }

            @Override
            protected @NonNull Constant read(final int revision) {
                readRevision = revision;
                final double value = readStateEntry(storage, "value", Double.class);

                return new Constant(value);
            }

            @Override
            public SortedSet<Integer> getReadableFormatRevisions() {
                return IntStream.rangeClosed(oldestRevision, revision)
                                .boxed()
                                .collect(Collectors.toCollection(TreeSet::new));
            }
        }

        /**
         * Writes a model of the given revision to a file.
         */
        private File write(final int revision) {
            final File file = folder.resolve("model.pson").toFile();
            final PSONModelStorage storage = new PSONModelStorage();
            storage.setLocation(file.toURI())
                   .setSpaces(input, output);

            final ConstantWriter writer = new ConstantWriter(revision);
            writer.setStorage(storage);
            writer.store(new Constant(7.0));

            return file;
        }

        /**
         * @return The storage of the file, loaded as in a run, with the loader and the transformer of the pipeline
         *   mocked.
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

        private ConstantReader reader(final PSONModelStorage storage, final int revision, final int oldestRevision) {
            final ConstantReader reader = new ConstantReader(revision, oldestRevision);
            reader.setSpace(input, output);
            reader.setStorage(storage);

            return reader;
        }

        private double predict(final ModelFunction function) {
            final TypedEObject row = space.newEObject();
            row.eSet(x, 1.0);
            function.apply(row, row);

            return row.eGetAsDouble(y);
        }

        @Nested
        @DisplayName("given a model type that did not raise its revision")
        class FirstRevision {
            @Test
            public void theFileNamesTheFirstRevision() throws IOException {
                // when
                final File file = write(SurrogateConfiguration.FIRST_FORMAT_REVISION);

                // then
                final JsonNode content = JsonMapper.builder().build().readTree(file);
                Assertions.assertEquals(MODEL, content.get("name").asString());
                Assertions.assertEquals(1, content.get("formatRevision").asInt());
            }

            @Test
            public void aWriterAndAReaderHaveTheFirstRevision() {
                // given
                final AbstractPSONWriter writer = new AbstractPSONWriter() {
                    @Override
                    protected void toConfiguration(final @NonNull ModelFunction function,
                                                   final @NonNull SurrogateConfiguration configuration) {
                    }
                };
                final AbstractPSONReader<Constant, PSONModelStorage> reader = new AbstractPSONReader<>() {
                    @Override
                    protected @NonNull Constant read(final int revision) {
                        return new Constant(0.0);
                    }
                };

                // when / then
                Assertions.assertEquals(1, writer.getFormatRevision());
                Assertions.assertEquals(1, reader.getFormatRevision());
            }
        }

        @Nested
        @DisplayName("given a model file that names no revision")
        class WithoutRevision {
            private File fileWithoutRevision() throws IOException {
                final File file = write(1);
                final String content = Files.readString(file.toPath());
                final String withoutRevision = content.replace("\"formatRevision\":1,", "");
                Assertions.assertNotEquals(content, withoutRevision);
                Files.writeString(file.toPath(), withoutRevision);

                return file;
            }

            @Test
            public void itIsReadAsTheFirstRevision() throws IOException {
                // given
                final PSONModelStorage storage = storageOf(fileWithoutRevision());
                final ConstantReader reader = reader(storage, 1, 1);

                // when
                final Constant model = reader.load();

                // then
                Assertions.assertNull(storage.getConfiguration().orElseThrow().getFormatRevision());
                Assertions.assertEquals(1, reader.readRevision);
                Assertions.assertEquals(7.0, predict(model));
            }

            @Test
            public void aReaderOfALaterRevisionStopsNamingTheFileTheModelTypeAndBothRevisions() throws IOException {
                // given
                final File file = fileWithoutRevision();
                final ConstantReader reader = reader(storageOf(file), 2, 2);

                // when
                final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, reader::load);

                // then
                Assertions.assertEquals("The model file '" + file.getAbsoluteFile() + "' stores the model type '"
                                        + MODEL + "' in the format revision 1, but EvoAl reads it in the revision 2. "
                                        + "Train the model again.", e.getMessage());
            }
        }

        @Nested
        @DisplayName("given a model file of a raised revision")
        class RaisedRevision {
            @Test
            public void theFileNamesTheRevision() throws IOException {
                // when
                final File file = write(3);

                // then
                final JsonNode content = JsonMapper.builder().build().readTree(file);
                Assertions.assertEquals(3, content.get("formatRevision").asInt());
            }

            @Test
            public void theReaderOfTheRevisionGetsItAndReadsTheModel() {
                // given
                final ConstantReader reader = reader(storageOf(write(3)), 3, 3);

                // when
                final Constant model = reader.load();

                // then
                Assertions.assertEquals(3, reader.readRevision);
                Assertions.assertEquals(7.0, predict(model));
            }

            @Test
            public void aReaderOfOlderRevisionsStopsNamingThem() {
                // given
                final File file = write(3);
                final ConstantReader reader = reader(storageOf(file), 2, 1);

                // when
                final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, reader::load);

                // then
                Assertions.assertEquals("The model file '" + file.getAbsoluteFile() + "' stores the model type '"
                                        + MODEL + "' in the format revision 3, but EvoAl reads it in the revisions 1 "
                                        + "and 2. Train the model again.", e.getMessage());
            }

            @Test
            public void aReaderThatStillReadsAnOlderRevisionGetsIt() {
                // given
                final ConstantReader reader = reader(storageOf(write(2)), 3, 2);

                // when
                reader.load();

                // then
                Assertions.assertEquals(2, reader.readRevision);
            }
        }

        @Nested
        @DisplayName("given a model file of an old revision whose state the reader cannot read")
        class UnreadableState {
            /**
             * @return A file of the revision 1 whose state has an entry of an unknown type, which the deserialiser of
             *   the state would reject.
             */
            private File fileWithUnreadableState() throws IOException {
                final File file = write(1);
                final String content = Files.readString(file.toPath());
                final String unreadable = content.replace("{\"type\":\"double\",\"value\":7.0}",
                                                          "{\"type\":\"no-such-type\"}");
                Assertions.assertNotEquals(content, unreadable);
                Files.writeString(file.toPath(), unreadable);

                return file;
            }

            @Test
            public void theReaderStopsOnTheRevisionWithoutReadingTheState() throws IOException {
                // given
                final File file = fileWithUnreadableState();
                final PSONModelStorage storage = storageOf(file);
                final ConstantReader reader = reader(storage, 2, 2);

                // when
                final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, reader::load);

                // then
                Assertions.assertEquals("The model file '" + file.getAbsoluteFile() + "' stores the model type '"
                                        + MODEL + "' in the format revision 1, but EvoAl reads it in the revision 2. "
                                        + "Train the model again.", e.getMessage());
                Assertions.assertTrue(storage.getConfiguration().isEmpty());
            }

            @Test
            public void theModelTypeIsReadWithoutTheState() throws IOException {
                // given
                final PSONModelStorage storage = storageOf(fileWithUnreadableState());

                // when
                final String model = storage.getModelName();

                // then
                Assertions.assertEquals(MODEL, model);
                Assertions.assertTrue(storage.getConfiguration().isEmpty());
            }
        }

        @Nested
        @DisplayName("given a reader of several revisions")
        class SeveralRevisions {
            @Test
            public void anotherRevisionStopsNamingAllRevisionsThatTheReaderReads() {
                // given
                final File file = write(1);
                final ConstantReader reader = reader(storageOf(file), 4, 2);

                // when
                final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, reader::load);

                // then
                Assertions.assertEquals("The model file '" + file.getAbsoluteFile() + "' stores the model type '"
                                        + MODEL + "' in the format revision 1, but EvoAl reads it in the revisions 2, "
                                        + "3 and 4. Train the model again.", e.getMessage());
            }
        }

        @Nested
        @DisplayName("given a model file whose model type or format revision cannot be read")
        class UnreadableRevision {
            /**
             * @return A file of the revision 1 with a part of its model information replaced.
             */
            private File fileWith(final String original, final String replacement) throws IOException {
                final File file = write(1);
                final String content = Files.readString(file.toPath());
                final String changed = content.replace(original, replacement);
                Assertions.assertNotEquals(content, changed);
                Files.writeString(file.toPath(), changed);

                return file;
            }

            @Test
            public void aRevisionThatIsAStringStopsNamingTheFile() throws IOException {
                // given
                final File file = fileWith("\"formatRevision\":1", "\"formatRevision\":\"2\"");
                final PSONModelStorage storage = storageOf(file);
                final ConstantReader reader = reader(storage, 2, 2);

                // when
                final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, reader::load);

                // then
                Assertions.assertEquals("Failed to read the format revision of the model file '"
                                        + file.getAbsoluteFile() + "'.", e.getMessage());
                Assertions.assertEquals("The 'formatRevision' of the model information is no integer: \"2\".",
                                        e.getCause().getMessage());
                Assertions.assertTrue(storage.getConfiguration().isEmpty());
            }

            @Test
            public void aNameThatIsNoStringStopsNamingTheFile() throws IOException {
                // given
                final File file = fileWith("\"name\":\"" + MODEL + "\"", "\"name\":7");
                final ConstantReader reader = reader(storageOf(file), 1, 1);

                // when
                final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, reader::load);

                // then
                Assertions.assertEquals("Failed to read the format revision of the model file '"
                                        + file.getAbsoluteFile() + "'.", e.getMessage());
                Assertions.assertEquals("The model information has no 'name'.", e.getCause().getMessage());
            }
        }

        @Nested
        @DisplayName("given a model in memory")
        class ModelInMemory {
            @Test
            public void anUnknownRevisionIsAnErrorWithTheModelType() {
                // given
                final PSONModelStorage storage = new PSONModelStorage().keepInMemory();
                storage.setSpaces(input, output);
                final ConstantWriter writer = new ConstantWriter(4);
                writer.setStorage(storage);
                writer.store(new Constant(7.0));
                final ConstantReader reader = reader(storage, 2, 2);

                // when
                final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, reader::load);

                // then
                Assertions.assertEquals("The model in memory stores the model type '" + MODEL + "' in the format "
                                        + "revision 4, but EvoAl reads it in the revision 2. Train the model again.",
                                        e.getMessage());
            }
        }
    }
}
