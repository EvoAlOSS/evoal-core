package de.evoal.surrogate.api.io.onnx;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import lombok.NonNull;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.Mockito;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.models.v202704.pipeline.PipelineFactory;
import de.evoal.pipeline.api.cdi.DefinitionModuleLoader;

import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.io.FeatureNames;
import de.evoal.surrogate.api.io.ModelWriter;
import de.evoal.surrogate.api.io.pson.AbstractPSONReader;
import de.evoal.surrogate.api.io.pson.AbstractPSONWriter;
import de.evoal.surrogate.api.io.pson.PSONModelStorage;
import de.evoal.surrogate.api.io.pson.Parameter;
import de.evoal.surrogate.api.io.pson.SurrogateConfiguration;
import de.evoal.surrogate.api.io.pson.SurrogateConfigurations;
import de.evoal.surrogate.main.internal.SurrogateModelTransformer;
import de.evoal.surrogate.protobuf.ModelProto;
import de.evoal.surrogate.protobuf.NodeProto;
import de.evoal.surrogate.protobuf.TensorProto;
import de.evoal.surrogate.protobuf.TensorShapeProto;
import de.evoal.surrogate.protobuf.TypeProto;
import de.evoal.surrogate.protobuf.ValueInfoProto;

/**
 * ONNX model files with EvoAl's model information (#348): a small model {@code y = x + 1}.
 */
public class ONNXModelStorageTest {
    private static final String MODEL = "de.evoal.test.ml.plus-one";

    private static final EPackage PACKAGE = EcoreFactory.eINSTANCE.createEPackage();
    static {
        PACKAGE.setName("test");
        PACKAGE.setNsURI("http://www.evoal.de/test/onnx-storage");
    }

    @TempDir
    Path folder;

    private EAttribute x;
    private EAttribute y;
    private EAttribute z;
    private Space input;
    private Space output;

    private DefinitionModuleLoader loader;
    private SurrogateModelTransformer transformer;

    @BeforeEach
    void setUp() {
        final EClass data = EcoreFactory.eINSTANCE.createEClass();
        data.setName("data" + PACKAGE.getEClassifiers().size());
        PACKAGE.getEClassifiers().add(data);
        x = attribute(data, "x:0");
        y = attribute(data, "y:0");
        z = attribute(data, "z:0");

        final Space space = new Space(data);
        input = space.subSpace(List.of(x));
        output = space.subSpace(List.of(y));

        loader = Mockito.mock(DefinitionModuleLoader.class);
        transformer = Mockito.mock(SurrogateModelTransformer.class);
        Mockito.when(transformer.setSpace(Mockito.any())).thenReturn(transformer);
    }

    private static EAttribute attribute(final EClass type, final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);
        type.getEStructuralFeatures().add(attribute);

