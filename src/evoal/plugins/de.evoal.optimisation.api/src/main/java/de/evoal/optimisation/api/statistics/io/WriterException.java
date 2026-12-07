package de.evoal.optimisation.api.statistics.io;

/**
 * Exception for signaling errors while writing.
 */
public class WriterException extends Exception {
    /**
     * @param msg What failed.
     * @param e The cause of the failure.
     */
    public WriterException(final String msg, final Throwable e) {
        super(msg, e);
    }
}
