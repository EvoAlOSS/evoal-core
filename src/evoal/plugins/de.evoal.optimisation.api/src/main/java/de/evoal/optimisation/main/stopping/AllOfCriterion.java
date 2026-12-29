package de.evoal.optimisation.main.stopping;

import java.util.List;
import java.util.OptionalLong;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import de.evoal.models.v202704.optimisation.execution.TerminationCriterion;

/**
 * Stops when all of its criteria are satisfied, e.g. a stagnation criterion together with a minimum number
 *   of iterations. It has an iteration maximum only if every one of its criteria has one, and then it is
 *   the largest of them, since each criterion is satisfied in every iteration from its maximum on
 *   ({@link de.evoal.optimisation.api.run.IterationBudgetReporting}). This differs from the check of
 *   {@code 'linear-decrease'} in the DL file of local search, which bounds its {@code 'iterations'} only by
 *   the {@code 'iteration-count'}s at the top level and inside {@code 'any-of'}s and ignores those inside an
 *   {@code 'all-of'}.
 */
@Dependent
@Named("de.evoal.optimisation.core.all-of")
public class AllOfCriterion extends CriteriaCombination {
    /**
     * Creates the combination without criteria. CDI uses it before {@code init}.
     */
    public AllOfCriterion() {
    }

    /**
     * @param criteria The combined criteria.
     * @throws IllegalArgumentException if there is no criterion.
     */
    public AllOfCriterion(final List<TerminationCriterion> criteria) {
        super(criteria);
    }

    @Override
    protected boolean combine(final boolean[] results) {
        for(final boolean result : results) {
            if(!result) {
                return false;
            }
        }

        return true;
    }

    /**
     * @return The largest of the maxima, none if a criterion has no maximum.
     */
    @Override
    protected OptionalLong combineMaxima(final List<OptionalLong> maxima) {
        final boolean everyCriterionHasAMaximum = maxima.stream()
                                                        .allMatch(OptionalLong::isPresent);
        if(!everyCriterionHasAMaximum) {
            return OptionalLong.empty();
        }

        return maxima.stream()
                     .mapToLong(OptionalLong::getAsLong)
                     .max();
    }
}
