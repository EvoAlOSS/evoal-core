package de.evoal.optimisation.main.checks;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;

import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.api.builder.ModelTrees;
import de.evoal.optimisation.api.checks.AbstractCandidateCheck;
import de.evoal.optimisation.api.checks.CheckPoint;
import de.evoal.optimisation.api.checks.CheckReaction;
import de.evoal.optimisation.api.run.Candidate;

/**
 * Fails a new candidate that equals a member of the population or an earlier new candidate (DL type
 *   {@code 'duplicate-check'}). Two candidates are equal if all their search data are equal
 *   ({@link EcoreUtil#equals(EObject, EObject)}): numbers without a tolerance, as
 *   {@link Double#equals(Object)} compares them, and models as trees. The evaluations are not
 *   compared.
 * <p>
 * {@link de.evoal.core.api.utils.TypedEObjects#haveSameValues} is no replacement for this comparison:
 *   it compares contained models by identity, so two equal models would be different.
 * <p>
 * Only candidates with the same hash ({@link ModelTrees#hash}) are compared. The hash of an input is
 *   computed once, so an input must not change after its check.
 */
@Dependent
@Named("de.evoal.optimisation.core.duplicate-check")
public class DuplicateCheck extends AbstractCandidateCheck {
    /**
     * The hashes of the inputs. The map compares the inputs by identity, because
     *   {@link TypedEObject} defines neither {@code equals} nor {@code hashCode}, and forgets an
     *   input that no candidate refers to any more.
     */
    private final Map<TypedEObject, Integer> hashes = new WeakHashMap<>();

    /**
     * Creates a check that is configured by {@link #init(EObject)}.
     */
    public DuplicateCheck() {
    }

    /**
     * Creates a configured check, e.g., for tests.
     *
     * @param reaction The reaction to a failed candidate.
     * @param maximumAttempts The maximum number of times a candidate is created again for
     *   {@code resample}.
     */
    public DuplicateCheck(final CheckReaction reaction, final int maximumAttempts) {
        super(reaction, maximumAttempts);
    }

    @Override
    public CheckPoint checkPoint() {
        return CheckPoint.NEW_CANDIDATES;
    }

    @Override
    protected void configure(final EObject configuration) {
        // the check has no attributes of its own
    }

    private int hashOf(final TypedEObject input) {
        return hashes.computeIfAbsent(input, ModelTrees::hash);
    }

    /**
     * @param input The input of the tested candidate.
     * @param hash The hash of the input.
     * @param other A candidate to compare with.
     * @return Whether the other candidate has an equal input.
     */
    private boolean haveEqualInputs(final TypedEObject input, final int hash, final Candidate other) {
        final TypedEObject otherInput = other.input();
        final int otherHash = hashOf(otherInput);

        return hash == otherHash && EcoreUtil.equals(input, otherInput);
    }

    @Override
    public String name() {
        return "duplicate-check";
    }

    @Override
    public Set<CheckReaction> supportedReactions() {
        return EnumSet.of(CheckReaction.WARN, CheckReaction.REPLACE, CheckReaction.RESAMPLE);
    }

    /**
     * @throws UnsupportedOperationException always, since a duplicate is only found among other
     *   candidates ({@link #test(Candidate, List)}).
     */
    @Override
    public Optional<String> test(final Candidate candidate) {
        throw new UnsupportedOperationException("The 'duplicate-check' needs the candidates to compare with.");
    }

    @Override
    public Optional<String> test(final Candidate candidate, final List<Candidate> others) {
        final TypedEObject input = candidate.input();
        final int hash = hashOf(input);
        final boolean isDuplicate = others.stream()
                                          .anyMatch(other -> haveEqualInputs(input, hash, other));

        return isDuplicate ? Optional.of("another candidate has the same values") : Optional.empty();
    }
}
