package de.evoal.releng.regressions;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Starts the assembled release with overrides of the configuration file ({@code -Bcore:override}, #192), on the
 *   example {@code stopping-criteria} of optimisation.api: an override that cannot be applied ends the run with the
 *   exit code of an invalid configuration and the message of {@code evoal-lang}, and a search with an override gives
 *   the same output as a search of a copy of the file with the same change by hand.
 *
 * <p>System properties: {@code evoal.regressions.root} (root folder of the repository) and
 *   {@code evoal.regressions.shell} (default {@code bash}), as for {@link RegressionIT}.</p>
 */
public class OverrideIT {
    /**
     * The override of the evaluation budget of the example.
     */
    private static final String BUDGET = "/algorithm/'stopping-criteria'[evaluation-budget]/'maximum-evaluations' "
                                         + ":= 150";

    /**
     * The budget of the example as its file writes it.
     */
    private static final String WRITTEN_BUDGET = "'maximum-evaluations' := 310;";

    @TempDir
    private Path folder;

    /**
     * @return The root folder of the repository.
     */
    private static Path root() {
        final String rootName = System.getProperty("evoal.regressions.root", "../../../..");

        return Path.of(rootName).toAbsolutePath().normalize();
    }

    /**
     * Copies the files of the example into a new folder.
     *
     * @param name The name of the folder.
     * @param budget The budget that replaces the one of the file, e.g. {@code 'maximum-evaluations' := 150;}.
     * @return The folder.
     */
    private Path example(final String name, final String budget) throws IOException {
        final Path example = root().resolve("src/evoal/plugins/de.evoal.optimisation.api/src/main/examples/"
                                            + "stopping-criteria");
        final Path target = Files.createDirectory(folder.resolve(name));
        final String configuration = Files.readString(example.resolve("search.ol"), StandardCharsets.UTF_8);
        Assertions.assertTrue(configuration.contains(WRITTEN_BUDGET), "the example has the budget " + WRITTEN_BUDGET);
        Files.writeString(target.resolve("search.ol"), configuration.replace(WRITTEN_BUDGET, budget));
        Files.copy(example.resolve("search.ddl"), target.resolve("search.ddl"));

        return target;
    }

    /**
     * Runs the search of the release in the folder with the seed of the regressions.
     *
     * @param parameters The EvoAl parameters after the output folder, e.g. the overrides.
     * @return How the launcher ended.
     */
    private static Result runSearch(final Path execution, final String... parameters)
            throws IOException, InterruptedException {
        final Path release = root().resolve("evoal");
        final String shell = System.getProperty("evoal.regressions.shell", "bash");
        final Path script = release.resolve("bin/evoal-search.sh");
        final List<String> command = new ArrayList<>(List.of(shell, script.toString(), execution.toString(),
                                                             "search.ol", "output"));
        command.addAll(List.of(parameters));

        final ProcessBuilder builder = new ProcessBuilder(command);
        builder.environment().put("EVOAL_HOME", release.toString());
        builder.environment().put("EVOAL_SEED", "42");
        builder.environment().put("EVOAL_THREADS", "1");
        builder.environment().put("EVOAL_LOGGING", "WARN");
        builder.environment().remove("EVOAL_DEBUG");
        builder.environment().remove("EVOAL_VM");
        // set for the unit tests, but the release is tested with its own evoal-lang and Node.js
        builder.environment().remove("EVOAL_LANG_HOME");
        builder.redirectErrorStream(true);

        final Process process = builder.start();
        final String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        Assertions.assertTrue(process.waitFor(2, TimeUnit.MINUTES), "the launcher ends");

        return new Result(process.exitValue(), output);
    }

    /**
     * How a launcher ended.
     */
    private record Result(int exitCode, String output) {
    }

    @Nested
    @DisplayName("given the example of the stopping criteria")
    public class GivenTheExampleOfTheStoppingCriteria {
        @Test
        public void anOverrideThatCannotBeAppliedEndsTheRunWithTheMessageOfTheTool() throws Exception {
            // given
            final Path execution = example("wrong", WRITTEN_BUDGET);

            // when
            final Result result = runSearch(execution, "-Bcore:override=/algorithm/unknown := 1");

            // then
            Assertions.assertEquals(3, result.exitCode(), result.output());
            Assertions.assertTrue(result.output().contains("search.ol (override 1):1:12: error: The path "
                                                           + "\"/algorithm/unknown\" selects no place: 'unknown' is no "
                                                           + "attribute of 'particle-swarm-optimisation'."),
                                  result.output());
        }

        @Test
        public void aSearchWithAnOverrideGivesTheOutputOfTheFileChangedByHand() throws Exception {
            // given
            final Path overridden = example("overridden", WRITTEN_BUDGET);
            final Path changed = example("changed", "'maximum-evaluations' := 150;");

            // when
            final Result withOverride = runSearch(overridden, "-Bcore:override=" + BUDGET);
            final Result byHand = runSearch(changed);

            // then
            Assertions.assertEquals(0, withOverride.exitCode(), withOverride.output());
            Assertions.assertEquals(0, byHand.exitCode(), byHand.output());
            final List<String> differences = OutputComparison.differences(changed.resolve("output"),
                                                                          overridden.resolve("output"));
            Assertions.assertTrue(OutputComparison.hasOutput(overridden.resolve("output")), "the search has output");
            Assertions.assertEquals(List.of(), differences);
        }
    }
}
