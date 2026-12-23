package de.evoal.surrogate.smile;

import java.util.Map;
import java.util.Optional;

import lombok.NonNull;

import de.evoal.surrogate.api.io.pson.AbstractPSONReader;
import de.evoal.surrogate.api.io.pson.PSONModelStorage;

/**
 * Base of the PSON readers of surrogate.smile, whose model files store the model in the state entry
 *   {@value #MODEL}, a dictionary with nested dictionaries. The reader reads the nested entries with
 *   {@link Entries}, whose errors name the model file and the path of the entry, e.g. {@code model/regression/weights}.
 */
@SuppressWarnings("rawtypes")
public abstract class AbstractSmilePSONReader extends AbstractPSONReader {
    /**
     * The state entry of the model.
     */
    public static final String MODEL = "model";

    /**
     * @param storage The storage of the model.
     * @return The entries of the model.
     * @throws IllegalStateException naming the model file if its state has no entry {@value #MODEL} or the entry is
     *   no dictionary.
     */
    protected static Entries readModel(final @NonNull PSONModelStorage storage) {
        final Map<?, ?> values = readStateEntry(storage, MODEL, Map.class);
        final String model = describe(storage);

        return new Entries(model, MODEL, values);
    }

    /**
     * The entries of a dictionary in the state of a model file.
     *
     * @param model The model for messages, e.g. {@code model file '<file>'}.
     * @param path The path of the dictionary in the state, e.g. {@code model/regression}.
     * @param values The entries of the dictionary.
     */
    public record Entries(@NonNull String model, @NonNull String path, @NonNull Map<?, ?> values) {
        /**
         * @param key The name of the entry.
         * @param type The type of its value.
         * @param <V> The type of the value.
         * @return The value of the entry, empty if the entry is missing, e.g. an entry that older model files lack.
         * @throws IllegalStateException naming the model file and the path of the entry if its value has another
         *   type.
         */
        public <V> Optional<V> find(final @NonNull String key, final @NonNull Class<V> type) {
            final Object value = values.get(key);
            if(value == null) {
                return Optional.empty();
            }

            if(!type.isInstance(value)) {
                final String actualType = value.getClass()
                                               .getSimpleName();
                final String neededType = type.getSimpleName();
                throw new IllegalStateException("The entry '" + path + "/" + key + "' of the " + model + " has the "
                                                + "type " + actualType + ", but needs " + neededType + ". Train the "
                                                + "model again.");
            }

            return Optional.of(type.cast(value));
        }

        /**
         * @param key The name of the entry.
         * @param type The type of its value.
         * @param <V> The type of the value.
         * @return The value of the entry.
         * @throws IllegalStateException naming the model file and the path of the entry if the entry is missing or its
         *   value has another type.
         */
        public <V> V get(final @NonNull String key, final @NonNull Class<V> type) {
            return find(key, type).orElseThrow(() -> new IllegalStateException("The " + model + " has no entry '"
                                                                               + path + "/" + key + "'. Train the "
                                                                               + "model again."));
        }

        /**
         * @param key The name of an entry whose value is a dictionary.
         * @return The entries of the dictionary.
         * @throws IllegalStateException naming the model file and the path of the entry if the entry is missing or its
         *   value is no dictionary.
         */
        public Entries nested(final @NonNull String key) {
            final Map<?, ?> nested = get(key, Map.class);
            final String nestedPath = path + "/" + key;

            return new Entries(model, nestedPath, nested);
        }
    }
}
