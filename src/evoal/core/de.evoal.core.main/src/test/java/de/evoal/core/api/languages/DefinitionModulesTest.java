package de.evoal.core.api.languages;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import de.evoal.core.language.api.ExportedModels;
import de.evoal.core.language.main.EvoalLang;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.languages.v202704.dl.DlFactory;

import de.evoal.core.api.utils.EvoAlShutDownException;

/**
 * The DL modules that a run loads by name ({@link DefinitionModules}), with a stub of Node.js that copies the
 *   checked-in exports {@code de/evoal/core/exported/module-first} (the modules {@code de.evoal.test.shared} and
 *   {@code de.evoal.test.first}, which imports it) and {@code module-second} (the same {@code de.evoal.test.shared}
 *   and {@code de.evoal.test.second}, which imports it as well). The files of the modules are in a folder of the
 *   module path. The tests of {@link WithEvoalLang} start {@code evoal-lang} itself.
 */
@DisabledOnOs(value = OS.WINDOWS, disabledReason = "the stub of Node.js is a shell script")
public class DefinitionModulesTest {
    @TempDir
    private Path folder;

    private DefinitionModules modules;

    private StubTool stub;

    /**
     * The folder of the module path with the files of the modules of the checked-in exports.
     */
    private Path work;

    /**
     * @param source The URI of the file of the module.
     * @param name The name that the module declares.
     * @return A module without content in a resource of its own.
     */
    private static DefinitionModule moduleOf(final URI source, final String name) {
        final DefinitionModule module = DlFactory.eINSTANCE.createDefinitionModule();
        module.setName(name);
        final Resource resource = new ResourceImpl(source);
        resource.getContents().add(module);

        return module;
    }

    @BeforeEach
    void setUp() throws IOException {
        work = folder.resolve("work");
        writeFile(work, "de/evoal/test/first.dl", "");
        writeFile(work, "de/evoal/test/second.dl", "");
        writeFile(work, "de/evoal/test/shared.dl", "");
        stub = StubTool.in(Files.createDirectory(folder.resolve("home")))
                       .export("de/evoal/core/exported/module-first")
                       .work(work);
        modules = new DefinitionModules();
        modules.tool = new EvoalLang(stub.home(), List.of(), List.of(work));
    }

    /**
     * @return The super type of the first type of the module.
     */
    private static EObject superTypeOf(final DefinitionModule module) {
        return module.getTypes().getFirst().getSuperType();
    }

