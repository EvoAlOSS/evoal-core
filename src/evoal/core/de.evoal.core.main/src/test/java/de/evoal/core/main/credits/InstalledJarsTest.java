package de.evoal.core.main.credits;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.nio.file.FileSystemNotFoundException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.security.cert.Certificate;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class InstalledJarsTest {
    /**
     * @return The code source of classes from the location, without certificates.
     */
    private static CodeSource codeSourceAt(final String location) throws MalformedURLException {
        final URI uri = URI.create(location);
        final URL url = uri.toURL();

        return new CodeSource(url, (Certificate[]) null);
    }

    /**
     * @return The failure of {@link InstalledJars#folderOf} for the code source.
     */
    private static IllegalStateException failureOf(final CodeSource codeSource) {
        return Assertions.assertThrows(IllegalStateException.class, () -> InstalledJars.folderOf(codeSource));
    }

    @Test
    public void aJarGivesItsFolder() throws MalformedURLException {
        // given
        final CodeSource codeSource = codeSourceAt("file:/opt/evoal/modules/de.evoal.core.main.jar");

        // when
        final Path folder = InstalledJars.folderOf(codeSource);

        // then
        final Path expected = Path.of("/opt/evoal/modules");
        Assertions.assertEquals(expected, folder);
    }

    @Test
    public void aLocationInNoFolderFails() throws MalformedURLException {
        // given
        final CodeSource codeSource = codeSourceAt("file:/");

        // when
        final IllegalStateException failure = failureOf(codeSource);

        // then
        final String message = failure.getMessage();
        Assertions.assertEquals("Cannot find the jar of core.main: its location file:/ is in no folder.",
                                message);
    }

    @Test
    public void aLocationThatIsNoFileFails() throws MalformedURLException {
        // given
        final CodeSource codeSource = codeSourceAt("https://example.org/evoal/core.jar");

        // when
        final IllegalStateException failure = failureOf(codeSource);

        // then
        final String message = failure.getMessage();
        final Throwable cause = failure.getCause();
        Assertions.assertEquals("Cannot find the jar of core.main: its location https://example.org/evoal/core.jar "
                                + "is no file.",
                                message);
        Assertions.assertInstanceOf(FileSystemNotFoundException.class, cause);
    }

    @Test
    public void aRelativeFileFails() throws MalformedURLException {
        // given
        final CodeSource codeSource = codeSourceAt("file:core.jar");

        // when
        final IllegalStateException failure = failureOf(codeSource);

        // then
        final String message = failure.getMessage();
        final Throwable cause = failure.getCause();
        Assertions.assertEquals("Cannot find the jar of core.main: its location file:core.jar is no file.",
                                message);
        Assertions.assertInstanceOf(IllegalArgumentException.class, cause);
    }

    @Test
    public void classesWithoutCodeSourceFail() {
        // when
        final IllegalStateException failure = failureOf(null);

        // then
        final String message = failure.getMessage();
        Assertions.assertEquals("Cannot find the jar of core.main: its classes have no location.",
                                message);
    }

    @Test
    public void theFoldersAmongTheLocationsOfModulesAreKeptSortedByPath(@TempDir final Path folder) throws IOException {
        // given
        final Path classes = Files.createDirectory(folder.resolve("classes"));
        final Path otherClasses = Files.createDirectory(folder.resolve("a-classes"));
        final Path jar = Files.createFile(folder.resolve("module.jar"));
        final URI missing = folder.resolve("missing").toUri();
        final URI image = URI.create("jrt:/java.base");
        final List<URI> locations = List.of(classes.toUri(), jar.toUri(), missing, image, otherClasses.toUri());

        // when
        final List<Path> folders = InstalledJars.foldersOf(locations);

        // then
        Assertions.assertEquals(List.of(otherClasses, classes), folders);
    }
}
