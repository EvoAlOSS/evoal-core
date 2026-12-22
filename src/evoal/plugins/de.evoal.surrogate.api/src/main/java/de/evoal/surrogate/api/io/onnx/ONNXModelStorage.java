package de.evoal.surrogate.api.io.onnx;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;

import org.eclipse.emf.ecore.EStructuralFeature;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import de.evoal.core.api.provenance.RunRecord;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.pipeline.api.cdi.DefinitionModuleLoader;

import de.evoal.surrogate.api.io.FeatureNames;
import de.evoal.surrogate.api.io.FormatRevision;
import de.evoal.surrogate.api.io.ModelFiles;
import de.evoal.surrogate.api.io.ModelStorage;
import de.evoal.surrogate.api.io.pson.Parameter;
import de.evoal.surrogate.api.io.pson.SurrogateConfiguration;
import de.evoal.surrogate.api.io.pson.SurrogateConfigurations;
import de.evoal.surrogate.main.internal.SurrogateModelTransformer;
import de.evoal.surrogate.protobuf.ModelProto;
import de.evoal.surrogate.protobuf.StringStringEntryProto;

/**
 * A model file in the ONNX format. A file that EvoAl writes stores the model information (the
 *   content of a PSON file, where the graph is the state of the model and the state of the model
 *   information holds only small values outside the graph) as JSON in the metadata of the model,
 *   under the key {@value #CONFIGURATION_KEY}. Like a PSON file, the model information names the
 *   format revision of the model type. Other ONNX tools ignore it. A file without the key is a
 *   foreign model: model {@value #FOREIGN_MODEL}, without a prediction pipeline, without feature
 *   information and without format revision.
 * <p>
 * Every session runs on one thread, so a model predicts the same values on every machine: with
 *   several threads, ONNX Runtime sums in parallel and the last digits depend on the machine.
 */
@Dependent
@Named("onnx")
@Slf4j
public class ONNXModelStorage implements ModelStorage {
    /**
     * The metadata key of the model information.
     */
    public static final String CONFIGURATION_KEY = "de.evoal.surrogate.configuration";

    /**
     * The model name of an ONNX file without model information.
     */
    public static final String FOREIGN_MODEL = "de.evoal.surrogate.api.ml.general-onnx";

    /**
     * The model information, empty for a foreign model or before the file is loaded.
     */
    @Getter
    private Optional<SurrogateConfiguration> configuration = Optional.empty();

    /**
     * The session that runs the model, set when the file is loaded.
     */
    private OrtSession session;

    private File file;

    /**
     * The bytes of the model of a storage in memory, e.g. a part of a multi-model, which the
     *   file of the whole model holds.
     */
    private byte[] content;

    /**
     * Whether the storage keeps the model in memory instead of a file.
     */
    private boolean inMemory;

    @Inject
    private DefinitionModuleLoader loader;

    @Inject
    private SurrogateModelTransformer transformer;

    @Getter
    private Space inputSpace;

    @Getter
    private Space outputSpace;

    /**
     * The space of the rows of the stored prediction pipeline, set when the model information is
     *   read.
     */
    private Space functionSpace;

    /**
     * Creates the storage. The loader and the transformer are injected.
     */
    public ONNXModelStorage() {
    }

    /**
     * Creates the storage with the given loader and transformer, e.g., for tests.
     */
    public ONNXModelStorage(final DefinitionModuleLoader loader, final SurrogateModelTransformer transformer) {
        this.loader = loader;
        this.transformer = transformer;
    }

    /**
     * Writes the model with its model information and creates the missing folders of the file.
     *
     * @param configuration The model information.
     * @param onnx The ONNX model.
     * @throws IllegalStateException if the file or its folder cannot be written.
     */
    public void store(final SurrogateConfiguration configuration, final OnnxConfiguration onnx) {
        log.info("Storing the ONNX model to {}.", source());
        if(!inMemory) {
            ModelFiles.createFolderOf(file);
            RunRecord.current().output(file.toPath());
        }

        final String json = SurrogateConfigurations.writer().writeValueAsString(configuration);
        final ModelProto.Builder model = onnx.getModel()
                                             .setGraph(onnx.getGraph())
                                             .setProducerName("EvoAl")
                                             .addMetadataProps(StringStringEntryProto.newBuilder()
                                                                                     .setKey(CONFIGURATION_KEY)
                                                                                     .setValue(json));
        producerVersion().ifPresent(model::setProducerVersion);

        if(inMemory) {
            content = model.build().toByteArray();
            return;
        }

        try(final OutputStream os = new FileOutputStream(file)) {
            model.build().writeTo(os);
        } catch(final IOException e) {
            throw new IllegalStateException("Failed to write the ONNX model file '" + source() + "'.", e);
        }
    }

