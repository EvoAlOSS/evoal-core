package de.evoal.surrogate.api.io.pson;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.SortedSet;
import java.util.TreeSet;

import lombok.Getter;
import lombok.NonNull;
import lombok.Setter;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.models.core.ecore.Space;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.io.FormatRevision;
import de.evoal.surrogate.api.io.ModelReader;

/**
 * Base of the readers of PSON model files, which create a model from the state that the file stores. The reader
 *   first checks the format revision of the file ({@link SurrogateConfiguration#getFormatRevision()}), before it
 *   reads the state, so that a file of another revision stops with an error that asks to train the model again
 *   instead of loading as a wrong model or failing on an entry of the old format.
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

    /**
     * The revision of the format in which the model type stores its state, the same number as
     *   {@link de.evoal.surrogate.api.io.AbstractModelWriter#getFormatRevision()} of the model type, which says when
     *   to raise it.
     *
     * @return The format revision that the reader reads, {@link SurrogateConfiguration#FIRST_FORMAT_REVISION} unless
     *   the model type raised it.
     */
    public int getFormatRevision() {
        return SurrogateConfiguration.FIRST_FORMAT_REVISION;
    }

    /**
     * @return The format revisions that the reader reads: by default only {@link #getFormatRevision()}. A reader that
     *   still reads an older revision overrides it, and the error for another revision names them all.
     */
    public SortedSet<Integer> getReadableFormatRevisions() {
        return new TreeSet<>(List.of(getFormatRevision()));
    }

    /**
     * The advice that the error for a format revision that the reader does not read appends, e.g. which preparation
     *   step the model needs since the format changed. By default there is none. The reader of a {@code 'multi-model'} also
     *   appends the advice of the reader of a part.
     *
     * @param revision The format revision of the model file, not one of {@link #getReadableFormatRevisions()}.
     * @return The advice, a sentence, or empty for none.
     */
    public Optional<String> adviceForRevision(final int revision) {
        return Optional.empty();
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
     * Checks the model file after its format revision and before its state is deserialised. By default it checks
     *   nothing. The reader of a multi-model checks the format revisions of its parts here, so that a part of another
     *   revision stops before its state is deserialised as well.
     *
     * @throws IllegalStateException naming the model file if the reader cannot read the file.
     */
    protected void checkBeforeLoading() {
    }

    /**
     * Checks the format revision of the model file before its state is read ({@link #checkBeforeLoading()} as well),
     *   then loads the model file if it is not loaded yet and reads the model.
     *
     * @return The model.
     * @throws IllegalStateException naming the model file, the model type, the revision of the file and the revisions
     *   that the reader reads, followed by {@link #adviceForRevision(int)}, if the reader does not read the format
     *   revision of the file.
     */
    @Override
    public final @NonNull F load() {
        final FormatRevision stored = storage.readFormatRevision();
        final String model = describe(storage);
        stored.requireReadable(model, getReadableFormatRevisions(), this::adviceForRevision);
        checkBeforeLoading();

        storage.load();

        return read(stored.revision());
    }

    /**
     * Reads the model from the state of the loaded model file.
     *
     * @param revision The format revision of the file, one of {@link #getReadableFormatRevisions()}.
     * @return The model.
     * @throws IllegalStateException naming the model file if the state does not describe a model.
     */
    protected abstract @NonNull F read(final int revision);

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
