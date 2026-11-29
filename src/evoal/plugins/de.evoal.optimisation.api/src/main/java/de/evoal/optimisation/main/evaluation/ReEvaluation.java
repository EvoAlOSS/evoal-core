package de.evoal.optimisation.main.evaluation;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.utils.AttributeHelper;

import de.evoal.optimisation.api.evaluation.BestSoFarRule;
import de.evoal.optimisation.api.evaluation.EvaluationStrategy;
import de.evoal.optimisation.api.evaluation.SampleAggregation;

/**
 * Every new candidate is evaluated {@code samples} times; every member of the population is
 *   evaluated once more at the start of every iteration, and its objectives are the aggregate
 *   of all its samples (DL type {@code 're-evaluation'}).
 */
@Dependent
@Named("de.evoal.optimisation.core.re-evaluation")
public class ReEvaluation implements EvaluationStrategy {
    /**
     * How the samples are aggregated.
     */
    private SampleAggregation aggregation;

    /**
     * How the best candidate so far is chosen.
     */
    private BestSoFarRule bestSoFar;

    @Inject
    private AttributeEvaluator evaluator;

    @Inject
    private AttributeHelper helper;

    /**
     * The number of evaluations of a new candidate.
     */
    private int samples;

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
        this.samples = samples;
        this.aggregation = aggregation;
        this.bestSoFar = bestSoFar;
    }

    @Override
    public SampleAggregation aggregation() {
        return aggregation;
    }

    @Override
    public BestSoFarRule bestSoFar() {
        return bestSoFar;
    }

    @Override
    public EvaluationStrategy init(final EObject configuration) {
        samples = evaluator.attributeToInteger(configuration, "samples");
        aggregation = SampleAggregation.of(helper.<EEnumLiteral>lookup(configuration, "aggregation"));

        final EObject bestSoFarConfiguration = helper.lookup(configuration, "best-so-far");
        bestSoFar = BeanFactory.createComponent(BestSoFarRule.class, bestSoFarConfiguration);

        return this;
    }

    @Override
    public boolean reEvaluates() {
        return true;
    }

    @Override
    public int samplesOfNewCandidates() {
        return samples;
    }
}
