package de.evoal.optimisation.api.statistics.writer;

/**
 * A model-to-text transformation ({@link ModelToText}) cannot turn a model into a text, e.g.
 *   because its template fails on the model.
 */
public class ModelToTextException extends Exception {
    /**
     * @param message What failed.
     */
    public ModelToTextException(final String message) {
        super(message);
    }

    /**
     * @param message What failed.
     * @param cause The cause of the failure.
     */
    public ModelToTextException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
