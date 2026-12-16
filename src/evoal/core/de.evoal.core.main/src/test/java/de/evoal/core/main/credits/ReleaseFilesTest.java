package de.evoal.core.main.credits;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

public class ReleaseFilesTest {
    /**
     * The credits of the example installation.
     */
    private InstalledCredits credits;

    /**
     * The folder of the written release files.
     */
    private Path releaseFolder;

    @TempDir
    private Path temporaryFolder;

    /**
     * @return The names of the components of the release's SBOM with their licences, e.g.
     *   {@code langium [MIT]}.
     */
    private List<String> componentsOfSbom() throws IOException {
        final Path sbomFile = releaseFolder.resolve(ReleaseFiles.SBOM_FILE);
        final String json = Files.readString(sbomFile);
        final JsonNode sbom = JsonMapper.builder().build().readTree(json);

        final List<String> components = new ArrayList<>();
        for(final JsonNode component : sbom.path("components")) {
            final String name = component.path("name").asString();
            final List<String> licenses = licensesOf(component);
            components.add(name + " " + licenses);
        }

        return components;
    }

    /**
     * @return The files of the folder {@value ReleaseFiles#LICENSES_FOLDER} of the release, sorted.
     */
    private List<String> licenseFiles() throws IOException {
        final Path licensesFolder = releaseFolder.resolve(ReleaseFiles.LICENSES_FOLDER);
        try(Stream<Path> paths = Files.list(licensesFolder)) {
            return paths.map(path -> path.getFileName().toString())
                        .sorted()
                        .toList();
        }
    }

    /**
     * @return The licences of the component in the SBOM: the ids and the names.
     */
    private static List<String> licensesOf(final JsonNode component) {
        final List<String> licenses = new ArrayList<>();
        for(final JsonNode entry : component.path("licenses")) {
            final JsonNode license = entry.path("license");
            licenses.add(license.path("id").asString(license.path("name").asString("")));
        }

        return licenses;
    }

    /**
     * @return The notice of the release.
     */
    private String notice() throws IOException {
        final Path noticeFile = releaseFolder.resolve(ReleaseFiles.NOTICE_FILE);

        return Files.readString(noticeFile);
    }

    /**
     * @return The message of the exception with which writing the release files fails.
     */
    private String writeFailure() {
        final Executable write = () -> ReleaseFiles.write(credits, releaseFolder);
        final IllegalStateException exception = Assertions.assertThrows(IllegalStateException.class, write);

        return exception.getMessage();
    }

    @BeforeEach
    public void writeReleaseFiles() throws IOException {
        final TestInstallation installation = TestInstallation.example(temporaryFolder.resolve("installation"));
        final Path coreFolder = installation.folder("modules");
        final List<Path> jars = installation.jars();
        credits = CreditsCollector.collect(jars, coreFolder);

        releaseFolder = Files.createDirectories(temporaryFolder.resolve("release"));
        ReleaseFiles.write(credits, releaseFolder);
    }

    @Nested
    @DisplayName("given the release files written for the example installation")
    public class GivenTheReleaseFiles {
        @Test
        public void theLicensesFolderHoldsTheTextsOfAllLicences() throws IOException {
            // when
            final List<String> files = licenseFiles();

            // then
            Assertions.assertEquals(List.of("Apache-2.0.txt", "BSD-2-Clause.txt", "BSD-3-Clause.txt", "EPL-2.0.txt",
                                            "GPL-3.0-or-later.txt", "MIT.txt"),
                                    files);
        }

        @Test
        public void theNoticeContainsTheCopyrightNoticesOfTheBundledCode() throws IOException {
            // when
            final String notice = Files.readString(releaseFolder.resolve(ReleaseFiles.NOTICE_FILE));

            // then
            final String separator = "-".repeat(80);
            Assertions.assertTrue(notice.contains(separator + "\nported benchmark, part of suite\n" + separator + "\n"
                                                  + "Copyright 2013, Jane Doe\n"
                                                  + "https://example.org/benchmark\n"
                                                  + "Licensed under BSD-2-Clause (licenses/BSD-2-Clause.txt).\n"),
                                  notice);
            Assertions.assertTrue(notice.contains(separator + "\nsolver, part of suite\n" + separator + "\n"
                                                  + "Copyright 2001, John Doe\n"
                                                  + "Licensed under GPL-3.0-or-later "
                                                  + "(licenses/GPL-3.0-or-later.txt).\n"),
                                  notice);
            Assertions.assertTrue(notice.contains("plugin-lib 1.0 (org.example:plugin-lib)\n" + separator + "\n"
                                                  + "native:\n"
                                                  + "Copyright 2020, The Native Authors\n"
                                                  + "https://example.org/native\n"
                                                  + "Licensed under MIT (licenses/MIT.txt).\n"),
                                  notice);
        }

