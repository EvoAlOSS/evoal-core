package de.evoal.surrogate.api.io;

import java.util.ArrayList;
import java.util.List;

import lombok.NonNull;

import tools.jackson.databind.JsonNode;

/**
 * The names of the input and output features that a model file stores, in the order of the
 *   file. A model reads its inputs and writes its outputs in this order.
 *
 * @param inputs The names of the input features.
 * @param outputs The names of the output features.
 */
public record FeatureNames(@NonNull List<String> inputs, @NonNull List<String> outputs) {
    /**
     * Copies the lists, so that the names cannot change afterwards.
     */
    public FeatureNames {
        inputs = List.copyOf(inputs);
        outputs = List.copyOf(outputs);
    }

    /**
     * @param information The model information of a model file (the content of a PSON file).
     * @return The names of its {@code inputFeatures} and {@code outputFeatures}.
     * @throws IllegalStateException if the model information has no list of input or output
     *   features.
     */
    public static FeatureNames of(final @NonNull JsonNode information) {
        final List<String> inputs = names(information, "inputFeatures");
        final List<String> outputs = names(information, "outputFeatures");

        return new FeatureNames(inputs, outputs);
    }

    private static List<String> names(final JsonNode information, final String key) {
        final JsonNode list = information.get(key);
        if(list == null || !list.isArray()) {
            throw new IllegalStateException("The model information has no list '" + key + "'.");
        }

        final List<String> result = new ArrayList<>();
        list.forEach(name -> result.add(name.asString()));

        return result;
    }
}
