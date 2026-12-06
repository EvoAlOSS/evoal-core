package de.evoal.core.main.credits;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

public class CreditsCheckTest {
    /**
     * The licences whose texts the check knows in these tests.
     */
    private static final Set<String> KNOWN_LICENSES = Set.of("Apache-2.0", "MIT", "EPL-2.0");

    /**
     * The file name of the module jar.
     */
    private static final String MODULE_JAR = "plugin-1.0.jar";

    /**
     * The SBOM components written by {@link #writeSbom()}.
     */
    private final List<String> components = new ArrayList<>();

    /**
     * The folder with the files of {@link CreditsFiles}.
     */
    private Path creditsFolder;

    /**
     * The folder with the module jar and the jars it ships.
     */
    private Path shippedFolder;

    @TempDir
    private Path temporaryFolder;

    /**
     * Adds a jar to the shipped folder and its component to the SBOM.
     *
     * @param licenses The licence entries of the component as CycloneDX JSON.
     */
    private void addShipped(final String group, final String name, final String licenses) throws IOException {
        final String fileName = name + "-1.0.jar";
        final byte[] content = (group + ":" + name).getBytes(StandardCharsets.UTF_8);
        Files.write(shippedFolder.resolve(fileName), content);

        addToSbom(group, name, licenses, content);
    }

    private void addToSbom(final String group, final String name, final String licenses, final byte[] content) {
        final String hash = sha256Of(content);
        components.add("""
                {
                    "group": "%s",
                    "name": "%s",
                    "version": "1.0",
                    "licenses": [%s],
                    "hashes": [{"alg": "SHA-1", "content": "00"}, {"alg": "SHA-256", "content": "%s"}]
                }""".formatted(group, name, licenses, hash));
    }

    private List<String> check() throws IOException {
        writeSbom();

        final CreditsCheck check = new CreditsCheck(creditsFolder, shippedFolder, MODULE_JAR, KNOWN_LICENSES::contains);

        return check.run();
    }

    private List<String> check(final LiteratureSources literature) throws IOException {
        writeSbom();

        final CreditsCheck check = new CreditsCheck(creditsFolder,
                                                    shippedFolder,
                                                    MODULE_JAR,
                                                    KNOWN_LICENSES::contains,
                                                    literature);

        return check.run();
    }

    /**
     * @return A CycloneDX licence entry with an SPDX id.
     */
    private static String license(final String id) {
        return "{\"license\": {\"id\": \"" + id + "\"}}";
    }

    @BeforeEach
    public void prepareFolders() throws IOException {
        creditsFolder = Files.createDirectory(temporaryFolder.resolve("credits"));
        shippedFolder = Files.createDirectory(temporaryFolder.resolve("shipped"));
    }

    private String readSbom() throws IOException {
        return Files.readString(creditsFolder.resolve(CreditsFiles.SBOM_FILE));
    }

    /**
     * @return The SBOM that {@link #writeSbom()} writes.
     */
    private String sbomWithComponents() {
        final String list = String.join(",\n", components);

        return "{\"bomFormat\": \"CycloneDX\", \"components\": [" + list + "]}";
    }

    /**
     * @return The scopes of the components of the SBOM file by name.
     */
    private Map<String, String> scopes() throws IOException {
        final JsonNode sbom = JsonMapper.builder()
                                        .build()
                                        .readTree(readSbom());
        final Map<String, String> scopes = new HashMap<>();
        for(final JsonNode component : sbom.path("components")) {
            scopes.put(component.path("name").asString(), component.path("scope").asString());
        }

        return scopes;
    }

