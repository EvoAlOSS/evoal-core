package de.evoal.surrogate.knn;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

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
import org.junit.jupiter.params.provider.EnumSource;

import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import de.evoal.core.api.ecore.EObjectPair;
import de.evoal.core.api.random.RandomService;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.ModelFunctionFactory;
import de.evoal.surrogate.api.io.ModelReader;
import de.evoal.surrogate.api.io.ModelStorage;
import de.evoal.surrogate.api.io.ModelStorageFactory;
import de.evoal.surrogate.api.io.ModelWriter;
import de.evoal.surrogate.api.io.pson.Parameter;
import de.evoal.surrogate.api.io.pson.PSONModelStorage;
import de.evoal.surrogate.api.io.pson.SurrogateConfiguration;
import de.evoal.surrogate.main.multi.MultiModelFunction;
import de.evoal.surrogate.main.multi.MultiModelPSONReader;
import de.evoal.surrogate.main.multi.MultiModelPSONWriter;

/**
 * A kNN model file keeps k, the tie-breaking rule and the inputs and the outputs of the training rows as two
 *   matrices, in the format revision {@link KNNPSONReader#FORMAT_REVISION}.
 */
public class KNNPSONTest {
    private static final String KNN = "de.evoal.surrogate.knn.ml.knn";

    private final EAttribute batch = realAttribute("batch");

    @TempDir
    private Path folder;

    private final EAttribute x = realAttribute("x:0");
    private final EAttribute y = realAttribute("y:0");
    private final Space space = space(x, y, batch);
    private final Space inputs = space.subSpace(Stream.of(x));
    private final Space outputs = space.subSpace(Stream.of(y));

    /**
     * @return The configuration of the model as the writer stores it.
     */
    private SurrogateConfiguration configurationOf(final KNNFunction function) {
        return write(function).getConfiguration()
                              .orElseThrow();
    }

    /**
     * Learns the model from three rows with a feature {@code batch} that is neither input nor output. The query 0
     *   has the row at 0 nearest and the rows at -1 and 1 tied.
     */
    private KNNFunction function(final TieBreaking rule) {
        final KNNLearner learner = new KNNLearner(2, rule, RandomService.withSeed(42));
        learner.setFeatureSpaces(inputs, outputs);
        learner.add(row(0.0, 10.0, 1.0));
        learner.add(row(-1.0, 20.0, 1.0));
        learner.add(row(1.0, 40.0, 2.0));
        learner.learn();

        return (KNNFunction) learner.toFunction();
    }

    private double predict(final ModelFunction function, final double xValue) {
        final TypedEObject input = space.newEObject();
        input.eSet(x, xValue);
        final TypedEObject output = space.newEObject();
        function.apply(input, output);

        return output.eGetAsDouble(y);
    }

    /**
     * @return The predictions at -2, -1.9, ..., 2.
     */
    private List<Double> predictions(final ModelFunction function) {
        return IntStream.rangeClosed(-20, 20)
                        .mapToObj(i -> predict(function, i / 10.0))
                        .toList();
    }

    private KNNFunction read(final SurrogateConfiguration configuration) {
        final PSONModelStorage storage = new PSONModelStorage().keepInMemory();
        storage.setSpaces(inputs, outputs);
        storage.setConfiguration(configuration);

        return read(storage);
    }

    private KNNFunction read(final PSONModelStorage storage) {
        final KNNPSONReader reader = new KNNPSONReader();
        reader.setSpace(inputs, outputs);
        reader.setStorage(storage);

        return (KNNFunction) reader.load();
    }

    /**
     * @return A real attribute as {@code EClassProvider} creates it for a data description.
     */
    private static EAttribute realAttribute(final String name) {
        final EAttribute feature = EcoreFactory.eINSTANCE.createEAttribute();
        feature.setName(name);
        feature.setEType(EcorePackage.Literals.EDOUBLE);
        feature.setUnsettable(true);

        return feature;
    }

