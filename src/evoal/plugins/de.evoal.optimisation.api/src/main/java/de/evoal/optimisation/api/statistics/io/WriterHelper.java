package de.evoal.optimisation.api.statistics.io;

import java.util.Collections;
import java.util.List;

import lombok.extern.slf4j.Slf4j;

/**
 * Writes the records of the statistics writers to their outputs. A failure does not end the
 *   run: it is logged once as an error with the exception and the name of the output, and the
 *   output is stopped ({@link Writer#stop()}). The writers then write no further records to
 *   it, also not in later runs of the evaluation, so that the output has no gap.
 */
@Slf4j
public final class WriterHelper {
    private WriterHelper() {
    }

    /**
     * Writes a record to the output and flushes it, see {@link #addRecords(Writer, List)}.
     *
     * @param writer The output.
     * @param record The record.
     */
    public static void addRecord(final Writer writer, final Object[] record) {
        final List<Object[]> records = Collections.singletonList(record);

        addRecords(writer, records);
    }

    /**
     * Writes the records to the output and flushes it. Does nothing if the output is stopped.
     *   A failure stops the output.
     *
     * @param writer The output.
     * @param records The records, in the order they are written.
     */
    public static void addRecords(final Writer writer, final List<Object[]> records) {
        if(writer.isStopped()) {
            return;
        }

        try {
            for(final Object[] record : records) {
                writer.addRecord(record);
            }

            writer.flush();
        } catch(final WriterException e) {
            stop(writer, e);
        }
    }

    /**
     * Flushes the output at the end of a run. Does nothing if the output is stopped. A failure
     *   stops the output.
     *
     * @param strategy The strategy that owns the output.
     * @param writer The output.
     */
    public static void flush(final WriterStrategy strategy, final Writer writer) {
        if(writer.isStopped()) {
            return;
        }

        try {
            strategy.flush(writer);
        } catch(final WriterException e) {
            stop(writer, e);
        }
    }

    /**
     * Logs the failure and stops the output.
     */
    private static void stop(final Writer writer, final WriterException failure) {
        writer.stop();

        final String name = writer.getName();
        log.error("Failed to write the statistics output '{}', no further records are written to it.", name, failure);
    }
}