    /**
     * @return EvoAl's version, if the module has one (not in unit tests).
     */
    private static Optional<String> producerVersion() {
        final Module module = ONNXModelStorage.class.getModule();

        return module.getDescriptor() == null ? Optional.empty() : module.getDescriptor().rawVersion();
    }

    /**
     * Opens the session and reads the model information, once.
     *
     * @throws IllegalStateException if the file cannot be loaded, its model information cannot be
     *   read, or its graph does not fit the features.
     */
    public void load() {
        if(session != null) {
            return;
        }

        log.info("Loading the ONNX model from {}.", source());
        if(inMemory && content == null) {
            throw new IllegalStateException("The ONNX model storage in memory has no model.");
        }
        if(!inMemory) {
            RunRecord.current().input(file.toPath());
        }

        OrtSession created = null;
        try(final OrtSession.SessionOptions options = sessionOptions()) {
            created = inMemory ? OrtEnvironment.getEnvironment().createSession(content, options)
                               : OrtEnvironment.getEnvironment().createSession(file.getPath(), options);

            final String json = created.getMetadata().getCustomMetadata().get(CONFIGURATION_KEY);
            if(json != null) {
                functionSpace = inputSpace.merge(outputSpace);
                final JsonMapper reader = SurrogateConfigurations.reader(loader, transformer, inputSpace, outputSpace,
                                                                         functionSpace);
                configuration = Optional.of(reader.readValue(json, SurrogateConfiguration.class));
            }

            checkGraph(created.getInputInfo().keySet(), created.getOutputInfo().keySet());

            // only a completely loaded file counts as loaded
            session = created;
        } catch(final OrtException e) {
            close(created);
            throw new IllegalStateException("Failed to load the ONNX model file '" + source() + "'.", e);
        } catch(final JacksonException e) {
            close(created);
            throw new IllegalStateException("Failed to read the model information of the ONNX model file '" + source()
                                            + "'.", e);
        } catch(final IllegalStateException e) {
            close(created);
            throw e;
        }
    }

    /**
     * Closes a session that was not loaded completely.
     */
    private static void close(final OrtSession session) {
        if(session == null) {
            return;
        }

        try {
            session.close();
        } catch(final OrtException e) {
            log.warn("Failed to close an ONNX session.", e);
        }
    }

    /**
     * @return The options of every session: one thread, operators one after the other.
     */
    static OrtSession.SessionOptions sessionOptions() throws OrtException {
        final OrtSession.SessionOptions options = new OrtSession.SessionOptions();
        options.setIntraOpNumThreads(1);
        options.setInterOpNumThreads(1);
        options.setExecutionMode(OrtSession.SessionOptions.ExecutionMode.SEQUENTIAL);

        return options;
    }

    /**
     * Checks that the graph has exactly one input per input feature and an output per output
     *   feature, each named after the feature.
     */
    private void checkGraph(final Set<String> inputs, final Set<String> outputs) {
        final List<String> missingInputs = missing(inputSpace, inputs);
        final List<String> unknownInputs = inputs.stream()
                                                 .filter(input -> isNoFeatureOf(inputSpace, input))
                                                 .sorted()
                                                 .toList();
        final List<String> missingOutputs = missing(outputSpace, outputs);

        if(!missingInputs.isEmpty() || !unknownInputs.isEmpty() || !missingOutputs.isEmpty()) {
            throw new IllegalStateException("The graph of the ONNX model file '" + source() + "' does not fit the "
                                            + "features: missing inputs " + missingInputs
                                            + ", inputs that are no input feature " + unknownInputs
                                            + ", missing outputs " + missingOutputs
                                            + ". The graph needs an input per input feature and an output per output"
                                            + " feature, named after the feature.");
        }
    }

    /**
     * @return Whether the space has no feature of the name.
     */
    private static boolean isNoFeatureOf(final Space space, final String name) {
        return space.stream()
                    .noneMatch(feature -> feature.getName().equals(name));
    }

    private static List<String> missing(final Space space, final Set<String> names) {
        return space.stream()
                    .map(EStructuralFeature::getName)
                    .filter(name -> !names.contains(name))
                    .toList();
    }

    /**
     * @return The session that runs the model, empty before the file is loaded.
     */
    public Optional<OrtSession> getSession() {
        return Optional.ofNullable(session);
    }

    /**
     * {@inheritDoc}
     * <p>
     * The names come from the model information in the metadata of the file, which is read
     *   without opening a session. A foreign model has none.
     */
    @Override
    public Optional<FeatureNames> readFeatureNames() {
        try {
            return readInformation().map(FeatureNames::of);
        } catch(final IOException | JacksonException | IllegalStateException e) {
            final String source = source();
            throw new IllegalStateException("Failed to read the features of the ONNX model file '" + source + "'.", e);
        }
    }

