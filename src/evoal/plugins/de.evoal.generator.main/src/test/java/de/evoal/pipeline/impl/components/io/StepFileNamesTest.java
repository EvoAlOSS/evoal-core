package de.evoal.pipeline.impl.components.io;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.pipeline.GeneratorProgram;

/**
 * Variables in the file names of {@code write} and of the steps. The step
 *   {@code 'memory-model-reader'} has its own test.
 */
public class StepFileNamesTest {
    private static final String MODULE = """
            import "definitions" from 'de.evoal.pipeline.base';
            import "definitions" from 'de.evoal.pipeline.io';
            import "definitions" from 'de.evoal.pipeline.misc';
            import "definitions" from 'de.evoal.pipeline.statistics';
            import "data" from 'de.evoal.pipeline.test.data';

            module test {
                pipeline 'read' [
                    step { component 'reader' { filename := "FOLDER/in-${n:2}.csv"; } writes [data 'x']; }
                ]

                pipeline 'copy' [
                    pipeline 'read'
                    step { component 'writer' { filename := "FOLDER/copy-${n}.csv"; } reads [data 'x']; }
                ]

                begin
                    STATEMENTS
                end
            }
            """;

    @TempDir
    private Path folder;

    private RuntimeException failureOf(final String statements) {
        return Assertions.assertThrows(RuntimeException.class, () -> run(statements));
    }

    private List<String> lines(final String file) throws IOException {
        return Files.readAllLines(folder.resolve(file));
    }

    private void run(final String statements) {
        final String text = MODULE.replace("STATEMENTS", statements)
                                  .replace("FOLDER", folder.toString());
        GeneratorProgram.run(text);
    }

    private void write(final String file, final String content) throws IOException {
        Files.writeString(folder.resolve(file), content);
    }

    @Nested
    @DisplayName("given a loop")
    class GivenALoop {
        @Test
        public void aNamedPipelineReadsAndWritesOtherFilesInEveryPass() throws IOException {
            // given
            write("in-07.csv", "1.0\n2.0\n");
            write("in-12.csv", "3.0\n");

            // when
            run("for n in [7, 12] begin execute('copy'); end");

            // then
            Assertions.assertEquals(List.of("1.0", "2.0"), lines("copy-7.csv"));
            Assertions.assertEquals(List.of("3.0"), lines("copy-12.csv"));
        }

        @Test
        public void theCsvWriterWritesAnotherFileInEveryPass() throws IOException {
            // given
            write("pairs.csv", "1.0,2.0\n2.0,4.5\n3.0,5.5\n4.0,8.5\n5.0,9.0\n");

            // when
            run("""
                    for n in [1, 2] begin
                        execute([
                            step {
                                component 'reader' { filename := "FOLDER/pairs.csv"; }
                                writes [data 'x', data 'y'];
                            },
                            step {
                                component 'correlation-estimation' { result := "pairs"; }
                                reads [data 'x', data 'y'];
                            },
                            step {
                                component 'csv-writer' { name := "pairs"; filename := "FOLDER/pairs-${n:2}-${n}.csv"; }
                            }
                        ]);
                    end
                    """);

            // then
            final List<String> first = lines("pairs-01-1.csv");
            Assertions.assertEquals(2, first.size());
            Assertions.assertEquals(first, lines("pairs-02-2.csv"));
        }

        @Test
        public void theSinksWriteOtherFilesInEveryPass() throws IOException {
            // given
            write("in-01.csv", "1.0\n");
            write("in-02.csv", "2.0\n");
            write("page.ftl", "page");

            // when
            run("""
                    for n in [1, 2] begin
                        execute([
                            pipeline 'read',
                            step {
                                component 'template' {
                                    template := "FOLDER/page.ftl"; filename := "FOLDER/page-${n:3}.txt"; values := [];
                                }
                            }
                        ]);
                    end
                    """);

            // then
            Assertions.assertEquals(List.of("page"), lines("page-001.txt"));
            Assertions.assertEquals(List.of("page"), lines("page-002.txt"));
        }

        @Test
        public void writeReplacesTheVariablesOnce() throws IOException {
            // given
            write("in-01.csv", "1.0\n2.0\n");

            // when
            run("""
                    for n in [1] begin
                        for text in ["${n}"] begin
                            write "FOLDER/${text}-${n:2}.csv" with all samples from executing ['read'];
                            write "FOLDER/some-${text}-${n:2}.csv" with 1 samples from executing ['read'];
                        end
                    end
                    """);

            // then
            Assertions.assertEquals(List.of("1.0", "2.0"), lines("${n}-01.csv"));
            Assertions.assertEquals(List.of("1.0"), lines("some-${n}-01.csv"));
        }
    }

    @Nested
    @DisplayName("given an unknown variable")
    class GivenAnUnknownVariable {
        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                "component 'reader' { filename := \"${m}.csv\"; } writes [data 'x'];",
                "component 'writer' { filename := \"${m}.csv\"; } reads [data 'x'];",
                "component 'csv-writer' { name := \"v\"; filename := \"${m}.csv\"; }",
                "component 'template' { template := \"t\"; filename := \"${m}.csv\"; values := []; }"})
        public void theStepStopsTheRun(final String step) {
            // when
            final RuntimeException e = failureOf("execute([step { " + step + " }]);");

            // then
            Assertions.assertTrue(e.getMessage().contains("'${m}.csv' uses the variable 'm', which has no value here"),
                                  e.getMessage());
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"1", "all"})
        public void writeStopsTheRunBeforeItCreatesTheFile(final String count) throws IOException {
            // given
            final String write = "write \"FOLDER/${m}.csv\" with " + count + " samples from executing ['read'];";

            // when
            final RuntimeException e = failureOf(write);

            // then
            Assertions.assertTrue(e.getMessage().contains("uses the variable 'm', which has no value here"),
                                  e.getMessage());
            try(final Stream<Path> files = Files.list(folder)) {
                Assertions.assertEquals(0, files.count());
            }
        }
    }
}
