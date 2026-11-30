package de.evoal.optimisation.api.events;

import java.util.Set;

import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.api.evaluation.EvaluationService;
import de.evoal.optimisation.api.evaluation.EvaluationSource;

/**
 * The {@link EvaluationService} evaluated a candidate. The candidate is not yet an
 *   individual of the memory model; the run kernel creates the individual when the
 *   iteration is finished.
 *
 * @param candidate The evaluated candidate (a point of the search space).
 * @param output The result of the optimisation function (a point of the optimisation space).
 * @param sources The sources that produced the result, e.g. a real evaluation and a surrogate
 *   prediction for the parts of a 'mixed-function'. Empty if the call is not counted.
 */
public record IndividualEvaluated(TypedEObject candidate,
                                  TypedEObject output,
                                  Set<EvaluationSource> sources) implements RunEvent {
}
