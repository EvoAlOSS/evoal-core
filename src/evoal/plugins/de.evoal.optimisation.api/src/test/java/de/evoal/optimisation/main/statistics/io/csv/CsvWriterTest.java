package de.evoal.optimisation.main.statistics.io.csv;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import de.evoal.optimisation.api.statistics.io.WriterException;
import de.evoal.optimisation.api.statistics.writer.Column;
import de.evoal.optimisation.api.statistics.writer.ColumnType;
import de.evoal.optimisation.api.statistics.writer.WriterContext;

/**
 * The CSV file of an output ({@link CsvWriter}): the header and the records with the columns of
 *   the {@link WriterContext} first, the stop state and the failures of the file.
 */
public class CsvWriterTest {
    private static final Column GENERATION = new Column("generation", ColumnType.INTEGER);

    private static final List<Column> HEADER = List.of(GENERATION, new Column("x", ColumnType.DOUBLE));

    private static final Column REPETITION = new Column("repetition", ColumnType.INTEGER);

    private final WriterContext context = new WriterContext();

    @TempDir
    private Path outputFolder;

    private File file() {
        final Path file = outputFolder.resolve("output.csv");

        return file.toFile();
    }

    private List<String> lines() throws IOException {
        final Path file = outputFolder.resolve("output.csv");

        return Files.readAllLines(file);
    }

    @Nested
    @DisplayName("given a writer without columns of the evaluation")
    class WithoutContext {
        private CsvWriter writer;

        @Test
        public void aStoppedWriterDoesNotFlush() throws Exception {
            // given
            final Object[] record = {0, 1.5};
            writer.addRecord(record);

            // when
            writer.stop();
            writer.flush();

            // then
            final boolean stopped = writer.isStopped();
            final List<String> lines = lines();
            final List<String> expected = List.of();
            Assertions.assertTrue(stopped);
            Assertions.assertEquals(expected, lines);
        }

        @Test
        public void aWriterIsNotStoppedAtFirst() {
            // when
            final boolean stopped = writer.isStopped();

            // then
            Assertions.assertFalse(stopped);
        }

        @Test
        public void flushingWritesTheHeaderAndTheRecords() throws Exception {
            // given
            final Object[] first = {0, 1.5};
            final Object[] second = {1, 0.25};

            // when
            writer.addRecord(first);
            writer.addRecord(second);
            writer.flush();

            // then
            final List<String> lines = lines();
            final List<String> expected = List.of("generation,x", "0,1.5", "1,0.25");
            Assertions.assertEquals(expected, lines);
        }

        @BeforeEach
        public void setUp() throws WriterException {
            final File file = file();
            writer = new CsvWriter("output", file, context, HEADER);
        }

        @Test
        public void theWriterHasTheNameOfItsOutput() {
            // when
            final String name = writer.getName();

            // then
            Assertions.assertEquals("output", name);
        }

        @Test
        public void writingAfterClosingFailsWithTheFile() {
            // given
            final Object[] record = {0, 1.5};
            writer.close();

            // when
            final WriterException e = Assertions.assertThrows(WriterException.class, () -> writer.addRecord(record));

            // then
            final String message = e.getMessage();
            final boolean namesTheFile = message.contains("output.csv");
            Assertions.assertTrue(namesTheFile, message);
        }
    }

    @Nested
    @DisplayName("given a writer with the column 'repetition' of the evaluation")
    class WithContext {
        private CsvWriter writer;

        @BeforeEach
        public void setUp() throws WriterException {
            context.addColumn(REPETITION);

            final File file = file();
            writer = new CsvWriter("output", file, context, HEADER);
        }

        @Test
        public void theColumnsOfTheEvaluationComeFirst() throws Exception {
            // given
            final Object[] first = {0, 1.5};
            final Object[] second = {0, 2.5};

            // when
            context.bindColumn(REPETITION, 0);
            writer.addRecord(first);
            context.bindColumn(REPETITION, 1);
            writer.addRecord(second);
            writer.close();

            // then
            final List<String> lines = lines();
            final List<String> expected = List.of("repetition,generation,x", "0,0,1.5", "1,0,2.5");
            Assertions.assertEquals(expected, lines);
        }
    }

    @Nested
    @DisplayName("given a file in a folder that does not exist")
    class MissingFolder {
        @Test
        public void creatingTheWriterFailsWithTheFile() {
            // given
            final Path missing = outputFolder.resolve("missing");
            final Path path = missing.resolve("output.csv");
            final File file = path.toFile();

            // when
            final WriterException e = Assertions.assertThrows(WriterException.class,
                    () -> new CsvWriter("output", file, context, HEADER));

            // then
            final String message = e.getMessage();
            final boolean namesTheFile = message.contains("output.csv");
            Assertions.assertTrue(namesTheFile, message);
        }
    }
}