        @Test
        public void theNoticeNamesTheGplLibrariesAndContainsTheNoticesOfTheJars() throws IOException {
            // when
            final String notice = Files.readString(releaseFolder.resolve(ReleaseFiles.NOTICE_FILE));

            // then
            Assertions.assertTrue(notice.startsWith("EvoAl\n"), notice);
            final boolean namesNpm = notice.contains("npm");
            final boolean namesNode = notice.contains("Node.js");
            Assertions.assertFalse(namesNpm, notice);
            Assertions.assertFalse(namesNode, notice);
            final String gplStatement = "GNU General Public License (GPL-3.0-or-later):\n"
                                        + "  - solver (suite)\n"
                                        + "  - gpl-lib 1.0 (core)\n";
            Assertions.assertTrue(notice.contains(gplStatement), notice);
            Assertions.assertTrue(notice.contains("shared-lib 1.0 (org.example:shared-lib)\n"
                                                  + "-".repeat(80) + "\nShared Lib\nCopyright The Shared Authors"),
                                  notice);
        }

        @Test
        public void theSbomListsTheReleaseWithTheLicencesInUse() throws IOException {
            // when
            final String json = Files.readString(releaseFolder.resolve(ReleaseFiles.SBOM_FILE));
            final JsonNode sbom = JsonMapper.builder().build().readTree(json);

            // then
            Assertions.assertEquals("EvoAl", sbom.path("metadata").path("component").path("name").asString());
            Assertions.assertEquals("2.0", sbom.path("metadata").path("component").path("version").asString());

            final List<String> components = new ArrayList<>();
            for(final JsonNode component : sbom.path("components")) {
                final String name = component.path("name").asString();
                components.add(name + " " + licensesOf(component));

                for(final String license : licensesOf(component)) {
                    final Path text = releaseFolder.resolve(ReleaseFiles.LICENSES_FOLDER).resolve(license + ".txt");
                    Assertions.assertTrue(Files.exists(text), "No text for " + license + " of " + name);
                }
            }

            Assertions.assertEquals(List.of("core.main [Apache-2.0]",
                                            "core.arff [Apache-2.0]",
                                            "other [Apache-2.0]",
                                            "benchmark.suite [Apache-2.0]",
                                            "language [Apache-2.0]",
                                            "binding [Apache-2.0]",
                                            "gpl-lib [GPL-3.0-or-later]",
                                            "plugin-lib [EPL-2.0]",
                                            "shared-lib [Apache-2.0]",
                                            "inner-lib [BSD-3-Clause]"),
                                    components);
        }
    }

    @Nested
    @DisplayName("given the release files written for a release with the language server")
    public class GivenTheReleaseFilesWithTheLanguageServer {
        /**
         * Writes the release files with the language server into a release folder of their own, so
         *   that the licence texts of the release without it do not count.
         */
        @BeforeEach
        public void writeReleaseFilesWithTheLanguageServer() throws IOException {
            final Path folder = temporaryFolder.resolve("release-with-language-server");
            releaseFolder = Files.createDirectories(folder);
            TestLanguageServer.write(releaseFolder,
                                     "langium 4.5.0 MIT",
                                     "@scope/parser 1.2.0 LGPL-3.0-or-later",
                                     "solver-js 2.0.0 GPL-3.0-or-later");
            ReleaseFiles.write(credits, releaseFolder);
        }

