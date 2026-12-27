package de.evoal.core.api.languages;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.board.CoreBlackboardEntries;
import de.evoal.core.language.main.EvoalLang;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;

import de.evoal.core.api.provenance.RunRecord;
import de.evoal.core.api.utils.EvoAlShutDownException;

/**
 * Loading a configuration through {@code evoal-lang} ({@link ModuleLoaderBase}, with the
 *   {@link DataDescriptionModuleLoader}), with a stub of Node.js that copies the checked-in export
 *   {@code de/evoal/core/exported/ddl-imports}: {@code main.ddl} imports {@code data.ddl} and the DL module
 *   {@code de.evoal.core.constraints}. The tool itself checks the syntax, the names and the imports.
 */
@DisabledOnOs(value = OS.WINDOWS, disabledReason = "the stub of Node.js is a shell script")
public class ModuleLoaderBaseTest {
    private static final String MAIN = """
            import "definitions" from 'de.evoal.core.constraints';
            import "data" from 'data';

            module main {
                data:
                    @UpperBoundary { boundary := 2 * 0.5; inclusive := false; }
                    quotient real data 'y';
            }
            """;

    private Path data;

    @TempDir
    private Path folder;

    private DataDescriptionModuleLoader loader;

    private Path main;

    private StubTool stub;

    @BeforeEach
    void setUp() throws IOException {
        main = folder.resolve("main.ddl");
        Files.writeString(main, MAIN);
        data = folder.resolve("data.ddl");
        Files.writeString(data, "module 'data' { data: quotient real data 'x'; }");

        stub = StubTool.in(Files.createDirectory(folder.resolve("home")))
                       .export("de/evoal/core/exported/ddl-imports")
                       .work(folder);
        loader = new DataDescriptionModuleLoader();
        loader.definitionModules = new DefinitionModules();
        loader.tool = stub.tool();
    }

    /**
     * @return What the code printed on the standard error, and the exception that it threw.
     */
    private static String standardErrorOf(final Supplier<Object> code) {
        final PrintStream before = System.err;
        final ByteArrayOutputStream output = new ByteArrayOutputStream();
        System.setErr(new PrintStream(output, true, StandardCharsets.UTF_8));
        try {
            code.get();
        } catch(final RuntimeException e) {
            output.writeBytes(("thrown: " + e).getBytes(StandardCharsets.UTF_8));
        } finally {
            System.setErr(before);
        }

        return output.toString(StandardCharsets.UTF_8);
    }

    @Nested
    @DisplayName("given a configuration without errors")
    class WithoutErrors {
        @Test
        void theModuleOfTheFileIsLoadedAfterItsImports() {
            // when
            final DataDescriptionModule module = loader.load(main.toString());

            // then
            final List<String> files = module.eResource()
                                             .getResourceSet()
                                             .getResources()
                                             .stream()
                                             .map(Resource::getURI)
                                             .map(URI::lastSegment)
                                             .toList();
            Assertions.assertEquals("main", module.getName());
            Assertions.assertEquals(List.of("constraints.dl", "data.ddl", "main.ddl"), files);
        }

        @Test
        void theFileAndItsImportsAreConfigurationFilesOfTheRun() {
            // when
            loader.load(main.toString());

            // then: the record is process-wide, so other tests may have added files
            final List<Path> files = RunRecord.current().configurationFiles();
            Assertions.assertTrue(files.contains(main.toAbsolutePath().normalize()), files.toString());
            Assertions.assertTrue(files.contains(data.toAbsolutePath().normalize()), files.toString());
        }

        @Test
        void theAppliedOverridesAreRecordedOnTheBlackboard() {
            // given
            final Blackboard board = Mockito.mock(Blackboard.class);
            loader.board = board;
            final List<String> overrides = List.of("/data[1]/name := 'z'");

            // when
            loader.load(main.toString(), overrides);

            // then
            Mockito.verify(board).bind(CoreBlackboardEntries.APPLIED_OVERRIDES, overrides);
        }

        @Test
        void theOverridesOfALoadArePassedToTheToolInAFileAndEveryOtherLoadPassesNone() {
            // given
            final List<String> overrides = List.of("/data[1]/name := 'z'", "-x := 1");

            // when
            loader.load(main.toString(), overrides);
            final List<String> withOverrides = stub.arguments();
            final Optional<String> file = stub.overrideFile();
            loader.load(main.toString());
            final List<String> byName = stub.arguments();
            final Optional<String> fileByName = stub.overrideFile();
            loader.load(URI.createFileURI(main.toString()));
            final Optional<String> fileByUri = stub.overrideFile();

            // then
            Assertions.assertTrue(withOverrides.contains("--override-file"), withOverrides.toString());
            Assertions.assertEquals(Optional.of("[\"/data[1]/name := 'z'\",\"-x := 1\"]"), file);
            Assertions.assertFalse(byName.contains("--override-file"), byName.toString());
            Assertions.assertEquals(Optional.empty(), fileByName);
            Assertions.assertEquals(Optional.empty(), fileByUri);
        }

        @Test
        void overridesThatTheCommandLineGivesButNoLoadAppliesAreNotRecorded() {
            // given
            final Blackboard board = Mockito.mock(Blackboard.class);
            final List<String> given = List.of("/data[1]/name := 'z'");
            Mockito.when(board.getOrNull(CoreBlackboardEntries.OVERRIDES)).thenReturn(given);
            loader.board = board;

            // when
            loader.load(main.toString());

            // then
            Mockito.verify(board, Mockito.never()).bind(ArgumentMatchers.eq(CoreBlackboardEntries.APPLIED_OVERRIDES),
                                                        ArgumentMatchers.any());
        }

