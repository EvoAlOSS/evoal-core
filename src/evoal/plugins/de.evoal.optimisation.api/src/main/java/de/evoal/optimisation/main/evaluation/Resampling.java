package de.evoal.optimisation.main.evaluation;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;

import de.evoal.optimisation.api.evaluation.BestSoFarRule;
import de.evoal.optimisation.api.evaluation.SampleAggregation;

/**
 * Every new candidate is evaluated {@code samples} times, and its objectives are aggregated
 *   (DL type {@code 'resampling'}).
 */
@Dependent
@Named("de.evoal.optimisation.core.resampling")
public class Resampling extends AbstractSampledEvaluation {
    /**
     * Creates a strategy whose configuration is read in {@link #init(EObject)}.
     */
    public Resampling() {
    }

    /**
     * Creates a configured strategy that chooses the best record as the best candidate so
     *   far, e.g., for tests.
     *
     * @param samples The number of evaluations of a new candidate.
     * @param aggregation How the samples are aggregated.
     */
    public Resampling(final int samples, final SampleAggregation aggregation) {
        this(samples, aggregation, BestRecord.INSTANCE);
    }

    /**
     * Creates a configured strategy, e.g., for tests.
     *
     * @param samples The number of evaluations of a new candidate.
     * @param aggregation How the samples are aggregated.
     * @param bestSoFar How the best candidate so far is chosen.
     */
    public Resampling(final int samples, final SampleAggregation aggregation, final BestSoFarRule bestSoFar) {
        super(samples, aggregation, bestSoFar);
    }

    @Override
    public boolean reEvaluates() {
        return false;
    }
}
