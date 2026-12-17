package de.evoal.core.main.credits;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.FileSystemNotFoundException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.security.ProtectionDomain;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * The jars of the installation: the modules of the boot layer (core.main, its libraries and the
 *   plugins with theirs), shared by the credits and the provenance of an execution.
 */
public final class InstalledJars {
    private InstalledJars() {
    }

    /**
     * A jar of the boot layer.
     *
     * @param file The jar.
     * @param module The name of its Java module.
     * @param version The version of its Java module, empty if it has none.
     */
    public record InstalledJar(Path file, String module, Optional<String> version) {
    }

    /**
     * @return The folder of core.main's jar.
     * @throws IllegalStateException If the folder cannot be found, e.g. since the classes of
     *   core.main have no code source or do not come from a file.
     */
    public static Path coreFolder() {
        final ProtectionDomain domain = InstalledJars.class.getProtectionDomain();
        final CodeSource codeSource = domain.getCodeSource();

        return folderOf(codeSource);
    }

    /**
     * @param codeSource The code source of core.main's classes, {@code null} if they have none.
     * @return The folder of the jar of the code source.
     * @throws IllegalStateException If the code source has no location, or its location is no
     *   file in a folder.
     */
    static Path folderOf(final CodeSource codeSource) {
        final URL location = codeSource == null ? null : codeSource.getLocation();
        if(location == null) {
            throw new IllegalStateException("Cannot find the jar of core.main: its classes have no location.");
        }

        final Path jar;
        try {
            final URI uri = location.toURI();
            jar = Path.of(uri);
        } catch(final URISyntaxException | IllegalArgumentException | FileSystemNotFoundException e) {
            throw new IllegalStateException("Cannot find the jar of core.main: its location " + location
                                            + " is no file.", e);
        }

        final Path folder = jar.getParent();
        if(folder == null) {
            throw new IllegalStateException("Cannot find the jar of core.main: its location " + location
                                            + " is in no folder.");
        }

        return folder;
    }

    /**
     * @param locations The locations of modules.
     * @return The folders among the locations, sorted by path. Other locations, e.g. jars, are left out.
     */
    static List<Path> foldersOf(final Collection<URI> locations) {
        return locations.stream()
                        .filter(location -> "file".equals(location.getScheme()))
                        .map(Path::of)
                        .filter(Files::isDirectory)
                        .sorted()
                        .toList();
    }

    /**
     * @return The folders of the boot layer's modules, e.g. {@code target/classes} of a launch from an IDE,
     *   sorted by path.
     */
    public static List<Path> moduleFolders() {
        final List<URI> locations = ModuleLayer.boot()
                                               .configuration()
                                               .modules()
                                               .stream()
                                               .flatMap(module -> module.reference().location().stream())
                                               .toList();

        return foldersOf(locations);
    }

    /**
     * @return The jars of the boot layer's modules, sorted by path.
     */
    public static List<Path> moduleJars() {
        return bootLayerJars().stream()
                              .map(InstalledJar::file)
                              .toList();
    }

    /**
     * @return The jars of the boot layer's modules with their module names and versions, sorted
     *   by path.
     */
    public static List<InstalledJar> bootLayerJars() {
        return ModuleLayer.boot()
                          .configuration()
                          .modules()
                          .stream()
                          .flatMap(module -> module.reference()
                                                   .location()
                                                   .filter(location -> "file".equals(location.getScheme()))
                                                   .map(Path::of)
                                                   .filter(Files::isRegularFile)
                                                   .filter(path -> path.getFileName().toString().endsWith(".jar"))
                                                   .map(path -> new InstalledJar(path, module.name(),
                                                                                 module.reference().descriptor().rawVersion()))
                                                   .stream())
                          .sorted(Comparator.comparing(InstalledJar::file))
                          .toList();
    }
}
