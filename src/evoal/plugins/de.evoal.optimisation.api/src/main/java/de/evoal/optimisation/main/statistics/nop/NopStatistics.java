package de.evoal.optimisation.main.statistics.nop;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;

import de.evoal.models.v202704.optimisation.memory.Iteration;

import de.evoal.optimisation.api.statistics.writer.StatisticsWriter;

/**
 * A statistics writer that writes nothing (DL type {@code 'none'}).
 */
@Named("de.evoal.optimisation.core.none")
@Dependent
public class NopStatistics implements StatisticsWriter {
    @Override
    public void add(final Iteration evolutionResult) {
    }

    @Override
    public StatisticsWriter init(final EObject configuration) {
        return this;
    }

    @Override
    public void write() {
    }
}
