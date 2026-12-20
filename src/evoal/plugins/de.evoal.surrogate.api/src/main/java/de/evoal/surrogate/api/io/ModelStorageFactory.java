package de.evoal.surrogate.api.io;

import java.io.File;
import java.net.URI;
import java.util.Locale;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.models.core.ecore.Space;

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
    public @NonNull ModelStorage create(final  @NonNull URI location, final @NonNull Space inputSpace,
                                        final @NonNull Space outputSpace) {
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
    public @NonNull ModelStorage createInMemory(final @NonNull String format, final @NonNull Space inputSpace,
                                                final @NonNull Space outputSpace) {
        log.info("Creating model storage in memory for type '{}'.", format);

        return BeanFactory.create(format, ModelStorage.class)
                          .setSpaces(inputSpace, outputSpace)
                          .keepInMemory();
    }

    /**
     * @param location The location of a model file.
     * @return The extension of the file name in lower case, which names its format (e.g. {@code pson}
     *   for {@code Model.PSON}). A dot in the name of a folder starts no extension.
     * @throws IllegalArgumentException if the file name has no extension. {@code evoal-lang} reports a
     *   name without one before the run ({@code model-file-checks.ts}).
     */
    public static @NonNull String extensionOf(final @NonNull URI location) {
        final File file = new File(location.getPath());
        final String name = file.getName();
        final int dot = name.lastIndexOf('.');
        final boolean hasNoExtension = dot < 0 || dot == name.length() - 1;
        if(hasNoExtension) {
            throw new IllegalArgumentException("The name of the model file '" + file + "' has no extension that names "
                                               + "its format. Add one, e.g. '.pson' or '.onnx'.");
        }

        final String extension = name.substring(dot + 1);

        return extension.toLowerCase(Locale.ROOT);
    }
}
