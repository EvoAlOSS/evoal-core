package de.evoal.optimisation.api.evaluation;

import java.util.EnumSet;
import java.util.Set;
import java.util.function.ToLongFunction;

import lombok.Getter;
import lombok.NonNull;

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
}
