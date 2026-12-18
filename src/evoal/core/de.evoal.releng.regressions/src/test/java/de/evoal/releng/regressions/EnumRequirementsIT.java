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
 * Starts the assembled release with configurations that use enums where they are not supported
 *   (#402). The DL annotations that reject them when the configuration is loaded belong to several
 *   plugins.
 *
 * <p>System properties: {@code evoal.regressions.root} (root folder of the repository) and
 *   {@code evoal.regressions.shell} (default {@code bash}), as for {@link RegressionIT}.</p>
 */
public class EnumRequirementsIT {
    /**
     * The data of all configurations. The placeholder stands for the constraints.
     */
    private static final String DATA = """
            import "definitions" from 'de.evoal.core.constraints';
            import "definitions" from 'de.evoal.optimisation.constraint';

            module enums {
                types:
                    nominal enum 'colour' ( red, green, blue );
                    ordinal enum 'size' ( small, medium, large );
                data:
                    data 'c' of enum 'colour';
                    data 's' of enum 'size';
                    @LowerBoundary { boundary := 0.0; }
                    @UpperBoundary { boundary := 1.0; }
                    quotient real data 'x';
                    quotient real data 'y';
                constraints:
                    %s
            }
            """;

    /**
     * A learning task. The placeholders stand for the inputs, the outputs and the block feature.
     */
    private static final String LEARNING = """
            import "definitions" from 'de.evoal.surrogate.ml';
            import "definitions" from 'de.evoal.surrogate.pipeline';
            import "definitions" from 'de.evoal.surrogate.simple.ml';
            import "data" from 'enums';

            module 'training' {
                specify learning-task {
                    input features '%s'
                    output features '%s'

                    learning from ["data.csv"]
                    assessing with ['block-cross-validation' { blocks := 'given-blocks' { feature := data '%s'; }; }]
                    serialise to "model.pson"
                }

                specify model identity {}

                specify gof begin
                    rmse();
                end
            }
            """;

    /**
     * The optimisation function of a search that supports enums.
     */
    private static final String DISTANCE = """
            'search-space-distance' {
                'target' := ['variable' { var := data 'c'; val := 'colour.red'; }];
                mapping := ['mapping' { input := data 'c'; output := data 'y'; }];
            }
            """;

    /**
     * A search. The placeholders stand for the optimisation function, the objective and the
     *   algorithm with its own attributes.
     */
    private static final String SEARCH = """
            import "definitions" from 'de.evoal.core.math';
            import "definitions" from 'de.evoal.optimisation.core';
            import "definitions" from 'de.evoal.optimisation.cma_es.optimisation';
            import "definitions" from 'de.evoal.optimisation.ea.optimisation';
            import "definitions" from 'de.evoal.optimisation.pso.optimisation';
            import "definitions" from 'de.evoal.optimisation.random_search.optimisation';
            import "definitions" from 'de.evoal.pipeline.benchmarks';
            import "definitions" from 'de.evoal.pipeline.optimisation';
            import "data" from 'enums';

            module 'search' {
                specify problem 'p' {
                    search for data 'c'

                    map with %s
                    and minimise data '%s'

                    document := [];
                }

                configure %s
                    'initialisation' := 'random-population' {};
                    'comparator' := 'numeric-comparator' {};
                    'optimisation-function' := 'problem-function' {};
                    'stopping-criteria' := ['iteration-count' { 'maximum-iterations' := 1; }];
                }
            }
            """;

    @TempDir
    private Path folder;

    /**
     * @return A search with the objective and the algorithm.
     */
    private static String search(final String objective, final String algorithm) {
        return SEARCH.formatted(DISTANCE, objective, algorithm);
    }

    /**
     * Writes the files and runs the launcher.
     *
     * @param constraints The constraints of the data.
     * @param content The content of the configuration file.
     * @param launcher The launcher, followed by its arguments after the folder: the configuration
     *   file and the others.
     * @return How the launcher ended.
     */
    private Result run(final String constraints, final String content, final String... launcher)
            throws IOException, InterruptedException {
        final String data = DATA.formatted(constraints);
        Files.writeString(folder.resolve("enums.ddl"), data);
        Files.writeString(folder.resolve(launcher[1]), content);

        final String rootName = System.getProperty("evoal.regressions.root", "../../../..");
        final Path release = Path.of(rootName).resolve("evoal").toAbsolutePath().normalize();
        final String shell = System.getProperty("evoal.regressions.shell", "bash");
        final Path script = release.resolve(launcher[0]);
        final List<String> command = new ArrayList<>(List.of(shell, script.toString(), folder.toString()));
        command.addAll(List.of(launcher).subList(1, launcher.length));

        final ProcessBuilder builder = new ProcessBuilder(command);
        builder.environment().put("EVOAL_HOME", release.toString());
        // set for the unit tests, but the release is tested with its own evoal-lang and Node.js
        builder.environment().remove("EVOAL_LANG_HOME");
        builder.redirectErrorStream(true);

        final Process process = builder.start();
        final String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        Assertions.assertTrue(process.waitFor(2, TimeUnit.MINUTES), "the launcher ends");

        return new Result(process.exitValue(), output);
    }

    private Result runSearch(final String constraints, final String search) throws IOException, InterruptedException {
        return run(constraints, search, "bin/evoal-search.sh", "search.ol", "output");
    }

    private Result runTraining(final String training) throws IOException, InterruptedException {
        return run("", training, "bin/evoal-training.sh", "training.mll");
    }

    /**
     * How a launcher ended.
     */
    private record Result(int exitCode, String output) {
        /**
         * Checks that the configuration was rejected with the message.
         */
        void assertRejected(final String message) {
            Assertions.assertEquals(3, exitCode, output);
            Assertions.assertTrue(output.contains(message), output);
        }
    }

    @Nested
    @DisplayName("given a learning task")
    public class GivenALearningTask {
        private static final String REPRESENTATIONS = "needs real or integer or boolean or string data, but ";

        @Test
        public void anInputCannotBeAnEnum() throws Exception {
            // given
            final String training = LEARNING.formatted("c", "y", "x");

            // when
            final Result result = runTraining(training);

            // then
            result.assertRejected("'identity' " + REPRESENTATIONS + "'c' is enum data.");
        }

        @Test
        public void anOutputCannotBeAnEnum() throws Exception {
            // given
            final String training = LEARNING.formatted("x", "s", "y");

            // when
            final Result result = runTraining(training);

            // then
            result.assertRejected("'identity' " + REPRESENTATIONS + "'s' is enum data.");
        }

        @Test
        public void theBlocksCannotBeGivenByAnEnum() throws Exception {
            // given
            final String training = LEARNING.formatted("x", "y", "c");

            // when
            final Result result = runTraining(training);

            // then
            result.assertRejected("'given-blocks' " + REPRESENTATIONS + "'c' is enum data.");
        }
    }

    @Nested
    @DisplayName("given a search")
    public class GivenASearch {
        private static final String RANDOM_SEARCH = "'random-search' for 'p' {";

        @Test
        public void aBenchmarkCannotReadAnEnum() throws Exception {
            // given
            final String benchmark = """
                    'benchmark-function' {
                        benchmarks := [
                            'benchmark-configuration' {
                                function := ackley {};
                                reads := [data 'c'];
                                writes := [data 'y'];
                            }
                        ];
                    }
                    """;
            final String search = SEARCH.formatted(benchmark, "y", RANDOM_SEARCH);

            // when
            final Result result = runSearch("", search);

            // then
            result.assertRejected("'benchmark-configuration' needs real or integer data, but 'c' is enum data.");
        }

        @Test
        public void aCorrelationCannotUseANominalEnum() throws Exception {
            // given
            final String constraints = "correlation(data 'c', data 'x', 0.5);";
            final String search = search("y", RANDOM_SEARCH);

            // when
            final Result result = runSearch(constraints, search);

            // then
            result.assertRejected("The parameter 'feature1' of 'correlation' needs data of at least ordinal scale, "
                                  + "but 'c' is nominal.");
        }

        @Test
        public void anObjectiveCannotBeAnEnum() throws Exception {
            // given
            final String search = search("s", RANDOM_SEARCH);

            // when
            final Result result = runSearch("", search);

            // then
            result.assertRejected("'random-search' needs real or integer data, but 's' is enum data.");
        }

        @Test
        public void aRangedCorrelationCannotUseAnEnum() throws Exception {
            // given
            final String constraints =
                    "'ranged-correlation'(data 's', range(0, 1), data 'x', range(0.0, 1.0), 0.5);";
            final String search = search("y", RANDOM_SEARCH);

            // when
            final Result result = runSearch(constraints, search);

            // then
            result.assertRejected("The parameter 'feature1' of 'ranged-correlation' needs real or integer data, but "
                                  + "'s' is enum data.");
        }

        @Test
        public void theCmaEsCannotSearchAnEnum() throws Exception {
            // given
            final String search = search("y", "'cma-es' for 'p' {");

            // when
            final Result result = runSearch("", search);

            // then
            result.assertRejected("'cma-es' needs real data, but 'c' is enum data.");
        }

        @Test
        public void theCreepMutationCannotChangeANominalEnum() throws Exception {
            // given
            final String search = search("y", """
                    'evolutionary-algorithm' for 'p' {
                        genotype := genotype {
                            chromosomes := [
                                'categorical-chromosome' {
                                    features := [data 'c'];
                                    recombination := [];
                                    mutation := ['creep-mutation' { step := 1; }];
                                }
                            ];
                        };
                    """);

            // when
            final Result result = runSearch("", search);

            // then
            result.assertRejected("'creep-mutation' needs data of at least ordinal scale, but 'c' is nominal.");
        }

        @Test
        public void thePsoCannotSearchAnEnum() throws Exception {
            // given
            final String search = search("y", "'particle-swarm-optimisation' for 'p' {");

            // when
            final Result result = runSearch("", search);

            // then
            result.assertRejected("'particle-swarm-optimisation' needs real data, but 'c' is enum data.");
        }
    }
}
