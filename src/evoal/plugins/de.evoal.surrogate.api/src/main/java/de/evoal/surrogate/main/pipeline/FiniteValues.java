package de.evoal.surrogate.main.pipeline;

import lombok.NonNull;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

/**
 * The check that the values a model learns from or predicts from are finite numbers, for every model type. A
 *   training value or a prepared input that is NaN or infinite would give the model a NaN or a meaningless
 *   prediction without a message. Such a value often comes from a preparation step, for example a logarithm of 0,
 *   so the message points to the data preparation. An unset value is not checked: the learners leave an incomplete
 *   row out, and {@code PredictionPipeline} rejects an unset input before the prediction.
 * <p>
 * {@code 'model-learner'} checks the training rows. The inputs of a prediction are checked wherever a model gets
 *   them after the preparation steps: in {@code 'model-prediction'} of a stored prediction pipeline, and in
 *   {@code PredictionPipeline} for the implicit pipeline of a foreign ONNX model and for the prepared inputs that
 *   {@code PredictionPipeline.prepare} gives to the callers that apply the model themselves.
 */
public final class FiniteValues {
    /**
     * The side note of every message.
     */
    static final String SIDE_NOTE = "This may be a result of the data preparation.";

    private FiniteValues() {
    }

    /**
     * Checks the values of a row of the training data, after the preparation steps.
     *
     * @param model The model type, its qualified DL type.
     * @param role {@code input} or {@code output}, for the message.
     * @param features The inputs or the outputs of the model.
     * @param row The row.
     * @throws IllegalArgumentException naming the model, the feature and the value if a value is not a finite number.
     */
    static void requireFiniteTrainingValues(final @NonNull String model, final @NonNull String role,
                                            final @NonNull Space features, final @NonNull TypedEObject row) {
        for(final EStructuralFeature feature : features) {
            if(isNotFinite(row, feature)) {
                final String name = feature.getName();
                final Object value = row.eGet(feature);
                throw new IllegalArgumentException("The " + role + " '" + name + "' of a training row of the model '"
                                                   + model + "' is " + value + ", but the model needs a finite "
                                                   + "number. " + SIDE_NOTE);
            }
        }
    }

    /**
     * Checks the inputs of a prediction, after the preparation steps and right before the model gets them.
     *
     * @param model The model type, its qualified DL type.
     * @param inputs The inputs of the model.
     * @param row The row with the prepared inputs.
     * @throws IllegalArgumentException naming the model, the input and the value if an input is not a finite number.
     */
    public static void requireFiniteInputs(final @NonNull String model, final @NonNull Space inputs,
                                           final @NonNull TypedEObject row) {
        for(final EStructuralFeature feature : inputs) {
            if(isNotFinite(row, feature)) {
                final String name = feature.getName();
                final Object value = row.eGet(feature);
                throw new IllegalArgumentException("The input '" + name + "' of the model '" + model + "' is "
                                                   + value + ", but the model needs a finite number. " + SIDE_NOTE);
            }
        }
    }

    /**
     * @return Whether the row has a floating-point value of the feature that is NaN or infinite. Other values, such
     *   as integers, are always finite.
     */
    private static boolean isNotFinite(final TypedEObject row, final EStructuralFeature feature) {
        if(!row.eIsSet(feature)) {
            return false;
        }

        final Object value = row.eGet(feature);
        final boolean isNonFiniteDouble = value instanceof Double number && !Double.isFinite(number);
        final boolean isNonFiniteFloat = value instanceof Float number && !Float.isFinite(number);

        return isNonFiniteDouble || isNonFiniteFloat;
    }
}
