package de.evoal.core.language.main;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import tools.jackson.databind.json.JsonMapper;

/**
 * Starting {@code evoal-lang} ({@link EvoalLang}) with a stub of Node.js ({@link StubTool}), so that the test
 *   needs no Node.js.
 */
@DisabledOnOs(value = OS.WINDOWS, disabledReason = "the stub of Node.js is a shell script")
public class EvoalLangTest {
    /**
     * Reads the file of the overrides.
     */
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private Path configuration;

    @TempDir
    private Path folder;

    @BeforeEach
    void writeConfiguration() throws IOException {
        configuration = folder.resolve("search.ol");
        Files.writeString(configuration, "module search {}");
    }

    @Nested
    @DisplayName("given a configuration without errors")
    class WithoutErrors {
        private StubTool stub;

        @Test
        void aLotOfOutputDoesNotBlockTheTool() {
            // given
            final String lines = IntStream.range(0, 100_000)
                                          .mapToObj(line -> "search.ol:" + line + ":1: warning: a long warning")
                                          .collect(Collectors.joining("\n", "", "\n"));
            stub.standardOutput(lines).standardError(lines);

            // when
            try(EvoalLang.Export export = stub.tool().export(Optional.of(configuration), List.of(), List.of())) {
                // then
                Assertions.assertEquals(100_000, export.messages().size());
                Assertions.assertTrue(export.errorOutput().length() > 3_000_000);
            }
        }

        @Test
        void anEmptyEntryOfTheSearchPathIsLeftOutAndAMissingFolderWithOneWarningPerProcess() throws IOException {
            // given
            final Path existing = Files.createDirectory(folder.resolve("existing"));
            final String missing = folder.resolve("missing").toString();
            final List<String> searchPath = List.of("", missing, existing.toString());
            final EvoalLang tool = stub.tool();
            final EvoalLang otherTool = stub.tool();
            final ByteArrayOutputStream errorOutput = new ByteArrayOutputStream();
            final PrintStream standardError = System.err;

            // when
            System.setErr(new PrintStream(errorOutput, true, StandardCharsets.UTF_8));
            try {
                tool.export(Optional.of(configuration), List.of(), searchPath).close();
                otherTool.export(Optional.of(configuration), List.of(), searchPath).close();
            } finally {
                System.setErr(standardError);
            }

            // then
            final List<String> arguments = stub.arguments();
            final int searchPathStart = arguments.indexOf("--search-path");
            final String warnings = errorOutput.toString(StandardCharsets.UTF_8);
            Assertions.assertEquals(List.of("--search-path", existing.toString()),
                                    arguments.subList(searchPathStart, arguments.size()));
            Assertions.assertEquals("Warning: The folder '" + missing + "' of core:search-path is missing or no "
                                    + "folder and is left out." + System.lineSeparator(), warnings);
        }

        @Test
        void modulesArePassedWithoutAFile() {
            // given
            final EvoalLang tool = stub.tool();

            // when
            try(EvoalLang.Export export = tool.export(Optional.empty(), List.of("a.b", "c.d"), List.of())) {
                // then
                final List<String> expected = List.of("export", "--module", "a.b", "--module", "c.d",
                                                      "--output", export.folder().toString());
                Assertions.assertEquals(expected, stub.arguments());
            }
        }

        @Test
        void overridesWithoutAFileAreRejected() {
            // given
            final EvoalLang tool = stub.tool();

            // when
            final IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> tool.export(Optional.empty(), List.of("a.b"), List.of(), List.of("/algorithm/'a' := 1")));

            // then
            Assertions.assertEquals("Overrides change values of a configuration, but no file is given.",
                                    exception.getMessage());
        }

        @BeforeEach
        void setUp() throws IOException {
            stub = StubTool.in(Files.createDirectory(folder.resolve("home")))
                           .export("de/evoal/core/language/exported/ddl-imports");
        }

        @Test
        void theFileTheSearchPathAndTheJarsArePassedInTheirOrder() throws IOException {
            // given
            final Path first = Files.createDirectory(folder.resolve("first"));
            final Path second = Files.createDirectory(folder.resolve("second"));
            final Path jar = folder.resolve("a.jar");
            final Path otherJar = folder.resolve("b.jar");
            final EvoalLang tool = stub.tool(jar, otherJar);

            // when
            final List<String> arguments;
            try(EvoalLang.Export export = tool.export(Optional.of(configuration), List.of(),
                                                      List.of(second.toString(), first.toString()))) {
                arguments = stub.arguments();

                // then
                final List<String> expected = List.of("export", configuration.toAbsolutePath().toString(),
                                                      "--output", export.folder().toString(),
                                                      "--search-path", second.toString(),
                                                      "--search-path", first.toString(),
                                                      "--jar", jar.toString(),
                                                      "--jar", otherJar.toString());
                Assertions.assertEquals(expected, arguments);
            }
        }

