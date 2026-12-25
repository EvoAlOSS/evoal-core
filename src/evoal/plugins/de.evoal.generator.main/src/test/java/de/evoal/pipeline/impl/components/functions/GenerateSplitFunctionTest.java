package de.evoal.pipeline.impl.components.functions;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import de.evoal.pipeline.GeneratorProgram;

/**
 * The split of the rows of {@code write} into several files ({@link GenerateSplitFunction},
 *   {@link GenerateAllSplitFunction}) and the step {@code 'split-writer'} in {@code execute}.
 */
public class GenerateSplitFunctionTest {
    private static final String MODULE = """
            import "definitions" from 'de.evoal.pipeline.base';
            import "definitions" from 'de.evoal.pipeline.io';
            import "definitions" from 'de.evoal.pipeline.misc';
            import "definitions" from 'de.evoal.pipeline.split';
            import "data" from 'de.evoal.pipeline.test.split';

            module test {
                pipeline 'main' [
                    step {
                        component 'reader' { filename := "FOLDER/rows.csv"; }
                        writes [data 'x', data 'trace', data 'label'];
                    }
                ]

                pipeline 'odd' [
                    step {
                        component 'condition-filter' {
                            'maximum-consecutive-rejections' := 3;
                            'condition' := data 'trace' % 2 = 1;
                        }
                        reads [data 'x', data 'trace', data 'label'];
                    }
                ]

                begin
                    STATEMENTS
                end
            }
            """;

    /**
     * The traces of the rows: ten traces of two rows, the traces 0 to 4 with the label 0 and 5 to 9 with the label
     *   1. The value of {@code x} is the position of the row.
     */
    private static final int TRACES = 10;

    @TempDir
    private Path folder;

    /**
     * @return The lines of the files of the folder, by their names.
     */
    private Map<String, List<String>> files() throws IOException {
        final Map<String, List<String>> files = new HashMap<>();
        try(Stream<Path> paths = Files.list(folder)) {
            for(final Path path : paths.toList()) {
                final String name = path.getFileName()
                                        .toString();
                final List<String> lines = Files.readAllLines(path);
                files.put(name, lines);
            }
        }

        files.remove("rows.csv");

        return files;
    }

    private List<String> lines(final String file) throws IOException {
        final Path path = folder.resolve(file);

        return Files.readAllLines(path);
    }

    private void run(final String statements) {
        final String text = MODULE.replace("STATEMENTS", statements)
                                  .replace("FOLDER", folder.toString());
        GeneratorProgram.run(text);
    }

    private static List<String> traceRows() {
        final List<String> rows = new ArrayList<>();
        for(int row = 0; row < 2 * TRACES; ++row) {
            final int trace = row % TRACES;
            final int label = trace < TRACES / 2 ? 0 : 1;
            rows.add(row + ".0," + trace + "," + label);
        }

        return rows;
    }

    private static int traceOf(final String line) {
        final String[] values = line.split(",");

        return Integer.parseInt(values[1]);
    }

    @BeforeEach
    public void writeRows() throws IOException {
        final List<String> rows = traceRows();
        final Path path = folder.resolve("rows.csv");
        Files.write(path, rows);
    }

    @Nested
    @DisplayName("given 'write all samples' with groups and strata")
    public class GivenAllSamples {
        private static final String WRITE = """
                write all samples from executing ['main']
                    split with 'random-split' { groups := data 'trace'; strata := data 'label'; }
                    into "FOLDER/training.csv" with 0.6, "FOLDER/test.csv" with 0.4;
                """;

