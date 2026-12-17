package de.evoal.releng.regressions;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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
 * Starts a search of the assembled release in an installation without {@code node/}: a run reads its
 *   configuration through evoal-lang, so it stops with exit code 1 and a message that names what is missing.
 *   The installation links to the folders of the release except {@code node/}.
 *
 * <p>System properties: {@code evoal.regressions.root} (root folder of the repository) and
 *   {@code evoal.regressions.shell} (default {@code bash}), as for {@link RegressionIT}.</p>
 */
public class MissingNodeIT {
    /**
     * The installation without Node.js.
     */
    private static Path release;

    @TempDir
    static Path temporary;

    @BeforeAll
    static void linkReleaseWithoutNode() throws IOException {
        final Path root = Path.of(System.getProperty("evoal.regressions.root", "../../../.."));
        final Path original = root.resolve("evoal").toAbsolutePath().normalize();
        release = Files.createDirectories(temporary.resolve("evoal"));

        final List<Path> entries;
        try(Stream<Path> listed = Files.list(original)) {
            entries = listed.filter(entry -> !"node".equals(entry.getFileName().toString()))
                            .toList();
        }
        for(final Path entry : entries) {
            Files.createSymbolicLink(release.resolve(entry.getFileName().toString()), entry);
        }
    }

    @Nested
    @DisplayName("given an installation without Node.js")
    public class GivenNoNode {
        @Test
        public void aSearchStopsWithExitCodeOneAndAMessage() throws Exception {
            // given
            final Path example = release.resolve("examples/random-search");
            final Path output = Files.createDirectories(temporary.resolve("output"));
            final String shell = System.getProperty("evoal.regressions.shell", "bash");
            final ProcessBuilder builder = new ProcessBuilder(shell, release.resolve("bin/evoal-search.sh").toString(),
                                                              example.toString(), "search.ol", output.toString());
            builder.environment().put("EVOAL_HOME", release.toString());
            builder.environment().remove("EVOAL_LANG_HOME");
            builder.redirectErrorStream(true);

            // when
            final Process process = builder.start();
            final String text = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            Assertions.assertTrue(process.waitFor(2, TimeUnit.MINUTES), "the launcher ends");

            // then
            Assertions.assertEquals(1, process.exitValue(), text);
            Assertions.assertTrue(text.contains("has no Node.js (node/bin/) or no evoal-lang "
                                                + "(language-server/evoal-lang.cjs)."), text);
        }
    }
}
