package de.evoal.pipeline.impl.components.optimisation;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import de.evoal.core.api.provenance.RunRecord;

import de.evoal.pipeline.GeneratorProgram;
import de.evoal.pipeline.MemoryModels;

/**
 * The steps {@code 'memory-model-reader'} and {@code 'tree-measures'} in a running program.
 */
public class MemoryModelSourceTest {
    private static final String MODULE = """
            import "definitions" from 'de.evoal.optimisation.core';
            import "definitions" from 'de.evoal.pipeline.base';
            import "definitions" from 'de.evoal.pipeline.io';
            import "definitions" from 'de.evoal.pipeline.optimisation';
            import "data" from 'de.evoal.pipeline.test.tree-data';

            module test {
                %s

                begin
                    %s
                end
            }
            """;

    @TempDir
    private Path folder;

    private void execute(final String... steps) {
        final String elements = String.join(", ", steps);
        run("", "execute([" + elements + "]);");
    }

    private String failureOf(final String... steps) {
        final RuntimeException e = Assertions.assertThrows(RuntimeException.class, () -> execute(steps));

        return e.getMessage();
    }

    private List<String> lines(final String file) throws IOException {
        return Files.readAllLines(folder.resolve(file));
    }

    /**
     * @param attributes The attributes after the folder and the candidates.
     */
    private String reader(final String candidates, final String attributes, final String writes) {
        return """
                step {
                    component 'memory-model-reader' {
                        folder := "%s/memory-model";
                        candidates := 'model-candidates.%s';
                        %s
                    }
                    writes [%s];
                }""".formatted(folder, candidates, attributes, writes);
    }

    private static void run(final String pipelines, final String statements) {
        final String text = MODULE.formatted(pipelines, statements);
        GeneratorProgram.run(text);
    }

    private String writer(final String reads) {
        return "step { component 'writer' { filename := \"%s/out.csv\"; } reads [%s]; }".formatted(folder, reads);
    }

    @Nested
    @DisplayName("given the memory model of a run")
    class GivenARun {
        private static final String MEASURES = """
                step {
                    component 'tree-measures' { model := data 'f'; size := data 'nodes'; depth := data 'depth'; }
                    reads [data 'f'];
                    writes [data 'nodes', data 'depth'];
                }""";

        private static final String POSITIONS = "iteration := data 'i'; individual := data 'id';";

        @BeforeEach
        public void writeMemoryModel() throws IOException {
            MemoryModels.writeRun(folder.resolve("memory-model"));
        }

        @Test
        public void everyCandidateIsARowOfTheSource() throws IOException {
            // when
            execute(reader("all", POSITIONS, "data 'i', data 'id', data 'f', data 'error'"), MEASURES,
                    writer("data 'i', data 'id', data 'error', data 'nodes', data 'depth'"));

            // then
            Assertions.assertEquals(List.of("0,0,2.5,1,0.0", "0,2,-,-,-", "1,1,0.5,2,1.0", "1,0,2.5,1,0.0"),
                                    lines("out.csv"));
        }

        @Test
        public void onlyTheRequestedMeasureIsCalculated() throws IOException {
            // given
            final String measures = """
                    step {
                        component 'tree-measures' { model := data 'f'; size := data 'nodes'; }
                        reads [data 'f'];
                        writes [data 'nodes'];
                    }""";

            // when
            execute(reader("best-so-far", "", "data 'f'"), measures, writer("data 'nodes'"));

            // then
            Assertions.assertEquals(List.of("1", "2"), lines("out.csv"));
        }

        @Test
        public void theStepEndsThePipelineBehindAnotherStep() throws IOException {
            // given
            Files.writeString(folder.resolve("in.csv"), "10\n11\n12\n");
            final String source = "step { component 'reader' { filename := \"%s/in.csv\"; } writes [data 'r']; }"
                    .formatted(folder);

            // when
            execute(source, reader("best-per-iteration", POSITIONS, "data 'i', data 'id'"),
                    writer("data 'r', data 'i', data 'id'"));

            // then
            Assertions.assertEquals(List.of("10,0,0", "11,1,1"), lines("out.csv"));
        }

        @Test
        public void writeWithAllSamplesWritesEveryCandidate() throws IOException {
            // given
            final String pipeline = "pipeline 'candidates' [ "
                                    + reader("best-of-last-iteration", POSITIONS, "data 'i', data 'id', data 'error'")
                                    + " ]";

            // when
            run(pipeline, "write \"%s/out.csv\" with all samples from executing ['candidates'];".formatted(folder));

            // then
            Assertions.assertEquals(List.of("1,1,0.5"), lines("out.csv"));
        }

