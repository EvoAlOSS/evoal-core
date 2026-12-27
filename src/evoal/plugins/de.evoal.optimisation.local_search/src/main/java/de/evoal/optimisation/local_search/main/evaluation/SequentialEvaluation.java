package de.evoal.optimisation.local_search.main.evaluation;

import java.util.function.BiPredicate;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;

import de.evoal.optimisation.api.fitness.Evaluator;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.steps.EvaluateCandidates;
import de.evoal.optimisation.api.steps.FitnessCalculation;
import de.evoal.optimisation.api.steps.SearchState;

import de.evoal.optimisation.local_search.api.evaluation.NeighbourEvaluation;

/**
 * Evaluates the offered neighbours one after the other until one is acceptable
 *   ({@link EvaluateCandidates#untilAccepted}). No neighbour after the accepted one is created.
 */
@Dependent
@Named("de.evoal.optimisation.local_search.optimisation.sequential-evaluation")
public class SequentialEvaluation implements NeighbourEvaluation {
    @Override
    public FitnessCalculation evaluationStep(final Evaluator evaluator,
                                             final BiPredicate<SearchState, Candidate> acceptable) {
        return EvaluateCandidates.untilAccepted(evaluator, acceptable);
    }

    @Override
    public SequentialEvaluation init(final EObject configuration) {
        return this;
    }
}
