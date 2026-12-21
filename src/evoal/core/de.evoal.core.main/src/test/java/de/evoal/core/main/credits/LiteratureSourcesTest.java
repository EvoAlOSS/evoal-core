package de.evoal.core.main.credits;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.Definition;
import de.evoal.languages.v202704.dl.DefinitionModule;

import de.evoal.core.api.languages.LiteratureReader;

public class LiteratureSourcesTest {
    @TempDir
    private Path classesFolder;

    private LiteratureSources read() throws IOException {
        return LiteratureSources.read(classesFolder, LiteratureSourcesTest.class.getClassLoader());
    }

    /**
     * @param module The model of a DL file, as a run reads it.
     * @return The keys that {@link LiteratureReader} finds in it, each with the definitions that name it.
     */
    private static Map<String, Set<String>> citationsOf(final DefinitionModule module) {
        final Map<String, Set<String>> citations = new HashMap<>();
        Stream.of(module.getTypes(), module.getEnums(), module.getFunctions())
              .<Definition>flatMap(List::stream)
              .forEach(definition -> {
                  final String citer = "'" + module.getName() + "." + definition.getName() + "'";
                  LiteratureReader.ownKeysOf(definition)
                                  .forEach(key -> citations.computeIfAbsent(key, newKey -> new HashSet<>())
                                                           .add(citer));
              });

        return citations;
    }

    /**
     * @return The citations with the definitions as sets, as a model does not have the order of the file.
     */
    private static Map<String, Set<String>> withoutOrder(final Map<String, List<String>> citations) {
        return citations.entrySet()
                        .stream()
                        .collect(Collectors.toMap(Map.Entry::getKey, entry -> Set.copyOf(entry.getValue())));
    }

