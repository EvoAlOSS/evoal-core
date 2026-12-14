package de.evoal.optimisation.api.checks;

import java.util.List;

import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.Lineage;
import de.evoal.optimisation.api.steps.SearchState;

/**
 * Applies the checks of the check point {@link CheckPoint#NEW_CANDIDATES} to the current
 *   candidates. Algorithms place it after the variation or the sampling and before the
 *   evaluation, so a failed candidate costs no evaluation.
 * <p>
 * A failed candidate is not evaluated, so the memory model has no individual for it. Its
 *   replacement therefore has no predecessor, and it gets the property {@code reason} instead.
 *   For {@code resample}, the {@link Resampler} of the algorithm creates the candidate again.
 * <p>
 * A check that compares candidates ({@link CandidateCheck#test(Candidate, List)}) gets the current
 *   population, which is empty for the initial candidates, and the other new candidates that it has
 *   already tested.
 */
public final class CheckNewCandidates extends CheckStep {
    /**
     * @param checks The checks with the replacement sources of the current run.
     * @param resampler Creates a failed candidate again for {@code resample}, {@code null} if
     *   the step cannot resample.
     */
    private CheckNewCandidates(final List<RunCheck> checks, final Resampler resampler) {
        super(checks, resampler);
    }

    @Override
    public void execute(final SearchState state) {
        final List<Candidate> candidates = state.getCandidates();
        final List<Candidate> population = state.getPopulation();
        final List<Candidate> checked = apply(state, population, candidates, CheckNewCandidates::replacementOf);

        state.setCandidates(checked);
    }

    /**
     * @param checks The checks of new candidates, in the configured order.
     * @return A step that cannot resample.
     */
    public static CheckNewCandidates of(final List<ConfiguredCheck> checks) {
        return of(checks, null);
    }

    /**
     * @param checks The checks of new candidates, in the configured order.
     * @param resampler Creates a failed candidate again for {@code resample}.
     * @return A step with new replacement sources for the current run.
     */
    public static CheckNewCandidates of(final List<ConfiguredCheck> checks, final Resampler resampler) {
        final List<RunCheck> runChecks = runChecksOf(checks);

        return new CheckNewCandidates(runChecks, resampler);
    }

    private static Candidate replacementOf(final Candidate failed,
                                           final String reason,
                                           final ReplacementSource source) {
        final TypedEObject input = source.next();
        final Candidate replacement = new Candidate(input, Lineage.NONE);
        replacement.setProperty(REASON, reason);

        return replacement;
    }

    /**
     * @param resampler Creates a new candidate for {@code resample} at the other place.
     * @return A step with the same checks and replacement sources and another resampler, e.g.,
     *   for the initial candidates and the children of an algorithm. A replacing check takes
     *   its candidates from one stream at both places.
     */
    public CheckNewCandidates withResampler(final Resampler resampler) {
        final List<RunCheck> sharedChecks = runChecks();

        return new CheckNewCandidates(sharedChecks, resampler);
    }
}
