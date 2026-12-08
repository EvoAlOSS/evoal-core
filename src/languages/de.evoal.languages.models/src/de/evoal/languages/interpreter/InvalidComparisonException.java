package de.evoal.languages.interpreter;

/**
 * Thrown when two values of an expression cannot be compared, e.g. the literals of two enums. A
 *   separate type lets callers tell a type error in an expression apart from other invalid
 *   arguments.
 */
public final class InvalidComparisonException extends IllegalArgumentException {
    /**
     * @param message The message that names both values.
     */
    public InvalidComparisonException(final String message) {
        super(message);
    }
}
