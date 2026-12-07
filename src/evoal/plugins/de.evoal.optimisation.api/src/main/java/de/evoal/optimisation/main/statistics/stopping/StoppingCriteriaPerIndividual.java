package de.evoal.optimisation.main.statistics.stopping;

import java.util.ArrayList;
import java.util.List;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.optimisation.execution.TerminationCriterion;
import de.evoal.models.v202704.optimisation.memory.IndividualRecord;
import de.evoal.models.v202704.optimisation.memory.Iteration;

import de.evoal.optimisation.api.model.IndividualStoppingCriterion;
import de.evoal.optimisation.api.statistics.io.Writer;
import de.evoal.optimisation.api.statistics.io.WriterException;
import de.evoal.optimisation.api.statistics.io.WriterHelper;
import de.evoal.optimisation.api.statistics.io.WriterStrategy;
import de.evoal.optimisation.api.statistics.writer.Column;
import de.evoal.optimisation.api.statistics.writer.ColumnType;
import de.evoal.optimisation.api.statistics.writer.StatisticsWriter;

/**
 * Writes for every member of every iteration which of the configured stopping criteria the
 *   member satisfies to {@code stopping-criteria-per-individual.csv} (DL type
 *   {@code 'stopping-criteria-per-individual'}). Columns: {@code iteration},
 *   {@code individual-id} (the id of the individual in the memory model), then
 *   {@code criterion-0} to {@code criterion-n} in the order of the criteria, 1 if the
 *   individual satisfies the criterion and 0 otherwise. An iteration without members writes
 *   no row.
 * <p>
 * The criteria have to judge individuals ({@link IndividualStoppingCriterion}, DL type
 *   {@code 'individual-stopping-criterion'}). The writer creates criteria of its own, which only
 *   observe the run.
 */
@Dependent
@Named("de.evoal.optimisation.core.stopping-criteria-per-individual")
public class StoppingCriteriaPerIndividual implements StatisticsWriter {
    /**
     * The name of the output.
     */
    private static final String OUTPUT_NAME = "stopping-criteria-per-individual";

    /**
     * The configured stopping criteria, one column each.
     */
    private final List<IndividualStoppingCriterion> criteria = new ArrayList<>();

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
     * Writes one row per member of the iteration and flushes the output. A failure stops the
     *   output ({@link WriterHelper}).
     */
    @Override
    public void add(final Iteration result) {
        final List<Object[]> records = result.survivedIndividuals()
                                             .map(individual -> toRecord(result, individual))
                                             .toList();

        WriterHelper.addRecords(writer, records);
    }

    /**
     * Creates the criteria and the output.
     *
     * @throws InitializationException if {@code criteria} is empty, a criterion does not judge
     *   individuals or the output cannot be created.
     */
    @Override
    public StatisticsWriter init(final EObject configuration) throws InitializationException {
        final EObject[] configurations = evaluator.attributeToEObjectArray(configuration, "criteria");
        if(configurations.length == 0) {
            throw new InitializationException("The statistics writer '" + OUTPUT_NAME
                                              + "' needs at least one criterion in 'criteria'.");
        }

        for(final EObject criterionConfiguration : configurations) {
            final IndividualStoppingCriterion criterion = toIndividualCriterion(criterionConfiguration);

            criteria.add(criterion);
        }

        final List<Column> columns = new ArrayList<>();
        columns.add(new Column("iteration", ColumnType.Integer));
        columns.add(new Column("individual-id", ColumnType.Integer));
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
     * @return The criterion of the configuration.
     * @throws InitializationException if the criterion does not judge individuals.
     */
    private static IndividualStoppingCriterion toIndividualCriterion(final EObject configuration)
            throws InitializationException {
        final TerminationCriterion criterion = BeanFactory.createComponent(TerminationCriterion.class, configuration);

        if(criterion instanceof IndividualStoppingCriterion individualCriterion) {
            return individualCriterion;
        }

        final String typeName = configuration.eClass()
                                             .getName();

        throw new InitializationException("The statistics writer '" + OUTPUT_NAME + "' needs criteria that judge "
                                          + "individuals ('individual-stopping-criterion'), but '" + typeName
                                          + "' judges only iterations.");
    }

    /**
     * @return The row of the individual: the iteration number, the id of the individual, then
     *   1 or 0 per criterion.
     */
    private Object[] toRecord(final Iteration iteration, final IndividualRecord individual) {
        final Object[] record = new Object[criteria.size() + 2];
        record[0] = iteration.getNumber();
        record[1] = individual.getId();

        for(int index = 0; index < criteria.size(); ++index) {
            final IndividualStoppingCriterion criterion = criteria.get(index);
            final boolean satisfied = criterion.isSatisfied(iteration, individual);

            record[index + 2] = satisfied ? 1 : 0;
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
