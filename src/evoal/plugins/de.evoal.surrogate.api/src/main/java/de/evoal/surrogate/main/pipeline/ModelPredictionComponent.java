package de.evoal.surrogate.main.pipeline;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.pipeline.api.model.PipelineComponent;
import de.evoal.pipeline.api.model.PipelineComponentImpl;

import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.ModelFunctionData;
import de.evoal.surrogate.api.function.PredictionPipeline;

/**
 * The step {@code 'model-prediction'}: applies the model function of the pipeline's context
 *   to the row. The row has passed the preparation steps, so the step checks the inputs that the
 *   model itself sees, for every model type.
 */
@Dependent
@Slf4j
@Named("de.evoal.surrogate.pipeline.model-prediction")
public class ModelPredictionComponent extends PipelineComponentImpl {
    private ModelFunctionData memento;

    /**
     * {@inheritDoc}
     * <p>
     * The model's output features are {@linkplain PredictionPipeline#clearOutputs cleared}
     *   before the model runs, so an output that the row already held (e.g. a value of the
     *   training data) and the model does not write is an error, not a prediction.
     *
     * @throws IllegalArgumentException naming the model, the input and the value if an input of
     *   the model is not a finite number after the preparation steps.
     * @throws IllegalStateException if the model did not set one of its output features, see
     *   {@link PredictionPipeline#requireOutputsSet}.
     */
    @Override
    public @NonNull TypedEObject apply(final @NonNull TypedEObject object) {
        log.debug("Applying model prediction to {}.", object);
        final ModelFunction function = memento.function();
        final String model = function.getModelName();
        final Space inputs = function.getInput();
        FiniteValues.requireFiniteInputs(model, inputs, object);

        PredictionPipeline.clearOutputs(function, object);
        function.apply(object, object);
        PredictionPipeline.requireOutputsSet(function, object);

        return object;
    }

    /**
     * {@inheritDoc}
     * <p>
     * The step only calls the model function, so it is thread-safe iff the function is.
     */
    @Override
    public boolean isThreadSafe() {
        return memento != null && memento.function().isThreadSafe();
    }


    @Override
    public PipelineComponent setContext(final @NonNull InterpreterState context) {
        super.setContext(context);

        log.info("Fetching model function from pipeline context.");

        memento = (ModelFunctionData) context.getByName("model-function");

        return this;
    }
}