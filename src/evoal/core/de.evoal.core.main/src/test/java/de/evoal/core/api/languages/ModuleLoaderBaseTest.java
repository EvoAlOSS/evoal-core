package de.evoal.core.api.languages;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.mockito.Mockito;

import de.evoal.languages.model.utils.scoping.ClasspathGlobalScopeProvider;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;

import de.evoal.core.api.utils.EvoalIOException;
import de.evoal.core.api.validation.components.MetaValidationComponent;

/**
 * Loading a configuration with its imports: every file once, also with cycles, and an import
 *   that no reference points into (#404). The file names differ between the groups, because
 *   the search path of the scoping is static and keeps the folders of earlier tests.
 */
public class ModuleLoaderBaseTest {
    @TempDir
    private Path folder;

    private DataDescriptionModuleLoader loader;

    @BeforeEach
    void setUp() {
        loader = new DataDescriptionModuleLoader();
        loader.validator = Mockito.mock(MetaValidationComponent.class);

        final String searchPath = folder.toString();
        ClasspathGlobalScopeProvider.addSearchPath(searchPath);
    }

    private Path write(final String name, final String content) throws IOException {
        final Path file = folder.resolve(name + ".ddl");
        Files.writeString(file, content);

        return file;
    }

    /**
     * @return A DDL module with one data and the given imports.
     */
    private static String module(final String name, final String... imports) {
        final String importLines = List.of(imports)
                                       .stream()
                                       .map(imported -> "import \"data\" from '" + imported + "';\n")
                                       .collect(Collectors.joining());

        return importLines + """

                module '%s' {
                    data:
                        quotient real data '%s-x';
                }
                """.formatted(name, name);
    }

    /**
     * @return How often each file of the resource set is loaded, by the file name of its URI.
     */
    private static Map<String, Long> loadsByFile(final DataDescriptionModule module) {
        final List<Resource> resources = module.eResource()
                                               .getResourceSet()
                                               .getResources();

        return resources.stream()
                        .map(Resource::getURI)
                        .map(URI::lastSegment)
                        .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
    }

    @Nested
    @DisplayName("given two files that import each other")
    class GivenACycle {
        private Path first;

        @BeforeEach
        void writeFiles() throws IOException {
            first = write("cycle-first", module("cycle-first", "cycle-second"));
            write("cycle-second", module("cycle-second", "cycle-first"));
        }

        @Test
        void loadingTheFirstLoadsBothFilesOnce() {
            // when
            final DataDescriptionModule module = loader.load(first.toString());

            // then
            final Map<String, Long> loads = loadsByFile(module);
            Assertions.assertEquals("cycle-first", module.getName());
            Assertions.assertEquals(1L, loads.get("cycle-first.ddl"), loads.toString());
            Assertions.assertEquals(1L, loads.get("cycle-second.ddl"), loads.toString());
        }
    }

    @Nested
    @DisplayName("given a file whose two imports import the same file")
    class GivenADiamond {
        private Path top;

        @BeforeEach
        void writeFiles() throws IOException {
            top = write("diamond-top", module("diamond-top", "diamond-left", "diamond-right"));
            write("diamond-left", module("diamond-left", "diamond-bottom"));
            write("diamond-right", module("diamond-right", "diamond-bottom"));
            write("diamond-bottom", module("diamond-bottom"));
        }

        @Test
        void everyFileIsLoadedOnceAndTheTopIsTheModule() {
            // when
            final DataDescriptionModule module = loader.load(top.toString());

            // then
            final Map<String, Long> loads = loadsByFile(module);
            Assertions.assertEquals("diamond-top", module.getName());
            Assertions.assertEquals(Map.of("diamond-top.ddl", 1L, "diamond-left.ddl", 1L, "diamond-right.ddl", 1L,
                                           "diamond-bottom.ddl", 1L),
                                    loads);
        }

