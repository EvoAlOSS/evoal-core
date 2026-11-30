package de.evoal.optimisation.api.evaluation;

import java.util.Set;

/**
 * An optimisation function that knows the sources of its values. One call of the function
 *   counts once for every source of the set, e.g. once as a real evaluation and once as a
 *   surrogate prediction for a 'mixed-function' with a real and a surrogate part. An empty set
 *   means the call is not counted. The {@link EvaluationService} counts the evaluations of a
 *   function that does not implement this interface as {@link EvaluationSource#REAL}
 *   evaluations.
 */
public interface EvaluationSourceProvider {
    /**
     * @return The sources of the values the function produces.
     */
    Set<EvaluationSource> getEvaluationSources();
}
