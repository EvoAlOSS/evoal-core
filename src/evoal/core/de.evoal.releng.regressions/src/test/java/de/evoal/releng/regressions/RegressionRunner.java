package de.evoal.releng.regressions;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/**
 * Runs a regression configuration with the search launcher of the release
 *   ({@code bin/evoal-search.sh}) and a fixed seed, or the scripts of an example in
 *   their order. A configuration with target points
 *   ({@value Regression#TARGET_POINTS_FILE}) runs as an evaluation with one repetition
 *   per target point ({@code bin/evoal-evaluate-search.sh}). The run takes place in a
 *   copy of the configuration folder, so the run does not change the repository.
 */
public final class RegressionRunner {
    /**
     * The file name of the AOT cache of the runs.
     */
    private static final String AOT_CACHE_FILE = "evoal.aot";

    /**
     * The working folder of the run that creates the AOT cache, next to the cache.
     */
    private static final String AOT_TRAINING_FOLDER = "training";

    /**
     * The number of repetitions per target point of a configuration with target points.
     */
    private static final String EVALUATION_REPETITIONS = "1";

    /**
     * The evaluation launcher, relative to the release folder.
     */
    private static final String EVALUATION_SCRIPT = "bin/evoal-evaluate-search.sh";

    /**
     * The log of the run, next to the copied configuration.
     */
    public static final String LOG_FILE = "run.log";

    /**
     * The output folder of the run, relative to the working folder.
     */
    public static final String OUTPUT_FOLDER = "output";

    /**
     * The search launcher, relative to the release folder.
     */
    private static final String SEARCH_SCRIPT = "bin/evoal-search.sh";

    /**
     * The seed of every run.
     */
    private static final String SEED = "42";

    /**
     * Number of lines of the log that are shown when a run fails.
     */
    private static final int SHOWN_LOG_LINES = 30;

    /**
     * Maximum duration of a run (of each script of an example) in minutes.
     */
    private static final long TIMEOUT_IN_MINUTES = 10;

    /**
     * Java agent for the runs (e.g., JaCoCo), empty for none.
     */
    private final String agent;

    /**
     * The folder of the assembled release.
     */
    private final Path release;

    /**
     * The shell that executes the launcher of a regression and the scripts of an example (bash
     *   or zsh). The scripts of an example start the launchers by their shebang (bash).
     */
    private final String shell;

    /**
     * The number of threads that evaluate the candidates of a run ({@code EVOAL_THREADS}).
     */
    private final int threads;

    /**
     * Further JVM options of the runs ({@code EVOAL_VM}), empty for none.
     */
    private final String vmOptions;

    /**
     * Creates a runner for regressions.
     *
     * @param release The folder of the assembled release.
     * @param shell The shell that executes the launcher of a regression and the scripts of an
     *   example.
     * @param agent The Java agent for the runs, empty for none.
     * @param threads The number of threads that evaluate the candidates of a run.
     * @param vmOptions Further JVM options of the runs, empty for none.
     */
    public RegressionRunner(final Path release, final String shell, final String agent, final int threads,
                            final String vmOptions) {
        this.release = release;
        this.shell = shell;
        this.agent = agent;
        this.threads = threads;
        this.vmOptions = vmOptions;
    }

    /**
     * Runs a regression.
     *
     * @param regression The regression to run.
     * @param workingFolder An empty folder for the run.
     * @return The output folder of the run.
     * @throws IllegalStateException if the run fails or does not finish in time.
     */
    public Path run(final Regression regression, final Path workingFolder) throws InterruptedException {
        copyConfiguration(regression.folder(), workingFolder);

        final long start = System.nanoTime();
        final Path logFile = workingFolder.resolve(LOG_FILE);
        for(final List<String> command : commandsOf(regression)) {
            runCommand(regression, command, workingFolder, logFile);
        }

        // the duration of every run, e.g. to find slow or hanging regressions in CI
        final double seconds = (System.nanoTime() - start) / 1e9;
        System.out.printf(Locale.ROOT, "Regression %s (%s) took %.1f s.%n", regression, workingFolder.getFileName(), seconds);

        return workingFolder.resolve(OUTPUT_FOLDER);
    }

    /**
     * Runs one command of the regression and appends its output to the log.
     *
     * @throws IllegalStateException if the command fails or does not finish in time.
     */
    private void runCommand(final Regression regression, final List<String> command, final Path workingFolder, final Path logFile) throws InterruptedException {
        final Process process = start(command, workingFolder, logFile);
        final boolean finished = process.waitFor(TIMEOUT_IN_MINUTES, TimeUnit.MINUTES);

        if(!finished) {
            process.destroyForcibly();
            throw new IllegalStateException("The regression " + regression + " did not finish " + command + " within "
                    + TIMEOUT_IN_MINUTES + " minutes. Log: " + logFile);
        }

        final int exitCode = process.exitValue();
        if(exitCode != 0) {
            final String logTail = tailOf(logFile);
            throw new IllegalStateException("The regression " + regression + " failed in " + command + " with exit code "
                    + exitCode + ". Log: " + logFile + "\n" + logTail);
        }
    }

    /**
     * Copies the configuration folder without the references.
     */
    private static void copyConfiguration(final Path configurationFolder, final Path workingFolder) {
        final Path expectedFolder = configurationFolder.resolve(Regression.EXPECTED_FOLDER);

        try(Stream<Path> paths = Files.walk(configurationFolder)) {
            paths.filter(path -> !path.startsWith(expectedFolder))
                 .forEach(path -> copyInto(configurationFolder, path, workingFolder));
        } catch(final IOException e) {
            throw new UncheckedIOException("Cannot copy the configuration " + configurationFolder, e);
        }
    }