    private void writeDl(final String name, final String text) throws IOException {
        final Path file = classesFolder.resolve("de/example").resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    @Nested
    @DisplayName("given a DL file with @Literature annotations")
    public class GivenADlFileWithLiterature {
        @Test
        public void aFileThatCannotBeFollowedIsReportedAndTheOthersAreRead() throws IOException {
            // given
            writeDl("broken.dl", """
                    module de.example.broken {
                        @Literature { keys := ["deb2002fast"]; }
                        type 'nsga2-selection' {
                    }
                    """);
            writeDl("valid.dl", """
                    module de.example.valid {
                        @Literature { keys := ["deb2002fast"]; }
                        type 'nsga2-selection' {}
                    }
                    """);

            // when
            final LiteratureSources literature = read();

            // then
            final Path broken = Path.of("de/example/broken.dl");
            final List<String> problems = List.of("Cannot read the @Literature of the DL file " + broken
                                                  + ": the '{' in line 1 is not closed.");
            final Map<String, List<String>> citations = Map.of("deb2002fast",
                                                               List.of("'de.example.valid.nsga2-selection'"));
            Assertions.assertEquals(problems, literature.problems());
            Assertions.assertEquals(citations, literature.dlCitations());
        }

        @Test
        public void theKeysOfTypesAndDeclarationsAreCollectedWithTheirDefinitions()
                throws IOException {
            // given
            writeDl("operators.dl", """
                    import "definitions" from 'de.evoal.core.constraints';

                    module de.example.operators {
                        @Literature { keys := ["deb2002fast"]; }
                        type 'nsga2-selection' {}

                        @Literature { keys := ["deb2002fast", "harik1996learning"]; }
                        type 'crowded-comparator' {}

                        @Literature { keys := ["harik1996learning"]; }
                        def void 'building-block'(array data features);

                        type plain {}
                    }
                    """);

            // when
            final LiteratureSources literature = read();

            // then
            final List<String> debDefinitions = List.of("'de.example.operators.nsga2-selection'",
                                                        "'de.example.operators.crowded-comparator'");
            final List<String> harikDefinitions = List.of("'de.example.operators.crowded-comparator'",
                                                          "'de.example.operators.building-block'");
            final Map<String, List<String>> expected = Map.of("deb2002fast", debDefinitions,
                                                              "harik1996learning", harikDefinitions);
            Assertions.assertEquals(List.of(), literature.problems());
            Assertions.assertEquals(expected, literature.dlCitations());
        }
    }

    @Nested
    @DisplayName("given DL files that a run reads as models")
    public class GivenModels {
        @Test
        public void theDlFilesOfTheCoreNameTheKeysOfTheirModels() throws IOException {
            // given
            final Path resources = Path.of("src/main/resources");
            final List<String> files;
            try(Stream<Path> paths = Files.walk(resources)) {
                files = paths.filter(path -> path.toString().endsWith(".dl"))
                             .map(path -> resources.relativize(path).toString().replace('\\', '/'))
                             .toList();
            }

            // when
            final Map<String, Set<String>> ofTheModels = new HashMap<>();
            for(final String file : files) {
                final DefinitionModule module = LanguageHelper.loadFromClasspath(file);
                citationsOf(module).forEach((key, citers) -> ofTheModels.computeIfAbsent(key, newKey -> new HashSet<>())
                                                                        .addAll(citers));
            }

            final LiteratureSources literature = LiteratureSources.read(resources,
                                                                        LiteratureSourcesTest.class.getClassLoader());

            // then
            Assertions.assertFalse(files.isEmpty());
            Assertions.assertEquals(List.of(), literature.problems());
            Assertions.assertEquals(ofTheModels, withoutOrder(literature.dlCitations()));
        }

        @Test
        public void theKeysOfATextWithEveryKindOfDefinitionAreTheOnesOfItsModel() throws IOException {
            // given
            final String text = """
                    import "definitions" from 'de.evoal.core.constraints';

                    module de.example.'every-kind' {
                        /** @Literature { keys := ["comment"]; } */
                        @Literature { keys := ["a", "b\\"c", "\\u0041"]; } // "line"
                        abstract type 'base type' {
                            @Literature { keys := ["attribute"]; }
                            'value' : integer := 2;
                        }

                        const integer 'constant' := 2 * (3 + 4);

                        @'de.evoal.core.constraints'.Literature { 'keys' := ["d", "a", "d"]; }
                        type derived extends 'base type' {}

                        @Literature { keys := ["e"]; }
                        nominal enum 'type' ( 'small', large );

                        @Literature { keys := ["f"]; }
                        def array instance 'base type' create(real factor,
                                                              @Literature { keys := ["parameter"]; } data feature);
                    }
                    """;
            writeDl("every-kind.dl", text);

            // when
            final DefinitionModule module = LanguageHelper.parse("de/example/every-kind.dl", text);
            final LiteratureSources literature = read();

            // then
            final Map<String, Set<String>> ofTheModel = citationsOf(module);
            Assertions.assertEquals(Set.of("a", "b\"c", "A", "d", "e", "f"), ofTheModel.keySet());
            Assertions.assertEquals(ofTheModel, withoutOrder(literature.dlCitations()));
        }
    }

    @Nested
    @DisplayName("given a citations file of the module itself")
    public class GivenOwnCitations {
        @Test
        public void theCitationsOfTheClassPathAreDependenciesButNotTheModulesOwn()
                throws IOException {
            // given
            final Path ownCitations = classesFolder.resolve(CreditsFiles.FOLDER)
                                                   .resolve(CreditsFiles.CITATIONS_FILE);
            Files.createDirectories(ownCitations.getParent());
            Files.writeString(ownCitations, "@misc{own2026, title = {Own}}");

            // when (the module's output folder is on the class path, as in the build)
            final URL classesUrl = classesFolder.toUri().toURL();
            final ClassLoader parent = LiteratureSourcesTest.class.getClassLoader();
            final LiteratureSources literature;
            try(URLClassLoader classpath = new URLClassLoader(new URL[] {classesUrl}, parent)) {
                literature = LiteratureSources.read(classesFolder, classpath);
            }

            // then (core.main's citations are on the class path of the test)
            final Map<String, String> dependencies = literature.dependencyEntries();
            Assertions.assertTrue(dependencies.containsKey("berger2024evoal"), dependencies.toString());
            Assertions.assertFalse(dependencies.containsKey("own2026"), dependencies.toString());
        }
    }

    @Nested
    @DisplayName("given a module without DL files")
    public class GivenNoDlFiles {
        @Test
        public void noDlCitationsAreFound() throws IOException {
            // when
            final LiteratureSources literature = read();

            // then
            Assertions.assertEquals(Map.of(), literature.dlCitations());
            Assertions.assertEquals(List.of(), literature.problems());
        }
    }
}