        @Test
        void theFolderHasTheModelsAndIsDeletedWhenTheExportIsClosed() {
            // given
            final EvoalLang tool = stub.tool();
            final EvoalLang.Export export = tool.export(Optional.of(configuration), List.of(), List.of());
            final boolean hasIndex = Files.isRegularFile(export.folder().resolve("index.json"));

            // when
            export.close();

            // then
            Assertions.assertTrue(export.isValid());
            Assertions.assertTrue(hasIndex);
            Assertions.assertFalse(Files.exists(export.folder().getParent()));
        }

        @Test
        void theFoldersOfTheModulePathFollowTheFoldersOfTheSearchPath() throws IOException {
            // given
            final Path searchPathFolder = Files.createDirectory(folder.resolve("search-path"));
            final Path moduleFolder = Files.createDirectory(folder.resolve("classes"));
            final Path otherModuleFolder = Files.createDirectory(folder.resolve("other-classes"));
            final Path jar = folder.resolve("a.jar");
            final List<Path> moduleFolders = List.of(moduleFolder, otherModuleFolder);
            final EvoalLang tool = new EvoalLang(stub.home(), List.of(jar), moduleFolders);

            // when
            final List<String> arguments;
            try(EvoalLang.Export export = tool.export(Optional.of(configuration), List.of(),
                                                      List.of(searchPathFolder.toString()))) {
                arguments = stub.arguments();
            }

            // then
            final int searchPathStart = arguments.indexOf("--search-path");
            final List<String> expected = List.of("--search-path", searchPathFolder.toString(),
                                                  "--search-path", moduleFolder.toString(),
                                                  "--search-path", otherModuleFolder.toString(),
                                                  "--jar", jar.toString());
            Assertions.assertEquals(expected, arguments.subList(searchPathStart, arguments.size()));
        }

        @Test
        void theOverridesArePassedInAFileAndNotOnTheCommandLine() {
            // given
            final EvoalLang tool = stub.tool();
            final List<String> overrides = List.of("/algorithm/'a' := 1", "-x := \"a \\\" b\"",
                                                   "/x := \"C:\\data\\\"", "/y := [1,\n2] // two", "//'c' -= [2]");

            // when
            try(EvoalLang.Export export = tool.export(Optional.of(configuration), List.of(), List.of(), overrides)) {
                // then
                final Path overrideFile = export.folder().resolveSibling(EvoalLang.OVERRIDE_FILE);
                final List<String> expected = List.of("export", configuration.toAbsolutePath().toString(),
                                                      "--output", export.folder().toString(),
                                                      "--override-file", overrideFile.toString());
                Assertions.assertEquals(expected, stub.arguments());
                final String json = stub.overrideFile().orElseThrow();
                final List<String> written = List.of(MAPPER.readValue(json, String[].class));
                Assertions.assertEquals(overrides, written);
            }
        }

        @Test
        void theVersionOfNodeJsIsCheckedOncePerProcess() {
            // given
            final EvoalLang tool = stub.tool();
            final EvoalLang otherTool = stub.tool();

            // when
            final String version = tool.nodeVersion();
            otherTool.export(Optional.of(configuration), List.of(), List.of()).close();
            tool.export(Optional.of(configuration), List.of(), List.of()).close();

            // then
            Assertions.assertEquals("v26.0.0-stub", version);
            Assertions.assertEquals(1, stub.versionChecks());
            Assertions.assertEquals(2, stub.calls());
        }