    /**
     * Reads the model type and the format revision of the model information, without opening a session and without
     *   reading the state, so that a reader can reject a file of another revision before it loads the model. A
     *   loaded file takes them from its model information.
     *
     * @return The model type and the format revision, empty for a foreign model.
     * @throws IllegalStateException if the file or its model information cannot be read.
     */
    public Optional<FormatRevision> readFormatRevision() {
        if(session != null) {
            return configuration.map(FormatRevision::of);
        }

        try {
            return readInformation().map(FormatRevision::of);
        } catch(final IOException | JacksonException | IllegalStateException e) {
            final String source = source();
            throw new IllegalStateException("Failed to read the format revision of the ONNX model file '" + source
                                            + "'.", e);
        }
    }

    /**
     * @return The model information in the metadata of the file as JSON tree, empty for a foreign model.
     * @throws IOException if the file cannot be read.
     * @throws IllegalStateException if a storage in memory has no model.
     */
    private Optional<JsonNode> readInformation() throws IOException {
        if(inMemory && content == null) {
            throw new IllegalStateException("The ONNX model storage in memory has no model.");
        }

        try(final InputStream is = inMemory ? new ByteArrayInputStream(content) : new FileInputStream(file)) {
            final ModelProto model = ModelProto.parseFrom(is);
            final JsonMapper mapper = JsonMapper.builder()
                                                .build();

            return model.getMetadataPropsList()
                        .stream()
                        .filter(property -> CONFIGURATION_KEY.equals(property.getKey()))
                        .findFirst()
                        .map(StringStringEntryProto::getValue)
                        .map(json -> mapper.readTree(json));
        }
    }

    @Override
    public String getModelName() {
        load();

        return configuration.map(SurrogateConfiguration::getName)
                            .orElse(FOREIGN_MODEL);
    }

    /**
     * @return The prediction pipeline of the model information, empty for a foreign model.
     * @throws IllegalStateException if the model information has no prediction pipeline.
     */
    @Override
    public Optional<PipelineDefinition> getPredictionPipeline() {
        load();

        if(configuration.isEmpty()) {
            return Optional.empty();
        }

        final PipelineDefinition pipeline = configuration.get().getPredictionPipeline();
        if(pipeline == null) {
            throw new IllegalStateException("The model file '" + source()
                                            + "' has no prediction pipeline. Train the model again.");
        }

        return Optional.of(pipeline);
    }

    @Override
    public Space getPipelineSpace() {
        load();

        return functionSpace != null ? functionSpace : ModelStorage.super.getPipelineSpace();
    }

    /**
     * @return The information of the output features, by feature name, empty for a foreign
     *   model.
     */
    public Map<String, List<Parameter>> getOutputParameters() {
        load();

        return configuration.map(SurrogateConfiguration::getOutputParameters).orElse(Map.of());
    }

    /**
     * @return The information of the input features, by feature name, empty for a foreign
     *   model.
     */
    public Map<String, List<Parameter>> getInputParameters() {
        load();

        return configuration.map(SurrogateConfiguration::getInputParameters).orElse(Map.of());
    }

    /**
     * Keeps the model in memory instead of a file: {@link #store} keeps the bytes of the model
     *   ({@link #getContent()}), {@link #setContent} gives them to {@link #load()}. Nothing is
     *   recorded as input or output of the run.
     *
     * @return The storage itself.
     */
    @Override
    public ONNXModelStorage keepInMemory() {
        this.inMemory = true;
        return this;
    }

    /**
     * @return The absolute model file, empty before {@link #setLocation(URI)}, e.g. for messages that name the file.
     *   A storage in memory has one if it holds a part of the file, e.g. of a multi-model.
     */
    public Optional<File> getFile() {
        return file == null ? Optional.empty() : Optional.of(file.getAbsoluteFile());
    }

    /**
     * @return The bytes of the stored model of a storage in memory, empty before it is stored.
     */
    public Optional<byte[]> getContent() {
        return Optional.ofNullable(content).map(byte[]::clone);
    }

    /**
     * Sets the bytes of the model of a storage in memory, e.g. a part read from the file of a
     *   multi-model.
     *
     * @throws IllegalStateException if the storage is not in memory.
     */
    public void setContent(final byte[] content) {
        if(!inMemory) {
            throw new IllegalStateException("Only a model storage in memory takes the bytes of its model directly.");
        }

        this.content = content.clone();
    }

    /**
     * @return The file of the model, or a note for a storage in memory, for messages.
     */
    private String source() {
        return inMemory ? "(in memory)" : String.valueOf(file);
    }

    @Override
    public String getStorageExtension() {
        return "onnx";
    }

    @Override
    public ModelStorage setLocation(final URI location) {
        this.file = new File(location.getPath());

        return this;
    }

    @Override
    public ModelStorage setSpaces(final Space inputSpace, final Space outputSpace) {
        this.inputSpace = inputSpace;
        this.outputSpace = outputSpace;

        return this;
    }
}
