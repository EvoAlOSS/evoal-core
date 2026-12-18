package de.evoal.releng.regressions;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Starts the launchers of the assembled release from a folder whose path contains a space and
 *   checks that they quote their paths and that EvoAl rejects a mistyped parameter (#404). The
 *   folder holds a copy of the scripts and links to the other folders of the release, and
 *   {@code EVOAL_HOME} is not set, so the launchers compute the installation folder with the
 *   space themselves.
 *
 * <p>System properties: {@code evoal.regressions.root} (root folder of the repository) and
 *   {@code evoal.regressions.shell} (default {@code bash}), as for {@link RegressionIT}.</p>
 */
public class LauncherIT {
    /**
     * The installation in a folder with a space.
     */
    private static Path release;

    /**
     * The folder of the link to the release.
     */
    @TempDir
    static Path temporary;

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
     * The result of a launcher.
     *
     * @param exitCode The exit code.
     * @param output Standard output and standard error.
     */
    private record Result(int exitCode, String output) {
    }

    private static Result launch(final String script, final String... arguments)
            throws IOException, InterruptedException {
        final String shell = System.getProperty("evoal.regressions.shell", "bash");
        final Path scriptPath = release.resolve(script);
        final List<String> command = new ArrayList<>(List.of(shell, scriptPath.toString()));
        command.addAll(List.of(arguments));

        final ProcessBuilder builder = new ProcessBuilder(command);
        builder.environment().remove("EVOAL_HOME");
        builder.environment().remove("EVOAL_DEBUG");
        // set for the unit tests, but the release is tested with its own evoal-lang and Node.js
        builder.environment().remove("EVOAL_LANG_HOME");
        builder.environment().remove("EVOAL_VM");
        builder.environment().remove("EVOAL_LOGGING");
        builder.redirectErrorStream(true);

        final Process process = builder.start();
        final String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        Assertions.assertTrue(process.waitFor(2, TimeUnit.MINUTES), "the launcher ends");

        return new Result(process.exitValue(), output);
    }

    @Nested
    @DisplayName("given a release in a folder with a space")
    public class GivenAReleaseInAFolderWithASpace {
        @Test
        public void theHelpListsTheApplications() throws Exception {
            // when
            final Result result = launch("bin/evoal-print-help.sh");

            // then
            Assertions.assertEquals(0, result.exitCode(), result.output());
            Assertions.assertTrue(result.output().contains("  -Bcore:main=heuristic-search"), result.output());
        }

        @Test
        public void aMistypedParameterStopsASearchWithExitCodeTwoAndAProposal() throws Exception {
            // given
            final Path execution = temporary.resolve("execution with space");
            Files.createDirectories(execution);

            // when
            final Result result = launch("bin/evoal-search.sh", execution.toString(),
                                         "search.ol", "output", "-Bcore:sed=42");

            // then
            Assertions.assertEquals(2, result.exitCode(), result.output());
            Assertions.assertTrue(result.output().contains("The parameter 'core:sed' is unknown. "
                                                           + "Did you mean 'core:seed'"),
                                  result.output());
        }
    }
}
