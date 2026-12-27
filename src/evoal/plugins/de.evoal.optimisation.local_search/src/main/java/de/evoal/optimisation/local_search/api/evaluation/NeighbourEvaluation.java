package de.evoal.optimisation.local_search.api.evaluation;

import java.util.function.BiPredicate;

import de.evoal.models.core.cdi.EvoalComponent;

import de.evoal.optimisation.api.fitness.Evaluator;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.steps.FitnessCalculation;
import de.evoal.optimisation.api.steps.SearchState;

/**
 * How a local search evaluates the offered neighbours of an iteration (DL type
 *   {@code 'neighbour-evaluation'}).
 */
public interface NeighbourEvaluation extends EvoalComponent<NeighbourEvaluation> {
    /**
     * Creates the step that evaluates the offered neighbours until one is acceptable. The
     *   local search creates it once per run.
     *
     * @param evaluator Evaluates the neighbours.
     * @param acceptable Tests whether an evaluated neighbour is acceptable, once per tested
     *   neighbour, in offered order.
     * @return The step.
     */
    FitnessCalculation evaluationStep(Evaluator evaluator, BiPredicate<SearchState, Candidate> acceptable);
}