        @Test
        public void aLanguageServerWithoutSbomFailsTheRelease() throws IOException {
            // given
            final Path sbom = releaseFolder.resolve("language-server/sbom.json");
            Files.delete(sbom);

            // when
            final String message = writeFailure();

            // then
            final boolean namesMissingSbom = message.contains("no SBOM");
            Assertions.assertTrue(namesMissingSbom, message);
        }

        @Test
        public void aLicenceFileOfAnotherVersionFailsTheRelease() throws IOException {
            // given
            TestLanguageServer.writeLicenseFile(releaseFolder, "langium", "4.4.0");

            // when
            final String message = writeFailure();

            // then
            final boolean namesMissingFile = message.contains("no licence file");
            final boolean namesPackage = message.contains("langium 4.5.0");
            Assertions.assertTrue(namesMissingFile, message);
            Assertions.assertTrue(namesPackage, message);
        }

        @Test
        public void aPackageWithALicenceByNameFailsTheRelease() throws IOException {
            // given
            final String licenses = "[{\"license\": {\"name\": \"The MIT License\"}}]";
            final String component = TestLanguageServer.component("langium", "4.5.0", licenses);
            TestLanguageServer.writeSbom(releaseFolder, List.of(component));

            // when
            final String message = writeFailure();

            // then
            final boolean namesPackage = message.contains("langium 4.5.0");
            final boolean namesLicence = message.contains("[The MIT License]");
            Assertions.assertTrue(namesPackage, message);
            Assertions.assertTrue(namesLicence, message);
        }

        @Test
        public void aPackageWithALicenceExpressionFailsTheRelease() throws IOException {
            // given
            final String licenses = "[{\"expression\": \"MIT OR Apache-2.0\"}]";
            final String component = TestLanguageServer.component("langium", "4.5.0", licenses);
            TestLanguageServer.writeSbom(releaseFolder, List.of(component));

            // when
            final String message = writeFailure();

            // then
            final boolean namesPackage = message.contains("langium 4.5.0");
            final boolean namesExpression = message.contains("[MIT OR Apache-2.0]");
            Assertions.assertTrue(namesPackage, message);
            Assertions.assertTrue(namesExpression, message);
        }

        @Test
        public void aPackageWithALicenceWithoutTextFailsTheRelease() throws IOException {
            // given
            TestLanguageServer.write(releaseFolder, "isc-package 1.0.0 ISC");

            // when
            final String message = writeFailure();

            // then
            Assertions.assertEquals("core.main has no text for the licence 'ISC'.", message);
        }

        @Test
        public void aPackageWithoutItsLicenceFileFailsTheRelease() throws IOException {
            // given
            final Path licenseFile = releaseFolder.resolve("language-server/licenses/langium.txt");
            Files.delete(licenseFile);

            // when
            final String message = writeFailure();

            // then
            final boolean namesPackage = message.contains("langium 4.5.0");
            Assertions.assertTrue(namesPackage, message);
        }

        @Test
        public void theLicensesFolderHoldsTheTextsOfTheLicencesOfThePackages() throws IOException {
            // when
            final List<String> files = licenseFiles();

            // then
            Assertions.assertEquals(List.of("Apache-2.0.txt", "BSD-2-Clause.txt", "BSD-3-Clause.txt", "EPL-2.0.txt",
                                            "GPL-3.0-or-later.txt", "LGPL-3.0-or-later.txt", "MIT.txt"),
                                    files);
        }

        @Test
        public void theNoticeNamesThePackagesWithTheirLicenceFiles() throws IOException {
            // when
            final String notice = notice();

            // then
            final String separator = "-".repeat(80);
            final String section = separator + "\nnpm packages of the language server and evoal-lang "
                                   + "(language-server/)\n"
                                   + separator + "\n"
                                   + "The language server and evoal-lang bundle these npm packages. The texts of the "
                                   + "licence and notice files of\n"
                                   + "each package are in language-server/licenses/<package>.txt.\n"
                                   + "\nlangium 4.5.0\n"
                                   + "Licensed under MIT (licenses/MIT.txt), licence and notice files in "
                                   + "language-server/licenses/langium.txt.\n"
                                   + "\n@scope/parser 1.2.0\n"
                                   + "Licensed under LGPL-3.0-or-later (licenses/LGPL-3.0-or-later.txt), licence and "
                                   + "notice files in language-server/licenses/@scope/parser.txt.\n"
                                   + "\nsolver-js 2.0.0\n"
                                   + "Licensed under GPL-3.0-or-later (licenses/GPL-3.0-or-later.txt), licence and "
                                   + "notice files in language-server/licenses/solver-js.txt.\n";
            final boolean endsWithSection = notice.endsWith(section);
            final boolean namesGplPackage = notice.contains("  - gpl-lib 1.0 (core)\n"
                                                            + "  - solver-js 2.0.0 (language server and "
                                                            + "evoal-lang)\n");
            Assertions.assertTrue(endsWithSection, notice);
            Assertions.assertTrue(namesGplPackage, notice);
        }

