package de.evoal.surrogate.api.function;

import java.util.Map;
import java.util.Optional;

import lombok.NonNull;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.surrogate.api.io.ModelReader;
import de.evoal.surrogate.api.io.ModelWriter;

/**
 * A model function with its reader, its writer, its executable prediction pipeline and the means
 *   of the outputs it learned from.
 *
 * @param function The model function.
 * @param reader Reads the information stored with the model.
 * @param writer Writes the model and its information.
 * @param pipeline The prediction pipeline that every prediction runs.
 * @param trainingMeans Output feature → mean of the rows the model learned from, in the original
 *   unit of the feature. Empty for a model that is loaded from a file, which does not store them.
 */
public record ModelFunctionData(ModelFunction function, Optional<ModelReader> reader, Optional<ModelWriter> writer,
                                PredictionPipeline pipeline, Map<EStructuralFeature, Double> trainingMeans) {
    /**
     * Creates the data of a model without stored prediction pipeline: it predicts with the
     *   model function only.
     */
    public ModelFunctionData(final ModelFunction function, final Optional<ModelReader> reader,
                             final Optional<ModelWriter> writer) {
        this(function, reader, writer, PredictionPipeline.implicit(function));
    }

    /**
     * Creates the data of a model without the means of its training rows.
     */
    public ModelFunctionData(final ModelFunction function, final Optional<ModelReader> reader,
                             final Optional<ModelWriter> writer,
                             final PredictionPipeline pipeline) {
        this(function, reader, writer, pipeline, Map.of());
    }

    /**
     * @param pipeline The executable prediction pipeline.
     * @return The same model with the given pipeline.
     */
    public ModelFunctionData withPipeline(final @NonNull PredictionPipeline pipeline) {
        return new ModelFunctionData(function, reader, writer, pipeline, trainingMeans);
    }

    /**
     * @param means Output feature → mean of the rows the model learned from, in the original unit.
     * @return The same model with the given means.
     */
    public ModelFunctionData withTrainingMeans(final @NonNull Map<EStructuralFeature, Double> means) {
        return new ModelFunctionData(function, reader, writer, pipeline, Map.copyOf(means));
    }

    /**
     * Predicts through the prediction pipeline, see {@link PredictionPipeline#predict}.
     *
     * @param input An object with the input features of the model.
     * @param output The object that receives the output features of the model.
     */
    public void predict(final @NonNull TypedEObject input, final @NonNull TypedEObject output) {
        pipeline.predict(input, output);
    }
}
