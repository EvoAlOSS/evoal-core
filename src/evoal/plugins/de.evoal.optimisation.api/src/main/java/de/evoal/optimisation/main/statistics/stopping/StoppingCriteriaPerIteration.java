package de.evoal.optimisation.main.statistics.stopping;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.optimisation.execution.TerminationCriterion;
import de.evoal.models.v202704.optimisation.memory.Iteration;

import de.evoal.optimisation.api.evaluation.BudgetDeclaring;
import de.evoal.optimisation.api.statistics.io.Writer;
import de.evoal.optimisation.api.statistics.io.WriterException;
import de.evoal.optimisation.api.statistics.io.WriterHelper;
import de.evoal.optimisation.api.statistics.io.WriterStrategy;
import de.evoal.optimisation.api.statistics.writer.Column;
import de.evoal.optimisation.api.statistics.writer.ColumnType;
import de.evoal.optimisation.api.statistics.writer.StatisticsWriter;

/**
 * Writes for every iteration which of the configured stopping criteria are satisfied to
 *   {@code stopping-criteria-per-iteration.csv} (DL type
 *   {@code 'stopping-criteria-per-iteration'}). Columns: {@code iteration}, then
 *   {@code criterion-0} to {@code criterion-n} in the order of the criteria, 1 if the criterion
 *   is satisfied and 0 otherwise.
 * <p>
 * The writer creates criteria of its own, which only observe the run: an
 *   {@code 'evaluation-budget'} declares no budget ({@link BudgetDeclaring}), so the run is not
 *   affected.
 */
@Dependent
@Named("de.evoal.optimisation.core.stopping-criteria-per-iteration")
public class StoppingCriteriaPerIteration implements StatisticsWriter {
    /**
     * The name of the output.
     */
    private static final String OUTPUT_NAME = "stopping-criteria-per-iteration";

    /**
     * The configured stopping criteria, one column each.
     */
    private List<TerminationCriterion> criteria;

    /**
     * Evaluates the attributes of the writer's configuration.
     */
    @Inject
    private AttributeEvaluator evaluator;

    /**
     * Creates the output the rows are written to.
     */
    @Inject
    private WriterStrategy strategy;

    /**
     * The output, created in {@link #init(EObject)}.
     */
    private Writer writer;

    /**
     * Writes the row of the iteration and flushes the output. A failure stops the output
     *   ({@link WriterHelper}).
     */
    @Override
    public void add(final Iteration result) {
        final Object[] record = toRecord(result);

        WriterHelper.addRecord(writer, record);
    }

    /**
     * Creates the criteria and the output.
     *
     * @throws InitializationException if {@code criteria} is empty or the output cannot be
     *   created.
     */
    @Override
    public StatisticsWriter init(final EObject configuration) throws InitializationException {
        final EObject[] configurations = evaluator.attributeToEObjectArray(configuration, "criteria");
        if(configurations.length == 0) {
            throw new InitializationException("The statistics writer '" + OUTPUT_NAME
                                              + "' needs at least one criterion in 'criteria'.");
        }

        criteria = Arrays.stream(configurations)
                         .map(criterion -> BeanFactory.createComponent(TerminationCriterion.class, criterion))
                         .toList();

        final List<Column> columns = new ArrayList<>();
        columns.add(new Column("iteration", ColumnType.Integer));
        for(int index = 0; index < criteria.size(); ++index) {
            columns.add(new Column("criterion-" + index, ColumnType.Integer));
        }

        try {
            writer = strategy.create(OUTPUT_NAME, columns);
        } catch(final WriterException e) {
            throw new InitializationException("Cannot create the output '" + OUTPUT_NAME + "'.", e);
        }

        return this;
    }

    /**
     * @return The row of the iteration: its number, then 1 or 0 per criterion.
     */
    private Object[] toRecord(final Iteration iteration) {
        final Object[] record = new Object[criteria.size() + 1];
        record[0] = iteration.getNumber();

        for(int index = 0; index < criteria.size(); ++index) {
            final TerminationCriterion criterion = criteria.get(index);
            final boolean satisfied = criterion.shouldTerminate(iteration);

            record[index + 1] = satisfied ? 1 : 0;
        }

        return record;
    }

    /**
     * Flushes the output at the end of a run.
     */
    @Override
    public void write() {
        WriterHelper.flush(strategy, writer);
    }
}
