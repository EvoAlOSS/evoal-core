package de.evoal.optimisation.api.evaluation;

import java.util.List;

import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;

/**
 * An optimisation function that evaluates a candidate with other optimisation functions, e.g.
 *   'problem-function' with the function of the problem, 'noisy-function' with the function it
 *   adds noise to and 'mixed-function' with its parts. A component that needs a certain function
 *   behind the optimisation function, e.g. the surrogate adaption a 'surrogate', follows the
 *   delegates to find it.
 */
public interface WrappingFunction {
    /**
     * @return The functions the function evaluates a candidate with, in the order in which it
     *   calls them.
     */
    List<OptimisationFunction> delegates();
}