        @Test
        public void everyRowIsInOneFileInTheOrderOfTheStreamAndNoTraceIsDivided() throws IOException {
            // when
            run(WRITE);

            // then
            final List<String> training = lines("training.csv");
            final List<String> test = lines("test.csv");
            final List<String> all = traceRows();
            final List<String> written = new ArrayList<>(training);
            written.addAll(test);
            Assertions.assertEquals(all.size(), written.size());
            Assertions.assertTrue(written.containsAll(all));

            final List<String> inOrder = all.stream()
                                            .filter(training::contains)
                                            .toList();
            Assertions.assertEquals(inOrder, training);

            final List<Integer> trainingTraces = training.stream()
                                                         .map(GenerateSplitFunctionTest::traceOf)
                                                         .distinct()
                                                         .toList();
            final boolean isDivided = test.stream()
                                          .map(GenerateSplitFunctionTest::traceOf)
                                          .anyMatch(trainingTraces::contains);
            Assertions.assertFalse(isDivided);
        }

        @Test
        public void everyFileHasItsShareOfTheTracesOfEveryLabel() throws IOException {
            // when
            run(WRITE);

            // then: 5 traces per label, 3 of them for the training data
            final List<String> training = lines("training.csv");
            final long[] tracesOfLabels = new long[2];
            training.stream()
                    .map(GenerateSplitFunctionTest::traceOf)
                    .distinct()
                    .forEach(trace -> ++tracesOfLabels[trace < TRACES / 2 ? 0 : 1]);
            Assertions.assertArrayEquals(new long[] {3, 3}, tracesOfLabels);
        }

        @Test
        public void theSameSeedWritesTheSameFiles() throws IOException {
            // given
            run(WRITE);
            final Map<String, List<String>> first = files();

            // when
            run(WRITE);

            // then
            final Map<String, List<String>> again = files();
            Assertions.assertEquals(first, again);
        }

        @Test
        public void aGroupWithTwoStrataStopsTheRunBeforeAFileIsCreated() throws IOException {
            // given: trace 3 has the label 0 in row 4 and the label 1 in row 14
            final List<String> rows = traceRows();
            rows.set(13, "13.0,3,1");
            final Path path = folder.resolve("rows.csv");
            Files.write(path, rows);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> run(WRITE));

