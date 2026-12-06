package de.evoal.core.main.credits;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class LiteratureSourcesTest {
    @TempDir
    private Path classesFolder;

    private LiteratureSources read() throws IOException {
        return LiteratureSources.read(classesFolder, LiteratureSourcesTest.class.getClassLoader());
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
        public void anAnnotationWithoutTheImportOfItsTypeIsReported() throws IOException {
            // given
            writeDl("broken.dl", """
                    module de.example.broken {
                        @Literature { keys := ["deb2002fast"]; }
                        type 'nsga2-selection' {}
                    }
                    """);

            // when
            final LiteratureSources literature = read();

            // then
            final List<String> problems = literature.problems();
            Assertions.assertEquals(1, problems.size(), problems.toString());
            Assertions.assertTrue(problems.getFirst().startsWith("The @Literature of "
                                                                 + "'de.example.broken.nsga2-selection' in "),
                                  problems.toString());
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
