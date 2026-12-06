package de.evoal.core.junit.resources;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

import lombok.extern.slf4j.Slf4j;

/**
 * Copies test resources from the class path into a folder, e.g. the {@code @TempDir} of a test,
 *   for code that reads files instead of class path resources.
 */
@Slf4j
public final class ResourceUtils {
    private ResourceUtils() {
    }

    /**
     * Copies resources of the class path into a folder. Each resource keeps its name below the
     *   folder, e.g. {@code simple/input.arff} becomes {@code <folder>/simple/input.arff}, and
     *   the missing parent folders are created with the default permissions of the file system.
     *   An existing file is replaced. If the class path has several resources of a name, the
     *   first one ({@link ClassLoader#getResource}) is copied.
     *
     * @param loader The class loader whose class path holds the resources.
     * @param folder The folder to copy into.
     * @param names The names of the resources, relative to the root of the class path.
     * @return The paths of the copies, in the order of the names.
     *
     * @throws IllegalArgumentException if a name leaves the folder (an absolute name or one with
     *   {@code ..}) or the class loader finds no resource of the name.
     * @throws IOException if a folder cannot be created or a resource cannot be copied.
     */
    public static List<Path> copyFromClasspath(final ClassLoader loader, final Path folder, final String... names)
            throws IOException {
        final Path root = folder.toAbsolutePath().normalize();
        final List<Path> copies = new ArrayList<>();

        for(final String name : names) {
            final Path copy = root.resolve(name).normalize();
            if(!copy.startsWith(root) || copy.equals(root)) {
                throw new IllegalArgumentException("The resource name '" + name + "' leaves the folder '" + folder
                                                   + "'.");
            }

            final URL resource = loader.getResource(name);
            if(resource == null) {
                throw new IllegalArgumentException("The class path has no resource '" + name + "'.");
            }

            final Path parent = copy.getParent();
            Files.createDirectories(parent);
            try(final InputStream input = resource.openStream()) {
                Files.copy(input, copy, StandardCopyOption.REPLACE_EXISTING);
            }
            log.debug("Copied the resource '{}' to '{}'.", name, copy);
            copies.add(copy);
        }

        return copies;
    }
}
