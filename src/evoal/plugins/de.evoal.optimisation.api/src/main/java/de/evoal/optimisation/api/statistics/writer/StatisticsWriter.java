package de.evoal.optimisation.api.statistics.writer;

import org.eclipse.emf.ecore.EObject;

import de.evoal.models.core.cdi.EvoalComponent;
import de.evoal.models.v202704.optimisation.memory.Iteration;

/**
 * Evaluation-specific data writer for evaluation results. The information
 * may be individual-, generation-, or run-specific and may be specific to
 * a certain technique under investigation. What all writer have in common
 * is the table-like structure of data (think of a CSV file).
 *
 * The framework will call {@link #init(EObject)} once before the optimisation
 * algorithm starts. When the run starts, it calls {@link #start()} once. While the
 * algorithm runs, it will call {@link #add(Iteration)} for each generation step. When
 * the algorithm terminates, the framework calls {@link #write()} once to force data
 * serialization. The run connects the writers through a {@link StatisticsWriterListener}.
 */
public interface StatisticsWriter extends EvoalComponent<StatisticsWriter> {
    /**
     * Adds an optimisation result to the statistics.
     */
    void add(final Iteration result);

    /**
     * @return Whether the writer reads the steps of an iteration ({@link Iteration#getSteps()}).
     *   Without such a writer, the iterations have no steps. {@code false} by default.
     */
    default boolean readsSteps() {
        return false;
    }

    /**
     * Starts the statistics of the run. The metric definitions of the run are complete.
     *   Does nothing by default.
     */
    default void start() {
    }

    /**
     * Write the statistics since the run is completed.
     */
    void write();
}