        @Test
        void withoutOverridesNoFileIsPassed() {
            // when
            stub.tool().export(Optional.of(configuration), List.of(), List.of()).close();

            // then
            final List<String> arguments = stub.arguments();
            Assertions.assertFalse(arguments.contains("--override-file"), arguments.toString());
            Assertions.assertEquals(Optional.empty(), stub.overrideFile());
        }
    }

    @Nested
    @DisplayName("given a configuration with errors")
    class WithErrors {
        @Test
        void theCallerGetsTheMessagesAndTheExitCode() throws IOException {
            // given
            final String output = "search.ol:1:1: error: first\nsearch.ol:2:1: warning: second\n";
            final StubTool stub = StubTool.in(Files.createDirectory(folder.resolve("home")))
                                          .exitCode(1)
                                          .standardOutput(output);

            // when
            try(EvoalLang.Export export = stub.tool().export(Optional.of(configuration), List.of(), List.of())) {
                // then
                Assertions.assertFalse(export.isValid());
                Assertions.assertEquals(1, export.exitCode());
                Assertions.assertEquals(List.of("search.ol:1:1: error: first", "search.ol:2:1: warning: second"),
                                        export.messages());
            }
        }
    }

    @Nested
    @DisplayName("given a failure of the tool")
    class Failure {
        @Test
        void aMissingNodeJsIsNamedWithTheFolder() throws IOException {
            // given
            final Path home = Files.createDirectory(folder.resolve("empty"));
            final EvoalLang tool = new EvoalLang(home, List.of());

            // when
            final EvoalLangException e = Assertions.assertThrows(EvoalLangException.class, tool::nodeVersion);

            // then
            Assertions.assertEquals("The installation " + home.toAbsolutePath() + " has no Node.js (node/bin/) or no "
                                    + "evoal-lang (language-server/evoal-lang.cjs).", e.getMessage());
            Assertions.assertTrue(e.exitCode().isEmpty());
        }

        @Test
        void aNodeJsThatDoesNotRunIsNamed() throws IOException {
            // given
            final StubTool stub = StubTool.in(Files.createDirectory(folder.resolve("home"))).broken();
            final EvoalLang tool = stub.tool();

            // when
            final EvoalLangException e = Assertions.assertThrows(EvoalLangException.class,
                    () -> tool.export(Optional.of(configuration), List.of(), List.of()));

            // then
            final String node = stub.home().toAbsolutePath().resolve("node/bin/node").toString();
            Assertions.assertTrue(e.getMessage().startsWith("The Node.js of the installation (" + node + ") does not "
                                                            + "run on this system."), e.getMessage());
        }

        @Test
        void anInterruptEndsTheToolAndKeepsTheInterrupt() throws Exception {
            // given
            final StubTool stub = StubTool.in(Files.createDirectory(folder.resolve("home"))).hangs();
            final EvoalLang tool = stub.tool();
            tool.nodeVersion();
            final AtomicReference<Throwable> failure = new AtomicReference<>();
            final AtomicReference<Boolean> interrupted = new AtomicReference<>();
            final Thread thread = Thread.ofPlatform().start(() -> {
                try {
                    tool.export(Optional.of(configuration), List.of(), List.of()).close();
                } catch(final RuntimeException e) {
                    failure.set(e);
                }

                interrupted.set(Thread.currentThread().isInterrupted());
            });
            final ProcessHandle child = waitForChild(stub);

            // when
            thread.interrupt();
            thread.join(Duration.ofSeconds(30));

            // then
            final boolean childEnded = child.onExit()
                                            .completeOnTimeout(child, 30, TimeUnit.SECONDS)
                                            .thenApply(handle -> !handle.isAlive())
                                            .get();
            Assertions.assertInstanceOf(EvoalLangException.class, failure.get());
            Assertions.assertEquals("The export of the configuration was interrupted.", failure.get().getMessage());
            Assertions.assertEquals(Boolean.TRUE, interrupted.get());
            Assertions.assertTrue(childEnded, "the process that the tool started ends");
        }

        @Test
        void aTemporaryFolderThatCannotBeCreatedIsAFailureOfTheTool() {
            // given
            final Path missing = folder.resolve("missing");

            // when
            final EvoalLangException e = Assertions.assertThrows(EvoalLangException.class,
                                                                 () -> EvoalLang.temporaryFolderIn(missing));

            // then
            final String message = e.getMessage();
            Assertions.assertTrue(message.startsWith("Cannot create a temporary folder in " + missing + " for the "
                                                     + "models of the configuration: "), message);
            Assertions.assertInstanceOf(IOException.class, e.getCause());
            Assertions.assertTrue(e.exitCode().isEmpty());
        }

        @Test
        void theExceptionHasTheStandardErrorButNoArgumentsAndTheFolderIsDeleted() throws IOException {
            // given
            final StubTool stub = StubTool.in(Files.createDirectory(folder.resolve("home")))
                                          .exitCode(2)
                                          .standardError(StubTool.MODULE_NOT_FOUND + "\n");
            final Path jar = folder.resolve("a.jar");
            final EvoalLang tool = stub.tool(jar);

            // when
            final EvoalLangException e = Assertions.assertThrows(EvoalLangException.class,
                    () -> tool.export(Optional.of(configuration), List.of(), List.of()));

            // then
            final List<String> arguments = stub.arguments();
            final Path output = Path.of(arguments.get(arguments.indexOf("--output") + 1));
            final String expected = "evoal-lang failed with the exit code 2." + System.lineSeparator()
                                    + StubTool.MODULE_NOT_FOUND;
            Assertions.assertEquals(expected, e.getMessage());
            Assertions.assertEquals(Optional.of(2), e.exitCode());
            Assertions.assertEquals(StubTool.MODULE_NOT_FOUND, e.errorOutput());
            Assertions.assertFalse(Files.exists(output.getParent()));
        }

        /**
         * @return The process that the hanging stub started, once it runs.
         */
        private static ProcessHandle waitForChild(final StubTool stub) throws InterruptedException {
            final long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
            while(System.nanoTime() < deadline) {
                final Optional<ProcessHandle> child = stub.child();
                if(child.isPresent()) {
                    return child.get();
                }

                Thread.sleep(50);
            }

            throw new AssertionError("The stub of the tool did not start its process.");
        }
    }

    @Nested
    @DisplayName("given the script evoal-lang.sh")
    class Script {
        @Test
        void theMessagesOfTheChecksAreTheSame() throws IOException {
            // given: the script is part of core.main, whose folder is next to the folder of this module
            final String script = Files.readString(Path.of("../de.evoal.core.main/src/main/scripts/evoal-lang.sh"));

            // when
            final String missing = "evoal-lang.sh: " + EvoalLang.MISSING.formatted("$EVOAL_HOME");
            final String notRunning = "evoal-lang.sh: " + EvoalLang.NOT_RUNNING.formatted("$NODE");

            // then
            Assertions.assertTrue(script.contains(missing), missing);
            Assertions.assertTrue(script.contains(notRunning), notRunning);
        }
    }

    @Nested
    @DisplayName("given folders with a file of the same path")
    class FileInSeveralFolders {
        private static final String FILE = "de/evoal/test/base.dl";

        private Path moduleFolder;

        private Path searchPathFolder;

        private EvoalLang tool;

        @Test
        void aFolderWithThePathOfTheFileIsNotTaken() throws IOException {
            // given
            final Path other = Files.createDirectories(folder.resolve("other"));
            Files.createDirectories(other.resolve(FILE));
            final List<String> searchPath = List.of(other.toString(), searchPathFolder.toString());

            // when
            final Optional<Path> found = tool.findInFolders(FILE, searchPath);

            // then
            Assertions.assertEquals(Optional.of(searchPathFolder.resolve(FILE)), found);
        }

        @BeforeEach
        void setUp() throws IOException {
            moduleFolder = folder.resolve("classes");
            searchPathFolder = folder.resolve("search-path");
            writeFile(moduleFolder, FILE);
            writeFile(searchPathFolder, FILE);
            tool = new EvoalLang(folder, List.of(), List.of(moduleFolder));
        }

        @Test
        void theFolderOfTheSearchPathComesBeforeTheOneOfTheModulePath() {
            // when
            final Optional<Path> withSearchPath = tool.findInFolders(FILE, List.of(searchPathFolder.toString()));
            final Optional<Path> withoutSearchPath = tool.findInFolders(FILE, List.of());
            final Optional<Path> missing = tool.findInFolders("de/evoal/test/other.dl", List.of());

            // then
            Assertions.assertEquals(Optional.of(searchPathFolder.resolve(FILE)), withSearchPath);
            Assertions.assertEquals(Optional.of(moduleFolder.resolve(FILE)), withoutSearchPath);
            Assertions.assertEquals(Optional.empty(), missing);
        }

        @Test
        void theWorkingFolderComesFirst() throws IOException {
            // given: a file that the working folder of the test has
            writeFile(searchPathFolder, "pom.xml");

            // when
            final Optional<Path> found = tool.findInFolders("pom.xml", List.of(searchPathFolder.toString()));

            // then
            Assertions.assertEquals(Optional.of(Path.of("pom.xml").toAbsolutePath()), found);
        }

        private static void writeFile(final Path folder, final String path) throws IOException {
            final Path file = folder.resolve(path);
            Files.createDirectories(file.getParent());
            Files.writeString(file, "");
        }
    }

    @Nested
    @DisplayName("given the value of core:search-path")
    class SearchPathValue {
        @Test
        void aSeparatorAtTheEndOrTwoInARowGiveNoEmptyEntry() {
            // given
            final String value = "a" + File.pathSeparator + File.pathSeparator + "b" + File.pathSeparator;

            // when
            final List<String> entries = EvoalLang.entriesOf(value);

            // then
            Assertions.assertEquals(List.of("a", "b"), entries);
        }
    }
}
