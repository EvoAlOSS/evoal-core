package de.evoal.optimisation.api.steps;

import java.util.List;

import de.evoal.optimisation.api.run.Candidate;

/**
 * Accepts all current candidates: they replace the population.
 */
public final class ReplacePopulation implements Acceptance {
    @Override
    public String description() {
        return "replace the population by the candidates";
    }

    @Override
    public void execute(final SearchState state) {
        final List<Candidate> candidates = state.getCandidates();
        state.setPopulation(candidates);

        final List<Candidate> noCandidates = List.of();
        state.setCandidates(noCandidates);
    }
}
