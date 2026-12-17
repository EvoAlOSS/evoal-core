package de.evoal.core.api.languages;

import java.util.concurrent.atomic.AtomicBoolean;

import de.evoal.core.api.validation.model.Diagnostics;

/**
 * The errors that a validation of loaded models reports, e.g. through the checkers of the annotations. Only
 *   the diagnostics of the thread that runs the validation count, while it runs, so that a diagnostic of
 *   another thread, e.g. of a check during an evaluation, does not end a load or a lookup.
 */
final class ObservedErrors {
    /**
     * Whether the validation that runs on the thread reported an error, {@code null} if no validation runs.
     */
    private final ThreadLocal<AtomicBoolean> running = new ThreadLocal<>();

    /**
     * Notes the diagnostic if it is an error and a validation runs on this thread.
     *
     * @param diagnostics A diagnostic of a check.
     * @return Whether the diagnostic was noted as an error of the validation.
     */
    boolean note(final Diagnostics diagnostics) {
        final AtomicBoolean hasErrors = running.get();
        final boolean isError = Diagnostics.Level.Error.equals(diagnostics.level());
        if(hasErrors == null || !isError) {
            return false;
        }

        hasErrors.set(true);

        return true;
    }

    /**
     * Runs the validation on this thread and notes its errors. A validation that it runs in turn notes its
     *   own errors.
     *
     * @param validation The validation, e.g. of the {@code MetaValidationComponent}.
     * @return Whether the validation reported an error.
     */
    boolean reportedBy(final Runnable validation) {
        final AtomicBoolean outer = running.get();
        final AtomicBoolean hasErrors = new AtomicBoolean();
        running.set(hasErrors);
        try {
            validation.run();
        } finally {
            if(outer == null) {
                running.remove();
            } else {
                running.set(outer);
            }
        }

        return hasErrors.get();
    }
}