        @Test
        public void tooFewCandidatesNameTheFolder() {
            // given
            final String pipeline = "pipeline 'candidates' [ " + reader("best-so-far", "", "data 'error'") + " ]";
            final String write = "write \"%s/out.csv\" with 5 samples from executing ['candidates'];"
                    .formatted(folder);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> run(pipeline, write));

            // then
            final String expected = "the memory model folder '" + folder + "/memory-model' (2 rows) has no more rows";
            Assertions.assertTrue(e.getMessage().contains(expected), e.getMessage());
        }

        @Test
        public void theReadFilesAreInputsOfTheExecution() {
            // when
            execute(reader("all", "", "data 'error'"), writer("data 'error'"));

            // then
            final Map<Path, RunRecord.Role> files = RunRecord.current()
                                                             .files();
            final Path iteration = folder.resolve("memory-model/iteration-1.json")
                                         .toAbsolutePath()
                                         .normalize();
            Assertions.assertEquals(RunRecord.Role.INPUT, files.get(iteration));
        }

        @Test
        public void dataOfTheRunCannotGetANumber() throws IOException {
            // given: the objective of the run has the name of the integer data 'i'
            final Path information = folder.resolve("memory-model/execution-information.json");
            final String objective = Files.readString(information)
                                          .replace("\"name\" : \"error\"", "\"name\" : \"i\"");
            Files.writeString(information, objective);
            final String step = reader("all", "iteration := data 'i';", "data 'i'");

            // when, then
            Assertions.assertEquals("The data 'i' of 'iteration' is also data of the run in the folder '" + folder
                                    + "/memory-model'. Use other data for the number.", failureOf(step));
        }

        @Test
        public void dataThatTheRunDoesNotHaveIsAnError() {
            Assertions.assertEquals("The data do not fit the run in the folder '" + folder + "/memory-model': the "
                                    + "run has no data 'z', its data are [f, error].",
                                    failureOf(reader("all", "", "data 'z'")));
        }

        @Test
        public void aRepetitionAndATargetAreErrors() {
            // given
            final String withRepetition = reader("all", "repetition := data 'r';", "data 'r'");
            final String withTarget = reader("all", "target := data 't';", "data 't'");

            // when, then
            Assertions.assertEquals("The run in the folder '" + folder + "/memory-model' is no part of an "
                                    + "evaluation, so it has no 'repetition'.", failureOf(withRepetition));
            Assertions.assertEquals("The folder '" + folder + "/memory-model' holds no evaluation with target "
                                    + "points, so its runs have no 'target'.", failureOf(withTarget));
        }

