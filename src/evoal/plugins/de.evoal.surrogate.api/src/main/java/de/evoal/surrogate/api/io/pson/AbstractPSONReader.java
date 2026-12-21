package de.evoal.surrogate.api.io.pson;

import java.util.Collection;
import java.util.List;

import lombok.Getter;
import lombok.NonNull;
import lombok.Setter;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.models.core.ecore.Space;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.io.ModelReader;

/**
 * Base of the readers of PSON model files, which create a model from the state that the file stores.
 *
 * @param <F> The model.
 * @param <T> The storage of the model.
 */
public abstract class AbstractPSONReader<F extends ModelFunction, T extends PSONModelStorage>
        implements ModelReader<F, T> {
    /**
     * The input space.
     */
    @Getter
    private Space input;

    /**
     * The output space.
     */
    @Getter
    private Space output;

    /**
     * The storage to load data from.
     */
    @Setter
    protected T storage;

    /**
     * @param storage The storage of a model.
     * @return The model for a message, {@code model file '<file>'} or {@code model in memory}.
     */
    protected static String describe(final @NonNull PSONModelStorage storage) {
        return storage.getFile()
                      .map(file -> "model file '" + file + "'")
                      .orElse("model in memory");
    }

    @Override
    public Collection<Parameter> getInputFeatureInformation(final EStructuralFeature feature) {
        return storage.getConfiguration()
                      .get()
                      .getInputParameters()
                      .getOrDefault(feature.getName(), List.of());
    }

    @Override
    public Collection<Parameter> getOutputFeatureInformation(final EStructuralFeature feature) {
        return storage.getConfiguration()
                      .get()
                      .getOutputParameters()
                      .getOrDefault(feature.getName(), List.of());
    }

    /**
     * Reads an entry of the state of a model and loads the model file if it is not loaded yet.
     *   The method is static, since the readers extend the raw type, which would erase the type of the result.
     *
     * @param storage The storage of the model.
     * @param name The name of the entry.
     * @param type The type of its value.
     * @param <V> The type of the value.
     * @return The value of the entry.
     * @throws IllegalStateException naming the model file and the entry if the entry is missing or its value has
     *   another type.
     */
    protected static <V> V readStateEntry(final @NonNull PSONModelStorage storage, final @NonNull String name,
                                          final @NonNull Class<V> type) {
        storage.load();

        final String model = describe(storage);
        final Object value = storage.getConfiguration()
                                    .orElseThrow()
                                    .getState()
                                    .stream()
                                    .filter(parameter -> name.equals(parameter.getName()))
                                    .map(Parameter::getValue)
                                    .findFirst()
                                    .orElseThrow(() -> new IllegalStateException("The " + model + " has no entry '"
                                                                                 + name + "' in its state. Train the "
                                                                                 + "model again."));

        if(!type.isInstance(value)) {
            final String actualType = value.getClass().getSimpleName();
            final String neededType = type.getSimpleName();
            throw new IllegalStateException("The entry '" + name + "' in the state of the " + model + " has the type "
                                            + actualType + ", but needs " + neededType + ". Train the model again.");
        }

        return type.cast(value);
    }

    @Override
    public void setSpace(final @NonNull Space input, final @NonNull Space output) {
        this.input = input;
        this.output = output;
    }
}
