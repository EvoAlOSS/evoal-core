package de.evoal.core.api.languages;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.eclipse.emf.ecore.EObject;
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

import de.evoal.languages.v202704.dl.DefinitionModule;

import de.evoal.core.api.utils.EvoAlShutDownException;
import de.evoal.core.api.validation.components.MetaValidationComponent;
import de.evoal.core.api.validation.context.DiagnosticsContext;
import de.evoal.core.api.validation.model.Diagnostics;
import de.evoal.core.main.language.EvoalLang;
import de.evoal.core.main.language.StubTool;

/**
 * The DL modules that a run loads by name ({@link DefinitionModules}), with a stub of Node.js that copies the
 *   checked-in exports {@code de/evoal/core/exported/module-first} (the modules {@code de.evoal.test.shared} and
 *   {@code de.evoal.test.first}, which imports it) and {@code module-second} (the same {@code de.evoal.test.shared}
 *   and {@code de.evoal.test.second}, which imports it as well).
 */
@DisabledOnOs(value = OS.WINDOWS, disabledReason = "the stub of Node.js is a shell script")
public class DefinitionModulesTest {
    @TempDir
    private Path folder;

    private DefinitionModules modules;

    private StubTool stub;

    @BeforeEach
    void setUp() throws IOException {
        stub = StubTool.in(Files.createDirectory(folder.resolve("home")))
                       .export("de/evoal/core/exported/module-first");
        modules = new DefinitionModules();
        modules.tool = stub.tool();
    }

    /**
     * Lets the validation of an export report the error, on the thread that validates or on another one.
     */
    private void validationReports(final Diagnostics error, final boolean onAnotherThread) {
        final MetaValidationComponent validator = Mockito.mock(MetaValidationComponent.class);
        Mockito.doAnswer(invocation -> {
            if(onAnotherThread) {
                final Thread otherThread = Thread.ofPlatform().start(() -> modules.receive(error));
                otherThread.join();
            } else {
                modules.receive(error);
            }

            return null;
        }).when(validator).validate(ArgumentMatchers.<List<Resource>>any());
        modules.validator = validator;
    }

    /**
     * @return The super type of the first type of the module.
     */
    private static EObject superTypeOf(final DefinitionModule module) {
        return module.getTypes().getFirst().getSuperType();
    }

    @Nested
    @DisplayName("given a module of a configuration of the run")
    class ModuleOfAConfiguration {
        @Test
        void itIsFoundWithoutAnExport() {
            // given
            final List<Resource> configuration = ExportedModels.read(ExportedModelsTest.exportOf("ddl-imports"));
            modules.addConfiguration(configuration);

            // when
            final DefinitionModule module = modules.module("de.evoal.core.constraints");

            // then
            Assertions.assertSame(configuration.getFirst(), module.eResource());
            Assertions.assertEquals(0, stub.calls());
        }
    }

    @Nested
    @DisplayName("given modules that no configuration has")
    class OtherModules {
        @Test
        void aModuleIsExportedOnceAndKept() {
            // when
            final DefinitionModule first = modules.module("de.evoal.test.first");
            final DefinitionModule again = modules.module("de.evoal.test.first");

            // then
            Assertions.assertSame(first, again);
            Assertions.assertEquals(1, stub.calls());
            Assertions.assertEquals(List.of("--module", "de.evoal.test.first"), stub.arguments().subList(1, 3));
        }

        @Test
        void aModuleThatAnExportReachedIsNotExportedAgain() {
            // given
            final DefinitionModule first = modules.module("de.evoal.test.first");

            // when
            final DefinitionModule shared = modules.module("de.evoal.test.shared");

            // then
            Assertions.assertSame(superTypeOf(first).eContainer(), shared);
            Assertions.assertEquals(1, stub.calls());
        }

        @Test
        void twoLookupsThatReachTheSameModuleShareItsObjects() {
            // given
            final DefinitionModule first = modules.module("de.evoal.test.first");
            stub.export("de/evoal/core/exported/module-second");

            // when
            final DefinitionModule second = modules.module("de.evoal.test.second");

            // then
            Assertions.assertSame(superTypeOf(first), superTypeOf(second));
            Assertions.assertFalse(superTypeOf(second).eIsProxy());
            Assertions.assertEquals(2, stub.calls());
        }

        @Test
        void severalModulesAreExportedInOneCall() {
            // given
            final List<String> names = List.of("de.evoal.test.first", "de.evoal.test.shared");

            // when
            final List<DefinitionModule> found = modules.modules(names);

            // then
            final List<String> foundNames = found.stream()
                                                 .map(DefinitionModule::getName)
                                                 .toList();
            Assertions.assertEquals(names, foundNames);
            Assertions.assertEquals(1, stub.calls());
            Assertions.assertEquals(List.of("--module", "de.evoal.test.first", "--module", "de.evoal.test.shared"),
                                    stub.arguments().subList(1, 5));
        }