        @Test
        public void theSbomListsThePackagesAfterTheLibraries() throws IOException {
            // when
            final List<String> components = componentsOfSbom();

            // then
            final int numberOfComponents = components.size();
            final List<String> lastComponents = components.subList(numberOfComponents - 4, numberOfComponents);
            Assertions.assertEquals(List.of("inner-lib [BSD-3-Clause]",
                                            "langium [MIT]",
                                            "@scope/parser [LGPL-3.0-or-later]",
                                            "solver-js [GPL-3.0-or-later]"),
                                    lastComponents);
            Assertions.assertEquals(13, numberOfComponents);
        }
    }

    @Nested
    @DisplayName("given the release files written for a release with the language server and Node.js")
    public class GivenTheReleaseFilesWithNode {
        /**
         * Writes the release files with the language server and Node.js into a release folder of their
         *   own, so that the licence texts of the release without them do not count.
         */
        @BeforeEach
        public void writeReleaseFilesWithNode() throws IOException {
            final Path folder = temporaryFolder.resolve("release-with-node");
            releaseFolder = Files.createDirectories(folder);
            TestLanguageServer.write(releaseFolder, "langium 4.5.0 MIT");
            TestNode.write(releaseFolder, "26.15.0", "MIT");
            ReleaseFiles.write(credits, releaseFolder);
        }

        @Test
        public void aNodeWithoutSbomFailsTheRelease() throws IOException {
            // given
            final Path sbom = releaseFolder.resolve("node/sbom.json");
            Files.delete(sbom);

            // when
            final String message = writeFailure();

            // then
            final boolean namesMissingSbom = message.contains("no SBOM");
            Assertions.assertTrue(namesMissingSbom, message);
        }

        @Test
        public void theLicensesFolderHoldsTheTextOfTheLicenceOfNode() throws IOException {
            // given
            TestNode.write(releaseFolder, "26.15.0", "LGPL-3.0-or-later");

            // when
            ReleaseFiles.write(credits, releaseFolder);

            // then
            final List<String> files = licenseFiles();
            Assertions.assertEquals(List.of("Apache-2.0.txt", "BSD-2-Clause.txt", "BSD-3-Clause.txt", "EPL-2.0.txt",
                                            "GPL-3.0-or-later.txt", "LGPL-3.0-or-later.txt", "MIT.txt"),
                                    files);
        }

        @Test
        public void theNoticeEndsWithNode() throws IOException {
            // when
            final String notice = notice();

            // then
            final String separator = "-".repeat(80);
            final String section = "language-server/licenses/langium.txt.\n"
                                   + "\n" + separator + "\n"
                                   + "Node.js 26.15.0 (node/)\n"
                                   + separator + "\n"
                                   + "Node.js runs the language server and evoal-lang. Licensed under MIT "
                                   + "(licenses/MIT.txt).\n"
                                   + "Its licence and the licences and notices of the libraries that it contains are "
                                   + "in node/LICENSE.\n";
            final boolean endsWithSection = notice.endsWith(section);
            Assertions.assertTrue(endsWithSection, notice);
        }

        @Test
        public void theSbomListsNodeLast() throws IOException {
            // when
            final List<String> components = componentsOfSbom();

            // then
            final int numberOfComponents = components.size();
            final List<String> lastComponents = components.subList(numberOfComponents - 2, numberOfComponents);
            Assertions.assertEquals(List.of("langium [MIT]", "Node.js [MIT]"), lastComponents);
            Assertions.assertEquals(12, numberOfComponents);
        }
    }
}
