package de.evoal.core.api.languages;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.ecore.resource.Resource;

import de.evoal.core.api.provenance.RunRecord;
import de.evoal.core.api.utils.EvoAlShutDownException;
import de.evoal.core.api.validation.components.MetaValidationComponent;
import de.evoal.core.api.validation.context.DiagnosticsContext;
import de.evoal.core.api.validation.model.Diagnostics;
import de.evoal.languages.model.utils.scoping.ClasspathGlobalScopeProvider;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;

/**
 * Loading a DDL file with its imports, its validation and its provenance (#404).
 */
public class DataDescriptionModuleLoaderTest {
    private Path data;

    @TempDir
    private Path folder;

    private DataDescriptionModuleLoader loader;

    private Path main;

    private static String errorsOf(final List<Resource> resources) {
        return resources.stream()
                        .map(resource -> resource.getURI() + ": " + resource.getErrors())
                        .toList()
                        .toString();
    }

    private static boolean isData(final Resource resource) {
        final String uri = resource.getURI().toString();

        return uri.endsWith("/data.ddl");
    }

    @BeforeEach
    void setUp() throws Exception {
        loader = new DataDescriptionModuleLoader();
        loader.validator = Mockito.mock(MetaValidationComponent.class);

        // the imports are found on the search path, as in the execution folder of a run
        final String searchPath = folder.toString();
        ClasspathGlobalScopeProvider.addSearchPath(searchPath);

        data = folder.resolve("data.ddl");
        Files.writeString(data, """
                import "definitions" from 'de.evoal.core.constraints';

                module 'data' {
                    data:
                        @LowerBoundary { boundary := 0.0; inclusive := true; }
                        quotient real data 'x';
                }
                """);

        main = folder.resolve("main.ddl");
        Files.writeString(main, """
                import "definitions" from 'de.evoal.core.constraints';
                import "data" from 'data';

                module main {
                    data:
                        @UpperBoundary { boundary := 1.0; inclusive := false; }
                        quotient real data 'y';
                }
                """);
    }

    @Nested
    @DisplayName("given a DDL file that imports a DDL file and a DL module")
    class Imports {
        @Test
        void theImportsAreResolved() {
            // when
            final DataDescriptionModule module = loader.load(main.toString());

            // then
            final EList<Resource> resources = module.eResource().getResourceSet().getResources();
            final boolean withoutErrors = resources.stream().allMatch(resource -> resource.getErrors().isEmpty());
            Assertions.assertEquals("main", module.getName());
            Assertions.assertTrue(resources.stream().anyMatch(DataDescriptionModuleLoaderTest::isData),
                                  resources.toString());
            Assertions.assertTrue(withoutErrors, () -> errorsOf(resources));
        }

        @Test
        void theFileAndItsImportsAreConfigurationFilesOfTheRun() {
            // when
            loader.load(main.toString());

            // then: the record is process-wide, so other tests may have added files
            final List<Path> files = RunRecord.current().configurationFiles();
            final Path mainFile = main.toAbsolutePath().normalize();
            final Path dataFile = data.toAbsolutePath().normalize();
            Assertions.assertTrue(files.contains(mainFile), files.toString());
            Assertions.assertTrue(files.contains(dataFile), files.toString());
        }
    }

    @Nested
    @DisplayName("given a validation that reports an error")
    class ValidationError {
        @Test
        void theLoadEndsWithExitCode3() {
            // given
            final Diagnostics error = Diagnostics.of(Diagnostics.Level.Error, new DiagnosticsContext(), "broken");
            Mockito.doAnswer(invocation -> {
                loader.receive(error);
                return null;
            }).when(loader.validator).validate(ArgumentMatchers.any());
            final String file = main.toString();

            // when
            final EvoAlShutDownException e = Assertions.assertThrows(EvoAlShutDownException.class,
                                                                     () -> loader.load(file));

            // then
            Assertions.assertEquals(3, e.getErrorCode());
        }
    }

    @Nested
    @DisplayName("given a missing file")
    class MissingFile {
        @Test
        void theFileIsNamed() {
            // given
            final String file = folder.resolve("missing.ddl").toString();

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> loader.load(file));

            // then
            Assertions.assertEquals("The configuration file '" + file + "' does not exist.", e.getMessage());
        }
    }
}
