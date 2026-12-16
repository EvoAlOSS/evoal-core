package de.evoal.core.main.credits;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class CreditsCommandTest {
    /**
     * The example installation, whose folder is {@link #temporaryFolder}.
     */
    private TestInstallation installation;

    @TempDir
    private Path temporaryFolder;

    @BeforeEach
    public void createInstallation() throws IOException {
        installation = TestInstallation.example(temporaryFolder);
    }

    /**
     * Runs the command for the example installation.
     *
     * @return The exit code and the output, e.g. {@code 0: EvoAl 2.0 ...}.
     */
    private String run(final String... arguments) {
        final Path coreFolder = installation.folder("modules");

        return run(() -> coreFolder, arguments);
    }

    /**
     * Runs the command for the jars of the example installation.
     *
     * @param coreFolder Gives the folder of core.main's jar.
     * @return The exit code and the output, e.g. {@code 0: EvoAl 2.0 ...}.
     */
    private String run(final Supplier<Path> coreFolder, final String... arguments) {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        final PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        final List<String> commandLine = List.of(arguments);
        final List<Path> jars = installation.jars();

        final int exitCode = CreditsCommand.run(commandLine, out, jars, coreFolder);
        final String output = bytes.toString(StandardCharsets.UTF_8);

        return exitCode + ": " + output;
    }

    @Nested
    @DisplayName("given an installation without a language server")
    public class GivenAnInstallationWithoutALanguageServer {
        @Test
        public void aFolderThatIsNoPathFailsTheReleaseFilesWithItsMessage() {
            // given
            final String releaseFolder = "release\u0000files";
            final InvalidPathException invalidPath = Assertions.assertThrows(InvalidPathException.class,
                                                                             () -> Path.of(releaseFolder));
            final String message = invalidPath.getMessage();

            // when
            final String result = run("--credits", CreditsCommand.RELEASE_FILES, releaseFolder);

            // then
            Assertions.assertEquals("1: Cannot write the release files to " + releaseFolder + ": " + message + "\n",
                                    result);
        }

        @Test
        public void aMissingFolderOfCoreMainFailsWithTheMessagesOfItsCauses() {
            // given
            final URISyntaxException syntaxError = new URISyntaxException("file:/opt/evo al", "Illegal character");
            final IOException readError = new IOException("Cannot read the location of core.main.", syntaxError);
            final IllegalStateException failure = new IllegalStateException("Cannot find the jar of core.main.",
                                                                             readError);
            final Supplier<Path> coreFolder = () -> {
                throw failure;
            };

            // when
            final String result = run(coreFolder, "--credits");

            // then
            Assertions.assertEquals("""
                    1: Cannot collect the credits: Cannot find the jar of core.main.
                      Caused by: java.io.IOException: Cannot read the location of core.main.
                      Caused by: java.net.URISyntaxException: Illegal character: file:/opt/evo al
                    """, result);
        }

        @Test
        public void theListIsTheOneWithoutNpmPackages() throws IOException {
            // given
            final List<Path> jars = installation.jars();
            final Path coreFolder = installation.folder("modules");
            final InstalledCredits credits = CreditsCollector.collect(jars, coreFolder);
            final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            final PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
            CreditsPrinter.printCredits(out, credits, List.of(), List.of());
            final String list = bytes.toString(StandardCharsets.UTF_8);

            // when
            final String result = run("--credits");

            // then
            Assertions.assertEquals("0: " + list, result);
        }

        @Test
        public void wrongArgumentsPrintTheUsageWithoutLookingForCoreMain() {
            // given
            final Supplier<Path> coreFolder = () -> {
                throw new IllegalStateException("Cannot find the jar of core.main.");
            };

            // when
            final String result = run(coreFolder, "--credits", "unknown");

            // then
            Assertions.assertEquals("1: Usage: --credits [bibtex | release-files <folder>]\n", result);
        }
    }

    @Nested
    @DisplayName("given an installation with a language server")
    public class GivenAnInstallationWithALanguageServer {
        @BeforeEach
        public void writeLanguageServer() throws IOException {
            TestLanguageServer.write(temporaryFolder, "langium 4.5.0 MIT", "@scope/parser 1.2.0 LGPL-3.0-or-later");
        }

        @Test
        public void aLanguageServerWithoutSbomFailsTheList() throws IOException {
            // given
            final Path sbom = temporaryFolder.resolve("language-server/sbom.json");
            Files.delete(sbom);

            // when
            final String result = run("--credits");

            // then
            Assertions.assertEquals("1: Cannot collect the credits: The language server of the release has no SBOM "
                                    + sbom + ".\n",
                                    result);
        }

        @Test
        public void aLanguageServerWithoutSbomFailsTheReleaseFiles() throws IOException {
            // given
            final Path sbom = temporaryFolder.resolve("language-server/sbom.json");
            Files.delete(sbom);
            final String releaseFolder = temporaryFolder.toString();

            // when
            final String result = run("--credits", CreditsCommand.RELEASE_FILES, releaseFolder);

            // then
            Assertions.assertEquals("1: Cannot write the release files to " + releaseFolder
                                    + ": The language server of the release has no SBOM " + sbom + ".\n",
                                    result);
        }

        @Test
        public void theLicencesListThePackagesOfTheNoticeOfTheRelease() throws IOException {
            // given
            final String releaseFolder = temporaryFolder.toString();
            final String releaseFiles = run("--credits", CreditsCommand.RELEASE_FILES, releaseFolder);
            final Path noticeFile = temporaryFolder.resolve(ReleaseFiles.NOTICE_FILE);
            final String notice = Files.readString(noticeFile);

            // when
            final String result = run("--licenses");

            // then
            final boolean listsEvoal = result.startsWith("0: EvoAl 2.0\n");
            Assertions.assertEquals("0: ", releaseFiles);
            Assertions.assertTrue(listsEvoal, result);
            for(final String serverPackage : List.of("langium 4.5.0", "@scope/parser 1.2.0")) {
                final boolean noticeNamesPackage = notice.contains("\n" + serverPackage + "\n");
                final boolean listNamesPackage = result.contains("\n  " + serverPackage + "\n");
                Assertions.assertTrue(noticeNamesPackage, notice);
                Assertions.assertTrue(listNamesPackage, result);
            }
        }

        @Test
        public void theListNamesThePackagesOfTheLanguageServer() {
            // when
            final String result = run("--credits");

            // then
            final boolean namesPackages = result.contains("""
                    The language server and evoal-lang (language-server/) bundle the following 2 npm packages. \
                    Thank you to their authors!

                      langium 4.5.0
                          Licence:  MIT (https://spdx.org/licenses/MIT.html)
                          Notices:  language-server/licenses/langium.txt
                    """);
            Assertions.assertTrue(namesPackages, result);
        }
    }

    @Nested
    @DisplayName("given an installation with a language server and Node.js")
    public class GivenAnInstallationWithALanguageServerAndNode {
        @BeforeEach
        public void writeLanguageServerAndNode() throws IOException {
            TestLanguageServer.write(temporaryFolder, "langium 4.5.0 MIT");
            TestNode.write(temporaryFolder, "26.15.0", "MIT");
        }

        @Test
        public void theListNamesNode() {
            // when
            final String result = run("--credits");

            // then
            final boolean listNamesNode = result.contains("""
                    The language server and evoal-lang run in Node.js (node/). Thank you to its authors!

                      Node.js 26.15.0
                          Licence:  MIT (https://spdx.org/licenses/MIT.html)
                    """);
            final boolean succeeds = result.startsWith("0: ");
            Assertions.assertTrue(succeeds, result);
            Assertions.assertTrue(listNamesNode, result);
        }

        @Test
        public void theReleaseFilesNameNode() throws IOException {
            // given
            final String releaseFolder = temporaryFolder.toString();

            // when
            final String result = run("--credits", CreditsCommand.RELEASE_FILES, releaseFolder);

            // then
            final String notice = Files.readString(temporaryFolder.resolve(ReleaseFiles.NOTICE_FILE));
            final boolean noticeNamesNode = notice.contains("\nNode.js 26.15.0 (node/)\n");
            final boolean noticeNamesLicence = notice.contains("Node.js runs the language server and evoal-lang. "
                                                               + "Licensed under MIT (licenses/MIT.txt).\n");
            final String sbom = Files.readString(temporaryFolder.resolve(ReleaseFiles.SBOM_FILE));
            final SbomComponent lastComponent = CreditsFiles.readSbom(sbom)
                                                            .getLast();
            final Path licenseText = temporaryFolder.resolve(ReleaseFiles.LICENSES_FOLDER)
                                                    .resolve("MIT.txt");
            final boolean hasLicenseText = Files.isRegularFile(licenseText);
            Assertions.assertEquals("0: ", result);
            Assertions.assertTrue(noticeNamesNode, notice);
            Assertions.assertTrue(noticeNamesLicence, notice);
            Assertions.assertEquals("Node.js 26.15.0 [MIT]", lastComponent.name() + " " + lastComponent.version()
                                                             + " " + lastComponent.licenseIds());
            Assertions.assertTrue(hasLicenseText, licenseText.toString());
        }
    }
}