        @Test
        void aModuleThatTheToolDoesNotFindIsNamedWithTheMessageOfTheTool() {
            // given
            stub.exitCode(2).standardError(StubTool.MODULE_NOT_FOUND + "\n");

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> modules.module("de.evoal.test.other"));

            // then
            final String expected = "The DL module 'de.evoal.test.other' is not found: " + StubTool.MODULE_NOT_FOUND;
            final String message = e.getMessage();
            final String home = stub.home().toString();
            Assertions.assertEquals(expected, message);
            Assertions.assertFalse(message.contains(home), message);
        }

        @Test
        void onlyTheModulesThatTheToolNamesAreNamedAsNotFound() {
            // given
            stub.exitCode(2).standardError(StubTool.MODULE_NOT_FOUND + "\n");
            final List<String> names = List.of("de.evoal.test.first", "de.evoal.test.other");

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> modules.modules(names));

            // then
            final String expected = "The DL module 'de.evoal.test.other' is not found: " + StubTool.MODULE_NOT_FOUND;
            final String message = e.getMessage();
            Assertions.assertEquals(expected, message);
        }

        @Test
        void anotherFailureWithExitCode2EndsTheRunWithExitCode1() {
            // given
            stub.exitCode(2).standardError("evoal-lang: ENOSPC: no space left on device, write\n");

            // when
            final EvoAlShutDownException e = Assertions.assertThrows(EvoAlShutDownException.class,
                                                                     () -> modules.module("de.evoal.test.first"));

            // then
            Assertions.assertEquals(1, e.getErrorCode());
        }

        @Test
        void aKilledToolEndsTheRunWithExitCode1EvenWithTheMessageOfAModuleThatIsNotFound() {
            // given
            stub.exitCode(137).standardError(StubTool.MODULE_NOT_FOUND + "\n");

            // when
            final EvoAlShutDownException e = Assertions.assertThrows(EvoAlShutDownException.class,
                                                                     () -> modules.module("de.evoal.test.other"));

            // then
            Assertions.assertEquals(1, e.getErrorCode());
        }

        @Test
        void aMissingNodeJsEndsTheRunWithExitCode1AndTheMessageOfTheScript() throws IOException {
            // given
            final Path empty = Files.createDirectory(folder.resolve("empty"));
            modules.tool = new EvoalLang(empty, List.of());

            // when
            final EvoAlShutDownException e = Assertions.assertThrows(EvoAlShutDownException.class,
                                                                     () -> modules.module("de.evoal.test.first"));

            // then
            Assertions.assertEquals(1, e.getErrorCode());
        }

        @Test
        void anExportThatCannotBeReadEndsTheRunWithExitCode1() throws IOException {
            // given
            final Path index = stub.home().resolve("export/index.json");
            final String otherVersion = Files.readString(index)
                                             .replace("\"version\": 1,", "\"version\": 2,");
            Files.writeString(index, otherVersion);

            // when
            final EvoAlShutDownException e = Assertions.assertThrows(EvoAlShutDownException.class,
                                                                     () -> modules.module("de.evoal.test.first"));

            // then
            Assertions.assertEquals(1, e.getErrorCode());
            Assertions.assertEquals(1, stub.calls());
        }

        @Test
        void aModuleWithErrorsEndsTheRunWithExitCode3() {
            // given
            stub.exitCode(1).standardOutput("first.dl:1:1: error: broken\n");

            // when
            final EvoAlShutDownException e = Assertions.assertThrows(EvoAlShutDownException.class,
                                                                     () -> modules.module("de.evoal.test.first"));

            // then
            Assertions.assertEquals(3, e.getErrorCode());
        }
    }

    @Nested
    @DisplayName("given an error of the validation of an export")
    class ValidationError {
        private final Diagnostics error = Diagnostics.of(Diagnostics.Level.Error, new DiagnosticsContext(), "broken");

        @Test
        void anErrorOfAnotherThreadDoesNotEndTheLookup() {
            // given
            validationReports(error, true);

            // when
            final DefinitionModule module = modules.module("de.evoal.test.first");

            // then
            Assertions.assertEquals("de.evoal.test.first", module.getName());
        }

        @Test
        void anErrorOfTheValidationEndsTheRunWithExitCode3() {
            // given
            validationReports(error, false);

            // when
            final EvoAlShutDownException e = Assertions.assertThrows(EvoAlShutDownException.class,
                                                                     () -> modules.module("de.evoal.test.first"));

            // then
            Assertions.assertEquals(3, e.getErrorCode());
        }
    }
}
