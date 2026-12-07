package de.evoal.optimisation.api.statistics.io;

/**
 * A named output of statistics writers, e.g. a CSV file. Writers with the same name share one
 *   output ({@link WriterStrategy}).
 * <p>
 * An output that failed is stopped ({@link #stop()}): the writers write no further records to
 *   it, also not in later runs of the evaluation, so that it has no gap. {@link WriterHelper}
 *   writes the records and stops the output on a failure.
 */
public interface Writer {
    /**
     * Writes a record.
     *
     * @param data An array containing all the data of the record (in the order specified).
     * @throws WriterException Will be thrown if there is some problem while writing.
     */
    void addRecord(final Object[] data) throws WriterException;

    /**
     * Closes the writer.
     */
    void close();

    /**
     * Flushes the contents to the disk. Does nothing if the output is stopped.
     *
     * @throws WriterException if the contents cannot be written.
     */
    void flush() throws WriterException;

    /**
     * @return The name of the output, e.g. {@code candidates-per-iteration}.
     */
    String getName();

    /**
     * @return Whether writing to the output stopped after a failure.
     */
    boolean isStopped();

    /**
     * Stops writing to the output after a failure.
     */
    void stop();
}
