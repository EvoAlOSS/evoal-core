package de.evoal.core.api.languages;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import jakarta.enterprise.event.Event;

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
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import de.evoal.languages.ddl.dsl.DataDescriptionLanguageStandaloneSetup;
import de.evoal.languages.dl.dsl.DefinitionLanguageStandaloneSetup;
import de.evoal.languages.ol.dsl.OptimisationLanguageStandaloneSetup;
import de.evoal.languages.utils.scoping.ClasspathGlobalScopeProvider;
import de.evoal.languages.v202704.base.BaseFactory;
import de.evoal.languages.v202704.base.Import;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;

import de.evoal.core.api.utils.EvoAlShutDownException;
import de.evoal.core.api.utils.EvoalIOException;
import de.evoal.core.api.validation.components.MetaValidationComponent;
import de.evoal.core.api.validation.model.Diagnostics;
import de.evoal.core.main.validation.XtextResourceValidator;

/**
 * Loading a configuration with its imports: every file once, also with cycles, and an import
 *   that no reference points into (#404), the files that imports name, and imports that EvoAl
 *   rejects (#401). The file names differ between the groups, because the search path of the
 *   scoping is static and keeps the folders of earlier tests.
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

    /**
     * @return The URI of a file in the folder of the test.
     */
    private URI uriOf(final String name) {
        final String file = folder.resolve(name)
                                  .toString();

        return URI.createFileURI(file);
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
    @DisplayName("given an import of a language that can be imported")
    class GivenAKnownLanguage {
        private static Import importOf(final String language, final String target) {
            final Import result = BaseFactory.eINSTANCE.createImport();
            result.setLanguage(language);
            result.setImportedNamespace(target);

            return result;
        }

        @BeforeEach
        void setUpLanguages() {
            DataDescriptionLanguageStandaloneSetup.doSetup();
            DefinitionLanguageStandaloneSetup.doSetup();
            OptimisationLanguageStandaloneSetup.doSetup();
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource({"data, ddl", "definitions, dl", "optimisation, ol"})
        void theFileOnTheClassPathIsFoundAlsoFromAFileWithARelativeUri(final String language, final String extension) {
            // given
            final URI importingUri = URI.createURI("main.ol");
            final Resource importing = new ResourceImpl(importingUri);
            final Import imp = importOf(language, "known.on-class-path");

            // when
            final URI uri = ModuleLoaderBase.importedUri(importing, imp);

            // then
            final URI expected = URI.createURI("classpath:/known/on-class-path." + extension);
            Assertions.assertEquals(expected, uri);
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource({"data, ddl", "definitions, dl", "optimisation, ol"})
        void theFileOnTheSearchPathIsFound(final String language, final String extension) throws IOException {
            // given
            final Path known = folder.resolve("known");
            Files.createDirectory(known);
            final Path file = known.resolve("on-search-path." + extension);
            Files.createFile(file);
            final URI importingUri = uriOf("main.ol");
            final Resource importing = new ResourceImpl(importingUri);
            final Import imp = importOf(language, "known.on-search-path");

            // when
            final URI uri = ModuleLoaderBase.importedUri(importing, imp);

            // then
            final URI expected = uriOf("known/on-search-path." + extension);
            Assertions.assertEquals(expected, uri);
        }
    }

    @Nested
    @DisplayName("given an import of an unknown language")
    class GivenAnUnknownLanguage {
        private void assertIsRejected(final Path configuration, final String language) {
            // when
            final String file = configuration.toString();
            final IllegalArgumentException exception = Assertions.assertThrows(IllegalArgumentException.class,
                                                                               () -> loader.load(file));

            // then
            final URI importing = uriOf("unknown.ddl");
            final String message = exception.getMessage();
            Assertions.assertEquals("Unknown language '" + language + "' in the import of 'a.b' in '" + importing
                                    + "'. Known languages: 'data', 'definitions', 'optimisation'.",
                                    message);
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"optimization", "surrogate", "x"})
        void inAnImportedFileItIsRejected(final String language) throws IOException {
            // given
            final String imported = "import \"" + language + "\" from 'a.b';\n" + module("unknown");
            final String importing = module("unknown-main", "unknown");
            write("unknown", imported);
            final Path configuration = write("unknown-main", importing);

            // when, then
            assertIsRejected(configuration, language);
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"optimization", "surrogate", "x"})
        void inTheConfigurationItIsRejected(final String language) throws IOException {
            // given
            final String content = "import \"" + language + "\" from 'a.b';\n" + module("unknown");
            final Path configuration = write("unknown", content);

            // when, then
            assertIsRejected(configuration, language);
        }

        @BeforeEach
        void setUpLanguages() {
            OptimisationLanguageStandaloneSetup.doSetup();
        }
    }

    @Nested
    @ExtendWith(MockitoExtension.class)
    @DisplayName("given an import whose target is not one quoted name")
    class GivenAnUnquotedTarget {
        @Captor
        private ArgumentCaptor<Diagnostics> diagnostics;

        @Mock
        private Event<Diagnostics> events;

        @InjectMocks
        private XtextResourceValidator resourceValidator;

        private void assertSyntaxErrorIsReported(final Path configuration) {
            // when
            final String file = configuration.toString();
            final EvoAlShutDownException exception = Assertions.assertThrows(EvoAlShutDownException.class,
                                                                             () -> loader.load(file));

            // then
            Mockito.verify(events, Mockito.atLeastOnce()).fire(diagnostics.capture());
            final Diagnostics error = diagnostics.getAllValues().getFirst();
            final String place = error.context().toString();
            final int exitCode = exception.getErrorCode();
            Assertions.assertEquals(3, exitCode);
            Assertions.assertTrue(place.contains("/unquoted.ddl:2:"), place);
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"a.b.c", "'a'.'b'"})
        void inAnImportedFileItIsReported(final String target) throws IOException {
            // given
            final String imported = "\nimport \"data\" from " + target + ";\n" + module("unquoted");
            final String importing = module("unquoted-main", "unquoted");
            write("unquoted", imported);
            final Path configuration = write("unquoted-main", importing);

            // when, then
            assertSyntaxErrorIsReported(configuration);
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"a.b.c", "'a'.'b'"})
        void inTheConfigurationItIsReported(final String target) throws IOException {
            // given
            final String content = "\nimport \"data\" from " + target + ";\n" + module("unquoted");
            final Path configuration = write("unquoted", content);

            // when, then
            assertSyntaxErrorIsReported(configuration);
        }

        @BeforeEach
        void useTheRealValidation() {
            Mockito.doAnswer(invocation -> {
                loader.receive(invocation.getArgument(0));
                return null;
            }).when(events).fire(ArgumentMatchers.any());

            loader.validator = new MetaValidationComponent() {
                {
                    validators.add(resourceValidator);
                }
            };
        }
    }

    @Nested
    @DisplayName("given an import without target")
    class GivenNoTarget {
        @Test
        void itIsRejected() {
            // given
            final URI importingUri = uriOf("main.ol");
            final Resource importing = new ResourceImpl(importingUri);
            final Import imp = BaseFactory.eINSTANCE.createImport();
            imp.setLanguage("data");

            // when
            final IllegalArgumentException exception =
                    Assertions.assertThrows(IllegalArgumentException.class,
                                            () -> ModuleLoaderBase.importedUri(importing, imp));

            // then
            final String message = exception.getMessage();
            Assertions.assertEquals("An import in '" + importingUri + "' has no target.", message);
        }
    }

    @Nested
    @DisplayName("given a file with a syntax error, imports that EvoAl rejects and a chain of imports")
    class GivenASyntaxError {
        private Path main;

        @Test
        void everyFileIsValidatedAfterItsImports() {
            // given
            final String file = main.toString();

            // when
            final DataDescriptionModule module = loader.load(file);

            // then
            final List<String> order = module.eResource()
                                             .getResourceSet()
                                             .getResources()
                                             .stream()
                                             .map(Resource::getURI)
                                             .map(URI::lastSegment)
                                             .toList();
            final List<String> expected = List.of("chain-last.ddl", "chain-middle.ddl", "chain-main.ddl");
            Assertions.assertEquals(expected, order);
        }

        @BeforeEach
        void writeFiles() throws IOException {
            main = write("chain-main", """
                    import "data" from 'chain-middle';
                    import "data" from 'chain-missing';
                    import "data" from chain;
                    import "x" from 'chain-last';

                    module 'chain-main' {
                        data:
                            real data 'chain-x' of type 'middle-type';
                            quotient real 'chain-y';
                    }
                    """);
            write("chain-middle", """
                    import "data" from 'chain-last';

                    module 'chain-middle' {
                        types:
                            quotient type 'middle-type';
                        data:
                            real data 'middle-x' of type 'last-type';
                    }
                    """);
            write("chain-last", """
                    module 'chain-last' {
                        types:
                            quotient type 'last-type';
                    }
                    """);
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
