package de.evoal.surrogate.api.io.pson;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.Optional;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.Getter;
import lombok.NonNull;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import de.evoal.core.api.provenance.RunRecord;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.pipeline.api.cdi.DefinitionModuleLoader;

import de.evoal.surrogate.api.io.FeatureNames;
import de.evoal.surrogate.api.io.ModelFiles;
import de.evoal.surrogate.api.io.ModelStorage;
import de.evoal.surrogate.main.internal.SurrogateModelTransformer;

@Dependent
@Named("pson")
@Slf4j
public class PSONModelStorage implements ModelStorage {
    @Getter
    private Optional<SurrogateConfiguration> configuration = Optional.empty();

    private File file;

    /**
     * Whether the storage keeps the model in memory instead of a file, e.g. a part of a
     *   multi-model, which the file of the whole model holds.
     */
    private boolean inMemory;

    @Getter
    private Space inputSpace;

    @Inject
    private DefinitionModuleLoader loader;

    @Inject
    private SurrogateModelTransformer transformer;

    @Getter
    private Space outputSpace;

    /**
     * The space of the rows of the stored prediction pipeline, set when the file is loaded.
     */
    private Space functionSpace;

    /**
     * @return The absolute model file, empty for a storage in memory or before
     *   {@link #setLocation(URI)}, e.g. for messages that name the file.
     */
    public Optional<File> getFile() {
        return inMemory || file == null ? Optional.empty() : Optional.of(file.getAbsoluteFile());
    }

    /**
     * Keeps the model in memory instead of a file: {@link #store} keeps the configuration,
     *   {@link #setConfiguration} gives it to the readers. Nothing is recorded as input or
     *   output of the run.
     *
     * @return The storage itself.
     */
    @Override
    public PSONModelStorage keepInMemory() {
        this.inMemory = true;
        return this;
    }

    /**
     * Sets the configuration of a storage in memory, e.g. a part read from the file of a
     *   multi-model.
     *
     * @throws IllegalStateException if the storage is not in memory.
     */
    public void setConfiguration(final @NonNull SurrogateConfiguration configuration) {
        if(!inMemory) {
            throw new IllegalStateException("Only a model storage in memory takes its configuration directly.");
        }

        this.functionSpace = inputSpace.merge(outputSpace);
        this.configuration = Optional.of(configuration);
    }

    /**
     * Writes the configuration into the model file and creates its missing folders. A storage in memory
     *   keeps it.
     *
     * @throws IllegalStateException if the folder of the file cannot be created.
     */
    @SneakyThrows
    public void store(final SurrogateConfiguration configuration) {
        if(inMemory) {
            this.configuration = Optional.of(configuration);
            return;
        }

        log.info("Storing predictive configuration from {}.", file);
        ModelFiles.createFolderOf(file);
        RunRecord.current().output(file.toPath());

        SurrogateConfigurations.writer()
                               .writeValue(file, configuration);
    }

    @Override
    public String getStorageExtension() {
        return "pson";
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

    @SneakyThrows
    public void load() {
        if(configuration.isPresent()) {
            return;
        }
        if(inMemory) {
            throw new IllegalStateException("The model storage in memory has no configuration.");
        }

        log.info("Loading predictive configuration from {}.", file);
        RunRecord.current().input(file.toPath());

        try(final InputStream is = new FileInputStream(file)) {
            functionSpace = inputSpace.merge(outputSpace);
            final SurrogateConfiguration configuration =
                    SurrogateConfigurations.reader(loader, transformer, inputSpace, outputSpace, functionSpace)
                                           .readValue(is, SurrogateConfiguration.class);

            this.configuration = Optional.of(configuration);
        } catch (final IOException e) {
            log.error("Failed to load predictive configuration from {}.", file, e);

            throw new IllegalStateException("Failed to load predictive configuration from " + file);
        }
    }

    /**
     * {@inheritDoc}
     * <p>
     * The names are the {@code inputFeatures} and {@code outputFeatures} of the file, or of the
     *   configuration of a storage in memory.
     */
    @Override
    public Optional<FeatureNames> readFeatureNames() {
        if(configuration.isPresent()) {
            return configuration.map(c -> new FeatureNames(c.getInputFeatures(), c.getOutputFeatures()));
        }
        if(inMemory) {
            throw new IllegalStateException("The model storage in memory has no configuration.");
        }

        try {
            return Optional.of(FeatureNames.of(JsonMapper.builder().build().readTree(file)));
        } catch(final JacksonException | IllegalStateException e) {
            throw new IllegalStateException("Failed to read the features of the model file '" + file + "'.", e);
        }
    }

    @Override
    public String getModelName() {
        load();
        return configuration.get().getName();
    }

    /**
     * @throws IllegalStateException if the model file has no prediction pipeline.
     */
    @Override
    public Optional<PipelineDefinition> getPredictionPipeline() {
        load();
        final PipelineDefinition pipeline = configuration.get().getPredictionPipeline();
        if(pipeline == null) {
            throw new IllegalStateException("The model file '" + file
                                            + "' has no prediction pipeline. Train the model again.");
        }

        return Optional.of(pipeline);
    }

    @Override
    public Space getPipelineSpace() {
        load();
        return functionSpace;
    }
}
