package de.evoal.optimisation.main.statistics.correlations;

import java.util.ArrayList;
import java.util.List;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.misc.EClassifierHelper;
import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.optimisation.memory.Individual;
import de.evoal.models.v202704.optimisation.memory.Iteration;

import de.evoal.optimisation.api.correlations.Correlation;
import de.evoal.optimisation.api.correlations.CorrelationEstimator;
import de.evoal.optimisation.api.correlations.CorrelationKind;
import de.evoal.optimisation.api.correlations.ProblemCorrelations;
import de.evoal.optimisation.api.statistics.io.Writer;
import de.evoal.optimisation.api.statistics.io.WriterException;
import de.evoal.optimisation.api.statistics.io.WriterHelper;
import de.evoal.optimisation.api.statistics.io.WriterStrategy;
import de.evoal.optimisation.api.statistics.writer.Column;
import de.evoal.optimisation.api.statistics.writer.ColumnType;
import de.evoal.optimisation.api.statistics.writer.StatisticsWriter;

/**
 * Compares the correlations of the DDL with the population of every iteration (DL type
 *   {@code 'correlation-statistics'}) and writes {@code correlation-statistics.csv}: the
 *   iteration number, then for every correlation n of the DDL, in its order, the members of
 *   the population that lie in its ranges (all members for a correlation without ranges):
 * <ul>
 *   <li>with {@code 'empirical-correlation'}: {@code n-<n>}, their number,
 *     {@code correlation-<n>}, the empirical correlation of the two features (Pearson for a
 *     linear correlation, K. Pearson: Mathematical contributions to the theory of evolution.
 *     III. Regression, heredity, and panmixia. Philosophical Transactions A 187, 1896,
 *     pp. 253-318, or Spearman with average ranks for ties if a feature is ordinal, C. Spearman:
 *     The proof and measurement of association between two things. American Journal of
 *     Psychology 15(1), 1904, pp. 72-101), and {@code deviation-<n>}, the empirical minus
 *     the declared coefficient.</li>
 *   <li>with {@code 'covariance-difference'}: {@code covariance-difference-<n>}, the
 *     covariance of the two features in the population minus the one in the initial
 *     population.</li>
 * </ul>
 * A value that cannot be computed (fewer than two members, a constant feature) is empty.
 *   Correlations with a nominal feature have no columns. A problem without correlations or a
 *   configuration without any output is rejected.
 */
@Dependent
@Named("de.evoal.optimisation.core.correlation-statistics")
public class CorrelationStatistics implements StatisticsWriter {
    @Inject
    private AttributeEvaluator attributes;

    /**
     * The measured correlations, without the nominal ones.
     */
    private List<Correlation> correlations;

    /**
     * Whether the covariance difference is written.
     */
    private boolean covariance;

    /**
     * Whether the empirical correlation is written.
     */
    private boolean empirical = true;

    /**
     * The covariance of every correlation in the initial population, {@code null} before.
     */
    private double[] initialCovariances;

    @Inject
    private ProblemCorrelations problemCorrelations;

    /**
     * Creates the output the rows are written to.
     */
    @Inject
    private WriterStrategy strategy;

    /**
     * The output, created at the start of the run. {@code null} before.
     */
    private Writer writer;

    /**
     * Creates a writer that is configured by {@link #init(EObject)}.
     */
    public CorrelationStatistics() {
    }

    /**
     * Creates a writer for the given correlations, e.g., for tests.
     *
     * @param correlations The correlations of the problem.
     * @param empirical Whether the empirical correlation is written.
     * @param covariance Whether the covariance difference is written.
     */
    CorrelationStatistics(final List<Correlation> correlations, final boolean empirical, final boolean covariance) {
        this.correlations = measured(correlations);
        this.empirical = empirical;
        this.covariance = covariance;
    }

    /**
     * Writes the row of the iteration and flushes the output. A failure stops the output
     *   ({@link WriterHelper}).
     */
    @Override
    public void add(final Iteration result) {
        if(writer == null) {
            start();
        }

        final Object[] record = toRecord(result);

        WriterHelper.addRecord(writer, record);
    }

    /**
     * @throws InitializationException if the problem has no correlations or no output is
     *   configured.
     */
    @Override
    public StatisticsWriter init(final EObject configuration) throws InitializationException {
        empirical = attributes.attributeToBoolean(configuration, "empirical-correlation");
        covariance = attributes.attributeToBoolean(configuration, "covariance-difference");
        if(!empirical && !covariance) {
            throw new InitializationException("'correlation-statistics' needs 'empirical-correlation' or "
                                              + "'covariance-difference'.");
        }

        if(problemCorrelations.correlations().all().isEmpty()) {
            throw new InitializationException("'correlation-statistics' needs correlations, but the DDL of the problem "
                                              + "declares none.");
        }

        final List<Correlation> all = problemCorrelations.correlations()
                                                         .all();
        correlations = measured(all);

        return this;
    }