        @Test
        void theVersionOfNodeJsIsRecorded() {
            // when
            loader.load(main.toString());

            // then
            Assertions.assertEquals("v26.0.0-stub", RunRecord.current().nodeVersion().orElseThrow());
        }

        @Test
        void theModulesOfTheConfigurationAreFoundByName() {
            // given
            final DataDescriptionModule module = loader.load(main.toString());

            // when
            final Resource constraints = loader.definitionModules.module("de.evoal.core.constraints").eResource();

            // then
            Assertions.assertSame(module.eResource().getResourceSet(), constraints.getResourceSet());
            Assertions.assertEquals(1, stub.calls());
        }

        @Test
        void theWarningsOfTheToolArePrinted() {
            // given
            stub.standardOutput("main.ddl:7:9: warning: a warning\n");

            // when
            final String printed = standardErrorOf(() -> loader.load(main.toString()));

            // then
            Assertions.assertEquals("main.ddl:7:9: warning: a warning" + System.lineSeparator(), printed);
        }

        @Test
        void theSearchPathOfTheRunIsPassed() throws IOException {
            // given
            final Path library = Files.createDirectory(folder.resolve("library"));
            loader.board = Mockito.mock(de.evoal.core.api.board.Blackboard.class);
            Mockito.when(loader.board.getOrNull(ArgumentMatchers.anyString())).thenReturn(library.toString());

            // when
            loader.load(main.toString());

            // then
            final List<String> arguments = stub.arguments();
            final int index = arguments.indexOf("--search-path");
            Assertions.assertEquals(library.toAbsolutePath().toString(), arguments.get(index + 1));
        }
    }

    @Nested
    @DisplayName("given a configuration with an error")
    class WithErrors {
        @Test
        void theMessagesArePrintedAndTheLoadEndsWithExitCode3() {
            // given
            stub.exitCode(1).standardOutput("main.ddl:2:22: error: The module 'data' is not found.\n");

            // when
            final String printed = standardErrorOf(() -> loader.load(main.toString()));

            // then
            Assertions.assertTrue(printed.startsWith("main.ddl:2:22: error: The module 'data' is not found."), printed);
            Assertions.assertTrue(printed.contains("EvoAlShutDownException"), printed);
            final EvoAlShutDownException e = Assertions.assertThrows(EvoAlShutDownException.class,
                                                                     () -> loader.load(main.toString()));
            Assertions.assertEquals(3, e.getErrorCode());
        }
    }

    @Nested
    @DisplayName("given a failure of the tool")
    class Failure {
        @Test
        void theOverridesOfAFailedLoadAreNotRecorded() {
            // given
            stub.exitCode(2).standardError("evoal-lang: something broke\n");
            final Blackboard board = Mockito.mock(Blackboard.class);
            loader.board = board;
            final List<String> overrides = List.of("/data[1]/name := 'z'");

            // when
            final String printed = standardErrorOf(() -> loader.load(main.toString(), overrides));

            // then
            Assertions.assertTrue(printed.contains("thrown: "), printed);
            Mockito.verify(board, Mockito.never()).bind(ArgumentMatchers.eq(CoreBlackboardEntries.APPLIED_OVERRIDES),
                                                        ArgumentMatchers.any());
        }

        @Test
        void theLoadEndsWithExitCode1AndTheMessage() {
            // given
            stub.exitCode(2).standardError("evoal-lang: something broke\n");

            // when
            final String printed = standardErrorOf(() -> loader.load(main.toString()));

            // then
            Assertions.assertTrue(printed.contains("evoal-lang failed with the exit code 2"), printed);
            Assertions.assertTrue(printed.contains("evoal-lang: something broke"), printed);
            final EvoAlShutDownException e = Assertions.assertThrows(EvoAlShutDownException.class,
                                                                     () -> loader.load(main.toString()));
            Assertions.assertEquals(1, e.getErrorCode());
        }

        @Test
        void anInstallationWithoutNodeJsIsNamed() throws IOException {
            // given
            final Path empty = Files.createDirectory(folder.resolve("without-node"));
            loader.tool = new EvoalLang(empty, List.of());

            // when
            final String printed = standardErrorOf(() -> loader.load(main.toString()));

            // then
            Assertions.assertTrue(printed.startsWith("The installation " + empty.toAbsolutePath() + " has no Node.js"),
                                  printed);
        }

        @Test
        void anExportThatCannotBeReadEndsTheLoadWithExitCode1AndTheMessage() throws IOException {
            // given
            final Path index = stub.home().resolve("export/index.json");
            final String otherVersion = Files.readString(index)
                                             .replace("\"version\": 1,", "\"version\": 2,");
            Files.writeString(index, otherVersion);
            final String file = main.toString();

            // when
            final String printed = standardErrorOf(() -> loader.load(file));

            // then
            final String expected = "The export of the configuration file '" + file + "' cannot be read: "
                                    + "The export in '";
            Assertions.assertTrue(printed.startsWith(expected), printed);
            Assertions.assertTrue(printed.contains("has the version 2 of the format"), printed);
            final EvoAlShutDownException e = Assertions.assertThrows(EvoAlShutDownException.class,
                                                                     () -> loader.load(file));
            Assertions.assertEquals(1, e.getErrorCode());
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
            Assertions.assertEquals(0, stub.calls());
        }
    }
}
