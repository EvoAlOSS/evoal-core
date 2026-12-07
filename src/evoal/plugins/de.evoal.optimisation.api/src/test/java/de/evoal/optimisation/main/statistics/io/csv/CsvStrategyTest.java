package de.evoal.optimisation.main.statistics.io.csv;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

import de.evoal.optimisation.api.run.CurrentEvaluation;
import de.evoal.optimisation.api.statistics.io.Writer;
import de.evoal.optimisation.api.statistics.io.WriterHelper;
import de.evoal.optimisation.api.statistics.io.WriterStrategy;
import de.evoal.optimisation.api.statistics.writer.Column;
import de.evoal.optimisation.api.statistics.writer.ColumnType;
import de.evoal.optimisation.api.statistics.writer.WriterContext;
import de.evoal.optimisation.main.search.HeuristicSearchUtils;

/**
 * The CSV strategy ({@link CsvStrategy}): one file per writer name, the header check, the context columns and an
 *   output that failed.
 */
public class CsvStrategyTest {
    private static final List<Column> HEADER = List.of(new Column("generation", ColumnType.INTEGER),
                                                       new Column("x", ColumnType.DOUBLE));

    private static final List<Column> OTHER_HEADER = List.of(new Column("generation", ColumnType.INTEGER));

    private final WriterContext context = new WriterContext();

    @TempDir
    private Path outputFolder;

    private final CsvStrategy strategy = new CsvStrategy();

    private void inject(final Class<?> owner, final String name, final Object value) throws Exception {
        final Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        field.set(strategy, value);
    }

    @BeforeEach
    public void injectDependencies() throws Exception {
        final File folder = outputFolder.toFile();
        final CurrentEvaluation evaluation = CurrentEvaluation.of(folder);
        inject(CsvStrategy.class, "evaluation", evaluation);
        inject(WriterStrategy.class, "context", context);
    }

    private List<String> linesOf(final String fileName) throws IOException {
        final Path file = outputFolder.resolve(fileName);
        return Files.readAllLines(file);
    }

    @Nested
    @DisplayName("given two writers with the same name and the same header")
    class SameNameAndSameHeader {
        @Test
        public void bothWritersAppendToOneCompleteFile() throws Exception {
            // given
            final Writer firstRun = strategy.create("candidates-per-iteration", HEADER);
            final Writer secondRun = strategy.create("candidates-per-iteration", HEADER);

            // when
            firstRun.addRecord(new Object[] {0, 1.5});
            secondRun.addRecord(new Object[] {0, 2.5});
            strategy.closeAll();

            // then
            final List<String> lines = linesOf("candidates-per-iteration.csv");
            final List<String> expected = List.of("generation,x", "0,1.5", "0,2.5");
            Assertions.assertEquals(expected, lines);
        }
    }

    @Nested
    @DisplayName("given an output that already exists with a different header")
    class SameNameAndDifferentHeader {
        @Test
        public void creatingTheSecondWriterFails() throws Exception {
            // given
            strategy.create("candidates-per-iteration", HEADER);

            // when
            final Executable creation = () -> strategy.create("candidates-per-iteration", OTHER_HEADER);

            // then
            Assertions.assertThrows(IllegalStateException.class, creation);
        }
    }

    @Nested
    @DisplayName("given writers with different names")
    class DifferentNames {
        @Test
        public void eachWriterGetsItsOwnFile() throws Exception {
            // given
            final Writer best = strategy.create("best-candidate-per-iteration", HEADER);
            final Writer all = strategy.create("candidates-per-iteration", OTHER_HEADER);

            // when
            best.addRecord(new Object[] {0, 1.5});
            all.addRecord(new Object[] {0});
            strategy.closeAll();

            // then
            final List<String> bestLines = linesOf("best-candidate-per-iteration.csv");
            final List<String> allLines = linesOf("candidates-per-iteration.csv");
            final List<String> expectedBest = List.of("generation,x", "0,1.5");
            final List<String> expectedAll = List.of("generation", "0");
            Assertions.assertEquals(expectedBest, bestLines);
            Assertions.assertEquals(expectedAll, allLines);
        }
    }

    @Nested
    @DisplayName("given a plain search without context columns")
    class PlainSearch {
        @Test
        public void theFileHasNoRunOrTargetColumn() throws Exception {
            // given
            final Writer writer = strategy.create("candidates-per-iteration", HEADER);

            // when
            writer.addRecord(new Object[] {0, 1.5});
            strategy.closeAll();

            // then
            final List<String> lines = linesOf("candidates-per-iteration.csv");
            final String header = lines.get(0);
            Assertions.assertEquals("generation,x", header);
        }
    }

    @Nested
    @DisplayName("given an evaluation with a repetition column in the context")
    class EvaluationRepetition {
        @BeforeEach
        public void addRepetitionColumn() {
            HeuristicSearchUtils.addColumn(context, "repetition", ColumnType.INTEGER, 3);
        }

        @Test
        public void theRepetitionColumnComesFirst() throws Exception {
            // given
            final Writer writer = strategy.create("candidates-per-iteration", HEADER);

            // when
            writer.addRecord(new Object[] {0, 1.5});
            strategy.closeAll();

            // then
            final List<String> lines = linesOf("candidates-per-iteration.csv");
            final List<String> expected = List.of("repetition,generation,x", "3,0,1.5");
            Assertions.assertEquals(expected, lines);
        }
    }

    @Nested
    @DisplayName("given an output whose file failed after the first record")
    class FailedOutput {
        private Writer writer;

        @Test
        public void aLaterRunDoesNotWriteToItsFile() throws Exception {
            // given
            final Writer laterRun = strategy.create("candidates-per-iteration", HEADER);
            final Object[] record = {0, 3.5};

            // when
            WriterHelper.addRecord(laterRun, record);

            // then
            final List<String> lines = linesOf("candidates-per-iteration.csv");
            final List<String> expected = List.of("generation,x", "0,1.5");
            final boolean stopped = laterRun.isStopped();
            Assertions.assertTrue(stopped);
            Assertions.assertEquals(expected, lines);
        }

        @BeforeEach
        public void failTheOutput() throws Exception {
            writer = strategy.create("candidates-per-iteration", HEADER);

            final Object[] firstRecord = {0, 1.5};
            WriterHelper.addRecord(writer, firstRecord);

            // a closed file cannot be written to, like a full disk
            writer.close();

            final Object[] failingRecord = {1, 2.5};
            WriterHelper.addRecord(writer, failingRecord);
        }

        @Test
        public void flushingAtTheEndOfTheRunDoesNotFail() {
            // when
            final Executable flush = () -> WriterHelper.flush(strategy, writer);

            // then
            Assertions.assertDoesNotThrow(flush);
        }

        @Test
        public void theOutputIsStopped() {
            // when
            final boolean stopped = writer.isStopped();

            // then
            Assertions.assertTrue(stopped);
        }
    }
}
