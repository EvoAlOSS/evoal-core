package de.evoal.optimisation.api.checks;

import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.steps.SearchState;

/**
 * Creates a new candidate again for the reaction {@link CheckReaction#RESAMPLE}: redoes its
 *   variation or takes a new sample. Algorithms that support the reaction provide it to
 *   {@link CheckNewCandidates}.
 */
@FunctionalInterface
public interface Resampler {
    /**
     * @param state The search state.
     * @param index The index of the candidate among the current candidates.
     * @return A new candidate: from the same parents, created by the variation again, or a new
     *   sample.
     */
    Candidate resample(SearchState state, int index);
}