            // then
            final String files = "'" + folder.resolve("training.csv") + "' and '" + folder.resolve("test.csv") + "'";
            Assertions.assertEquals("The rows cannot be divided among the files " + files + ": The group '3' of the "
                                    + "data 'trace' has rows of two strata of the data 'label' in 'random-split': "
                                    + "'0' (row 4) and '1' (row 14). All rows of a group need the same stratum.",
                                    e.getMessage());
            Assertions.assertEquals(Map.of(), files());
        }
    }

    @Nested
    @DisplayName("given values that are known only in the run")
    public class GivenValuesOfTheRun {
        @Test
        public void aShareOfALoopVariableOutsideTheRangeStopsTheRunBeforeAFileIsCreated() throws IOException {
            // when
            final RuntimeException e = Assertions.assertThrows(
                    RuntimeException.class,
                    () -> run("for s in [1.5] begin write all samples from executing ['main'] split with "
                              + "'ordered-split' {} into \"FOLDER/a.csv\" with s, \"FOLDER/b.csv\" with 0.5; end"));

            // then
            final Path file = folder.resolve("a.csv");
            Assertions.assertEquals("The share of the file '" + file + "' has to be a number in (0, 1], but it is "
                                    + "'1.5'.", e.getMessage());
            Assertions.assertEquals(Map.of(), files());
        }

        @Test
        public void namesThatDifferOnlyInCaseAreTheSameFile() throws IOException {
            // when
            final RuntimeException e = Assertions.assertThrows(
                    RuntimeException.class,
                    () -> run("for n in [\"A\"] begin write all samples from executing ['main'] split with "
                              + "'ordered-split' {} into \"FOLDER/${n}.csv\" with 0.5, \"FOLDER/a.csv\" with 0.5; "
                              + "end"));

            // then
            final String file = folder.resolve("a.csv")
                                      .toString();
            Assertions.assertEquals("The targets 1 and 2 of 'split-writer' are both the file '" + file + "' (\""
                                    + folder + "/${n}.csv\" and \"" + file + "\"). Every target needs a file of "
                                    + "its own.", e.getMessage());
            Assertions.assertEquals(Map.of(), files());
        }

        @Test
        public void sharesOfALoopVariableThatDoNotAddUpToOneStopTheRunBeforeAFileIsCreated() throws IOException {
            // when
            final RuntimeException e = Assertions.assertThrows(
                    RuntimeException.class,
                    () -> run("for s in [0.5] begin write all samples from executing ['main'] split with "
                              + "'ordered-split' {} into \"FOLDER/a.csv\" with s, \"FOLDER/b.csv\" with 0.4; end"));

            // then
            final Path first = folder.resolve("a.csv");
            final Path second = folder.resolve("b.csv");
            Assertions.assertEquals("The shares of the files '" + first + "' (0.5) and '" + second + "' (0.4) add up "
                                    + "to 0.9, but they have to add up to 1.", e.getMessage());
            Assertions.assertEquals(Map.of(), files());
        }

        @Test
        public void twoNamesOfTheSameFileStopTheRunBeforeAFileIsCreated() throws IOException {
            // when
            final RuntimeException e = Assertions.assertThrows(
                    RuntimeException.class,
                    () -> run("for n in [1] begin write all samples from executing ['main'] split with "
                              + "'ordered-split' {} into \"FOLDER/${n}.csv\" with 0.5, \"FOLDER/1.csv\" with 0.5; "
                              + "end"));

            // then
            final String file = folder.resolve("1.csv")
                                      .toString();
            Assertions.assertEquals("The targets 1 and 2 of 'split-writer' are both the file '" + file + "' (\""
                                    + folder + "/${n}.csv\" and \"" + file + "\"). Every target needs a file of "
                                    + "its own.", e.getMessage());
            Assertions.assertEquals(Map.of(), files());
        }
    }

    @Nested
    @DisplayName("given 'write n samples'")
    public class GivenNSamples {
        @Test
        public void nRowsAfterTheFilterAreDividedAmongTheFiles() throws IOException {
            // when
            run("write 6 samples from executing ['main', 'odd'] split with 'ordered-split' {} "
                + "into \"FOLDER/first.csv\" with 0.5, \"FOLDER/second.csv\" with 0.5;");

            // then: the rows of the odd traces 1, 3, 5, 7, 9, then 1 again
            final List<String> rows = traceRows();
            final List<String> odd = IntStream.of(1, 3, 5, 7, 9, 11)
                                              .mapToObj(rows::get)
                                              .toList();
            final List<String> first = lines("first.csv");
            final List<String> second = lines("second.csv");
            Assertions.assertEquals(odd.subList(0, 3), first);
            Assertions.assertEquals(odd.subList(3, 6), second);
        }

        @Test
        public void aLoopWritesOtherFilesInEveryPass() throws IOException {
            // when
            run("for n in [2, 4] begin write n samples from executing ['main'] split with 'random-split' {} "
                + "into \"FOLDER/a-${n}.csv\" with 0.5, \"FOLDER/b-${n}.csv\" with 0.5; end");

            // then
            final List<Integer> sizes = new ArrayList<>();
            for(final String file : List.of("a-2.csv", "b-2.csv", "a-4.csv", "b-4.csv")) {
                final List<String> lines = lines(file);
                sizes.add(lines.size());
            }

            Assertions.assertEquals(List.of(1, 1, 2, 2), sizes);
        }
    }

    @Nested
    @DisplayName("given a step 'split-writer' in 'execute'")
    public class GivenAStep {
        @Test
        public void itWritesTheRowsOfTheStreamIntoItsTargets() throws IOException {
            // when
            run("""
                    execute([
                        pipeline 'main',
                        step {
                            component 'split-writer' {
                                targets := [
                                    'split-target' { filename := "FOLDER/first.csv"; share := 0.25; },
                                    'split-target' { filename := "FOLDER/second.csv"; share := 0.75; }
                                ];
                                scheme := 'ordered-split' { groups := data 'trace'; };
                            }
                            reads [data 'x', data 'trace'];
                        }
                    ]);
                    """);

            // then: the traces 0 to 9 in the order of their first row, the first 3 (2.5 rounded up) to the first file
            final List<String> first = lines("first.csv");
            final List<String> second = lines("second.csv");
            Assertions.assertEquals(List.of("0.0,0", "1.0,1", "2.0,2", "10.0,0", "11.0,1", "12.0,2"), first);
            Assertions.assertEquals(14, second.size());
        }
    }

    @Nested
    @DisplayName("given 'kennard-stone-split'")
    public class GivenKennardStone {
        private static final String SCHEME = "'kennard-stone-split' { features := [data 'x']; "
                                             + "distance := 'euclidean-distance' {}; }";

        /**
         * @return The values of {@code x} of the lines.
         */
        private static List<Double> xOf(final List<String> lines) {
            return lines.stream()
                        .map(line -> line.split(",")[0])
                        .map(Double::valueOf)
                        .toList();
        }

        @Test
        public void allSamplesGiveTheFirstFileTheRowsThatCoverTheRangeOfX() throws IOException {
            // when: the order 0, 19, 9, 14, 4, 2, 6, 11, 16, 1, 3, 5, 7, 8 of the first 14 rows
            run("write all samples from executing ['main'] split with " + SCHEME
                + " into \"FOLDER/training.csv\" with 0.7, \"FOLDER/test.csv\" with 0.3;");

            // then
            final List<String> training = lines("training.csv");
            final List<String> test = lines("test.csv");
            Assertions.assertEquals(List.of(0.0, 1.0, 2.0, 3.0, 4.0, 5.0, 6.0, 7.0, 8.0, 9.0, 11.0, 14.0, 16.0, 19.0),
                                    xOf(training));
            Assertions.assertEquals(List.of(10.0, 12.0, 13.0, 15.0, 17.0, 18.0), xOf(test));
        }

        @Test
        public void nSamplesChooseAmongTheFirstNRows() throws IOException {
            // when
            run("write 10 samples from executing ['main'] split with " + SCHEME
                + " into \"FOLDER/first.csv\" with 0.5, \"FOLDER/second.csv\" with 0.5;");

            // then
            Assertions.assertEquals(List.of(0.0, 2.0, 4.0, 6.0, 9.0), xOf(lines("first.csv")));
            Assertions.assertEquals(List.of(1.0, 3.0, 5.0, 7.0, 8.0), xOf(lines("second.csv")));
        }

        @Test
        public void everyPassOfALoopWritesTheSameParts() throws IOException {
            // when
            run("for n in [1, 2] begin write all samples from executing ['main'] split with " + SCHEME
                + " into \"FOLDER/a-${n}.csv\" with 0.7, \"FOLDER/b-${n}.csv\" with 0.3; end");

            // then
            Assertions.assertEquals(lines("a-1.csv"), lines("a-2.csv"));
            Assertions.assertEquals(lines("b-1.csv"), lines("b-2.csv"));
        }

        @Test
        public void aStepSplitWriterUsesTheScheme() throws IOException {
            // when
            run("""
                    execute([
                        pipeline 'main',
                        step {
                            component 'split-writer' {
                                targets := [
                                    'split-target' { filename := "FOLDER/first.csv"; share := 0.25; },
                                    'split-target' { filename := "FOLDER/second.csv"; share := 0.75; }
                                ];
                                scheme := 'kennard-stone-split' {
                                    features := [data 'x'];
                                    distance := 'standardised-euclidean-distance' {};
                                };
                            }
                            reads [data 'x', data 'trace'];
                        }
                    ]);
                    """);

            // then: the order 0, 19, 9, 14, 4 of the first 5 rows
            Assertions.assertEquals(List.of(0.0, 4.0, 9.0, 14.0, 19.0), xOf(lines("first.csv")));
            Assertions.assertEquals(15, lines("second.csv").size());
        }
    }
}