    /**
     * Replaces the value of an entry of the state.
     */
    private static void replace(final SurrogateConfiguration configuration, final String name, final Object value) {
        configuration.getState()
                     .replaceAll(parameter -> name.equals(parameter.getName())
                                              ? new Parameter(name, value)
                                              : parameter);
    }

    private TypedEObject row(final double xValue, final double yValue, final double batchValue) {
        final TypedEObject row = space.newEObject();
        row.eSet(x, xValue);
        row.eSet(y, yValue);
        row.eSet(batch, batchValue);

        return row;
    }

    private static Space space(final EAttribute... features) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.getEStructuralFeatures().addAll(List.of(features));
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    private static Optional<Object> valueOf(final SurrogateConfiguration configuration, final String name) {
        return configuration.getState()
                            .stream()
                            .filter(parameter -> name.equals(parameter.getName()))
                            .map(Parameter::getValue)
                            .findFirst();
    }

    /**
     * @return A storage in memory with the model.
     */
    private PSONModelStorage write(final KNNFunction function) {
        final PSONModelStorage storage = new PSONModelStorage().keepInMemory();
        storage.setSpaces(inputs, outputs);

        final KNNPSONWriter writer = new KNNPSONWriter();
        writer.setStorage(storage);
        writer.store(function);

        return storage;
    }

    /**
     * Writes the model to a model file as a training does.
     */
    private File writeFile(final KNNFunction function) {
        final File file = folder.resolve("model.pson").toFile();
        final PSONModelStorage storage = new PSONModelStorage();
        storage.setLocation(file.toURI())
               .setSpaces(inputs, outputs);

        final KNNPSONWriter writer = new KNNPSONWriter();
        writer.setStorage(storage);
        writer.store(function);

        return file;
    }

    @Nested
    @DisplayName("given a model written and read again")
    class RoundTrip {
        @ParameterizedTest
        @EnumSource(TieBreaking.class)
        public void theRuleAndTheKAreKept(final TieBreaking rule) {
            // when
            final KNNFunction restored = read(configurationOf(function(rule)));

            // then
            Assertions.assertEquals(rule, restored.getTieBreaking());
            Assertions.assertEquals(2, restored.getK());
            Assertions.assertEquals(3, restored.getNumberOfRows());
        }

        @ParameterizedTest
        @EnumSource(TieBreaking.class)
        public void theRestoredModelPredictsTheSame(final TieBreaking rule) {
            // given
            final KNNFunction function = function(rule);

            // when / then
            Assertions.assertEquals(predictions(function), predictions(read(configurationOf(function))));
        }
    }

    @Nested
    @DisplayName("given the state of a written model")
    class State {
        private final SurrogateConfiguration configuration = configurationOf(function(TieBreaking.STONE));

        @Test
        public void theTrainingRowsAreAMatrixOfTheInputsAndOneOfTheOutputs() {
            // when
            final List<String> names = configuration.getState()
                                                    .stream()
                                                    .map(Parameter::getName)
                                                    .toList();

            // then
            Assertions.assertEquals(List.of("k", "tie-breaking", "training-inputs", "training-outputs"), names);
            Assertions.assertArrayEquals(new double[][] {{0.0}, {-1.0}, {1.0}},
                                         (double[][]) valueOf(configuration, "training-inputs").orElseThrow());
            Assertions.assertArrayEquals(new double[][] {{10.0}, {20.0}, {40.0}},
                                         (double[][]) valueOf(configuration, "training-outputs").orElseThrow());
        }

        @Test
        public void theModelFileNamesItsFormatRevision() {
            // when / then
            Assertions.assertEquals(2, configuration.getFormatRevision());
        }
    }

