package de.evoal.surrogate.simple.regression;

import java.util.List;

import lombok.NonNull;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

/**
 * The only input or the only output of a regression model.
 *
 * @param model The DL type of the model without its module, for the messages.
 * @param role {@code input} or {@code output}, for the messages.
 * @param feature The feature.
 */
record RegressionVariable(@NonNull String model, @NonNull String role, @NonNull EStructuralFeature feature) {
    /**
     * @return The name of the feature.
     */
    String name() {
        return feature.getName();
    }

    /**
     * @param model The DL type of the model without its module.
     * @param role {@code input} or {@code output}.
     * @param space The inputs or the outputs of the model.
     * @return The only feature of the space.
     * @throws IllegalArgumentException naming the model and the features if the space does not have exactly one.
     */
    static RegressionVariable of(final @NonNull String model, final @NonNull String role, final @NonNull Space space) {
        final List<EStructuralFeature> features = List.copyOf(space);
        if(features.size() != 1) {
            final List<String> names = features.stream()
                                               .map(EStructuralFeature::getName)
                                               .toList();
            throw new IllegalArgumentException("The model '" + model + "' needs exactly one " + role + ", but has the "
                                               + role + "s " + names + ".");
        }

        return new RegressionVariable(model, role, features.getFirst());
    }

    /**
     * @param row A row of the training data or a candidate.
     * @return The value of the feature.
     * @throws IllegalArgumentException naming the model and the feature if the row has no value for the feature, or one
     *   that is not a finite number.
     */
    double valueOf(final @NonNull TypedEObject row) {
        if(!row.eIsSet(feature)) {
            throw new IllegalArgumentException("The " + role + " '" + name() + "' of the model '" + model
                                               + "' has no value.");
        }

        final double value = row.eGetAsDouble(feature);
        if(!Double.isFinite(value)) {
            throw new IllegalArgumentException("The " + role + " '" + name() + "' of the model '" + model + "' is "
                                               + value + ", but the model needs a finite number.");
        }

        return value;
    }
}
