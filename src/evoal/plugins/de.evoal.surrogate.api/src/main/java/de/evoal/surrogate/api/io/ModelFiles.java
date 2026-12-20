package de.evoal.surrogate.api.io;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import lombok.NonNull;

/**
 * The files of the model storages.
 */
public final class ModelFiles {
    private ModelFiles() {
    }

    /**
     * Creates the missing folders above a model file that is about to be written.
     *
     * @param file The model file.
     * @throws IllegalStateException if the folder cannot be created, e.g. since a file has its name.
     */
    public static void createFolderOf(final @NonNull File file) {
        final Path path = file.toPath();
        final Path folder = path.toAbsolutePath()
                                .getParent();
        if(folder == null) {
            return;
        }

        try {
            Files.createDirectories(folder);
        } catch(final IOException e) {
            throw new IllegalStateException("Cannot create the folder '" + folder + "' for the model file '"
                                            + file.getName() + "'. Check that no file has the name of the folder and "
                                            + "that the folder above it is writable.", e);
        }
    }
}
