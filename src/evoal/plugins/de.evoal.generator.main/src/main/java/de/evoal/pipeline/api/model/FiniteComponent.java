package de.evoal.pipeline.api.model;

/**
 * A component that delivers a finite number of rows, e.g. 'reader' with the rows of its file
 *   (DL annotation {@code @Finite} of {@code de.evoal.pipeline.base}). The
 *   {@link de.evoal.pipeline.api.executor.StreamExecutor} ends the stream before the component
 *   when it has no more rows, wherever it is in the pipeline.
 */
public interface FiniteComponent extends PipelineComponent {
    /**
     * @return Whether the component can deliver another row.
     */
    boolean hasMoreRows();

    /**
     * @return What the component delivers, for messages, e.g. {@code the file 'data.csv' (12 rows)}.
     */
    String describe();
}
