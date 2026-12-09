package de.evoal.core.main.credits;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

public class LanguageServerPackagesTest {
    /**
     * The folder of the release.
     */
    @TempDir
    private Path releaseFolder;

    /**
     * @return The message of the exception with which reading the packages fails.
     */
    private String readFailure() {
        final Executable read = () -> LanguageServerPackages.read(releaseFolder);
        final IllegalStateException exception = Assertions.assertThrows(IllegalStateException.class, read);

        return exception.getMessage();
    }

    /**
     * Writes the SBOM of the language server with the package {@code langium 4.5.0} with the licences.
     *
     * @param licenses The licences as a CycloneDX JSON array.
     */
    private void writeLangium(final String licenses) throws IOException {
        final String component = TestLanguageServer.component("langium", "4.5.0", licenses);
        TestLanguageServer.writeSbom(releaseFolder, List.of(component));
        TestLanguageServer.writeLicenseFile(releaseFolder, "langium", "4.5.0");
    }

    @Nested
    @DisplayName("given a release without the language server")
    public class GivenAReleaseWithoutTheLanguageServer {
        @Test
        public void theReleaseHasNoPackages() throws IOException {
            // when
            final List<SbomComponent> packages = LanguageServerPackages.read(releaseFolder);

            // then
            Assertions.assertEquals(List.of(), packages);
        }
    }

    @Nested
    @DisplayName("given a release with the language server")
    public class GivenAReleaseWithTheLanguageServer {
        @BeforeEach
        public void writeLanguageServer() throws IOException {
            TestLanguageServer.write(releaseFolder,
                                     "vscode-languageserver 9.0.1 MIT",
                                     "@scope/parser 1.2.0 LGPL-3.0-or-later",
                                     "langium 4.5.0 MIT");
        }

        @Test
        public void aLicenceFileOfAnotherPackageIsRejected() throws IOException {
            // given
            final Path licenseFile = releaseFolder.resolve("language-server/licenses/langium.txt");
            Files.writeString(licenseFile, "Package: langium-core\nVersion: 4.5.0\n\nCopyright\n");

            // when
            final String message = readFailure();

            // then
            final boolean namesMissingFile = message.contains("no licence file");
            Assertions.assertTrue(namesMissingFile, message);
        }

        @Test
        public void aLicenceFileOfAnotherVersionIsRejected() throws IOException {
            // given
            TestLanguageServer.writeLicenseFile(releaseFolder, "langium", "4.4.0");
            final Path licenseFile = releaseFolder.resolve("language-server/licenses/langium.txt");

            // when
            final String message = readFailure();

            // then
            Assertions.assertEquals("The language server has no licence file " + licenseFile
                                    + " of the package langium 4.5.0.",
                                    message);
        }

        @Test
        public void aPackageWithALicenceByNameIsRejected() throws IOException {
            // given
            writeLangium("[{\"license\": {\"name\": \"The MIT License\"}}]");

            // when
            final String message = readFailure();

            // then
            Assertions.assertEquals("The package langium 4.5.0 of the language server states no licence as an "
                                    + "SPDX id, or one by name or as an expression: [The MIT License].",
                                    message);
        }

        @Test
        public void aPackageWithALicenceExpressionIsRejected() throws IOException {
            // given
            writeLangium("[{\"expression\": \"MIT OR Apache-2.0\"}]");

            // when
            final String message = readFailure();

            // then
            final boolean namesPackage = message.contains("langium 4.5.0");
            final boolean namesExpression = message.contains("[MIT OR Apache-2.0]");
            Assertions.assertTrue(namesPackage, message);
            Assertions.assertTrue(namesExpression, message);
        }

        @Test
        public void aPackageWithAnSpdxIdAndANameIsRejected() throws IOException {
            // given
            writeLangium("[{\"license\": {\"id\": \"MIT\"}}, {\"license\": {\"name\": \"Custom\"}}]");

            // when
            final String message = readFailure();

            // then
            final boolean namesLicence = message.contains("[Custom]");
            Assertions.assertTrue(namesLicence, message);
        }

        @Test
        public void aPackageWithoutItsLicenceFileIsRejected() throws IOException {
            // given
            final Path licenseFile = releaseFolder.resolve("language-server/licenses/@scope/parser.txt");
            Files.delete(licenseFile);

            // when
            final String message = readFailure();

            // then
            final boolean namesPackage = message.contains("@scope/parser 1.2.0");
            Assertions.assertTrue(namesPackage, message);
        }

        @Test
        public void aPackageWithoutLicenceIsRejected() throws IOException {
            // given
            writeLangium("[]");

            // when
            final String message = readFailure();

            // then
            final boolean namesPackage = message.contains("langium 4.5.0");
            Assertions.assertTrue(namesPackage, message);
        }

        @Test
        public void aServerWithoutSbomIsRejected() throws IOException {
            // given
            final Path sbom = releaseFolder.resolve("language-server/sbom.json");
            Files.delete(sbom);

            // when
            final String message = readFailure();

            // then
            Assertions.assertEquals("The language server of the release has no SBOM " + sbom + ".", message);
        }

        @Test
        public void theLicenceFileOfAPackageIsInTheFolderOfTheServer() throws IOException {
            // given
            final List<SbomComponent> packages = LanguageServerPackages.read(releaseFolder);

            // when
            final List<String> licenseFiles = packages.stream()
                                                      .map(LanguageServerPackages::licenseFileOf)
                                                      .toList();

            // then
            Assertions.assertEquals(List.of("language-server/licenses/vscode-languageserver.txt",
                                            "language-server/licenses/@scope/parser.txt",
                                            "language-server/licenses/langium.txt"),
                                    licenseFiles);
        }

        @Test
        public void thePackagesAreReadInTheOrderOfTheSbomWithTheirLicences() throws IOException {
            // when
            final List<SbomComponent> packages = LanguageServerPackages.read(releaseFolder);

            // then
            final List<String> descriptions = packages.stream()
                                                      .map(component -> component.name() + " " + component.version()
                                                                        + " " + component.licenseIds())
                                                      .toList();
            Assertions.assertEquals(List.of("vscode-languageserver 9.0.1 [MIT]",
                                            "@scope/parser 1.2.0 [LGPL-3.0-or-later]",
                                            "langium 4.5.0 [MIT]"),
                                    descriptions);
        }
    }
}
