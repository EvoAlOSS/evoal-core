package de.evoal.core.main.credits;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class CreditsPrinterTest {
    /**
     * The credits of {@link TestInstallation#example(Path)}.
     */
    private InstalledCredits credits;

    @TempDir
    private Path temporaryFolder;

    @BeforeEach
    public void collectCredits() throws IOException {
        final TestInstallation installation = TestInstallation.example(temporaryFolder);
        final Path coreFolder = installation.folder("modules");
        final List<Path> jars = installation.jars();

        credits = CreditsCollector.collect(jars, coreFolder);
    }

    /**
     * @return What the printer writes.
     */
    private static String print(final Consumer<PrintStream> printer) {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        final PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        printer.accept(out);

        return bytes.toString(StandardCharsets.UTF_8);
    }

    @Nested
    @DisplayName("given the credits of the example installation")
    public class GivenTheExampleCredits {
        @Test
        public void theBibTeXContainsAllCitationsWithEvoalFirst() {
            // when
            final String bibtex = print(out -> CreditsPrinter.printBibTeX(out, credits));

            // then
            final List<String> keys = BibTeXParser.parse(bibtex)
                                                  .stream()
                                                  .map(BibTeXEntry::key)
                                                  .toList();

            Assertions.assertEquals(List.of("evoal", "paper"), keys);
        }

        @Test
        public void theCreditsListEvoalAndTheLibraries() {
            // when
            final String text = print(out -> CreditsPrinter.printCredits(out, credits, List.of(), List.of()));

            // then
            final String evoal = """
                    EvoAl 2.0

                    If you use EvoAl, please cite:
                      Ada Lovelace, Alan Turing. EvoAl - Optimisation. Proceedings, pp. 1-9, 2024. \
                    https://doi.org/10.1/evoal
                    """;
            Assertions.assertTrue(text.startsWith(evoal), text);
            Assertions.assertTrue(text.contains("""

                    The plugin suite contains third-party code:
                      ported benchmark (BSD-2-Clause, https://example.org/benchmark)
                      solver (GPL-3.0-or-later)

                    EvoAl uses the following 3 libraries."""), text);
            Assertions.assertTrue(text.contains("""
                      plugin-lib 1.0 (org.example:plugin-lib)
                          Licence:  EPL-2.0 (https://spdx.org/licenses/EPL-2.0.html)
                          Project:  https://example.org/plugin-lib
                          Used by:  arff: Reads files.
                          Cite:     Grace Hopper. The Library. Online, 2016.
                          Bundles:  native (MIT, https://example.org/native)
                    """), text);
            Assertions.assertTrue(text.contains("""
                          Used by:  core: Shares things.
                          Used by:  other: Shares more.
                          Contains: inner-lib 1.0 (org.example:inner-lib)
                    """), text);
        }

        @Test
        public void theCreditsWithoutLanguageServerListNoNpmPackages() {
            // when
            final String text = print(out -> CreditsPrinter.printCredits(out, credits, List.of(), List.of()));

            // then
            final boolean namesNpm = text.contains("npm");
            final boolean namesNode = text.contains("Node.js");
            final boolean closesAfterLibraries = text.contains("""
                          Contains: inner-lib 1.0 (org.example:inner-lib)

                    The licence texts are in the folder licenses/ of the release, the notices of the libraries
                    in NOTICE. 'evoal-credits.sh bibtex' prints the citations as BibTeX.
                    """);
            Assertions.assertFalse(namesNpm, text);
            Assertions.assertFalse(namesNode, text);
            Assertions.assertTrue(closesAfterLibraries, text);
        }
    }

    @Nested
    @DisplayName("given the credits of the example installation with a language server")
    public class GivenTheExampleCreditsWithALanguageServer {
        /**
         * The npm packages of the language server.
         */
        private List<SbomComponent> serverPackages;

        /**
         * The folder of the release with the language server.
         */
        private Path releaseFolder;

        @BeforeEach
        public void readServerPackages() throws IOException {
            releaseFolder = temporaryFolder.resolve("release");
            TestLanguageServer.write(releaseFolder, "langium 4.5.0 MIT", "@scope/parser 1.2.0 LGPL-3.0-or-later");
            serverPackages = LanguageServerPackages.read(releaseFolder);
        }

        @Test
        public void theCreditsListNodeAfterTheNpmPackages() throws IOException {
            // given
            TestNode.write(releaseFolder, "26.15.0", "MIT");
            final List<SbomComponent> node = ReleaseNode.read(releaseFolder)
                                                        .stream()
                                                        .toList();

            // when
            final String text = print(out -> CreditsPrinter.printCredits(out, credits, serverPackages, node));

            // then
            final boolean listsNodeAfterPackages = text.contains("""
                          Notices:  language-server/licenses/@scope/parser.txt

                    The language server and evoal-lang run in Node.js (node/). Thank you to its authors!

                      Node.js 26.15.0
                          Licence:  MIT (https://spdx.org/licenses/MIT.html)
                          Project:  https://nodejs.org/
                          Notices:  node/LICENSE

                    The licence texts are in the folder licenses/ of the release, the notices of the libraries
                    """);
            Assertions.assertTrue(listsNodeAfterPackages, text);
        }

        @Test
        public void theCreditsListTheNpmPackagesAfterTheLibraries() {
            // when
            final String text = print(out -> CreditsPrinter.printCredits(out, credits, serverPackages, List.of()));

            // then
            final boolean listsPackagesAfterLibraries = text.contains("""
                          Contains: inner-lib 1.0 (org.example:inner-lib)

                    The language server and evoal-lang (language-server/) bundle the following 2 npm packages. \
                    Thank you to their authors!

                      langium 4.5.0
                          Licence:  MIT (https://spdx.org/licenses/MIT.html)
                          Notices:  language-server/licenses/langium.txt

                      @scope/parser 1.2.0
                          Licence:  LGPL-3.0-or-later (https://spdx.org/licenses/LGPL-3.0-or-later.html)
                          Notices:  language-server/licenses/@scope/parser.txt

                    The licence texts are in the folder licenses/ of the release, the notices of the libraries
                    """);
            Assertions.assertTrue(listsPackagesAfterLibraries, text);
        }
    }
}
