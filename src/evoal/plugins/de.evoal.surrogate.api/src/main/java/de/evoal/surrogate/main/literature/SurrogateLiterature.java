package de.evoal.surrogate.main.literature;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.literature.LiteratureContributor;
import de.evoal.core.api.utils.EvoAlShutDownException;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.Definition;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.models.core.utils.FQNProvider;
import de.evoal.pipeline.api.cdi.DefinitionModuleLoader;

import de.evoal.surrogate.api.io.ModelStorageFactory;
import de.evoal.surrogate.api.io.onnx.ONNXModelStorage;
import de.evoal.surrogate.protobuf.ModelProto;

/**
 * The literature of surrogate models.
 * <p>
 * A training run records the DL types of its configuration ({@link #trained(List)}), and the
 *   model file stores them as {@code definitions} ({@link #trainingDefinitions()}). A search or a
 *   pipeline that loads the model file (DL types {@value #SURROGATE_FUNCTION} and
 *   {@value #TRAINED_MODEL}) cites them, together with the model's own type ({@code name}) and the
 *   types of its prediction pipeline ({@code class-definition}). A model file without
 *   {@code definitions}, written before they were recorded, gives only these two. An ONNX model
 *   file stores the same information in its metadata. A foreign ONNX model has none.
 */
@ApplicationScoped
@Slf4j
public class SurrogateLiterature implements LiteratureContributor {
    /**
     * The attribute of the configurations with the model file.
     */
    private static final String MODEL_FILE = "model-file";

    /**
     * The DL type of a fitness function that predicts with a model file.
     */
    static final String SURROGATE_FUNCTION = "de.evoal.surrogate.optimisation.surrogate";

    /**
     * The DL type of a pipeline step that predicts with a model file.
     */
    static final String TRAINED_MODEL = "de.evoal.surrogate.pipeline.trained-model";

    @Inject
    private AttributeEvaluator evaluator;

    @Inject
    DefinitionModuleLoader loader;

    /**
     * The fully qualified names of the DL types of the training configuration.
     */
    private final List<String> trainingDefinitions = new ArrayList<>();

    /**
     * @param names The fully qualified names of DL types, e.g. those of a model file.
     * @return The DL types of the names that a DL module defines.
     * @throws EvoAlShutDownException If {@code evoal-lang} fails or a DL module has errors.
     */
    List<Definition> definitionsNamed(final Set<String> names) {
        loadModulesOf(names);

        return names.stream()
                    .map(this::findClassDefinition)
                    .flatMap(Optional::stream)
                    .map(Definition.class::cast)
                    .toList();
    }

    @Override
    public List<Definition> definitionsOf(final EObject configuration) {
        final String type = DynamicEClassProvider.dlTypeOf(configuration);
        if(!SURROGATE_FUNCTION.equals(type) && !TRAINED_MODEL.equals(type)) {
            return List.of();
        }

        final File modelFile = new File(evaluator.attributeToString(configuration, MODEL_FILE));
        if(!modelFile.isFile()) {
            log.warn("The model file '{}' does not exist, so its literature is not cited.", modelFile);
            return List.of();
        }

        try {
            final Optional<JsonNode> model = modelInformation(modelFile);
            if(model.isEmpty()) {
                log.debug("The ONNX model file '{}' is a foreign model without literature.", modelFile);
                return List.of();
            }

            final Set<String> names = namesIn(model.get());

            return definitionsNamed(names);
        } catch(final IllegalArgumentException | JacksonException | IOException e) {
            log.warn("Cannot read the literature of the model file '{}'.", modelFile, e);
            return List.of();
        }
    }

    /**
     * @return The DL type with the fully qualified name, from the DL module of the installed
     *   plugins. It is empty, with a warning, if no module defines it.
     * @throws EvoAlShutDownException If {@code evoal-lang} fails or the DL module has errors.
     */
    private Optional<ClassDefinition> findClassDefinition(final String name) {
        final Optional<String> moduleName = moduleOf(name);
        if(moduleName.isEmpty()) {
            return Optional.empty();
        }

        final String typeName = name.substring(moduleName.get().length() + 1);
        final String path = moduleName.get().replace('.', '/');
        final URI moduleUri = URI.createURI("classpath:/" + path + ".dl");

        try {
            final DefinitionModule module = loader.load(moduleUri);

            return module.getTypes()
                         .stream()
                         .filter(type -> typeName.equals(type.getName()))
                         .findFirst();
        } catch(final EvoAlShutDownException e) {
            throw e;
        } catch(final RuntimeException e) {
            log.warn("Cannot find the DL type '{}' of a model file, so its literature is not cited.", name, e);
            return Optional.empty();
        }
    }

