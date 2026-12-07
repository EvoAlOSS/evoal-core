package de.evoal.languages.model.interpreter;

/**
 * Thrown when an operand of {@code AND}, {@code OR}, {@code XOR} or {@code NOT} is not a
 *   boolean. A separate type lets callers tell a type error in an expression apart from other
 *   invalid arguments.
 */
public final class NonBooleanOperandException extends IllegalArgumentException {
    /**
     * @param message The message that names the operator and the operand.
     */
    public NonBooleanOperandException(final String message) {
        super(message);
    }
}
