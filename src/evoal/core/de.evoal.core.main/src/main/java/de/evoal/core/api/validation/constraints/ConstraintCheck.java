package de.evoal.core.api.validation.constraints;

import lombok.NonNull;

/**
 * The result of checking a value against a DL constraint annotation, by a
 *   {@link ConfigurationChecker} or a {@link RuntimeChecker}.
 */
public sealed interface ConstraintCheck {
    /**
     * @return The result for a value that cannot be checked before the run.
     */
    static ConstraintCheck notCheckable(final String reason) {
        return new NotCheckable(reason);
    }

    /**
     * @return The result for a value that satisfies the constraint.
     */
    static ConstraintCheck satisfied() {
        return new Satisfied();
    }

    /**
     * @return The result for a value that violates the constraint.
     */
    static ConstraintCheck violated(final String message) {
        return new Violated(message);
    }

    /**
     * The value satisfies the constraint.
     */
    record Satisfied() implements ConstraintCheck {}

    /**
     * The value violates the constraint.
     *
     * @param message Describes the violation, e.g. "is 1.3, but must be <= 1.0".
     */
    record Violated(@NonNull String message) implements ConstraintCheck {}

    /**
     * The value cannot be checked before the run, e.g. a data reference or an expression
     *   that is evaluated per sample. Only a {@link ConfigurationChecker} gives this result.
     *
     * @param reason Why the value cannot be checked.
     */
    record NotCheckable(@NonNull String reason) implements ConstraintCheck {}
}
