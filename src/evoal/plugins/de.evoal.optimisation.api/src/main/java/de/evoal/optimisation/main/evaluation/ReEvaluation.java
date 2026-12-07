package de.evoal.optimisation.main.evaluation;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;

import de.evoal.optimisation.api.evaluation.BestSoFarRule;
import de.evoal.optimisation.api.evaluation.SampleAggregation;

/**
 * Every new candidate is evaluated {@code samples} times. Every member of the population is
 *   evaluated once more at the start of every iteration, and its objectives are the aggregate
 *   of all its samples (DL type {@code 're-evaluation'}).
 */
@Dependent
@Named("de.evoal.optimisation.core.re-evaluation")
public class ReEvaluation extends AbstractSampledEvaluation {
    /**
     * Creates a strategy whose configuration is read in {@link #init(EObject)}.
     */
    public ReEvaluation() {
    }

    /**
     * Creates a configured strategy that chooses the best record as the best candidate so
     *   far, e.g., for tests.
     *
     * @param samples The number of evaluations of a new candidate.
     * @param aggregation How the samples are aggregated.
     */
    public ReEvaluation(final int samples, final SampleAggregation aggregation) {
        this(samples, aggregation, BestRecord.INSTANCE);
    }

    /**
     * Creates a configured strategy, e.g., for tests.
     *
     * @param samples The number of evaluations of a new candidate.
     * @param aggregation How the samples are aggregated.
     * @param bestSoFar How the best candidate so far is chosen.
     */
    public ReEvaluation(final int samples, final SampleAggregation aggregation, final BestSoFarRule bestSoFar) {
        super(samples, aggregation, bestSoFar);
    }

    @Override
    public boolean reEvaluates() {
        return true;
    }
}
