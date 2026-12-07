package de.evoal.optimisation.main.statistics.io.csv;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;

import lombok.extern.slf4j.Slf4j;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

import de.evoal.optimisation.api.statistics.io.Writer;
import de.evoal.optimisation.api.statistics.io.WriterException;
import de.evoal.optimisation.api.statistics.writer.Column;
import de.evoal.optimisation.api.statistics.writer.WriterContext;

/**
 * Writes the records of an output into a CSV file: first the columns of the
 *   {@link WriterContext}, then the columns of the output. The {@link CsvStrategy} shares the
 *   writer between the runs of an evaluation, so the state whether the output is stopped
 *   holds for all of them.
 */
@Slf4j
public class CsvWriter implements Writer {
    /**
     * The extra columns of the evaluation, e.g. {@code repetition}.
     */
    private final WriterContext context;

    /**
     * Formats the records.
     */
    private final CSVPrinter csvPrinter;

    /**
     * The file the records are written to.
     */
    private final FileWriter csvWriter;

    /**
     * The file, for the messages.
     */
    private final File file;

    /**
     * The name of the output.
     */
    private final String name;

    /**
     * Whether writing stopped after a failure.
     */
    private boolean stopped;

    /**
     * Creates the file and writes its header.
     *
     * @param name The name of the output.
     * @param file The CSV file.
     * @param context The extra columns of the evaluation.
     * @param header The columns of the output.
     * @throws WriterException if the file cannot be created.
     */
    public CsvWriter(final String name, final File file, final WriterContext context, final List<Column> header)
            throws WriterException {
        final String[] fileHeader = new String[context.size() + header.size()];

        int i = 0;
        for(final Column column : context.getColumns()) {
            fileHeader[i++] = column.getName();
        }

        for(final Column column : header) {
            fileHeader[i++] = column.getName();
        }

        try {
            final CSVFormat format = CSVFormat.DEFAULT.withHeader(fileHeader);

            this.csvWriter = new FileWriter(file);
            this.csvPrinter = new CSVPrinter(csvWriter, format);
        } catch(final IOException e) {
            throw new WriterException("Cannot create the CSV file '" + file + "'.", e);
        }

        this.context = context;
        this.file = file;
        this.name = name;
    }

    @Override
    public void addRecord(final Object[] data) throws WriterException {
        try {
            for(final Column column : context.getColumns()) {
                final Object value = context.get(column);

                csvPrinter.print(value);
            }

            for(final Object value : data) {
                csvPrinter.print(value);
            }

            csvPrinter.println();
        } catch(final IOException e) {
            throw new WriterException("Cannot write to the CSV file '" + file + "'.", e);
        }
    }

    @Override
    public void close() {
        try {
            csvPrinter.close();
            csvWriter.close();
        } catch(final IOException e) {
            if(stopped) {
                // the failure that stopped the output is already logged
                log.debug("Failed to close the stopped CSV file '{}'.", file, e);
            } else {
                log.error("Failed to close the CSV file '{}'.", file, e);
            }
        }
    }

    @Override
    public void flush() throws WriterException {
        if(stopped) {
            return;
        }

        try {
            csvPrinter.flush();
            csvWriter.flush();
        } catch(final IOException e) {
            throw new WriterException("Cannot flush the CSV file '" + file + "'.", e);
        }
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public boolean isStopped() {
        return stopped;
    }

    @Override
    public void stop() {
        stopped = true;
    }
}
