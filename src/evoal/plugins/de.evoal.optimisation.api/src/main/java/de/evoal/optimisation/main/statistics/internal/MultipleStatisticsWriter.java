package de.evoal.optimisation.main.statistics.internal;

import java.util.Arrays;

import org.eclipse.emf.ecore.EObject;

import de.evoal.models.v202704.optimisation.memory.Iteration;

import de.evoal.optimisation.api.statistics.writer.StatisticsWriter;

/**
 * A statistics writer that dispatches its calls to a list of children.
 */
public class MultipleStatisticsWriter implements StatisticsWriter {
    /**
     * The children that receive the calls, in this order.
     */
    private final StatisticsWriter[] writers;

    /**
     * @param writers The children that receive the calls, in this order.
     */
    public MultipleStatisticsWriter(final StatisticsWriter... writers) {
        this.writers = writers;
    }

    @Override
    public void add(final Iteration result) {
        Arrays.stream(writers)
              .forEach(writer -> writer.add(result));
    }

    @Override
    public StatisticsWriter init(final EObject configuration) {
        return this;
    }

    @Override
    public boolean readsSteps() {
        return Arrays.stream(writers)
                     .anyMatch(StatisticsWriter::readsSteps);
    }

    @Override
    public void start() {
        Arrays.stream(writers)
              .forEach(StatisticsWriter::start);
    }

    @Override
    public void write() {
        Arrays.stream(writers)
              .forEach(StatisticsWriter::write);
    }
}
