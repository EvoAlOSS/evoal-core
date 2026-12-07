package de.evoal.optimisation.api.model;

import de.evoal.models.v202704.optimisation.execution.TerminationCriterion;
import de.evoal.models.v202704.optimisation.memory.IndividualRecord;
import de.evoal.models.v202704.optimisation.memory.Iteration;

/**
 * A stopping criterion that can also judge a single individual (DL type
 *   {@code 'individual-stopping-criterion'}), e.g. whether it reaches a target value. The
 *   statistics writer {@code 'stopping-criteria-per-individual'} writes the judgement of every
 *   member of an iteration. How the criterion decides whether the run stops
 *   ({@link #shouldTerminate(Iteration)}) is up to the criterion, e.g. by judging the best
 *   individual so far.
 */
public interface IndividualStoppingCriterion extends TerminationCriterion {
    /**
     * Judges a single individual.
     *
     * @param iteration The iteration the individual is a member of.
     * @param individual The individual. Its id identifies it in the memory model.
     * @return Whether the individual satisfies the criterion.
     */
    boolean isSatisfied(Iteration iteration, IndividualRecord individual);
}
