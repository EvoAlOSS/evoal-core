package de.evoal.optimisation.api.evaluation;

import java.util.Set;

import lombok.Getter;

import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;

/**
 * The source that produced the value of an evaluation. The {@link EvaluationService}
 *   counts the evaluations of each source in a counter metric of its own.
 */
public enum EvaluationSource {
    /**
     * The real optimisation function, e.g., a benchmark function or a simulation.
     */
    REAL("evaluations.real", "Number of evaluations of the real optimisation function."),

    /**
     * A surrogate model that predicts the values of the real optimisation function.
     */
    SURROGATE("evaluations.surrogate", "Number of predictions of a surrogate model.");

    /**
     * What the counter metric of the source counts.
     */
    @Getter
    private final String description;

    /**
     * The name of the counter metric of the source, e.g., {@code evaluations.real}.
     */
    @Getter
    private final String metricName;

    EvaluationSource(final String metricName, final String description) {
        this.metricName = metricName;
        this.description = description;
    }

    /**
     * @param function An optimisation function.
     * @return The sources the function reports ({@link EvaluationSourceProvider}),
     *   {@link #REAL} alone if it does not report them.
     */
    public static Set<EvaluationSource> of(final OptimisationFunction function) {
        if(function instanceof EvaluationSourceProvider provider) {
            final Set<EvaluationSource> sources = provider.getEvaluationSources();

            return Set.copyOf(sources);
        }

        return Set.of(REAL);
    }
}
