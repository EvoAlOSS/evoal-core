package de.evoal.optimisation.api.evaluation;

import java.util.EnumSet;
import java.util.Set;
import java.util.function.ToLongFunction;

import lombok.Getter;
import lombok.NonNull;

import de.evoal.models.v202704.optimisation.memory.MemoryFactory;
import de.evoal.models.v202704.optimisation.memory.MetricDefinition;
import de.evoal.models.v202704.optimisation.memory.MetricKind;
import de.evoal.models.v202704.optimisation.memory.MetricScope;
import de.evoal.models.v202704.optimisation.memory.MetricValueType;

/**
 * Which evaluations a budget counts (DL enum {@code 'evaluation-count'}): the evaluations of
 *   one {@link EvaluationSource} or of all sources together. A budget of {@link #ALL} adds up
 *   the evaluations of the real optimisation function and the predictions of a surrogate
 *   model, e.g., if a study prescribes one budget for both.
 */
public enum EvaluationCount {
    /**
     * The evaluations of the real optimisation function ({@code evaluations.real}).
     */
    REAL("evaluations.real", EnumSet.of(EvaluationSource.REAL)),

    /**
     * The predictions of a surrogate model ({@code evaluations.surrogate}).
     */
    SURROGATE("evaluations.surrogate", EnumSet.of(EvaluationSource.SURROGATE)),

    /**
     * The evaluations of all sources together ({@code evaluations.real} plus
     *   {@code evaluations.surrogate}).
     */
    ALL("evaluations.all", EnumSet.allOf(EvaluationSource.class));

    /**
     * What the description of every budget metric says about the limits of a budget.
     */
    private static final String BUDGET_LIMITS = "With the exhaustion 'finish-iteration' the last iteration can use "
                                                + "more evaluations, and inside an 'all-of' such a budget is no "
                                                + "maximum. No value if no stopping criterion sets this budget.";

    /**
     * The name of the counted evaluations, e.g., {@code evaluations.real}. For a single
     *   source it is the name of the source's counter metric.
     */
    @Getter
    private final String name;

    /**
     * The sources whose evaluations are counted.
     */
    private final Set<EvaluationSource> sources;

    EvaluationCount(final String name, final Set<EvaluationSource> sources) {
        this.name = name;
        this.sources = sources;
    }

    /**
     * @param numberOfEvaluations The number of evaluations of a source.
     * @return The sum of the numbers of the counted sources.
     */
    public long count(final @NonNull ToLongFunction<EvaluationSource> numberOfEvaluations) {
        long sum = 0;
        for(final EvaluationSource source : sources) {
            sum += numberOfEvaluations.applyAsLong(source);
        }

        return sum;
    }

    /**
     * @return What a value of the budget metric ({@link #getBudgetMetricName()}) means.
     */
    public String getBudgetDescription() {
        final String counted = switch(this) {
            case REAL -> "The maximum number of evaluations of the real optimisation function ('evaluation-budget' "
                         + "with 'counted-evaluations' real).";
            case SURROGATE -> "The maximum number of predictions of a surrogate model ('evaluation-budget' with "
                              + "'counted-evaluations' surrogate).";
            case ALL -> "The maximum number of all evaluations together, real and surrogate ('evaluation-budget' "
                        + "with 'counted-evaluations' all). It also bounds the real and the surrogate evaluations.";
        };

        return counted + " " + BUDGET_LIMITS;
    }

    /**
     * @return The name of the metric that holds the budget, e.g.,
     *   {@code evaluations.real.budget} or {@code evaluations.all.budget}.
     */
    public String getBudgetMetricName() {
        return name + ".budget";
    }

    /**
     * @return The sources whose evaluations are counted.
     */
    public Set<EvaluationSource> getSources() {
        return Set.copyOf(sources);
    }

    /**
     * @return {@code true} iff the evaluations of the source are counted.
     */
    public boolean includes(final @NonNull EvaluationSource source) {
        return sources.contains(source);
    }

    /**
     * @param source A source.
     * @return The count of the evaluations of the source alone.
     */
    public static EvaluationCount of(final @NonNull EvaluationSource source) {
        return switch(source) {
            case REAL -> REAL;
            case SURROGATE -> SURROGATE;
        };
    }

    /**
     * @return The definition of the budget metric ({@link #getBudgetMetricName()}): an integer measure of
     *   the execution with the description {@link #getBudgetDescription()}.
     */
    public MetricDefinition toBudgetDefinition() {
        final String metricName = getBudgetMetricName();
        final String description = getBudgetDescription();

        final MetricDefinition definition = MemoryFactory.eINSTANCE.createMetricDefinition();
        definition.setName(metricName);
        definition.setKind(MetricKind.MEASURE);
        definition.setValueType(MetricValueType.INTEGER);
        definition.setScope(MetricScope.EXECUTION);
        definition.setDescription(description);

        return definition;
    }
}
