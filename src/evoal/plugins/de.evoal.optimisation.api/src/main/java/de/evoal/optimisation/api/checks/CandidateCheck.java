package de.evoal.optimisation.api.checks;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.eclipse.emf.ecore.EObject;

import de.evoal.models.core.cdi.EvoalComponent;

import de.evoal.optimisation.api.run.Candidate;

/**
 * A test on candidates with a configured reaction to a failure (DL type
 *   {@code 'candidate-check'}). The check type defines where it tests the candidates
 *   ({@link #checkPoint()}) and which reactions it supports. The checks of an algorithm are
 *   created by the {@link CandidateCheckProducer}, which rejects unsupported reactions, check
 *   points the algorithm does not offer, and {@link CheckReaction#RESAMPLE} where the
 *   algorithm cannot create a candidate again.
 */
public interface CandidateCheck extends EvoalComponent<CandidateCheck> {
    /**
     * @return Where the check tests the candidates.
     */
    CheckPoint checkPoint();

    /**
     * @return The maximum number of times a candidate is created again for
     *   {@link CheckReaction#RESAMPLE}, or the repair is tried for {@link CheckReaction#REPAIR}.
     */
    int maximumAttempts();

    /**
     * @return The name of the check for reports, e.g. {@code maximum-age}.
     */
    String name();

    /**
     * @return The configured reaction to a failed candidate.
     */
    CheckReaction reaction();

    /**
     * @param candidateReaction A reaction.
     * @return Whether the check reacts with it: as its reaction, or as the fallback of its
     *   repair.
     */
    default boolean reactsWith(final CheckReaction candidateReaction) {
        if(reaction() == candidateReaction) {
            return true;
        }

        return reaction() == CheckReaction.REPAIR
            && repair().map(Repair::fallback)
                       .filter(candidateReaction::equals)
                       .isPresent();
    }

    /**
     * @return The repair for the reaction {@link CheckReaction#REPAIR}, empty if the check
     *   has none.
     */
    default Optional<Repair> repair() {
        return Optional.empty();
    }

    /**
     * @return The configuration of the source of new candidates for {@link CheckReaction#REPLACE}
     *   (also as the fallback of a repair).
     */
    EObject replacementSource();

    /**
     * @return The reactions the check supports.
     */
    Set<CheckReaction> supportedReactions();

    /**
     * Tests a candidate.
     *
     * @param candidate The candidate to test, evaluated or not.
     * @return Why the candidate failed, empty if it passed.
     */
    Optional<String> test(Candidate candidate);

    /**
     * Tests a candidate that may depend on other candidates. The check steps call only this method.
     *   A check that judges every candidate on its own implements {@link #test(Candidate)}.
     *
     * @param candidate The candidate to test, evaluated or not.
     * @param others The candidates that the check has already handled, which the tested one is
     *   compared with, as an unmodifiable view: the current population (for new candidates) and the
     *   candidates of the list that the check has tested before. If a later check creates a candidate
     *   again, these are all other candidates of the list.
     * @return Why the candidate failed, empty if it passed.
     */
    default Optional<String> test(final Candidate candidate, final List<Candidate> others) {
        return test(candidate);
    }
}