    /**
     * Loads the DL modules of the types together, with one call of {@code evoal-lang}, so that the lookup of
     *   each type finds its module. If that fails, e.g. since a module is not found, each type is looked up
     *   by itself and a type that is not found is named with a warning.
     *
     * @param names The fully qualified names of DL types.
     * @throws EvoAlShutDownException If {@code evoal-lang} fails, its export cannot be read or a DL module has
     *   errors, so that the failure is not repeated for each type.
     */
    private void loadModulesOf(final Set<String> names) {
        final List<String> modules = names.stream()
                                          .map(SurrogateLiterature::moduleOf)
                                          .flatMap(Optional::stream)
                                          .distinct()
                                          .toList();
        try {
            loader.loadModules(modules);
        } catch(final EvoAlShutDownException e) {
            throw e;
        } catch(final RuntimeException e) {
            log.debug("Cannot load the DL modules {} together, each type is looked up by itself.", modules, e);
        }
    }

    /**
     * @return The model information of a model file: a PSON file is the model information, an
     *   ONNX file stores it in its metadata. It is empty for an ONNX file without it (a foreign model).
     * @throws IllegalArgumentException if the file name has no extension.
     */
    static Optional<JsonNode> modelInformation(final File modelFile) throws IOException {
        final JsonMapper mapper = JsonMapper.builder().build();
        final String format = ModelStorageFactory.extensionOf(modelFile.toURI());
        if(!"onnx".equals(format)) {
            return Optional.of(mapper.readTree(modelFile));
        }

        try(final InputStream is = new FileInputStream(modelFile)) {
            return ModelProto.parseFrom(is)
                             .getMetadataPropsList()
                             .stream()
                             .filter(entry -> ONNXModelStorage.CONFIGURATION_KEY.equals(entry.getKey()))
                             .findFirst()
                             .map(entry -> mapper.readTree(entry.getValue()));
        }
    }

    /**
     * @param name The fully qualified name of a DL type, e.g. {@code de.evoal.surrogate.smile.'knn'}.
     * @return The name of its module, empty for a name without one.
     */
    static Optional<String> moduleOf(final String name) {
        final int index = name.lastIndexOf('.');

        return index <= 0 ? Optional.empty() : Optional.of(name.substring(0, index));
    }

    /**
     * @return The fully qualified DL type names of a model file: {@code name}, the
     *   {@code definitions} and every {@code class-definition} of the prediction pipeline.
     */
    static Set<String> namesIn(final JsonNode model) {
        final Set<String> names = new LinkedHashSet<>();

        final JsonNode name = model.get("name");
        if(name != null && name.isString()) {
            names.add(name.asString());
        }

        final JsonNode definitions = model.get("definitions");
        if(definitions != null && definitions.isArray()) {
            definitions.forEach(definition -> names.add(definition.asString()));
        }

        final JsonNode pipeline = model.get("predictionPipeline");
        if(pipeline != null) {
            pipeline.findValues("class-definition")
                    .forEach(definition -> names.add(definition.asString()));
        }

        return names;
    }

    /**
     * Records the definitions of the training configuration.
     *
     * @param definitions The DL types and declarations whose literature the training uses.
     */
    public void trained(final @NonNull List<Definition> definitions) {
        final FQNProvider names = new FQNProvider();

        trainingDefinitions.clear();
        definitions.stream()
                   .filter(ClassDefinition.class::isInstance)
                   .map(ClassDefinition.class::cast)
                   .map(names::get)
                   .distinct()
                   .forEach(trainingDefinitions::add);
    }

    /**
     * @return The fully qualified names of the DL types of the training configuration, empty
     *   outside of a training run.
     */
    public List<String> trainingDefinitions() {
        return List.copyOf(trainingDefinitions);
    }
}