        @Test
        void everyFileIsLoadedAfterItsImportsAndTheTopIsLast() {
            // when
            final DataDescriptionModule module = loader.load(top.toString());

            // then
            final List<String> order = module.eResource()
                                             .getResourceSet()
                                             .getResources()
                                             .stream()
                                             .map(Resource::getURI)
                                             .map(URI::lastSegment)
                                             .toList();
            final int bottom = order.indexOf("diamond-bottom.ddl");
            Assertions.assertTrue(bottom < order.indexOf("diamond-left.ddl"), order.toString());
            Assertions.assertTrue(bottom < order.indexOf("diamond-right.ddl"), order.toString());
            Assertions.assertEquals("diamond-top.ddl", order.getLast(), order.toString());
        }
    }

    @Nested
    @DisplayName("given imports that no reference points into, one name the end of the other")
    class GivenUnusedImports {
        private Path main;

        @BeforeEach
        void writeFiles() throws IOException {
            main = write("unused-main", module("unused-main", "unused-metadata", "metadata"));
            write("unused-metadata", module("unused-metadata"));
            write("metadata", module("metadata"));
        }

        @Test
        void bothImportsAreLoaded() {
            // when
            final DataDescriptionModule module = loader.load(main.toString());

            // then
            final Map<String, Long> loads = loadsByFile(module);
            Assertions.assertEquals(1L, loads.get("unused-metadata.ddl"), loads.toString());
            Assertions.assertEquals(1L, loads.get("metadata.ddl"), loads.toString());
        }
    }

    @Nested
    @DisplayName("given a file that imports a DL module from the classpath")
    class GivenAClasspathImport {
        private Path main;

        @BeforeEach
        void writeFiles() throws IOException {
            main = write("classpath-main", """
                    import "definitions" from 'de.evoal.core.constraints';

                    module 'classpath-main' {
                        data:
                            @LowerBoundary { boundary := 0.0; inclusive := true; }
                            quotient real data 'classpath-x';
                    }
                    """);
        }

        @Test
        void theModuleIsLoadedOnceFromTheClasspath() {
            // when
            final DataDescriptionModule module = loader.load(main.toString());

            // then
            final List<Resource> resources = module.eResource()
                                                   .getResourceSet()
                                                   .getResources();
            final long constraints = resources.stream()
                                              .map(Resource::getURI)
                                              .filter(uri -> uri.toString().endsWith("de/evoal/core/constraints.dl"))
                                              .count();
            Assertions.assertEquals(1L, constraints, resources.toString());
            Assertions.assertTrue(resources.stream().allMatch(resource -> resource.getErrors().isEmpty()),
                                  resources.toString());
        }
    }

    @Nested
    @DisplayName("given a file that imports a file that does not exist")
    class GivenAMissingImport {
        private Path main;

        @BeforeEach
        void writeFiles() throws IOException {
            main = write("missing-main", module("missing-main", "missing-nowhere"));
        }

        @Test
        void loadingFailsNamingTheMissingFileAndTheImporter() {
            // when
            final IllegalArgumentException exception = Assertions.assertThrows(IllegalArgumentException.class,
                                                                               () -> loader.load(main.toString()));

            // then
            Assertions.assertTrue(exception.getMessage().contains("missing-nowhere.ddl"), exception.getMessage());
            Assertions.assertTrue(exception.getMessage().contains("missing-main.ddl"), exception.getMessage());
            Assertions.assertInstanceOf(EvoalIOException.class, exception.getCause());
        }
    }

    @Nested
    @DisplayName("given a resource set with a resource that no import names behind the configuration file")
    class GivenAResourceWithoutImport {
        @Test
        public void theConfigurationFileIsMovedToTheEnd() {
            // given
            final ResourceSet resourceSet = new ResourceSetImpl();
            final Resource root = new ResourceImpl(URI.createURI("main.ddl"));
            final Resource other = new ResourceImpl(URI.createURI("other.ddl"));
            resourceSet.getResources().add(root);
            resourceSet.getResources().add(other);

            // when
            ModuleLoaderBase.importsFirst(resourceSet, root);

            // then
            Assertions.assertEquals(List.of(other, root), resourceSet.getResources());
        }
    }
}