    @Nested
    @DisplayName("given a model written to a model file and loaded again")
    class ModelFile {
        @Test
        public void theFileHoldsTheMatricesWithoutOtherFeatures() throws IOException {
            // when
            final File file = writeFile(function(TieBreaking.STONE));

            // then
            final JsonNode content = JsonMapper.builder().build().readTree(file);
            final JsonNode inputsEntry = content.get("state").get(2);
            final JsonNode outputsEntry = content.get("state").get(3);
            Assertions.assertEquals(KNN, content.get("name").asString());
            Assertions.assertEquals(2, content.get("formatRevision").asInt());
            Assertions.assertEquals("training-inputs", inputsEntry.get("name").asString());
            Assertions.assertEquals("array(array(double))", inputsEntry.get("value").get("type").asString());
            Assertions.assertEquals(3, inputsEntry.get("value").get("size-1").asInt());
            Assertions.assertEquals(1, inputsEntry.get("value").get("size-2").asInt());
            Assertions.assertEquals("training-outputs", outputsEntry.get("name").asString());
            Assertions.assertEquals(1, outputsEntry.get("value").get("size-2").asInt());
            Assertions.assertFalse(content.toString().contains("batch"), content.toString());
        }

        @ParameterizedTest
        @EnumSource(TieBreaking.class)
        public void theLoadedModelHasEqualValuesAndPredictsTheSame(final TieBreaking rule) {
            // given
            final KNNFunction function = function(rule);
            final File file = writeFile(function);

            // when
            final KNNFunction loaded = read(KNNModelFiles.storageOf(file, inputs, outputs));

            // then
            Assertions.assertArrayEquals(function.getTrainingInputs(), loaded.getTrainingInputs());
            Assertions.assertArrayEquals(function.getTrainingOutputs(), loaded.getTrainingOutputs());
            Assertions.assertEquals(function.getTieNumbers(), loaded.getTieNumbers());
            Assertions.assertEquals(predictions(function), predictions(loaded));
        }
    }

    @Nested
    @DisplayName("given a model file of the first format revision")
    class FirstRevision {
        @Test
        public void itStopsNamingTheFileAndAskingToTrainTheModelAgain() throws IOException {
            // given: the model of training.resampling before the format changed, without its prediction pipeline,
            // whose steps need the DL modules
            final File file = KNNModelFiles.withoutPredictionPipeline("training-resampling-revision-1.pson",
                                                                      folder);
            final PSONModelStorage storage = KNNModelFiles.storageOf(file, inputs, outputs);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, () -> read(storage));

