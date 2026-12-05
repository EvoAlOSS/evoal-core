package de.evoal.surrogate.api.io;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.models.core.ecore.Space;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import jakarta.enterprise.context.ApplicationScoped;
import java.net.URI;
import java.util.Optional;

/**
 * Creates the storages of model files. The format of a storage is its file extension, and the
 *   storage of a format is the bean of that name (e.g. {@code pson}, {@code onnx}).
 */
@ApplicationScoped
@Slf4j
public class ModelStorageFactory {
    /**
     * Creates a model storage for reading or writing from the given location.
     *
     * @param location The location to use.
     * @return A valid model storage.
     */
    public @NonNull ModelStorage create(final  @NonNull URI location, final @NonNull Space inputSpace, final @NonNull Space outputSpace) {
        final String filetype = extensionOf(location);

        log.info("Creating model storage for type '{}'.", filetype);

        return BeanFactory.create(filetype, ModelStorage.class)
                          .setLocation(location)
                          .setSpaces(inputSpace, outputSpace);
    }

    /**
     * Reads the names of the input and output features that a model file stores, without
     *   loading the model.
     *
     * @param location The location of the model file.
     * @return The names in the order of the model file, empty if the file stores none (a
     *   foreign ONNX model).
     * @throws IllegalStateException if the model file cannot be read.
     */
    public Optional<FeatureNames> featureNames(final @NonNull URI location) {
        return BeanFactory.create(extensionOf(location), ModelStorage.class)
                          .setLocation(location)
                          .readFeatureNames();
    }

    /**
     * Creates a model storage in memory, e.g. for a part of a multi-model.
     *
     * @param format The format of the storage, its file extension (e.g. {@code pson}).
     * @return A storage that keeps the model in memory ({@link ModelStorage#keepInMemory()}).
     */
    public @NonNull ModelStorage createInMemory(final @NonNull String format, final @NonNull Space inputSpace, final @NonNull Space outputSpace) {
        log.info("Creating model storage in memory for type '{}'.", format);

        return BeanFactory.create(format, ModelStorage.class)
                          .setSpaces(inputSpace, outputSpace)
                          .keepInMemory();
    }

    /**
     * @return The file extension of the location, which names its format (e.g. {@code pson}).
     */
    public static @NonNull String extensionOf(final @NonNull URI location) {
        final String [] parts = location.getPath().split("\\.");

        return parts[parts.length - 1];
    }
}