    private static void writeFile(final Path folder, final String path, final String text) throws IOException {
        final Path file = folder.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    @Nested
    @DisplayName("given a module of a configuration of the run")
    class ModuleOfAConfiguration {
        @Test
        void itIsFoundWithoutAnExport() {
            // given
            final List<Resource> configuration = ExportedModels.read(CheckedInExports.folderOf("ddl-imports"));
            modules.addConfiguration(configuration);

            // when
            final DefinitionModule module = modules.module("de.evoal.core.constraints");

            // then
            Assertions.assertSame(configuration.getFirst(), module.eResource());
            Assertions.assertEquals(0, stub.calls());
        }
    }

    @Nested
    @DisplayName("given loaded modules of several files")
    class LoadedModulesOfSeveralFiles {
        @Test
        void aFileInTheWorkingFolderComesBeforeTheOneOfAJar() {
            // given: a file of this module, as the working folder of the test cannot be changed
            final String path = "src/main/resources/de/evoal/core/math.dl";
            final String absolutePath = Path.of(path).toAbsolutePath().toString();
            final DefinitionModule ofTheJar = moduleOf(URI.createURI("classpath:/" + path), "jar");
            final DefinitionModule ofTheFolder = moduleOf(URI.createFileURI(absolutePath), "folder");
            modules.addConfiguration(List.of(ofTheJar.eResource(), ofTheFolder.eResource()));

            // when
            final DefinitionModule found = modules.module("src.main.resources.de.evoal.core.math");

            // then
            Assertions.assertSame(ofTheFolder, found);
            Assertions.assertEquals(0, stub.calls());
        }

        @Test
        void aModuleOfAJarIsNotTakenIfAFolderHasItsFile() {
            // given
            final URI entry = URI.createURI("classpath:/de/evoal/test/first.dl");
            final DefinitionModule ofTheJar = moduleOf(entry, "de.evoal.test.first");
            modules.addConfiguration(List.of(ofTheJar.eResource()));

            // when
            final DefinitionModule found = modules.module("de.evoal.test.first");

            // then
            final String expected = work.resolve("de/evoal/test/first.dl").toString();
            Assertions.assertEquals(expected, found.eResource().getURI().toFileString());
            Assertions.assertEquals(1, stub.calls());
        }

        @Test
        void aModuleThatDeclaresTheNameInAnotherFileIsNotTaken() {
            // given
            final String otherFile = work.resolve("my/de/evoal/test/first.dl").toString();
            final DefinitionModule ofTheOtherFile = moduleOf(URI.createFileURI(otherFile), "de.evoal.test.first");
            modules.addConfiguration(List.of(ofTheOtherFile.eResource()));

            // when
            final DefinitionModule found = modules.module("de.evoal.test.first");

            // then
            final String expected = work.resolve("de/evoal/test/first.dl").toString();
            Assertions.assertEquals(expected, found.eResource().getURI().toFileString());
            Assertions.assertEquals(1, stub.calls());
        }

        @Test
        void aModuleThatDeclaresTheNameInAnotherEntryOfAJarIsNotTaken() throws IOException {
            // given
            Files.delete(work.resolve("de/evoal/test/first.dl"));
            final URI otherEntry = URI.createURI("classpath:/my/de/evoal/test/first.dl");
            final URI entry = URI.createURI("classpath:/de/evoal/test/first.dl");
            final DefinitionModule ofTheOtherEntry = moduleOf(otherEntry, "de.evoal.test.first");
            final DefinitionModule ofTheEntry = moduleOf(entry, "de.evoal.test.first");
            modules.addConfiguration(List.of(ofTheOtherEntry.eResource(), ofTheEntry.eResource()));

            // when
            final DefinitionModule found = modules.module("de.evoal.test.first");

            // then
            Assertions.assertSame(ofTheEntry, found);
            Assertions.assertEquals(0, stub.calls());
        }
    }

    @Nested
    @DisplayName("given evoal-lang itself, a folder and a jar with a file of the same path")
    class WithEvoalLang {
        private static final String FILE = "de/evoal/test/base.dl";

        /**
         * A folder whose path has characters that a URI encodes.
         */
        private Path classes;

        private static String moduleWithType(final String type) {
            return "module de.evoal.test.base { type '" + type + "' {} }";
        }

        @BeforeEach
        void setUp() throws IOException {
            classes = folder.resolve("a b+ü");
            writeFile(classes, FILE, moduleWithType("of-the-folder"));
            final Path jar = folder.resolve("plugin.jar");
            try(OutputStream output = Files.newOutputStream(jar); ZipOutputStream zip = new ZipOutputStream(output)) {
                zip.putNextEntry(new ZipEntry(FILE));
                zip.write(moduleWithType("of-the-jar").getBytes(StandardCharsets.UTF_8));
            }

            final String variable = System.getenv(EvoalLang.HOME_VARIABLE);
            Assertions.assertNotNull(variable, "The environment variable " + EvoalLang.HOME_VARIABLE
                                               + " is not set, but this test starts evoal-lang.");
            final Path home = Path.of(variable);
            modules.tool = new EvoalLang(home, List.of(jar), List.of(classes));
        }

        @Test
        void theModuleIsTheOneOfTheFolderAndKept() {
            // when
            final DefinitionModule found = modules.module("de.evoal.test.base");
            final DefinitionModule again = modules.module("de.evoal.test.base");

            // then
            Assertions.assertEquals("of-the-folder", found.getTypes().getFirst().getName());
            Assertions.assertSame(found, again);
        }

        @Test
        void theModuleIsTheOneOfTheJarIfNoFolderHasTheFile() throws IOException {
            // given
            Files.delete(classes.resolve(FILE));

            // when
            final DefinitionModule found = modules.module("de.evoal.test.base");
            final DefinitionModule again = modules.module("de.evoal.test.base");

            // then
            Assertions.assertEquals("of-the-jar", found.getTypes().getFirst().getName());
            Assertions.assertSame(found, again);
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
}