            // then: the state of the old format is not read
            Assertions.assertEquals("The model file '" + file.getAbsoluteFile() + "' stores the model type '" + KNN
                                    + "' in the format revision 1, but EvoAl reads it in the revision 2. Train the "
                                    + "model again.", e.getMessage());
            Assertions.assertTrue(storage.getConfiguration().isEmpty());
        }
    }

    /**
     * The model of the example {@code training.resampling} as the format revisions 1 and 2 store it: revision 1
     *   stores each training row as an {@code object-pair}, revision 2 the inputs and the outputs as two matrices.
     */
    @Nested
    @DisplayName("given the model of training.resampling in the format revisions 1 and 2")
    class TrainingResamplingInBothRevisions {
        /**
         * @return The state of a model file, read with the deserializer of surrogate.api.
         */
        private SurrogateConfiguration configurationOf(final String resource) throws IOException {
            final File file = KNNModelFiles.withoutPredictionPipeline(resource, folder);
            final PSONModelStorage storage = KNNModelFiles.storageOf(file, inputs, outputs);
            storage.load();

            return storage.getConfiguration()
                          .orElseThrow();
        }

        /**
         * @return The rows of the entry {@code training} of revision 1, as (x:0, y:0).
         */
        @SuppressWarnings("unchecked")
        private double[][] rowsOfRevisionOne() throws IOException {
            final SurrogateConfiguration configuration = configurationOf("training-resampling-revision-1.pson");
            final List<EObjectPair> training = (List<EObjectPair>) valueOf(configuration, "training").orElseThrow();

            return training.stream()
                           .map(this::rowOf)
                           .toArray(double[][]::new);
        }

        /**
         * @return The row (x:0, y:0) of a training row of revision 1.
         */
        private double[] rowOf(final EObjectPair pair) {
            final TypedEObject source = pair.getFirst();
            final TypedEObject target = pair.getSecond();
            final double input = source.eGetAsDouble(x);
            final double output = target.eGetAsDouble(y);

            return new double[] {input, output};
        }

        /**
         * @return The rows of the entries {@code training-inputs} and {@code training-outputs} of revision 2, as
         *   (x:0, y:0).
         */
        private double[][] rowsOfRevisionTwo() throws IOException {
            final SurrogateConfiguration configuration = configurationOf("training-resampling-revision-2.pson");
            final double[][] trainingInputs = (double[][]) valueOf(configuration, "training-inputs").orElseThrow();
            final double[][] trainingOutputs = (double[][]) valueOf(configuration, "training-outputs").orElseThrow();

            return IntStream.range(0, trainingInputs.length)
                            .mapToObj(i -> new double[] {trainingInputs[i][0], trainingOutputs[i][0]})
                            .toArray(double[][]::new);
        }

        @Test
        public void bothStoreTheSameRowsInTheSameOrder() throws IOException {
            // when
            final double[][] first = rowsOfRevisionOne();
            final double[][] second = rowsOfRevisionTwo();

            // then
            Assertions.assertEquals(41, first.length);
            Assertions.assertArrayEquals(first, second);
        }

        @Test
        public void bothStoreTheSameKAndRule() throws IOException {
            // when
            final SurrogateConfiguration first = configurationOf("training-resampling-revision-1.pson");
            final SurrogateConfiguration second = configurationOf("training-resampling-revision-2.pson");

            // then
            Assertions.assertEquals(valueOf(first, "k"), valueOf(second, "k"));
            Assertions.assertEquals(valueOf(first, "tie-breaking"), valueOf(second, "tie-breaking"));
        }

        @Test
        public void theModelOfTheRowsOfRevisionOnePredictsAsTheLoadedRevisionTwo() throws IOException {
            // given: the model of revision 1 as its reader built it, from k 1, Stone's rule and the rows
            final double[][] rows = rowsOfRevisionOne();
            final double[][] trainingInputs = Stream.of(rows)
                                                    .map(row -> new double[] {row[0]})
                                                    .toArray(double[][]::new);
            final double[][] trainingOutputs = Stream.of(rows)
                                                     .map(row -> new double[] {row[1]})
                                                     .toArray(double[][]::new);
            final KNNFunction first = new KNNFunction(inputs, outputs, trainingInputs, trainingOutputs, 1,
                                                      TieBreaking.STONE);
            final File file = KNNModelFiles.withoutPredictionPipeline("training-resampling-revision-2.pson", folder);

            // when
            final KNNFunction second = read(KNNModelFiles.storageOf(file, inputs, outputs));

            // then
            Assertions.assertEquals(predictions(first), predictions(second));
            Assertions.assertEquals(predictionsAtTheRows(first, trainingInputs),
                                    predictionsAtTheRows(second, trainingInputs));
        }

        private List<Double> predictionsAtTheRows(final ModelFunction function, final double[][] trainingInputs) {
            return Stream.of(trainingInputs)
                         .map(row -> predict(function, row[0]))
                         .toList();
        }
    }

    @Nested
    @DisplayName("given a model file with a broken entry")
    class BrokenEntry {
        private final SurrogateConfiguration configuration = configurationOf(function(TieBreaking.RANDOMISATION));

        private String failure() {
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> read(configuration));

            return e.getMessage();
        }

        @Test
        public void missingInputsAreNamed() {
            // given
            configuration.getState()
                         .removeIf(parameter -> "training-inputs".equals(parameter.getName()));

            // when / then
            Assertions.assertEquals("The model in memory has no entry 'training-inputs' in its state. Train the "
                                    + "model again.", failure());
        }

        @Test
        public void missingOutputsAreNamed() {
            // given
            configuration.getState()
                         .removeIf(parameter -> "training-outputs".equals(parameter.getName()));

            // when / then
            Assertions.assertTrue(failure().contains("'training-outputs'"));
        }

        @Test
        public void outputsOfAnotherTypeAreNamed() {
            // given
            replace(configuration, "training-outputs", new double[] {10.0, 20.0, 40.0});

            // when / then
            Assertions.assertEquals("The entry 'training-outputs' in the state of the model in memory has the type "
                                    + "double[], but needs double[][]. Train the model again.", failure());
        }

        @Test
        public void tieNumbersOfAnotherTypeAreNamed() {
            // given
            replace(configuration, "tie-breaking-rows", 0.5);

            // when / then
            Assertions.assertEquals("The entry 'tie-breaking-rows' in the state of the model in memory has the type "
                                    + "Double, but needs double[]. Train the model again.", failure());
        }

        @Test
        public void anotherNumberOfRowsOfTheOutputsIsNamed() {
            // given
            replace(configuration, "training-outputs", new double[][] {{10.0}, {20.0}});

            // when / then
            Assertions.assertEquals("The entry 'training-outputs' of the model in memory has 2 rows, but "
                                    + "'training-inputs' has 3. Train the model again.", failure());
        }

        @Test
        public void anotherNumberOfTieNumbersIsNamed() {
            // given
            replace(configuration, "tie-breaking-rows", new double[] {0.1, 0.2});

            // when / then
            Assertions.assertEquals("The entry 'tie-breaking-rows' of the model in memory has 2 rows, but "
                                    + "'training-inputs' has 3. Train the model again.", failure());
        }

        @Test
        public void inputsWithoutARowAreNamed() {
            // given
            replace(configuration, "training-inputs", new double[0][0]);

            // when / then
            Assertions.assertEquals("The entry 'training-inputs' of the model in memory has no row. Train the model "
                                    + "again.", failure());
        }

        @Test
        public void inputsWithAnotherNumberOfColumnsAreNamed() {
            // given
            replace(configuration, "training-inputs", new double[][] {{0.0, 1.0}, {-1.0, 1.0}, {1.0, 1.0}});

            // when / then
            Assertions.assertEquals("The entry 'training-inputs' of the model in memory has 2 columns, but the model "
                                    + "has the 1 features [x:0]. Train the model again.", failure());
        }

        @Test
        public void anUnknownTieBreakingRuleIsAnInvalidModel() {
            // given
            replace(configuration, "tie-breaking", "de.evoal.surrogate.knn.ml.random");

            // when
            final String message = failure();

            // then
            Assertions.assertTrue(message.startsWith("The model in memory holds no valid kNN model. The tie-breaking "
                                                     + "'de.evoal.surrogate.knn.ml.random' of the kNN model is "
                                                     + "unknown."), message);
            Assertions.assertTrue(message.endsWith(" Train the model again."), message);
        }

        @Test
        public void aValueThatIsNotFiniteIsAnInvalidModel() {
            // given
            replace(configuration, "training-outputs", new double[][] {{10.0}, {Double.NaN}, {40.0}});

            // when / then
            Assertions.assertEquals("The model in memory holds no valid kNN model. The output 'y:0' of a training "
                                    + "row of the kNN model is NaN, but the model needs a finite number. Train the "
                                    + "model again.", failure());
        }
    }

    @Nested
    @DisplayName("given a model file without a tie-breaking rule")
    class WithoutTieBreaking {
        @Test
        public void itStopsNamingTheEntryAndAskingToTrainTheModelAgain() {
            // given
            final SurrogateConfiguration configuration = configurationOf(function(TieBreaking.STONE));
            configuration.getState()
                         .removeIf(parameter -> KNNLearner.PARAMETER_TIE_BREAKING.equals(parameter.getName()));

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> read(configuration));

            // then
            Assertions.assertEquals("The model in memory has no entry 'tie-breaking' in its state. Train the model "
                                    + "again.", e.getMessage());
        }
    }

    @Nested
    @DisplayName("given a model with the tie breaking by randomisation")
    class Randomisation {
        @Test
        public void theNumbersAreKept() {
            // given
            final KNNFunction function = function(TieBreaking.RANDOMISATION);

            // when
            final KNNFunction restored = read(configurationOf(function));

            // then
            Assertions.assertEquals(function.getTieNumbers(), restored.getTieNumbers());
        }

        @Test
        public void theNumbersDecideTheTiedRow() {
            // given: the right row (y = 40) has |Z - z| = 0.4, the left row (y = 20) 0.05
            final double[][] trainingInputs = {{0.0}, {-1.0}, {1.0}};
            final double[][] trainingOutputs = {{10.0}, {20.0}, {40.0}};
            final TieNumbers numbers = new TieNumbers(0.5, new double[] {0.0, 0.45, 0.1});
            final KNNFunction function = new KNNFunction(inputs, outputs, trainingInputs, trainingOutputs, 2,
                                                         TieBreaking.RANDOMISATION, numbers);

            // when / then
            Assertions.assertEquals(15.0, predict(read(configurationOf(function)), 0.0));
        }

        @Test
        public void aModelFileWithoutTheNumbersFails() {
            // given
            final SurrogateConfiguration configuration = configurationOf(function(TieBreaking.RANDOMISATION));
            configuration.getState()
                         .removeIf(parameter -> KNNPSONReader.PARAMETER_TIE_ROWS.equals(parameter.getName()));

            // when
            final IllegalStateException thrown = Assertions.assertThrows(IllegalStateException.class,
                                                                         () -> read(configuration));

            // then
            Assertions.assertTrue(thrown.getMessage().contains(KNNPSONReader.PARAMETER_TIE_ROWS), thrown.getMessage());
        }
    }

    @Nested
    @DisplayName("given another rule")
    class OtherRule {
        @Test
        public void theModelFileStoresNoNumbers() {
            // when
            final SurrogateConfiguration configuration = configurationOf(function(TieBreaking.STONE));

            // then
            final boolean noNumbers = configuration.getState()
                                                   .stream()
                                                   .noneMatch(parameter -> parameter.getName()
                                                                                    .startsWith("tie-breaking-"));
            Assertions.assertTrue(noNumbers);
        }
    }

    @Nested
    @DisplayName("given a kNN model as a part of a multi-model")
    class PartOfAMultiModel {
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
         * @return The factory of the writer and the reader of kNN.
         */
        @SuppressWarnings({"rawtypes", "unchecked"})
        private static ModelFunctionFactory functions() {
            final ModelFunctionFactory functions = Mockito.mock(ModelFunctionFactory.class);
            Mockito.when(functions.writableFormats(KNN))
                   .thenReturn(List.of("pson"));
            Mockito.when(functions.writer(ArgumentMatchers.any(), ArgumentMatchers.eq(KNN)))
                   .thenAnswer(invocation -> {
                       final ModelWriter writer = new KNNPSONWriter();
                       writer.setStorage(invocation.getArgument(0));

                       return writer;
                   });
            Mockito.when(functions.reader(ArgumentMatchers.any(), ArgumentMatchers.eq(KNN)))
                   .thenAnswer(invocation -> {
                       final ModelStorage storage = invocation.getArgument(0);
                       final ModelReader reader = new KNNPSONReader();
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

        private File writeMultiModel(final KNNFunction part) throws ReflectiveOperationException {
            final File file = folder.resolve("multi-model.pson").toFile();
            final PSONModelStorage storage = new PSONModelStorage();
            storage.setLocation(file.toURI())
                   .setSpaces(inputs, outputs);

            final MultiModelPSONWriter writer = new MultiModelPSONWriter();
            inject(writer, "functionFactory", functions());
            inject(writer, "storageFactory", storages());
            writer.setStorage(storage);
            writer.store(new MultiModelFunction(inputs, outputs, List.of(part)));

            return file;
        }

        private MultiModelFunction readMultiModel(final File file) throws ReflectiveOperationException {
            final PSONModelStorage storage = KNNModelFiles.storageOf(file, inputs, outputs);

            return readMultiModel(storage);
        }

        private MultiModelFunction readMultiModel(final PSONModelStorage storage)
                throws ReflectiveOperationException {
            final MultiModelPSONReader reader = new MultiModelPSONReader();
            inject(reader, "functionFactory", functions());
            inject(reader, "storageFactory", storages());
            reader.setSpace(inputs, outputs);
            reader.setStorage(storage);

            return (MultiModelFunction) reader.load();
        }

        /**
         * Replaces the kNN part of a multi-model file by the part of the first format revision, without a revision
         *   and with the state of the model of {@code training.resampling} before the format changed, which stores
         *   each training row as an {@code object-pair}.
         */
        private void replaceByFirstRevision(final File file) throws IOException {
            final JsonMapper mapper = JsonMapper.builder().build();
            final JsonNode old;
            try(final InputStream is = KNNPSONTest.class.getResourceAsStream("training-resampling-revision-1.pson")) {
                old = mapper.readTree(is);
            }
            final ObjectNode oldState = mapper.createObjectNode();
            oldState.put("type", "dict");
            for(final JsonNode entry : old.get("state")) {
                final String name = entry.get("name").asString();
                final JsonNode value = entry.get("value");
                oldState.set(name, value);
            }

            final ObjectNode content = (ObjectNode) mapper.readTree(file);
            final ObjectNode part = (ObjectNode) content.get("state").get(0).get("value").get(0);
            part.remove("formatRevision");
            part.set("state", oldState);
            mapper.writeValue(file, content);
        }

        @Test
        public void aPartOfTheFirstRevisionStopsNamingTheFileBeforeItsStateIsRead() throws Exception {
            // given
            final File file = writeMultiModel(function(TieBreaking.STONE));
            replaceByFirstRevision(file);
            final PSONModelStorage storage = KNNModelFiles.storageOf(file, inputs, outputs);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> readMultiModel(storage));

            // then: the object-pairs of the part are not deserialised
            Assertions.assertEquals("The model file '" + file.getAbsoluteFile() + "' stores the model type '" + KNN
                                    + "' in the format revision 1, but EvoAl reads it in the revision 2. Train the "
                                    + "model again.", e.getMessage());
            Assertions.assertTrue(storage.getConfiguration().isEmpty());
        }

        @Test
        public void thePartNamesTheFormatRevisionOfKnn() throws Exception {
            // when
            final File file = writeMultiModel(function(TieBreaking.STONE));

            // then
            final JsonNode content = JsonMapper.builder().build().readTree(file);
            final JsonNode part = content.get("state").get(0).get("value").get(0);
            Assertions.assertEquals(KNN, part.get("model").get("value").asString());
            Assertions.assertEquals(2, part.get("formatRevision").get("value").asInt());
        }

        @ParameterizedTest
        @EnumSource(TieBreaking.class)
        public void theLoadedMultiModelPredictsAsThePart(final TieBreaking rule) throws Exception {
            // given
            final KNNFunction part = function(rule);
            final File file = writeMultiModel(part);

            // when
            final MultiModelFunction loaded = readMultiModel(file);

            // then
            Assertions.assertEquals(predictions(part), predictions(loaded));
        }
    }

    @Nested
    @DisplayName("given the name of a DL type")
    class DlTypes {
        @ParameterizedTest
        @EnumSource(TieBreaking.class)
        public void eachRuleIsFoundByItsName(final TieBreaking rule) {
            // when / then
            Assertions.assertEquals(rule, TieBreaking.fromDlType(rule.getDlType()));
        }

        @Test
        public void anUnknownNameIsRejected() {
            // when
            final String unknown = "de.evoal.surrogate.knn.ml.random";
            final IllegalArgumentException thrown = Assertions.assertThrows(IllegalArgumentException.class,
                                                                            () -> TieBreaking.fromDlType(unknown));

            // then
            Assertions.assertTrue(thrown.getMessage().contains(unknown), thrown.getMessage());
        }
    }

    /**
     * The guard against a format change without a raised format revision: a frozen model file of the revision
     *   {@link KNNPSONReader#FORMAT_REVISION} loads and predicts the values that the model predicted when the file was
     *   written. The file is never regenerated. If the test fails, the format or the meaning of the model file
     *   changed, so the revision rises and the new revision gets a new frozen file.
     */
    @Nested
    @DisplayName("given the frozen model file of the current format revision")
    class FrozenModelFile {
        private final EAttribute frozenX0 = realAttribute("x:0");
        private final EAttribute frozenX1 = realAttribute("x:1");
        private final EAttribute frozenY = realAttribute("y:0");
        private final Space frozenSpace = space(frozenX0, frozenX1, frozenY);
        private final Space frozenInputs = frozenSpace.subSpace(Stream.of(frozenX0, frozenX1));
        private final Space frozenOutputs = frozenSpace.subSpace(Stream.of(frozenY));

        /**
         * Loads the model file of revision 2: k = 2 and the tie breaking by randomisation, learned from the rows
         *   (x:0, x:1) → y:0 of (0, 0) → 1, (1, 0) → 2, (0, 1) → 3, (1, 1) → 5, (2, 1) → 8 and (0.5, 2) → 13.
         */
        private ModelFunction loaded() throws URISyntaxException {
            final URI location = KNNPSONTest.class.getResource("knn-revision-2.pson")
                                                  .toURI();
            final File file = new File(location);
            final PSONModelStorage storage = KNNModelFiles.storageOf(file, frozenInputs, frozenOutputs);

            final KNNPSONReader reader = new KNNPSONReader();
            reader.setSpace(frozenInputs, frozenOutputs);
            reader.setStorage(storage);

            return reader.load();
        }

        private double predict(final ModelFunction function, final double x0Value, final double x1Value) {
            final TypedEObject input = frozenSpace.newEObject();
            input.eSet(frozenX0, x0Value);
            input.eSet(frozenX1, x1Value);
            final TypedEObject output = frozenSpace.newEObject();
            function.apply(input, output);

            return output.eGetAsDouble(frozenY);
        }

        @Test
        public void theReaderReadsItsRevision() {
            // when / then: a raised revision needs a new frozen file
            Assertions.assertEquals(2, new KNNPSONReader().getFormatRevision());
        }

        /**
         * The query (0.5, 0.5) has four rows tied, of which the stored numbers choose (0, 0) and (1, 1).
         */
        @ParameterizedTest
        @CsvSource({
            "0.5, 0.5, 3.0",
            "0.0, 0.0, 1.5",
            "1.5, 1.0, 6.5",
            "3.0, 3.0, 10.5",
            "-1.0, 0.5, 2.0",
            "0.25, 1.5, 8.0",
            "0.5, 0.0, 1.5"
        })
        public void itPredictsTheStoredValues(final double x0Value, final double x1Value, final double expected)
                throws URISyntaxException {
            // given
            final ModelFunction function = loaded();

            // when
            final double prediction = predict(function, x0Value, x1Value);

            // then
            Assertions.assertEquals(expected, prediction);
        }
    }
}
