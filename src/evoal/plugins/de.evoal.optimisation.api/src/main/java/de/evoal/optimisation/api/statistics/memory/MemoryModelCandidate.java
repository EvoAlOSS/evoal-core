package de.evoal.optimisation.api.statistics.memory;

import java.util.Map;

import org.eclipse.emf.ecore.EStructuralFeature;

/**
 * A candidate of an iteration of a finished run, as the {@link MemoryModelReader} delivers it.
 *
 * @param target The number of the target point of the evaluation, {@code null} without target points.
 * @param repetition The number of the repetition of the evaluation, {@code null} for a single run.
 * @param iteration The number of the iteration that selects the candidate.
 * @param individual The id of the individual, unique within its run.
 * @param values The values of the requested data. Data without a value in the memory model is
 *   missing, e.g. the objectives of a candidate that was not evaluated.
 */
public record MemoryModelCandidate(Integer target, Integer repetition, int iteration, int individual,
                                   Map<EStructuralFeature, Object> values) {
}
