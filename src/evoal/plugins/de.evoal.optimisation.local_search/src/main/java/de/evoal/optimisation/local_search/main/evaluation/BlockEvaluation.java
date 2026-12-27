package de.evoal.optimisation.local_search.main.evaluation;

import java.util.function.BiPredicate;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.languages.AttributeEvaluator;

import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.fitness.Evaluator;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.steps.EvaluateCandidates;
import de.evoal.optimisation.api.steps.FitnessCalculation;
import de.evoal.optimisation.api.steps.SearchState;

import de.evoal.optimisation.local_search.api.evaluation.NeighbourEvaluation;

/**
 * Evaluates the offered neighbours in blocks of {@code 'block-size'} neighbours until one is
 *   acceptable ({@link EvaluateCandidates#inBlocks}). The neighbours of a block after the
 *   accepted one are discarded and get the individual property
 *   {@value EvaluateCandidates#DISCARDED}, which the component defines when it is created, in
 *   the definition phase of the run.
 */
@Dependent
@Named("de.evoal.optimisation.local_search.optimisation.block-evaluation")
public class BlockEvaluation implements NeighbourEvaluation {
    /**
     * The largest number of neighbours evaluated together.
     */
    private int blockSize;

    @Inject
    private AttributeEvaluator evaluator;

    /**
     * Defines the property of the discarded neighbours.
     */
    @Inject
    private ExecutionRecorder recorder;

    @Override
    public FitnessCalculation evaluationStep(final Evaluator candidateEvaluator,
                                             final BiPredicate<SearchState, Candidate> acceptable) {
        return EvaluateCandidates.inBlocks(candidateEvaluator, blockSize, acceptable);
    }

    @Override
    public BlockEvaluation init(final EObject configuration) {
        blockSize = evaluator.attributeToInteger(configuration, "block-size");
        EvaluateCandidates.defineDiscarded(recorder);

        return this;
    }
}
