package de.evoal.surrogate.api.io.onnx;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.SortedSet;
import java.util.TreeSet;

import lombok.Getter;
import lombok.NonNull;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.models.core.ecore.Space;
import de.evoal.surrogate.api.io.ModelReader;
import de.evoal.surrogate.api.io.ModelStorage;
import de.evoal.surrogate.api.io.pson.Parameter;
import de.evoal.surrogate.api.io.pson.SurrogateConfiguration;

/**
 * Base of the readers of ONNX model files. The model runs in ONNX Runtime; the feature
 *   information comes from the model information of the file. The reader of a model type
 *   (named {@code <model>-reader-onnx}) usually needs no code of its own.
 * <p>
 * Before the model is loaded, the reader checks the format revision of the model information
 *   ({@link SurrogateConfiguration#getFormatRevision()}) as a PSON reader does, so that a file of
 *   another revision stops with an error that asks to train the model again. A foreign model has no
 *   model information and so no revision to check.
 * <p>
 * The reader implements the raw {@link ModelReader}: the readers are looked up by name as raw
 *   {@code ModelReader}, and CDI does not find a bean whose type has concrete type arguments.
 */
@SuppressWarnings("rawtypes")
public abstract class AbstractONNXReader implements ModelReader {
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
    protected ONNXModelStorage storage;

    /**
     * The revision of the format in which the model type stores its graph and state, the same number as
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
    public void setSpace(final @NonNull Space input, final @NonNull Space output) {
        this.input = input;
        this.output = output;
    }

    @Override
    public void setStorage(final @NonNull ModelStorage storage) {
        this.storage = (ONNXModelStorage) storage;
    }

    @Override
    public Collection<Parameter> getOutputFeatureInformation(final EStructuralFeature feature) {
        return storage.getOutputParameters().getOrDefault(feature.getName(), List.of());
    }

    @Override
    public Collection<Parameter> getInputFeatureInformation(final EStructuralFeature feature) {
        return storage.getInputParameters().getOrDefault(feature.getName(), List.of());
    }

    /**
     * Checks the format revision of the model information, then loads the model.
     *
     * @return The model.
     * @throws IllegalStateException naming the model file, the model type, the revision of the file and the revisions
     *   that the reader reads, followed by {@link #adviceForRevision(int)}, if the reader does not read the format
     *   revision of the file.
     */
    @Override
    public final @NonNull ONNXFunction load() {
        final String model = storage.getFile()
                                    .map(file -> "model file '" + file + "'")
                                    .orElse("model in memory");
        final SortedSet<Integer> readable = getReadableFormatRevisions();
        storage.readFormatRevision()
               .ifPresent(stored -> stored.requireReadable(model, readable, this::adviceForRevision));

        storage.load();

        return createFunction(storage);
    }

    /**
     * @return The function of the loaded model, with the name of the model information.
     */
    protected ONNXFunction createFunction(final ONNXModelStorage storage) {
        return new ONNXFunction(storage.getModelName(), getInput(), getOutput(), storage.getSession().orElseThrow());
    }
}