        return attribute;
    }

    /**
     * The trained model: only its spaces and name matter, the writer builds the graph.
     */
    private ModelFunction function() {
        return new ModelFunction(MODEL, input, output) {
            @Override
            public void apply(final @NonNull TypedEObject in, final @NonNull TypedEObject out) {
                out.eSet(y, in.eGetAsDouble(x) + 1.0);
            }
        };
    }

    /**
     * The writer of the model: {@code y = x + 1} in double, with a fixed shape, in the given format revision.
     */
    private static final class PlusOneWriter extends AbstractONNXWriter {
        private final int revision;

        PlusOneWriter() {
            this(1);
        }

        PlusOneWriter(final int revision) {
            this.revision = revision;
        }

        @Override
        public int getFormatRevision() {
            return revision;
        }

        @Override
        protected void toConfiguration(final @NonNull ModelFunction function,
                                       final @NonNull OnnxConfiguration configuration) {
            final String in = function.getInput().iterator().next().getName();
            final String out = function.getOutput().iterator().next().getName();

            configuration.getGraph()
                         .addInput(value(in, 1))
                         .addOutput(value(out, 1))
                         .addInitializer(TensorProto.newBuilder()
                                                    .setName("one")
                                                    .setDataType(TensorProto.DataType.DOUBLE.getNumber())
                                                    .addDims(1)
                                                    .addDims(1)
                                                    .addDoubleData(1.0))
                         .addNode(NodeProto.newBuilder()
                                           .setOpType("Add")
                                           .addInput(in)
                                           .addInput("one")
                                           .addOutput(out));
        }
    }

    /**
     * @return A double tensor of shape {@code [n, 1]}, with a dynamic first dimension for n < 0.
     */
    private static ValueInfoProto value(final String name, final int n) {
        final TensorShapeProto.Dimension first = n < 0
                                                 ? TensorShapeProto.Dimension.newBuilder().setDimParam("N").build()
                                                 : TensorShapeProto.Dimension.newBuilder().setDimValue(n).build();

        final TensorShapeProto.Dimension second = TensorShapeProto.Dimension.newBuilder()
                                                                     .setDimValue(1)
                                                                     .build();
        final TensorShapeProto shape = TensorShapeProto.newBuilder()
                                                       .addDim(first)
                                                       .addDim(second)
                                                       .build();
        final TypeProto.Tensor tensor = TypeProto.Tensor.newBuilder()
                                                        .setElemType(TensorProto.DataType.DOUBLE.getNumber())
                                                        .setShape(shape)
                                                        .build();

        return ValueInfoProto.newBuilder()
                             .setName(name)
                             .setType(TypeProto.newBuilder().setTensorType(tensor))
                             .build();
    }

    /**
     * Adds the same model information to a writer: goodness of fit, density data, the DL types
     *   and a prediction pipeline.
     */
    private <W extends ModelWriter> W withInformation(final W writer) {
        writer.addOutputFeatureInformation(y, Parameter.from("de.evoal.surrogate.ml.rmse", 0.25));
        writer.addOutputFeatureInformation(y, Parameter.from("de.evoal.surrogate.ml.R²", 0.75));
        writer.addInputFeatureInformation(x, Parameter.from("density", 3.0));
        writer.addTrainingDefinitions(List.of(MODEL, "de.evoal.test.ml.pearson"));

        final PipelineDefinition pipeline = PipelineFactory.eINSTANCE.createPipelineDefinition();
        pipeline.setName("predicting");
        writer.addPredictionPipeline(pipeline);

        return writer;
    }

    private File store() {
        return store("model.onnx");
    }

    private File store(final String name) {
        final File file = folder.resolve(name).toFile();
        final ONNXModelStorage storage = new ONNXModelStorage(loader, transformer);
        storage.setLocation(file.toURI()).setSpaces(input, output);

        final PlusOneWriter writer = withInformation(new PlusOneWriter());
        writer.setStorage(storage);
        writer.store(function());

        return file;
    }

    private ONNXModelStorage load(final File file, final Space outputs) {
        final ONNXModelStorage storage = new ONNXModelStorage(loader, transformer);
        storage.setLocation(file.toURI()).setSpaces(input, outputs);

        return storage;
    }

    private static ModelProto read(final File file) throws IOException {
        try(final InputStream is = new FileInputStream(file)) {
            return ModelProto.parseFrom(is);
        }
    }

    @Test
    public void theModelInformationIsTheContentOfAPsonFile() throws IOException {
        // given: the same model information in a PSON file
        final File pson = folder.resolve("model.pson").toFile();
        final PSONModelStorage psonStorage = new PSONModelStorage();
        psonStorage.setLocation(pson.toURI()).setSpaces(input, output);
        final AbstractPSONWriter psonWriter = withInformation(new AbstractPSONWriter() {
            @Override
            protected void toConfiguration(final @NonNull ModelFunction function,
                                           final @NonNull SurrogateConfiguration configuration) {
            }
        });
        psonWriter.setStorage(psonStorage);
        psonWriter.store(function());

        // when
        final ModelProto model = read(store());

        // then
        final JsonMapper mapper = JsonMapper.builder().build();
        final JsonNode psonContent = mapper.readTree(pson);
        final JsonNode information = mapper.readTree(model.getMetadataProps(0).getValue());
        Assertions.assertEquals(1, model.getMetadataPropsCount());
        Assertions.assertEquals(ONNXModelStorage.CONFIGURATION_KEY, model.getMetadataProps(0).getKey());
        Assertions.assertEquals(psonContent, information);
        Assertions.assertEquals(1, information.get("formatRevision").asInt());
        Assertions.assertEquals("EvoAl", model.getProducerName());
        Assertions.assertEquals(OnnxConfiguration.IR_VERSION, model.getIrVersion());
        Assertions.assertEquals(MODEL, model.getGraph().getName());
    }

    @Test
    public void aStoredModelIsReadWithItsModelInformation() throws IOException {
        // given
        final File file = store();
        final JsonNode stored = JsonMapper.builder().build().readTree(read(file).getMetadataProps(0).getValue());

        // when
        final ONNXModelStorage storage = load(file, output);

        // then: the same name, DL types, features, pipeline and feature information
        Assertions.assertEquals(MODEL, storage.getModelName());
        Assertions.assertTrue(storage.getPredictionPipeline().isPresent());
        Assertions.assertSame(storage.getPipelineSpace(), storage.getPipelineSpace());
        final SurrogateConfiguration configuration = storage.getConfiguration().orElseThrow();
        final String reread = SurrogateConfigurations.writer().writeValueAsString(configuration);
        Assertions.assertEquals(stored, JsonMapper.builder().build().readTree(reread));
    }

    @Test
    public void theReaderGivesTheFeatureInformationAndPredicts() throws IOException {
        // given
        final ONNXModelStorage storage = load(store(), output);
        final AbstractONNXReader reader = new AbstractONNXReader() {
        };
        reader.setStorage(storage);
        reader.setSpace(input, output);

        // when
        final ONNXFunction function = reader.load();
        final TypedEObject in = input.newEObject();
        in.eSet(x, 2.5);
        final TypedEObject out = output.newEObject();
        function.apply(in, out);

        // then
        Assertions.assertEquals(MODEL, function.getModelName());
        Assertions.assertEquals(3.5, out.eGetAsDouble(y));
        Assertions.assertEquals(List.of("de.evoal.surrogate.ml.rmse", "de.evoal.surrogate.ml.R²"),
                                reader.getOutputFeatureInformation(y).stream().map(Parameter::getName).toList());
        Assertions.assertEquals(List.of("density"),
                                reader.getInputFeatureInformation(x).stream().map(Parameter::getName).toList());
    }

    @Test
    public void aFileWithoutModelInformationIsAForeignModel() throws IOException {
        // given: y = x + x, with a dynamic first dimension like models of other tools
        final File file = folder.resolve("foreign.onnx").toFile();
        final OnnxConfiguration onnx = new OnnxConfiguration();
        onnx.getGraph()
            .setName("foreign")
            .addInput(value(x.getName(), -1))
            .addOutput(value(y.getName(), -1))
            .addNode(NodeProto.newBuilder()
                              .setOpType("Add")
                              .addInput(x.getName())
                              .addInput(x.getName())
                              .addOutput(y.getName()));
        try(final OutputStream os = new FileOutputStream(file)) {
            onnx.getModel().setGraph(onnx.getGraph()).build().writeTo(os);
        }

        // when
        final ONNXModelStorage storage = load(file, output);
        final ONNXReader reader = new ONNXReader();
        reader.setStorage(storage);
        reader.setSpace(input, output);
        final ONNXFunction function = reader.load();
        final TypedEObject in = input.newEObject();
        in.eSet(x, 2.0);
        final TypedEObject out = output.newEObject();
        function.apply(in, out);

        // then
        Assertions.assertEquals(ONNXModelStorage.FOREIGN_MODEL, storage.getModelName());
        Assertions.assertEquals(ONNXModelStorage.FOREIGN_MODEL, function.getModelName());
        Assertions.assertTrue(storage.readFeatureNames().isEmpty());
        Assertions.assertTrue(storage.readFormatRevision().isEmpty());
        Assertions.assertTrue(storage.getPredictionPipeline().isEmpty());
        Assertions.assertTrue(reader.getOutputFeatureInformation(y).isEmpty());
        Assertions.assertEquals(4.0, out.eGetAsDouble(y));
    }

    @Nested
    @DisplayName("given model files whose features are read without loading the model")
    class FeatureNamesOfModelFiles {
        @Test
        public void theFeaturesAreReadWithoutSpacesAndSession() {
            // given
            final File file = store();

            // when
            final ONNXModelStorage storage = new ONNXModelStorage(loader, transformer);
            final Optional<FeatureNames> names = storage.setLocation(file.toURI()).readFeatureNames();

            // then
            Assertions.assertEquals(Optional.of(new FeatureNames(List.of("x:0"), List.of("y:0"))), names);
        }

        @Test
        public void aPsonFileGivesItsFeaturesWithoutSpaces() {
            // given
            final File pson = folder.resolve("model.pson").toFile();
            final PSONModelStorage psonStorage = new PSONModelStorage();
            psonStorage.setLocation(pson.toURI()).setSpaces(input, output);
            final AbstractPSONWriter psonWriter = withInformation(new AbstractPSONWriter() {
                @Override
                protected void toConfiguration(final @NonNull ModelFunction function,
                                               final @NonNull SurrogateConfiguration configuration) {
                }
            });
            psonWriter.setStorage(psonStorage);
            psonWriter.store(function());

            // when
            final Optional<FeatureNames> names = new PSONModelStorage().setLocation(pson.toURI()).readFeatureNames();

            // then
            Assertions.assertEquals(Optional.of(new FeatureNames(List.of("x:0"), List.of("y:0"))), names);
        }

        @Test
        public void aPsonReaderGivesNoInformationForAnOutputWithout() {
            // given
            final PSONModelStorage storage = new PSONModelStorage().keepInMemory();
            storage.setSpaces(input, output);
            storage.setConfiguration(new SurrogateConfiguration());
            final AbstractPSONReader<ModelFunction, PSONModelStorage> reader = new AbstractPSONReader<>() {
                @Override
                protected @NonNull ModelFunction read(final int revision) {
                    return function();
                }
            };
            reader.setStorage(storage);

            // when / then
            Assertions.assertTrue(reader.getOutputFeatureInformation(y).isEmpty());
            Assertions.assertTrue(reader.getInputFeatureInformation(x).isEmpty());
        }
    }

    @Test
    public void aGraphWithoutAnOutputOfAnOutputFeatureIsRejected() throws IOException {
        // given
        final File file = store();
        final Space outputs = input.merge(output).subSpace(List.of(y, z));

        // when
        final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                () -> load(file, outputs).load());

        // then
        Assertions.assertTrue(e.getMessage().contains("missing outputs [z:0]"), e.getMessage());
    }

    @Test
    public void aModelFileWithoutPipelineInItsModelInformationIsRejected() throws IOException {
        // given: model information without a prediction pipeline
        final File file = folder.resolve("model.onnx").toFile();
        final ONNXModelStorage storage = new ONNXModelStorage(loader, transformer);
        storage.setLocation(file.toURI()).setSpaces(input, output);
        final PlusOneWriter writer = new PlusOneWriter();
        writer.setStorage(storage);
        writer.store(function());

        // when / then
        Assertions.assertThrows(IllegalStateException.class, () -> load(file, output).getPredictionPipeline());
    }

    @ParameterizedTest
    @ValueSource(strings = {"my model.onnx", "model #1.onnx", "missing/sub folder/model.onnx"})
    public void theFileHasItsNameAndItsFoldersAreCreated(final String name) {
        // when
        final File file = store(name);

        // then
        Assertions.assertTrue(file.isFile());
        Assertions.assertEquals(MODEL, load(file, output).getModelName());
    }

    @Test
    public void aFileInPlaceOfTheFolderIsNamed() throws IOException {
        // given
        final Path wrongFolder = Files.createFile(folder.resolve("models"));

        // when
        final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                () -> store("models/model.onnx"));

        // then
        Assertions.assertEquals("Cannot create the folder '" + wrongFolder + "' for the model file 'model.onnx'. "
                                + "Check that no file has the name of the folder and that the folder above it is "
                                + "writable.", e.getMessage());
    }

    @Test
    public void aStorageInMemoryKeepsTheModelWithoutAFile() throws IOException {
        // given
        final ONNXModelStorage storage = new ONNXModelStorage(loader, transformer).keepInMemory();
        storage.setSpaces(input, output);
        final PlusOneWriter writer = withInformation(new PlusOneWriter());
        writer.setStorage(storage);

        // when
        writer.store(function());

        // then
        final byte[] content = storage.getContent().orElseThrow();
        Assertions.assertEquals(MODEL, ModelProto.parseFrom(content).getGraph().getName());
        try(final var files = java.nio.file.Files.list(folder)) {
            Assertions.assertEquals(0, files.count());
        }
    }

    @Test
    public void aStorageInMemoryRunsTheStoredBytes() {
        // given
        final ONNXModelStorage stored = new ONNXModelStorage(loader, transformer).keepInMemory();
        stored.setSpaces(input, output);
        final PlusOneWriter writer = withInformation(new PlusOneWriter());
        writer.setStorage(stored);
        writer.store(function());

        // when
        final ONNXModelStorage loaded = new ONNXModelStorage(loader, transformer).keepInMemory();
        loaded.setSpaces(input, output);
        loaded.setContent(stored.getContent().orElseThrow());
        loaded.load();

        // then
        Assertions.assertEquals(MODEL, loaded.getModelName());
        final ONNXFunction function = new ONNXFunction(MODEL, input, output, loaded.getSession().orElseThrow());
        final TypedEObject in = new TypedEObject(input);
        in.eSet(x, 2.5);
        final TypedEObject out = new TypedEObject(output);
        function.apply(in, out);
        Assertions.assertEquals(3.5, out.eGetAsDouble(y), 1e-12);
    }

    @Test
    public void aStorageInMemoryWithoutModelIsNotLoaded() {
        // when
        final ONNXModelStorage storage = new ONNXModelStorage(loader, transformer).keepInMemory();
        storage.setSpaces(input, output);

        // then
        Assertions.assertThrows(IllegalStateException.class, storage::load);
    }

    @Test
    public void aStorageWithAFileTakesNoBytes() {
        // when
        final ONNXModelStorage storage = new ONNXModelStorage(loader, transformer);

        // then
        Assertions.assertThrows(IllegalStateException.class, () -> storage.setContent(new byte[0]));
    }

    @Test
    public void aPsonStorageInMemoryKeepsTheConfiguration() {
        // given
        final PSONModelStorage storage = new PSONModelStorage().keepInMemory();
        storage.setSpaces(input, output);
        final AbstractPSONWriter writer = withInformation(new AbstractPSONWriter() {
            @Override
            protected void toConfiguration(final @NonNull ModelFunction function,
                                           final @NonNull SurrogateConfiguration configuration) {
                configuration.getState().add(Parameter.from("offset", 1.0));
            }
        });
        writer.setStorage(storage);

        // when
        writer.store(function());

        // then
        final SurrogateConfiguration configuration = storage.getConfiguration().orElseThrow();
        Assertions.assertEquals(MODEL, configuration.getName());
        Assertions.assertEquals(1.0, configuration.getState().getFirst().getValue());
        Assertions.assertEquals(MODEL, storage.getModelName());
    }

    @Nested
    @DisplayName("given ONNX files that name a format revision")
    class FormatRevisions {
        /**
         * Writes the model in the given format revision.
         */
        private File store(final int revision) {
            final File file = folder.resolve("model-" + revision + ".onnx").toFile();
            final ONNXModelStorage storage = new ONNXModelStorage(loader, transformer);
            storage.setLocation(file.toURI()).setSpaces(input, output);

            final PlusOneWriter writer = withInformation(new PlusOneWriter(revision));
            writer.setStorage(storage);
            writer.store(function());

            return file;
        }

        private AbstractONNXReader reader(final ONNXModelStorage storage) {
            final AbstractONNXReader reader = new AbstractONNXReader() {
            };
            reader.setStorage(storage);
            reader.setSpace(input, output);

            return reader;
        }

        @Test
        public void theWriterNamesTheRevisionOfTheModelType() throws IOException {
            // when
            final File file = store(3);

            // then
            final JsonNode information = JsonMapper.builder()
                                                   .build()
                                                   .readTree(read(file).getMetadataProps(0).getValue());
            Assertions.assertEquals(3, information.get("formatRevision").asInt());
        }

        @Test
        public void aFileOfAnotherRevisionStopsBeforeTheModelIsLoaded() {
            // given
            final File file = store(2);
            final ONNXModelStorage storage = load(file, output);
            final AbstractONNXReader reader = reader(storage);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, reader::load);

            // then
            Assertions.assertEquals("The model file '" + file.getAbsoluteFile() + "' stores the model type '" + MODEL
                                    + "' in the format revision 2, but EvoAl reads it in the revision 1. Train the "
                                    + "model again.", e.getMessage());
            Assertions.assertTrue(storage.getSession().isEmpty());
        }

        @Test
        public void aFileWithoutRevisionIsReadAsTheFirstRevision() throws IOException {
            // given: the model information of a file written before the files named their revision
            final File file = store(1);
            final ModelProto model = read(file);
            final String json = model.getMetadataProps(0).getValue();
            final String withoutRevision = json.replace("\"formatRevision\":1,", "");
            Assertions.assertNotEquals(json, withoutRevision);
            final ModelProto.Builder old = model.toBuilder();
            old.getMetadataPropsBuilder(0).setValue(withoutRevision);
            try(final OutputStream os = new FileOutputStream(file)) {
                old.build().writeTo(os);
            }
            final ONNXModelStorage storage = load(file, output);

            // when
            final ONNXFunction function = reader(storage).load();

            // then
            Assertions.assertNull(storage.getConfiguration().orElseThrow().getFormatRevision());
            Assertions.assertEquals(MODEL, function.getModelName());
        }
    }

    @Test
    public void aPsonStorageInMemoryWithoutConfigurationIsNotLoaded() {
        // when
        final PSONModelStorage storage = new PSONModelStorage().keepInMemory();
        storage.setSpaces(input, output);

        // then
        Assertions.assertThrows(IllegalStateException.class, storage::load);
        Assertions.assertThrows(IllegalStateException.class,
                                () -> new PSONModelStorage().setConfiguration(new SurrogateConfiguration()));
    }
}