    private static void copyInto(final Path sourceFolder, final Path source, final Path targetFolder) {
        final Path relativePath = sourceFolder.relativize(source);
        final Path target = targetFolder.resolve(relativePath);

        try {
            if(Files.isDirectory(source)) {
                Files.createDirectories(target);
            } else {
                Files.copy(source, target);
            }
        } catch(final IOException e) {
            throw new UncheckedIOException("Cannot copy " + source + " to " + target, e);
        }
    }

    /**
     * @return The commands that run the regression, in their order: the scripts of an
     *   example, the evaluation launcher for a regression configuration with target
     *   points, or the search launcher of the release for other regression configurations.
     */
    private List<List<String>> commandsOf(final Regression regression) {
        if(regression.isExample()) {
            return regression.scripts()
                             .stream()
                             .map(script -> List.of(shell, script))
                             .toList();
        }

        if(regression.hasTargetPoints()) {
            final Path evaluationScript = release.resolve(EVALUATION_SCRIPT);
            final String targetPoints = "-Boptimisation:target-points-file=" + Regression.TARGET_POINTS_FILE;

            return List.of(List.of(shell,
                                   evaluationScript.toString(),
                                   ".",
                                   Regression.CONFIGURATION_FILE,
                                   OUTPUT_FOLDER,
                                   EVALUATION_REPETITIONS,
                                   targetPoints));
        }

        final Path searchScript = release.resolve(SEARCH_SCRIPT);

        return List.of(List.of(shell, searchScript.toString(), ".", Regression.CONFIGURATION_FILE, OUTPUT_FOLDER));
    }

    private Process start(final List<String> command, final Path workingFolder, final Path logFile) {
        final ProcessBuilder builder = new ProcessBuilder(command);

        final Map<String, String> environment = builder.environment();
        environment.put("EVOAL_HOME", release.toAbsolutePath().toString());
        environment.put("SHELL", shell);
        environment.put("EVOAL_SEED", SEED);
        environment.put("EVOAL_THREADS", Integer.toString(threads));
        environment.put("EVOAL_LOGGING", "WARN");
        environment.remove("EVOAL_DEBUG");
        // set for the unit tests, but the release is tested with its own evoal-lang and Node.js
        environment.remove("EVOAL_LANG_HOME");
        environment.remove("EVOAL_VM");

        final String vm = (agent + " " + vmOptions).strip();
        if(!vm.isEmpty()) {
            environment.put("EVOAL_VM", vm);
        }

        final File log = logFile.toFile();
        builder.directory(workingFolder.toFile())
               .redirectErrorStream(true)
               .redirectOutput(ProcessBuilder.Redirect.appendTo(log));

        try {
            return builder.start();
        } catch(final IOException e) {
            throw new UncheckedIOException("Cannot start " + command, e);
        }
    }

    /**
     * @return The last lines of the log.
     */
    private static String tailOf(final Path logFile) {
        try {
            final List<String> lines = Files.readAllLines(logFile, StandardCharsets.UTF_8);
            final int firstShownLine = Math.max(0, lines.size() - SHOWN_LOG_LINES);
            final List<String> shownLines = lines.subList(firstShownLine, lines.size());

            return String.join("\n", shownLines);
        } catch(final IOException e) {
            return "(cannot read the log: " + e.getMessage() + ")";
        }
    }

    /**
     * Creates an AOT cache of the JDK (JEP 483 and 514) with a run of the regression. The cache
     *   holds the loaded and linked classes of the release, so that a run starts faster. It fits
     *   only the JDK, the jars and the JVM options it was created with.
     *
     * @param training The regression whose run creates the cache. It has to start one JVM only.
     * @param folder The folder for the cache and the run. Its content is deleted.
     * @return A runner whose runs start from the cache. A JVM that cannot use it ends with an
     *   error ({@code -XX:AOTMode=on}) instead of running without it, so the run fails.
     * @throws IllegalStateException if the run fails or creates no cache.
     */
    public RegressionRunner withAotCache(final Regression training, final Path folder) throws InterruptedException {
        Folders.deleteRecursively(folder);

        final Path cache = folder.resolve(AOT_CACHE_FILE).toAbsolutePath();
        final Path trainingFolder = folder.resolve(AOT_TRAINING_FOLDER);
        final RegressionRunner trainingRunner = withVmOptions("-XX:AOTCacheOutput=" + cache);

        try {
            trainingRunner.run(training, trainingFolder);
        } catch(final IllegalStateException e) {
            throw new IllegalStateException("Cannot create the AOT cache " + cache + ". " + e.getMessage(), e);
        }

        // the JVM ends with exit code 0 also if it cannot write the cache
        if(!Files.exists(cache)) {
            final Path logFile = trainingFolder.resolve(LOG_FILE);
            throw new IllegalStateException("Cannot create the AOT cache " + cache + ". The run of " + training
                    + " wrote none. Log: " + logFile);
        }

        return withVmOptions("-XX:AOTMode=on -XX:AOTCache=" + cache);
    }

    /**
     * @return A runner with the same settings and the additional JVM options.
     */
    private RegressionRunner withVmOptions(final String additionalOptions) {
        final String allOptions = (vmOptions + " " + additionalOptions).strip();

        return new RegressionRunner(release, shell, agent, threads, allOptions);
    }
}
