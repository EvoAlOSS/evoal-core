package de.evoal.optimisation.main.evaluation;

import jakarta.inject.Inject;

import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.utils.AttributeHelper;

import de.evoal.optimisation.api.evaluation.BestSoFarRule;
import de.evoal.optimisation.api.evaluation.EvaluationStrategy;
import de.evoal.optimisation.api.evaluation.SampleAggregation;

/**
 * Evaluates every new candidate {@code samples} times and aggregates the objectives of the
 *   samples. The subclasses name the DL type and state whether the population is evaluated
 *   again in every iteration.
 */
abstract class AbstractSampledEvaluation implements EvaluationStrategy {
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
    AbstractSampledEvaluation() {
    }

    /**
     * Creates a configured strategy, e.g., for tests.
     *
     * @param samples The number of evaluations of a new candidate.
     * @param aggregation How the samples are aggregated.
     * @param bestSoFar How the best candidate so far is chosen.
     */
    AbstractSampledEvaluation(final int samples, final SampleAggregation aggregation, final BestSoFarRule bestSoFar) {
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

        final EEnumLiteral aggregationLiteral = helper.lookup(configuration, "aggregation");
        aggregation = SampleAggregation.of(aggregationLiteral);

        final EObject bestSoFarConfiguration = helper.lookup(configuration, "best-so-far");
        bestSoFar = BeanFactory.createComponent(BestSoFarRule.class, bestSoFarConfiguration);

        return this;
    }

    @Override
    public int samplesOfNewCandidates() {
        return samples;
    }
}
