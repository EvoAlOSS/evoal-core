package de.evoal.optimisation.api.evaluation;

import java.util.Optional;
import java.util.OptionalDouble;

import org.eclipse.emf.ecore.EObject;

import de.evoal.models.core.cdi.EvoalComponent;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;

import de.evoal.optimisation.api.fitness.Evaluation;

/**
 * How the kernel chooses the best candidate so far of a run (DL type {@code 'best-so-far'}
 *   of the evaluation strategies with several samples). The members of the population
 *   compete, and in an iteration that an exhausted evaluation budget interrupted also the new
 *   candidates that its steps evaluated. Under a rule that does not
 *   {@link #followsEstimates() follow the estimates}, the best candidate so far is the
 *   candidate with the best ranking value ever recorded. Under a rule that does, it is the
 *   candidate with the best ranking value of its latest evaluation, so a re-evaluation can
 *   take the place away from a candidate.
 */
public interface BestSoFarRule extends EvoalComponent<BestSoFarRule> {
    /**
     * @return The number of standard errors by which the {@link de.evoal.optimisation.api.fitness.Evaluator}
     *   bounds the fitness of a candidate ({@link Evaluation#bound()}), empty if the rule does
     *   not rank by a bound.
     */
    default OptionalDouble boundWeight() {
        return OptionalDouble.empty();
    }

    /**
     * @return Whether the best candidate so far follows the latest evaluation of every
     *   candidate instead of keeping the best value ever recorded.
     */
    boolean followsEstimates();

    /**
     * Reads the configuration of the rule.
     *
     * @param configuration The configuration of the rule.
     * @return The rule.
     */
    @Override
    BestSoFarRule init(EObject configuration);

    /**
     * @param evaluation The evaluation of a member of the population.
     * @return The value by which the candidate competes for the best candidate so far, empty
     *   if it does not compete, e.g., because it has too few samples.
     */
    Optional<OptimisationValue> rankingValue(Evaluation evaluation);
}
