package de.evoal.core.api.literature;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;

import de.evoal.core.main.credits.BibTeXEntry;
import de.evoal.core.main.credits.BibTeXParser;

public class CitationListTest {
    /**
     * The path of the DL file of the module operators on the class path.
     */
    private static final String OPERATORS = "de/example/operators.dl";

    /**
     * The class loader with the two plugins of the test and core.main.
     */
    private URLClassLoader classpath;

    @TempDir
    private Path folder;

    @AfterEach
    public void closeClasspath() throws IOException {
        classpath.close();
    }

    /**
     * @param path The DL file on the class path of the jar that the test builds.
     * @param name The name of the type.
     * @return The type of the DL file, loaded from the class path of the jar.
     */
    private ClassDefinition loadType(final String path, final String name) {
        final DefinitionModule module = LanguageHelper.loadFromClasspath(path, classpath);

        return typeOf(module, name);
    }

    private static ClassDefinition typeOf(final DefinitionModule module, final String name) {
        return module.getTypes()
                     .stream()
                     .filter(type -> name.equals(type.getName()))
                     .findFirst()
                     .orElseThrow();
    }

    /**
     * Writes a module with an SBOM, credits files and DL files into a folder of the class path.
     *
     * @param dl The DL files by path.
     */
    private Path writeModule(final String name,
                             final String credits,
                             final String bibtex,
                             final String dlPath,
                             final String dl) throws IOException {
        final Path module = folder.resolve(name);
        final Path evoal = Files.createDirectories(module.resolve("META-INF/evoal"));
        Files.writeString(evoal.resolve("sbom.cdx.json"), "{}");
        Files.writeString(evoal.resolve("credits.json"), credits);
        Files.writeString(evoal.resolve("credits.bib"), bibtex);

        final Path dlFile = module.resolve(dlPath);
        Files.createDirectories(dlFile.getParent());
        Files.writeString(dlFile, dl);

        return module;
    }

    @BeforeEach
    public void writeModules() throws IOException {
        final Path operators = writeModule("operators", """
                {"citations": ["plugin2026paper"],
                 "libraries": [{"library": "org.example:tool", "purpose": "Test.", "citations": ["tool2020library"]}]}
                """, """
                @misc{plugin2026paper, title = {The plugin}}
                @misc{tool2020library, title = {The tool}}
                @article{harik1996learning, author = {G. R. Harik}, title = {Learning linkage},
                         journal = {FOGA}, year = 1996}
                """, "de/example/operators.dl", """
                import "definitions" from 'de.evoal.core.constraints';

                module de.example.operators {
                    @Literature { keys := ["harik1996learning"]; }
                    abstract type crossover {}

                    @Literature { keys := ["berger2024evoal"]; }
                    type 'linkage-crossover' extends crossover {}
                }
                """);
        final Path other = writeModule("other", """
                {"libraries": []}
                """, """
                @misc{harik1996learning, title = {Another entry with the same key}}
                """, "de/other/other.dl", """
                module de.other {
                    type unused {}
                }
                """);

        classpath = new URLClassLoader(new URL[] {other.toUri().toURL(), operators.toUri().toURL()},
                                       CitationListTest.class.getClassLoader());
    }

    @Nested
    @DisplayName("given two modules with credits and literature on the class path")
    public class GivenTwoModulesWithLiterature {
        @Test
        public void aDefinitionOutsideOfTheModulesAddsOnlyItsOwnKeys() throws IOException {
            // given
            final Path standalone = folder.resolve("standalone.dl");
            final Path file = Files.writeString(standalone, """
                    import "definitions" from 'de.evoal.core.constraints';

                    module standalone {
                        @Literature { keys := ["unknown2000key"]; }
                        type operator {}
                    }
                    """);
            final LiteratureIndex index = LiteratureIndex.load(classpath);
            final CitationList citations = new CitationList(index);
            final DefinitionModule module = LanguageHelper.loadFromFile(file);
            final ClassDefinition operator = typeOf(module, "operator");

            // when
            citations.add(operator);

            // then: the unknown key has no entry and is left out of the BibTeX
            Assertions.assertEquals(List.of("berger2024evoal", "unknown2000key"), citations.keys());
            final String bibtex = citations.toBibTeX();
            final List<String> bibtexKeys = BibTeXParser.parse(bibtex)
                                                        .stream()
                                                        .map(BibTeXEntry::key)
                                                        .toList();
            Assertions.assertEquals(List.of("berger2024evoal"), bibtexKeys);
        }

        @Test
        public void theBibTeXHoldsEveryEntryOnceAndPrefersTheEntryOfTheCitingModule() {
            // given
            final LiteratureIndex index = LiteratureIndex.load(classpath);
            final CitationList citations = new CitationList(index);
            final ClassDefinition linkageCrossover = loadType(OPERATORS, "linkage-crossover");
            citations.add(linkageCrossover);

            // when
            final String bibtex = citations.toBibTeX();
            final List<BibTeXEntry> entries = BibTeXParser.parse(bibtex);

            // then
            final List<String> keys = entries.stream()
                                             .map(BibTeXEntry::key)
                                             .toList();
            Assertions.assertEquals(List.of("berger2024evoal", "harik1996learning", "plugin2026paper",
                                            "tool2020library"),
                                    keys);
            Assertions.assertEquals("Learning linkage", entries.get(1).fields().get("title"));
        }

        @Test
        public void theKeysStartWithEvoAlFollowedByTypesSuperTypesModulesAndLibraries() {
            // given
            final LiteratureIndex index = LiteratureIndex.load(classpath);
            final CitationList citations = new CitationList(index);
            final ClassDefinition linkageCrossover = loadType(OPERATORS, "linkage-crossover");
            final ClassDefinition crossover = loadType(OPERATORS, "crossover");

            // when
            citations.add(linkageCrossover);
            citations.add(crossover);

            // then
            Assertions.assertEquals(List.of("berger2024evoal", "harik1996learning", "plugin2026paper",
                                            "tool2020library"),
                                    citations.keys());
        }
    }
}
