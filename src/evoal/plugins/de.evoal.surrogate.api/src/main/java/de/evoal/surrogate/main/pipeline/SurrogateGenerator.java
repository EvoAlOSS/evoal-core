package de.evoal.surrogate.main.pipeline;

import java.io.File;
import java.util.List;
import java.util.Optional;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.pipeline.api.model.PipelineComponentImpl;

import de.evoal.surrogate.api.cdi.SurrogateProducer;
import de.evoal.surrogate.api.function.ModelFunctionData;
import de.evoal.surrogate.api.io.FeatureNames;
import de.evoal.surrogate.api.io.ModelSpaces;
import de.evoal.surrogate.api.io.ModelSpaces.Origin;

/**
 * The generator step {@code 'trained-model'}: predicts the outputs of each row with a trained
 *   model. The step reads the model's inputs and writes the model's outputs.
 */
@Dependent
@Named("de.evoal.surrogate.pipeline.trained-model")
@Slf4j
public class SurrogateGenerator extends PipelineComponentImpl {

    @Inject
    private AttributeHelper attribute;

    private ModelFunctionData function;

    @Inject
    private SurrogateProducer producer;

    @Override
    public @NonNull TypedEObject apply(final @NonNull TypedEObject object) {
        function.predict(object, object);

        return object;
    }

    /**
     * Loads the model of the {@code 'model-file'}. The step's {@code reads} and {@code writes}
     *   must name exactly the inputs and outputs of the model, in any order. The model reads and
     *   writes them in the order of the model file, as the surrogate of a search does. A foreign
     *   ONNX model stores no features, so its features are taken as configured.
     *
     * @throws IllegalArgumentException if the model file cannot be read, or the reads and writes
     *   do not name the model's features.
     */
    @Override
    public SurrogateGenerator init(final EObject configuration) throws InitializationException {
        final String surrogateConfiguration = attribute.lookup(configuration, "model-file");
        final File file = new File(surrogateConfiguration);
        log.info("Loading configuration from {}", surrogateConfiguration);

        final Space reads = getReads();
        final Space writes = getWrites();
        final Optional<FeatureNames> stored = producer.featureNames(file);
        final Optional<List<String>> storedInputs = stored.map(FeatureNames::inputs);
        final Optional<List<String>> storedOutputs = stored.map(FeatureNames::outputs);
        final List<String> inputNames = ModelSpaces.namesOf(reads);
        final List<String> outputNames = ModelSpaces.namesOf(writes);
        final Origin inputOrigin = new Origin("'trained-model' step", file, "reads", "reads");
        final Origin outputOrigin = new Origin("'trained-model' step", file, "writes", "writes");

        final Space inputSpace = ModelSpaces.modelSpace(inputOrigin, inputNames, storedInputs, reads);
        final Space outputSpace = ModelSpaces.modelSpace(outputOrigin, outputNames, storedOutputs, writes);
        function = producer.load(file, inputSpace, outputSpace);

        return this;
    }
}
