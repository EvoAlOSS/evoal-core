package de.evoal.pipeline.impl.components.functions;

import java.util.function.Supplier;

import de.evoal.pipeline.api.model.PipelineComposite;

/**
 * Runs a pipeline and closes it afterwards, also when the run fails, so that its files are closed.
 */
final class PipelineRuns {
    private PipelineRuns() {
    }

    /**
     * Runs the pipeline and closes it. If the run fails, also with a checked exception that a step throws through
     *   {@code @SneakyThrows}, an exception of the close is added to the failure as suppressed, so that the failure is
     *   the one reported.
     *
     * @param pipeline The pipeline to close.
     * @param run Runs the pipeline.
     * @return The result of the run.
     */
    static <T> T runAndClose(final PipelineComposite pipeline, final Supplier<T> run) {
        final T result;
        try {
            result = run.get();
        } catch(final Throwable failure) {
            try {
                pipeline.close();
            } catch(final RuntimeException e) {
                failure.addSuppressed(e);
            }

            throw failure;
        }

        pipeline.close();

        return result;
    }
}