    private static String sha256Of(final byte[] content) {
        try {
            final byte[] hash = MessageDigest.getInstance("SHA-256")
                                             .digest(content);

            return HexFormat.of()
                            .formatHex(hash);
        } catch(final NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private void writeCredits(final String json) throws IOException {
        Files.writeString(creditsFolder.resolve(CreditsFiles.CREDITS_FILE), json);
    }

    private void writeSbom() throws IOException {
        Files.writeString(creditsFolder.resolve(CreditsFiles.SBOM_FILE), sbomWithComponents());
    }

    @Nested
    @DisplayName("given a shipped library of the SBOM")
    public class GivenAShippedLibrary {
        @Test
        public void aLibraryWithoutEntryIsReported() throws IOException {
            // given
            addShipped("org.example", "library", license("MIT"));

            // when
            final List<String> problems = check();

            // then
            Assertions.assertEquals(List.of("The shipped library 'org.example:library' (version 1.0) has no entry in "
                                            + "credits.json."),
                                    problems);
        }

        @Test
        public void aLibraryWithSeveralLicencesMustChooseOne() throws IOException {
            // given
            addShipped("org.example", "dual", license("EPL-2.0") + ", " + license("GPL-2.0-with-classpath-exception"));
            writeCredits("""
                    {"libraries": [{"library": "org.example:dual", "purpose": "Test."}]}""");

            // when
            final List<String> problems = check();

            // then
            Assertions.assertEquals(1, problems.size(), problems.toString());
            Assertions.assertTrue(problems.get(0).contains("several licences"), problems.toString());
        }

        @Test
        public void bundledCodeOfALibraryNeedsNoCopyrightNotice() throws IOException {
            // given
            addShipped("org.example", "library", license("Apache-2.0"));
            writeCredits("""
                    {
                        "libraries": [
                            {
                                "library": "org.example:library",
                                "purpose": "Test.",
                                "bundled": [{"name": "native", "licenses": ["MIT"]}, {"name": "native", "licenses": []}]
                            }
                        ]
                    }""");

            // when
            final List<String> problems = check();

            // then
            Assertions.assertEquals(List.of("The bundled code 'org.example:library/native' has two entries in "
                                            + "credits.json.",
                                            "The bundled code 'org.example:library/native' has no licence."),
                                    problems);
        }

        @Test
        public void aChosenLicenceIsAccepted() throws IOException {
            // given
            addShipped("org.example", "dual", license("EPL-2.0") + ", " + license("GPL-2.0-with-classpath-exception"));
            writeCredits("""
                    {"libraries": [{"library": "org.example:dual", "purpose": "Test.", "licenses": ["EPL-2.0"]}]}""");

            // when
            final List<String> problems = check();

            // then
            Assertions.assertEquals(List.of(), problems);
        }

        @Test
        public void aLicenceWithoutSpdxIdIsReported() throws IOException {
            // given
            addShipped("org.example", "library", "{\"license\": {\"name\": \"Public Domain\"}}");
            writeCredits("""
                    {"libraries": [{"library": "org.example:library", "purpose": "Test."}]}""");

            // when
            final List<String> problems = check();

            // then
            Assertions.assertEquals(1, problems.size(), problems.toString());
            Assertions.assertTrue(problems.get(0).contains("without SPDX id [Public Domain]"), problems.toString());
        }

        @Test
        public void aLicenceWithoutTextIsReported() throws IOException {
            // given
            addShipped("org.example", "library", license("BSD-3-Clause"));
            writeCredits("""
                    {"libraries": [{"library": "org.example:library", "purpose": "Test."}]}""");

            // when
            final List<String> problems = check();

            // then
            Assertions.assertEquals(1, problems.size(), problems.toString());
            Assertions.assertTrue(problems.get(0).contains("no text for the licence 'BSD-3-Clause'"),
                                  problems.toString());
        }
    }

    @Nested
    @DisplayName("given complete credits for the shipped libraries")
    public class GivenCompleteCredits {
        @Test
        public void theCheckFindsNoProblemsAndMarksTheSbom() throws IOException {
            // given
            addShipped("org.example", "library", license("Apache-2.0"));
            addShipped("de.evoal.languages", "language", "");
            addToSbom("org.example", "not-shipped", "", new byte[] {1, 2, 3});
            Files.writeString(shippedFolder.resolve(MODULE_JAR), "the module itself");
            writeCredits("""
                    {
                        "libraries": [
                            {
                                "library": "org.example:library",
                                "purpose": "Test.",
                                "citations": ["key"],
                                "bundled": [{"name": "native", "licenses": ["MIT"], "url": "https://example.org"}]
                            }
                        ]
                    }""");
            Files.writeString(creditsFolder.resolve(CreditsFiles.CITATIONS_FILE), "@misc{key, title = {Title}}");

            // when
            final List<String> problems = check();

            // then
            Assertions.assertEquals(List.of(), problems);
            Assertions.assertEquals(Map.of("library", ShippedScopes.REQUIRED,
                                           "language", ShippedScopes.REQUIRED,
                                           "not-shipped", ShippedScopes.EXCLUDED),
                                    scopes());
        }

        @Test
        public void aSecondCheckLeavesTheSbomUnchanged() throws IOException {
            // given
            addShipped("org.example", "library", license("MIT"));
            addToSbom("org.example", "not-shipped", "", new byte[] {1});
            writeCredits("""
                    {"libraries": [{"library": "org.example:library", "purpose": "Test."}]}""");

            // when
            final List<String> problems = check();
            final String marked = readSbom();

            final CreditsCheck again = new CreditsCheck(creditsFolder,
                                                        shippedFolder,
                                                        MODULE_JAR,
                                                        KNOWN_LICENSES::contains);
            final List<String> problemsAgain = again.run();

            // then
            Assertions.assertEquals(List.of(), problems);
            Assertions.assertEquals(List.of(), problemsAgain);
            Assertions.assertEquals(marked, readSbom());
        }
    }

    @Nested
    @DisplayName("given a library that contains other libraries")
    public class GivenContainedLibraries {
        @Test
        public void aContainedLibraryNeedsNoEntryAndIsMarkedAsShipped() throws IOException {
            // given
            addShipped("org.example", "merged", license("EPL-2.0"));
            addToSbom("org.example", "inner", license("EPL-2.0"), new byte[] {1});
            addToSbom("org.example", "not-shipped", "", new byte[] {2});
            writeCredits("""
                    {"libraries": [{"library": "org.example:merged", "purpose": "Test.", \
                    "contains": ["org.example:inner"]}]}""");

            // when
            final List<String> problems = check();

            // then
            Assertions.assertEquals(List.of(), problems);
            Assertions.assertEquals(Map.of("merged", ShippedScopes.REQUIRED,
                                           "inner", ShippedScopes.REQUIRED,
                                           "not-shipped", ShippedScopes.EXCLUDED),
                                    scopes());
        }

        @Test
        public void everyFaultOfTheContainedLibrariesIsReportedAndTheSbomStaysUnmarked()
                throws IOException {
            // given
            addShipped("org.example", "merged", license("EPL-2.0"));
            addShipped("org.example", "separate", license("MIT"));
            addToSbom("org.example", "unlicensed", "", new byte[] {1});
            addToSbom("de.evoal.languages", "language", "", new byte[] {2});
            writeCredits("""
                    {
                        "libraries": [
                            {
                                "library": "org.example:merged",
                                "purpose": "Test.",
                                "contains": ["org.example:missing", "org.example:separate", "org.example:unlicensed",
                                             "de.evoal.languages:language", "org.example:missing"]
                            },
                            {"library": "org.example:separate", "purpose": "Test."}
                        ]
                    }""");
            final String original = sbomWithComponents();

            // when
            final List<String> problems = check();

            // then
            Assertions.assertEquals(List.of("The library 'org.example:missing' inside 'org.example:merged' is not part "
                                            + "of the SBOM of the module.",
                                            "The library 'org.example:separate' inside 'org.example:merged' is also "
                                            + "shipped as a jar of its own.",
                                            "The POM of 'org.example:unlicensed' states no licence; a library inside "
                                            + "another one is used under the licence of its POM.",
                                            "The library 'de.evoal.languages:language' inside 'org.example:merged' is "
                                            + "one of EvoAl's own artifacts.",
                                            "The library 'org.example:missing' inside 'org.example:merged' is named "
                                            + "twice in 'contains'."),
                                    problems);
            Assertions.assertEquals(original, readSbom(), "An SBOM with problems is not marked.");
        }
    }

    @Nested
    @DisplayName("given code that the module bundles")
    public class GivenBundledCodeOfTheModule {
        @Test
        public void completeEntriesOfBundledCodeAreAccepted() throws IOException {
            // given
            writeCredits("""
                    {
                        "bundled": [
                            {
                                "name": "ported benchmark",
                                "licenses": ["MIT"],
                                "url": "https://example.org/benchmark",
                                "copyright": "Copyright 2013, Jane Doe"
                            },
                            {"name": "native code", "licenses": ["Apache-2.0"], "copyright": "Copyright 2020, John Doe"}
                        ]
                    }""");

            // when
            final List<String> problems = check();

            // then
            Assertions.assertEquals(List.of(), problems);
        }

        @Test
        public void everyFaultOfTheBundledCodeIsReported() throws IOException {
            // given
            writeCredits("""
                    {
                        "bundled": [
                            {"name": "unknown", "licenses": ["BSD-2-Clause"], "copyright": "Copyright 2013, Jane Doe"},
                            {"name": "unlicensed", "copyright": "Copyright 2013, Jane Doe"},
                            {"name": "anonymous", "licenses": ["MIT"]},
                            {"licenses": ["MIT"], "copyright": "Copyright 2013, Jane Doe"},
                            {"name": "unknown", "licenses": ["MIT"], "copyright": "Copyright 2013, Jane Doe"}
                        ]
                    }""");

            // when
            final List<String> problems = check();

            // then
            Assertions.assertEquals(List.of("core.main has no text for the licence 'BSD-2-Clause' of 'unknown' "
                                            + "(META-INF/evoal/licenses/BSD-2-Clause.txt).",
                                            "The bundled code 'unlicensed' has no licence.",
                                            "The bundled code 'anonymous' has no copyright notice.",
                                            "Bundled code of the module has no name.",
                                            "The bundled code 'unknown' has two entries in credits.json."),
                                    problems);
        }
    }

    @Nested
    @DisplayName("given shipped jars, an SBOM and credits that do not match")
    public class GivenMismatchedFiles {
        @Test
        public void aJarOutsideOfTheSbomIsReported() throws IOException {
            // given
            Files.writeString(shippedFolder.resolve("unknown.jar"), "unknown");

            // when
            final List<String> problems = check();

            // then
            Assertions.assertEquals(List.of("The shipped jar 'unknown.jar' is not part of the SBOM of the module."),
                                    problems);
        }

        @Test
        public void anEntryOfNoShippedLibraryIsReported() throws IOException {
            // given
            writeCredits("""
                    {"libraries": [{"library": "org.example:gone", "purpose": "Test."}]}""");

            // when
            final List<String> problems = check();

            // then
            Assertions.assertEquals(1, problems.size(), problems.toString());
            Assertions.assertTrue(problems.get(0).contains("names no third-party library"), problems.toString());
        }

        @Test
        public void aMissingSbomIsReported() {
            // given
            final CreditsCheck check = new CreditsCheck(creditsFolder,
                                                        shippedFolder,
                                                        MODULE_JAR,
                                                        KNOWN_LICENSES::contains);

            // when
            final List<String> problems = check.run();

            // then
            Assertions.assertEquals(1, problems.size(), problems.toString());
            Assertions.assertTrue(problems.get(0).contains("is missing"), problems.toString());
        }

        @Test
        public void aMissingShippedFolderMeansNothingIsShipped() throws IOException {
            // given
            addToSbom("org.example", "not-shipped", "", new byte[] {1});
            Files.delete(shippedFolder);

            // when
            final List<String> problems = check();

            // then
            Assertions.assertEquals(List.of(), problems);
            Assertions.assertEquals(Map.of("not-shipped", ShippedScopes.EXCLUDED), scopes());
        }
    }

    @Nested
    @DisplayName("given credits files that are not valid")
    public class GivenInvalidFiles {
        @Test
        public void aMisspeltFieldMakesTheCreditsInvalid() throws IOException {
            // given
            writeCredits("""
                    {"libraries": [{"library": "org.example:library", "purpose": "Test.", "licence": ["MIT"]}]}""");

            // when
            final List<String> problems = check();

            // then
            Assertions.assertEquals(1, problems.size(), problems.toString());
            Assertions.assertTrue(problems.get(0).startsWith("credits.json is not valid"), problems.toString());
        }

        @Test
        public void invalidBibTeXIsReported() throws IOException {
            // given
            Files.writeString(creditsFolder.resolve(CreditsFiles.CITATIONS_FILE), "@misc{key, title = {A}");

            // when
            final List<String> problems = check();

            // then
            Assertions.assertEquals(1, problems.size(), problems.toString());
            Assertions.assertTrue(problems.get(0).startsWith("credits.bib is not valid"), problems.toString());
        }
    }

    @Nested
    @DisplayName("given citations of the module, its libraries and its DL definitions")
    public class GivenCitations {
        @Test
        public void aDlCitationWithoutEntryIsReported() throws IOException {
            // given
            writeCredits("""
                    {"libraries": []}""");
            Files.writeString(creditsFolder.resolve(CreditsFiles.CITATIONS_FILE),
                              "@misc{harik1996learning, title = {Learning linkage}}");
            final LiteratureSources literature = new LiteratureSources(
                    Map.of("harik1996learning", List.of("'m.linkage-crossover'"),
                           "deb2002fast", List.of("'m.nsga2-selection'", "'m.crowded-comparator'")),
                    Map.of(),
                    List.of());

            // when
            final List<String> problems = check(literature);

            // then
            Assertions.assertEquals(List.of("The citation 'deb2002fast' of the DL definition(s) 'm.nsga2-selection', "
                                            + "'m.crowded-comparator' is missing in credits.bib and in the credits.bib "
                                            + "of the dependencies."), problems);
        }

        @Test
        public void redefiningAKeyOfADependencyIsReportedButCitingItIsAccepted() throws IOException {
            // given
            writeCredits("""
                    {"citations": ["berger2024evoal"], "libraries": []}""");
            Files.writeString(creditsFolder.resolve(CreditsFiles.CITATIONS_FILE),
                              "@misc{deb2002fast, title = {A fast and elitist multiobjective genetic algorithm}}");
            final LiteratureSources literature = new LiteratureSources(
                    Map.of("berger2024evoal", List.of("'m.memory-model'"),
                           "deb2002fast", List.of("'m.nsga2-selection'")),
                    Map.of("berger2024evoal", "core.main", "deb2002fast", "optimisation.api"),
                    List.of());

            // when
            final List<String> problems = check(literature);

            // then
            Assertions.assertEquals(List.of("The entry 'deb2002fast' in credits.bib redefines the entry of a "
                                            + "dependency (optimisation.api); cite that one instead."), problems);
        }

        @Test
        public void aMissingCitationOfTheModuleIsReported() throws IOException {
            // given
            writeCredits("""
                    {"citations": ["module", "missing"], "libraries": []}""");
            Files.writeString(creditsFolder.resolve(CreditsFiles.CITATIONS_FILE), "@misc{module, title = {Paper}}");

            // when
            final List<String> problems = check();

            // then
            Assertions.assertEquals(List.of("The citation 'missing' of the module is missing in credits.bib and in "
                                            + "the credits.bib of the dependencies."), problems);
        }

        @Test
        public void unreadableDlAnnotationsAreReported() throws IOException {
            // given
            writeCredits("""
                    {"libraries": []}""");
            final LiteratureSources literature = new LiteratureSources(Map.of(),
                                                                       Map.of(),
                                                                       List.of("cannot be resolved"));

            // when
            final List<String> problems = check(literature);

            // then
            Assertions.assertEquals(List.of("cannot be resolved"), problems);
        }

        @Test
        public void entriesNeedTheRequiredFieldsOfTheirType() throws IOException {
            // given
            writeCredits("""
                    {"citations": ["article", "book", "online"], "libraries": []}""");
            Files.writeString(creditsFolder.resolve(CreditsFiles.CITATIONS_FILE), """
                    @article{article, author = {A}, title = {T}, year = 2000}
                    @book{book, editor = {E}, title = {T}, publisher = {P}, year = 2000}
                    @online{online, title = {T}}
                    """);

            // when
            final List<String> problems = check();

            // then
            Assertions.assertEquals(2, problems.size(), problems.toString());
            Assertions.assertEquals("The entry 'article' in credits.bib has no journal, which '@article' requires.",
                                    problems.get(0));
            Assertions.assertTrue(problems.get(1).startsWith("The entry 'online' in credits.bib has the entry type "
                                                             + "'@online', which is not supported"),
                                  problems.toString());
        }

        @Test
        public void everyFaultOfTheCitationsOfALibraryIsReported() throws IOException {
            // given
            addShipped("org.example", "library", license("MIT"));
            writeCredits("""
                    {"libraries": [{"library": "org.example:library", "purpose": "Test.", \
                    "citations": ["missing"]}]}""");
            Files.writeString(creditsFolder.resolve(CreditsFiles.CITATIONS_FILE), "@misc{unused, year = 2000}");

            // when
            final List<String> problems = check();

            // then
            Assertions.assertEquals(3, problems.size(), problems.toString());
            Assertions.assertTrue(problems.get(0).contains("'missing'"), problems.toString());
            Assertions.assertTrue(problems.get(1).contains("'unused'"), problems.toString());
            Assertions.assertTrue(problems.get(2).contains("has no title"), problems.toString());
        }
    }
}