        @Test
        public void anAbortedRunStopsThePipelineBeforeTheFileIsWritten() throws IOException {
            // given
            Files.delete(folder.resolve("memory-model/execution-finished.json"));

            // when, then
            final String failure = failureOf(reader("all", "", "data 'error'"), writer("data 'error'"));
            Assertions.assertTrue(failure.contains("was aborted or is still running"), failure);
            Assertions.assertFalse(Files.exists(folder.resolve("out.csv")));
        }
    }

    @Nested
    @DisplayName("given the memory models of an evaluation")
    class GivenAnEvaluation {
        @Test
        public void theRowsHaveTheirRepetition() throws IOException {
            // given
            MemoryModels.writeRepetitions(folder.resolve("memory-model"), 2);

            // when
            execute(reader("best-so-far", "repetition := data 'r'; iteration := data 'i';",
                           "data 'r', data 'i', data 'error'"), writer("data 'r', data 'i', data 'error'"));

            // then
            Assertions.assertEquals(List.of("0,0,2.5", "0,1,0.5", "1,0,2.5", "1,1,0.5"), lines("out.csv"));
        }

        @Test
        public void severalRepetitionsRequireTheRepetition() throws IOException {
            // given
            MemoryModels.writeRepetitions(folder.resolve("memory-model"), 2);

            // when, then
            Assertions.assertEquals("The folder '" + folder + "/memory-model' holds 2 repetitions. Set 'repetition' to "
                                    + "integer data that the step writes, so that their rows can be told apart.",
                                    failureOf(reader("all", "", "data 'error'")));
        }

        @Test
        public void severalTargetsRequireTheTarget() throws IOException {
            // given
            MemoryModels.writeTargets(folder.resolve("memory-model"));

            // when, then
            Assertions.assertEquals("The folder '" + folder + "/memory-model' holds the runs of 2 targets. Set "
                                    + "'target' to integer data that the step writes, so that their rows can be told "
                                    + "apart.",
                                    failureOf(reader("all", "", "data 'error'")));
        }

        @Test
        public void theRowsHaveTheirTarget() throws IOException {
            // given
            MemoryModels.writeTargets(folder.resolve("memory-model"));

            // when
            execute(reader("best-of-last-iteration", "target := data 't'; repetition := data 'r';",
                           "data 'r', data 't'"), writer("data 't', data 'r'"));

            // then
            Assertions.assertEquals(List.of("0,0", "1,0"), lines("out.csv"));
        }
    }

    @Nested
    @DisplayName("given the memory models of two runs whose models refer to data that no step uses")
    class GivenReferencesToData {
        private static final String IMPORTS = """
                import "definitions" from 'de.evoal.optimisation.core';
                import "definitions" from 'de.evoal.pipeline.base';
                import "definitions" from 'de.evoal.pipeline.io';
                import "definitions" from 'de.evoal.pipeline.optimisation';
                import "data" from 'de.evoal.pipeline.test.reference-data';
                %s

                module test {
                    begin
                        execute([%s]);
                    end
                }
                """;

        private static final String OTHER_DATA =
                "import \"data\" from 'de.evoal.pipeline.test.reference-data-of-another-run';";

        private static String measure(final String model) {
            return """
                    step {
                        component 'tree-measures' { model := data '%1$s'; size := data 'size-of-%1$s'; }
                        reads [data '%1$s'];
                        writes [data 'size-of-%1$s'];
                    }""".formatted(model);
        }

        /**
         * @return A step that reads the models of the run in the folder of their name.
         */
        private String readerOf(final String model) {
            return """
                    step {
                        component 'memory-model-reader' {
                            folder := "%s/%s";
                            candidates := 'model-candidates.all';
                        }
                        writes [data '%s'];
                    }""".formatted(folder, model, model);
        }

        private void runWith(final String imports, final String... steps) {
            final String elements = String.join(", ", steps);
            final String text = IMPORTS.formatted(imports, elements);
            GeneratorProgram.run(text);
        }

        @BeforeEach
        public void writeRuns() throws IOException {
            MemoryModels.writeReferences(folder.resolve("g"), "g", "speed");
            MemoryModels.writeReferences(folder.resolve("h"), "h", "speed");
        }

        @Test
        public void twoReadersFindTheDataAmongTheImportedModules() throws IOException {
            // when
            runWith("", readerOf("g"), readerOf("h"), measure("g"), measure("h"),
                    writer("data 'size-of-g', data 'size-of-h'"));

            // then
            Assertions.assertEquals(List.of("1,1", "1,1", "1,1", "1,1"), lines("out.csv"));
        }

        @Test
        public void dataOfNoImportedModuleIsAnError() throws IOException {
            // given
            MemoryModels.writeReferences(folder.resolve("g"), "g", "height");

            // when
            final RuntimeException e = Assertions.assertThrows(RuntimeException.class,
                                                               () -> runWith("", readerOf("g"), measure("g")));

            // then
            final String message = e.getMessage();
            final String reason = "no imported DDL module declares the data 'height' that the model refers to.";
            Assertions.assertTrue(message.contains(reason), message);
        }

        @Test
        public void dataOfTwoImportedModulesIsAnError() {
            // when
            final RuntimeException e = Assertions.assertThrows(RuntimeException.class,
                                                               () -> runWith(OTHER_DATA, readerOf("g"), measure("g")));

            // then
            final String reason = "the model refers to the data 'speed', which several imported DDL modules declare: "
                                  + "[de.evoal.pipeline.test.reference-data, "
                                  + "de.evoal.pipeline.test.reference-data-of-another-run].";
            final String message = e.getMessage();
            Assertions.assertTrue(message.contains(reason), message);
        }
    }

    @Nested
    @DisplayName("given a loop over the repetitions")
    class GivenALoop {
        @Test
        public void everyPassReadsAndWritesFilesOfItsOwn() throws IOException {
            // given
            MemoryModels.writeRepetitions(folder.resolve("memory-model"), 11);

            // when
            run("", """
                    for i in [0 to 10 increment by 5] begin
                        execute([
                            step {
                                component 'memory-model-reader' {
                                    folder := "%1$s/memory-model/repetition-${i:2}";
                                    candidates := 'model-candidates.best-of-last-iteration';
                                    repetition := data 'r';
                                }
                                writes [data 'r', data 'error'];
                            },
                            step {
                                component 'writer' { filename := "%1$s/out-${i:2}.csv"; }
                                reads [data 'r', data 'error'];
                            }
                        ]);
                    end
                    """.formatted(folder));

            // then
            Assertions.assertEquals(List.of("0,0.5"), lines("out-00.csv"));
            Assertions.assertEquals(List.of("5,0.5"), lines("out-05.csv"));
            Assertions.assertEquals(List.of("10,0.5"), lines("out-10.csv"));
        }
    }
}
