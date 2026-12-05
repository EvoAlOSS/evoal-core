package de.evoal.surrogate.api.io;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.pipeline.PipelineDefinition;

import java.net.URI;
import java.util.Optional;

/**
 * <p>
 *   Base interface for storage locations for trained models. A model storage is some means
 *   to serialize a model and additional data, such as goodness of fit measures, training
 *   data, or so on.
 * </p>
 *
 * <p>
 *   The concrete implementations are created by {@link de.evoal.surrogate.api.training.ModelLearner}
 *   using {@link ModelStorageFactory}. The instance is then passed to a {@link ModelWriter}
 *   instance. The model writer is an adapter between a concrete model and a concrete storage
 *   type.
 * </p>
 *
 */
public interface ModelStorage {
    /**
     * @return The storage's input space.
     */
    public Space getInputSpace();

    /**
     * @return The CDI name of the model.
     */
    public String getModelName();

    /**
     * @return The storage's output space.
     */
    public Space getOutputSpace();

    /**
     * @return The file extension of the storage files.
     */
    public String getStorageExtension();

    /**
     * Sets the storage URI of the model.
     *
     * @param location The storage URI.
     *
     * @return The instance itself to allow fluent usage of the function.
     */
    ModelStorage setLocation(final URI location);

    /**
     * Sets the input and output space of the model storage.
     *
     * @param inputSpace The input space.
     * @param outputSpace The output space.
     * @return The model storage itself.
     */
    ModelStorage setSpaces(final Space inputSpace, final Space outputSpace);

    /**
     * Reads the names of the model's input and output features from the model file, without
     *   the spaces and without loading the model, e.g. to choose the spaces that the model is
     *   loaded with.
     *
     * @return The names in the order of the model file, empty if the file stores none (a foreign
     *   ONNX model).
     * @throws IllegalStateException if the model file cannot be read.
     */
    Optional<FeatureNames> readFeatureNames();

    /**
     * @return The executable prediction pipeline stored with the model, or empty for a storage
     *   that stores none (e.g. a foreign ONNX model).
     * @throws IllegalStateException if the storage should contain a pipeline but does not.
     */
    default Optional<PipelineDefinition> getPredictionPipeline() {
        return Optional.empty();
    }

    /**
     * @return The space of the rows of the prediction pipeline: the input and output features
     *   of the model.
     */
    default Space getPipelineSpace() {
        return getInputSpace().merge(getOutputSpace());
    }

    /**
     * Keeps the model in memory instead of a file, e.g. a part of a multi-model, which the file
     *   of the whole model holds. Nothing is recorded as input or output of the run.
     *
     * @return The storage itself.
     * @throws UnsupportedOperationException if the format cannot be kept in memory.
     */
    default ModelStorage keepInMemory() {
        throw new UnsupportedOperationException("The model storage '" + getStorageExtension() + "' cannot be kept in memory.");
    }
}
