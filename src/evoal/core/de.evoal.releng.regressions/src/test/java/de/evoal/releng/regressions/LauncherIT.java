package de.evoal.releng.regressions;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.sun.jdi.Bootstrap;
import com.sun.jdi.VirtualMachine;
import com.sun.jdi.connect.AttachingConnector;
import com.sun.jdi.connect.Connector;
import com.sun.jdi.connect.IllegalConnectorArgumentsException;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Starts the launcher {@code bin/evoal} and the start scripts of the assembled release from a folder whose path
 *   contains a space (#404, #434, #435): each command of the launcher with an example of the release, the options
 *   that {@code bin/evoal} handles itself, the plain {@code -B} form, the exit code 2 of a wrong option or value, the
 *   description of the options with the kind, the values and the minimum of each option and its contract version,
 *   the version, a run that waits for a Java debugger, and the start scripts, which are wrappers of the launcher.
 *   The folder holds a copy of the scripts and links to the other folders of the release. {@code EVOAL_HOME} is not
 *   set, so the launchers compute the installation folder with the space themselves, and {@code PATH} holds only the
 *   folder of the {@code java} that runs the tests, {@code /usr/bin} and {@code /bin}.
 *
 * <p>Every test stops the processes that it starts, also when it fails.</p>
 *
 * <p>System properties: {@code evoal.regressions.root} (root folder of the repository) and
 *   {@code evoal.regressions.shell} (default {@code bash}), as for {@link RegressionIT}.</p>
 */
public class LauncherIT {
    /**
     * The commands of contract {@link #CONTRACT} in the order of {@code evoal run --describe}.
     */
    private static final List<String> COMMANDS_OF_CONTRACT = List.of("run", "convert-arff", "arff-to-ddl");

    /**
     * The version of the contract of the commands and options that this test knows.
     */
    private static final String CONTRACT = "1.1";

    /**
     * The address of this machine for the Java debugger.
     */
    private static final String LOOPBACK = "127.0.0.1";

    /**
     * The minutes that a launcher may take.
     */
    private static final long MINUTES_OF_A_LAUNCH = 2;

    /**
     * The options of contract {@link #CONTRACT} in the order of {@code evoal run --describe}.
     */
    private static final List<String> OPTIONS_OF_CONTRACT = List.of("--output", "--runs", "--target-points",
                                                                    "--training-data", "--search-path", "--seed",
                                                                    "--threads", "--logging", "--jvm", "--jdwp",
                                                                    "--folder");

    /**
     * The kind, the values and the minimum of each option of contract {@link #CONTRACT}, in the order of
     *   {@link #OPTIONS_OF_CONTRACT}.
     */
    private static final List<String> VALUES_OF_CONTRACT = List.of(
            "--output folder null null",
            "--runs integer null 1",
            "--target-points file null null",
            "--training-data file null null",
            "--search-path folder null null",
            "--seed long null null",
            "--threads integer null 1",
            "--logging text [\"TRACE\",\"DEBUG\",\"INFO\",\"WARN\",\"ERROR\",\"OFF\"] null",
            "--jvm text null null",
            "--jdwp text null null",
            "--folder folder null null");

    /**
     * The installation in a folder with a space.
     */
    private static Path release;

    /**
     * The folder of the installation, of the runs and of the outputs of the launchers.
     */
    @TempDir
    static Path temporary;

    /**
     * Attaches a Java debugger to the JVM that waits on the port of this machine.
     */
    private static VirtualMachine attachDebugger(final int port)
            throws IOException, IllegalConnectorArgumentsException {
        final AttachingConnector connector = Bootstrap.virtualMachineManager()
                                                      .attachingConnectors()
                                                      .stream()
                                                      .filter(LauncherIT::isSocketConnector)
                                                      .findFirst()
                                                      .orElseThrow();
        final Map<String, Connector.Argument> arguments = connector.defaultArguments();
        final String portText = Integer.toString(port);
        arguments.get("hostname").setValue(LOOPBACK);
        arguments.get("port").setValue(portText);

        return connector.attach(arguments);
    }

    private static void copyFolder(final Path source, final Path target) throws IOException {
        Files.createDirectories(target);
        final List<Path> files;
        try(Stream<Path> listed = Files.list(source)) {
            files = listed.toList();
        }
        for(final Path file : files) {
            final Path copy = target.resolve(file.getFileName().toString());
            Files.copy(file, copy, StandardCopyOption.COPY_ATTRIBUTES);
        }
    }

    /**
     * @param output The output folder of a search.
     * @return The record of the run of the search of {@code search.ol}.
     */
    private static JsonNode environmentOfSearch(final Path output) throws IOException {
        final Path environment = output.resolve("search/provenance/environment.json");
        final String json = Files.readString(environment, StandardCharsets.UTF_8);

        return JsonMapper.builder()
                         .build()
                         .readTree(json);
    }

    /**
     * Copies the files of an example of the release, without its folders (e.g. {@code expected/}), into a new
     *   folder whose name contains a space.
     *
     * @param name The name of the example, e.g. {@code random-search}.
     * @return The new folder.
     */
    private static Path example(final String name) throws IOException {
        final Path folder = Files.createTempDirectory(temporary, name + " ");
        final Path source = release.resolve("examples").resolve(name);
        final List<Path> files;
        try(Stream<Path> listed = Files.list(source)) {
            files = listed.filter(Files::isRegularFile)
                          .toList();
        }
        for(final Path file : files) {
            final Path copy = folder.resolve(file.getFileName().toString());
            Files.copy(file, copy);
        }

        return folder;
    }

    /**
     * @return A port of this machine that no program uses at the moment.
     */
    private static int freePort() throws IOException {
        final InetAddress loopback = InetAddress.getByName(LOOPBACK);
        try(ServerSocket socket = new ServerSocket(0, 1, loopback)) {
            return socket.getLocalPort();
        }
    }

    private static boolean isSocketConnector(final AttachingConnector connector) {
        return "dt_socket".equals(connector.transport().name());
    }

    /**
     * @return The values of the JSON array as strings.
     */
    private static List<String> jsonStrings(final JsonNode array) {
        return array.valueStream()
                    .map(JsonNode::asString)
                    .toList();
    }

    /**
     * Starts a launcher of the release and waits until it ends.
     *
     * @param script The launcher, e.g. {@code bin/evoal}.
     * @param arguments Its arguments.
     * @return How the launcher ended.
     */
    private static Result launch(final String script, final String... arguments)
            throws IOException, InterruptedException {
        try(Launch launch = start(script, arguments)) {
            return launch.awaitEnd();
        }
    }

    @BeforeAll
    static void linkRelease() throws IOException {
        final Path root = Path.of(System.getProperty("evoal.regressions.root", "../../../.."));
        final Path original = root.resolve("evoal").toAbsolutePath().normalize();
        release = Files.createDirectories(temporary.resolve("installation with space/evoal"));

        // a link would be resolved by the launchers ('pwd -P'), so the scripts are copied
        final List<Path> entries;
        try(Stream<Path> listed = Files.list(original)) {
            entries = listed.toList();
        }
        for(final Path entry : entries) {
            final Path target = release.resolve(entry.getFileName().toString());
            final boolean isScripts = "bin".equals(entry.getFileName().toString());
            if(isScripts) {
                copyFolder(entry, target);
            } else {
                Files.createSymbolicLink(target, entry);
            }
        }
    }

    /**
     * @return The search path of a launcher: the folder of the {@code java} of the tests, {@code /usr/bin} and
     *   {@code /bin}. Some images have no {@code /usr/bin/java}.
     */
    private static String searchPath() {
        final Path java = Path.of(System.getProperty("java.home"), "bin");

        return java + ":/usr/bin:/bin";
    }

    /**
     * Starts a launcher of the release in {@link #temporary}, with its standard output and standard error in one
     *   file.
     *
     * @param script The launcher, e.g. {@code bin/evoal}.
     * @param arguments Its arguments.
     * @return The started launcher, to be closed.
     */
    private static Launch start(final String script, final String... arguments) throws IOException {
        final String shell = System.getProperty("evoal.regressions.shell", "bash");
        final Path scriptPath = release.resolve(script);
        final List<String> command = new ArrayList<>(List.of(shell, scriptPath.toString()));
        command.addAll(List.of(arguments));

        final Path log = Files.createTempFile(temporary, "launcher", ".log");
        final ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(temporary.toFile());
        builder.environment().put("PATH", searchPath());
        builder.environment().remove("EVOAL_HOME");
        builder.environment().remove("EVOAL_DEBUG");
        // set for the unit tests, but the release is tested with its own evoal-lang and Node.js
        builder.environment().remove("EVOAL_LANG_HOME");
        builder.environment().remove("EVOAL_LOGGING");
        builder.environment().remove("EVOAL_SEED");
        builder.environment().remove("EVOAL_THREADS");
        builder.environment().remove("EVOAL_VM");
        builder.redirectErrorStream(true);
        builder.redirectOutput(log.toFile());

        final Process process = builder.start();

        return new Launch(process, log);
    }

    /**
     * @return The name, the kind, the values and the minimum of an option of the description as one line, e.g.
     *   {@code --runs integer null 1}, with the values and the minimum as JSON.
     */
    private static String valuesOf(final JsonNode option) {
        final String name = option.get("name").asString();
        final String kind = option.get("kind").asString();
        final String values = option.get("values").toString();
        final String minimum = option.get("minimum").toString();

        return name + " " + kind + " " + values + " " + minimum;
    }

    /**
     * A started launcher. Closing it stops the launcher and the processes that it started.
     *
     * @param process The process of the launcher.
     * @param log The file of its standard output and standard error.
     */
    private record Launch(Process process, Path log) implements AutoCloseable {
        /**
         * Waits until the launcher ends.
         *
         * @return How the launcher ended.
         */
        Result awaitEnd() throws IOException, InterruptedException {
            final boolean hasEnded = process.waitFor(MINUTES_OF_A_LAUNCH, TimeUnit.MINUTES);
            Assertions.assertTrue(hasEnded, "the launcher ends:\n" + output());

            return new Result(process.exitValue(), output());
        }

        /**
         * Waits until the output of the running launcher contains the text.
         */
        void awaitOutput(final String text) throws IOException, InterruptedException {
            final long deadline = System.nanoTime() + TimeUnit.MINUTES.toNanos(MINUTES_OF_A_LAUNCH);
            while(!output().contains(text)) {
                final boolean isTooLate = System.nanoTime() > deadline;
                Assertions.assertTrue(process.isAlive(), "the launcher runs:\n" + output());
                Assertions.assertFalse(isTooLate, "the launcher prints '" + text + "':\n" + output());
                Thread.sleep(100);
            }
        }

        @Override
        public void close() {
            process.descendants()
                   .forEach(ProcessHandle::destroyForcibly);
            process.destroyForcibly();
        }

        /**
         * @return Standard output and standard error so far.
         */
        String output() throws IOException {
            return Files.readString(log, StandardCharsets.UTF_8);
        }
    }

    /**
     * The result of a launcher.
     *
     * @param exitCode The exit code.
     * @param output Standard output and standard error.
     */
    private record Result(int exitCode, String output) {
    }

    @Nested
    @DisplayName("given the start scripts of a release in a folder with a space")
    public class GivenTheStartScripts {
        @Test
        public void aMistypedParameterStopsASearchWithExitCodeTwoAndAProposal() throws Exception {
            // given
            final Path execution = Files.createTempDirectory(temporary, "execution with space");
            // the launcher checks that the file of the run exists before EvoAl reads the parameters
            final Path example = release.resolve("examples/random-search");
            for(final String file : List.of("search.ol", "search.ddl")) {
                Files.copy(example.resolve(file), execution.resolve(file));
            }

            // when
            final Result result = launch("bin/evoal-search.sh", execution.toString(),
                                         "search.ol", "output", "-Bcore:sed=42");

            // then
            Assertions.assertEquals(2, result.exitCode(), result.output());
            Assertions.assertTrue(result.output().contains("The parameter 'core:sed' is unknown. "
                                                           + "Did you mean 'core:seed'"),
                                  result.output());
        }

        @Test
        public void theHelpListsTheApplications() throws Exception {
            // when
            final Result result = launch("bin/evoal-print-help.sh");

            // then
            Assertions.assertEquals(0, result.exitCode(), result.output());
            Assertions.assertTrue(result.output().contains("  -Bcore:main=heuristic-search"), result.output());
        }
    }

    @Nested
    @DisplayName("given the launcher bin/evoal of a release in a folder with a space")
    public class GivenTheLauncher {
        @Test
        public void aMistypedOptionEndsWithExitCodeTwoAndAProposal() throws Exception {
            // given
            final Path folder = example("random-search");
            final Path output = folder.resolve("output");

            // when
            final Result result = launch("bin/evoal", "run", "search.ol", "--folder", folder.toString(),
                                         "--output", "output", "--seeed", "42");

            // then
            Assertions.assertEquals(2, result.exitCode(), result.output());
            Assertions.assertTrue(result.output().contains("The option '--seeed' is unknown for evoal run. "
                                                           + "Did you mean --seed?"),
                                  result.output());
            Assertions.assertFalse(Files.exists(output), "the run writes nothing");
        }

        @Test
        public void anEvaluationRunsTheSearchAsOftenAsRunsSays() throws Exception {
            // given
            final Path folder = example("random-search");
            final Path output = folder.resolve("output");

            // when
            final Result result = launch("bin/evoal", "run", "search.ol", "--folder", folder.toString(),
                                         "--output", "output", "--runs", "2", "--seed", "42", "--threads", "1",
                                         "--logging", "WARN");

            // then
            Assertions.assertEquals(0, result.exitCode(), result.output());
            final JsonNode environment = environmentOfSearch(output);
            final List<String> arguments = jsonStrings(environment.get("arguments"));
            Assertions.assertEquals("heuristic-search-evaluation", environment.get("application").asString());
            Assertions.assertTrue(arguments.contains("-Boptimisation:evaluation-iterations=2"), arguments.toString());
        }

        @Test
        public void aPipelineWritesTheDataOfItsFile() throws Exception {
            // given
            final Path folder = example("generator");
            final Path data = folder.resolve("output/ackley.json");
            Files.createDirectories(folder.resolve("output"));

            // when
            final Result result = launch("bin/evoal", "run", "ackley.generator", "--folder", folder.toString(),
                                         "--seed", "42", "--threads", "1", "--logging", "WARN");

            // then
            Assertions.assertEquals(0, result.exitCode(), result.output());
            Assertions.assertTrue(Files.isRegularFile(data), result.output());
        }

        @Test
        public void arffToDdlWritesTheDataDefinitionOfTheArffFile() throws Exception {
            // given
            final Path folder = example("core.arff-conversion");
            final Path definition = folder.resolve("output/measurements.ddl");
            Files.createDirectories(folder.resolve("output"));

            // when
            final Result result = launch("bin/evoal", "arff-to-ddl", "data.arff", "output/measurements.ddl",
                                         "--folder", folder.toString(), "--logging", "WARN");

            // then
            Assertions.assertEquals(0, result.exitCode(), result.output());
            Assertions.assertTrue(Files.isRegularFile(definition), result.output());
        }

        @Test
        public void aRunWaitsForTheDebuggerAndGoesOnWhenTheDebuggerResumesIt() throws Exception {
            // given
            final Path folder = example("random-search");
            final Path output = folder.resolve("output");
            final int port = freePort();
            final String address = LOOPBACK + ":" + port;

            try(Launch launch = start("bin/evoal", "run", "search.ol", "--folder", folder.toString(),
                                      "--output", "output", "--seed", "42", "--threads", "1", "--logging", "WARN",
                                      "--jdwp=" + address)) {
                launch.awaitOutput("Listening for transport dt_socket at address: " + port);
                Assertions.assertFalse(Files.exists(output), "the run waits for the debugger");

                // when
                final VirtualMachine debugged = attachDebugger(port);
                try {
                    debugged.resume();
                } finally {
                    debugged.dispose();
                }
                final Result result = launch.awaitEnd();

                // then
                Assertions.assertEquals(0, result.exitCode(), result.output());
                Assertions.assertTrue(OutputComparison.hasOutput(output), "the search has output");
            }
        }

        @Test
        public void aSearchRunsInTheFolderOfTheOptionWithAJvmOptionThatHasASpace() throws Exception {
            // given
            final Path folder = example("random-search");
            final Path output = folder.resolve("output");

            // when
            final Result result = launch("bin/evoal", "run", "search.ol", "--folder=" + folder, "--output", "output",
                                         "--seed", "42", "--threads", "1", "--logging", "WARN",
                                         "--jvm", "-Devoal.launcher-test=a b");

            // then
            Assertions.assertEquals(0, result.exitCode(), result.output());
            final JsonNode environment = environmentOfSearch(output);
            final List<String> jvmArguments = jsonStrings(environment.get("java").get("arguments"));
            Assertions.assertEquals("heuristic-search", environment.get("application").asString());
            Assertions.assertTrue(jvmArguments.contains("-Devoal.launcher-test=a b"), jvmArguments.toString());
            Assertions.assertTrue(OutputComparison.hasOutput(output), "the search has output");
        }

        @Test
        public void aTrainingWritesTheModelOfItsFile() throws Exception {
            // given
            final Path folder = example("core.arff-conversion");
            final Path model = folder.resolve("output/model.pson");
            Files.createDirectories(folder.resolve("output"));

            // when
            final Result result = launch("bin/evoal", "run", "training.mll", "--folder", folder.toString(),
                                         "--seed", "42", "--logging", "WARN");

            // then
            Assertions.assertEquals(0, result.exitCode(), result.output());
            Assertions.assertTrue(Files.isRegularFile(model), result.output());
        }

        @ParameterizedTest
        @CsvSource(delimiter = '|', textBlock = """
                --logging | verbose | The value 'verbose' of --logging is no logging level.
                --seed    | abc     | The value 'abc' of --seed is no long value
                --threads | 0       | The value '0' of --threads is no positive integer.
                """)
        public void aWrongValueOfAnOptionEndsWithExitCodeTwo(final String option, final String value,
                                                             final String message) throws Exception {
            // given
            final Path folder = example("random-search");
            final Path output = folder.resolve("output");

            // when
            final Result result = launch("bin/evoal", "run", "search.ol", "--folder", folder.toString(),
                                         "--output", "output", option, value);

            // then
            Assertions.assertEquals(2, result.exitCode(), result.output());
            Assertions.assertTrue(result.output().contains(message), result.output());
            Assertions.assertFalse(Files.exists(output), "the run writes nothing");
        }

        @ParameterizedTest
        @CsvSource(delimiter = '|', textBlock = """
                --jvm=       |    | The option --jvm needs a value
                --jvm        | '' | The option --jvm needs a value
                --jdwp=abc   |    | of --jdwp is neither <port> nor <host>:<port>
                --jdwp=host: |    | of --jdwp is neither <port> nor <host>:<port>
                --jdwp=:5005 |    | of --jdwp is neither <port> nor <host>:<port>
                --jdwp=0     |    | of --jdwp is neither <port> nor <host>:<port>
                --jdwp=65536 |    | of --jdwp is neither <port> nor <host>:<port>
                """)
        public void aWrongValueOfAnOptionOfTheScriptEndsWithExitCodeTwo(final String option, final String value,
                                                                        final String message) throws Exception {
            // given
            final Path folder = example("random-search");
            final Path output = folder.resolve("output");
            final List<String> arguments = new ArrayList<>(List.of("run", "search.ol", "--folder", folder.toString(),
                                                                   "--output", "output", option));
            if(value != null) {
                arguments.add(value);
            }
            final String[] launcherArguments = arguments.toArray(String[]::new);

            // when
            final Result result = launch("bin/evoal", launcherArguments);

            // then
            Assertions.assertEquals(2, result.exitCode(), result.output());
            Assertions.assertTrue(result.output().contains(message), result.output());
            Assertions.assertFalse(Files.exists(output), "the run writes nothing");
        }

        @Test
        public void convertArffWritesTheDataOfTheArffFile() throws Exception {
            // given
            final Path folder = example("core.arff-conversion");
            final Path data = folder.resolve("output/measurements.json");
            Files.createDirectories(folder.resolve("output"));

            // when
            final Result result = launch("bin/evoal", "convert-arff", "data.arff", "measurements.ddl",
                                         "output/measurements.json", "--folder", folder.toString(),
                                         "--logging", "WARN");

            // then
            Assertions.assertEquals(0, result.exitCode(), result.output());
            Assertions.assertTrue(Files.isRegularFile(data), result.output());
        }

        @Test
        public void theDescriptionHasTheCommandsAndOptionsOfItsContractVersion() throws Exception {
            // when
            final Result result = launch("bin/evoal", "run", "--describe");

            // then
            Assertions.assertEquals(0, result.exitCode(), result.output());
            final JsonNode description = JsonMapper.builder()
                                                   .build()
                                                   .readTree(result.output());
            final List<String> commands = description.get("commands")
                                                     .valueStream()
                                                     .map(command -> command.get("name").asString())
                                                     .toList();
            final List<String> options = description.get("options")
                                                    .valueStream()
                                                    .map(option -> option.get("name").asString())
                                                    .toList();
            final List<String> values = description.get("options")
                                                   .valueStream()
                                                   .map(LauncherIT::valuesOf)
                                                   .toList();
            Assertions.assertEquals(CONTRACT, description.get("contract").asString());
            Assertions.assertEquals(COMMANDS_OF_CONTRACT, commands,
                                    "a change of the commands needs a new version of the contract");
            Assertions.assertEquals(OPTIONS_OF_CONTRACT, options,
                                    "a change of the options needs a new version of the contract");
            Assertions.assertEquals(VALUES_OF_CONTRACT, values,
                                    "a change of the kind, the values or the minimum of an option needs a new version "
                                    + "of the contract: a major one for another kind, fewer values or a higher "
                                    + "minimum");
        }

        @Test
        public void thePlainFormGivesTheOutputOfTheCommand() throws Exception {
            // given
            final Path byCommandFolder = example("random-search");
            final Path byPlainFormFolder = example("random-search");
            final Path byCommandOutput = byCommandFolder.resolve("output");
            final Path byPlainFormOutput = byPlainFormFolder.resolve("output");

            // when
            final Result byCommand = launch("bin/evoal", "--folder", byCommandFolder.toString(), "run", "search.ol",
                                            "--output", "output", "--seed", "42", "--threads", "1",
                                            "--logging", "WARN");
            final Result byPlainForm = launch("bin/evoal", "--folder", byPlainFormFolder.toString(),
                                              "-Bcore:main=heuristic-search",
                                              "-Boptimisation:optimisation-configuration-file=search.ol",
                                              "-Boptimisation:evaluation-output-folder=output", "-Bcore:seed=42",
                                              "-Bcore:evaluation-threads=1", "-Bcore:logging=WARN");

            // then
            Assertions.assertEquals(0, byCommand.exitCode(), byCommand.output());
            Assertions.assertEquals(0, byPlainForm.exitCode(), byPlainForm.output());
            final List<String> differences = OutputComparison.differences(byCommandOutput, byPlainFormOutput);
            Assertions.assertTrue(OutputComparison.hasOutput(byPlainFormOutput), "the search has output");
            Assertions.assertEquals(List.of(), differences);
        }

        @Test
        public void theVersionIsTheVersionOfTheRelease() throws Exception {
            // given
            final String prefix = "core.main-";
            final String version;
            try(Stream<Path> modules = Files.list(release.resolve("modules"))) {
                version = modules.map(module -> module.getFileName().toString())
                                 .filter(name -> name.startsWith(prefix))
                                 .map(name -> name.substring(prefix.length(), name.length() - ".jar".length()))
                                 .findFirst()
                                 .orElseThrow();
            }

            // when
            final Result result = launch("bin/evoal", "--version");

            // then
            Assertions.assertEquals(0, result.exitCode(), result.output());
            Assertions.assertEquals("EvoAl " + version, result.output().strip());
        }
    }
}