    private static List<Correlation> measured(final List<Correlation> all) {
        return all.stream()
                  .filter(correlation -> correlation.kind() != CorrelationKind.NOMINAL)
                  .toList();
    }

    /**
     * Creates the output.
     */
    @Override
    public void start() {
        if(writer != null) {
            return;
        }

        final List<Column> columns = new ArrayList<>();
        columns.add(new Column("iteration", ColumnType.INTEGER));
        for(final Correlation correlation : correlations) {
            final int n = correlation.number();
            if(empirical) {
                columns.add(new Column("n-" + n, ColumnType.INTEGER));
                columns.add(new Column("correlation-" + n, ColumnType.DOUBLE));
                columns.add(new Column("deviation-" + n, ColumnType.DOUBLE));
            }
            if(covariance) {
                columns.add(new Column("covariance-difference-" + n, ColumnType.DOUBLE));
            }
        }

        try {
            writer = strategy.create("correlation-statistics", columns);
        } catch(final WriterException e) {
            throw new IllegalStateException("Cannot create the output 'correlation-statistics'.", e);
        }
    }

    /**
     * @return The row of the iteration. The first iteration is the initial population of the
     *   covariance difference.
     */
    Object[] toRecord(final Iteration iteration) {
        final List<TypedEObject> members = iteration.survivedIndividuals()
                                                    .map(Individual::getInput)
                                                    .toList();
        final List<Object> record = new ArrayList<>();
        final int number = iteration.getNumber();
        record.add(number);

        final boolean initial = initialCovariances == null;
        if(initial) {
            initialCovariances = new double[correlations.size()];
        }

        for(int i = 0; i < correlations.size(); ++i) {
            final Correlation correlation = correlations.get(i);
            final double[][] values = valuesOf(correlation, members);
            final double[] first = values[0];
            final double[] second = values[1];

            if(empirical) {
                final CorrelationKind kind = correlation.kind();
                final Double empiricalCoefficient = CorrelationEstimator.coefficient(kind, first, second);
                final Double deviation = empiricalCoefficient == null
                        ? null
                        : empiricalCoefficient - correlation.coefficient();
                record.add((long) first.length);
                record.add(empiricalCoefficient);
                record.add(deviation);
            }

            final Double currentCovariance = CorrelationEstimator.covariance(first, second);
            if(initial) {
                initialCovariances[i] = currentCovariance == null ? Double.NaN : currentCovariance;
            }
            if(covariance) {
                final double initialCovariance = initialCovariances[i];
                final boolean unknown = currentCovariance == null || Double.isNaN(initialCovariance);
                final Double difference = unknown ? null : currentCovariance - initialCovariance;
                record.add(difference);
            }
        }

        return record.toArray();
    }

    /**
     * @return The value of the feature, the position of the literal for an enum, looked up by its
     *   name in the space of the member.
     */
    private static double valueOf(final TypedEObject member, final EStructuralFeature feature) {
        final String name = feature.getName();
        final EStructuralFeature own = member.eClass()
                                             .getEStructuralFeature(name);
        final Object value = member.eGet(own);

        return EClassifierHelper.toNumber(value)
                                .doubleValue();
    }

    /**
     * @return The values of both features of the members that lie in the ranges of the
     *   correlation.
     */
    private static double[][] valuesOf(final Correlation correlation, final List<TypedEObject> members) {
        final List<double[]> pairs = new ArrayList<>();

        for(final TypedEObject member : members) {
            final EStructuralFeature firstFeature = correlation.first();
            final EStructuralFeature secondFeature = correlation.second();
            final double first = valueOf(member, firstFeature);
            final double second = valueOf(member, secondFeature);
            if(correlation.appliesTo(first, second)) {
                pairs.add(new double[] {first, second});
            }
        }

        final double[][] values = new double[2][pairs.size()];
        for(int i = 0; i < pairs.size(); ++i) {
            values[0][i] = pairs.get(i)[0];
            values[1][i] = pairs.get(i)[1];
        }

        return values;
    }

    /**
     * Flushes the output at the end of a run.
     */
    @Override
    public void write() {
        if(writer == null) {
            return;
        }

        WriterHelper.flush(strategy, writer);
    }
}
