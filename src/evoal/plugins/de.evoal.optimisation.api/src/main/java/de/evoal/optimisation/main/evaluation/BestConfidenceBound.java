package de.evoal.optimisation.main.evaluation;

import java.util.Optional;
import java.util.OptionalDouble;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;

import de.evoal.optimisation.api.evaluation.BestSoFarRule;
import de.evoal.optimisation.api.fitness.Evaluation;
import de.evoal.optimisation.api.fitness.FitnessBound;

/**
 * The best candidate so far is the candidate with the best confidence bound of its latest
 *   evaluation ({@link Evaluation#bound()}), among the candidates with at least
 *   {@code minimum-samples} samples (DL type {@code 'best-confidence-bound'}).
 */
@Dependent
@Named("de.evoal.optimisation.core.best-confidence-bound")
public class BestConfidenceBound implements BestSoFarRule {
    @Inject
    private AttributeEvaluator evaluator;

    /**
     * The number of samples a candidate needs to compete, at least two.
     */
    private int minimumSamples;

    /**
     * The number of standard errors that are added to the fitness.
     */
    private double weight;

    /**
     * Creates a rule whose configuration is read in {@link #init(EObject)}.
     */
    public BestConfidenceBound() {
    }

    /**
     * Creates a configured rule, e.g., for tests.
     *
     * @param weight The number of standard errors that are added to the fitness.
     * @param minimumSamples The number of samples a candidate needs to compete, at least two.
     */
    public BestConfidenceBound(final double weight, final int minimumSamples) {
        this.weight = weight;
        this.minimumSamples = minimumSamples;
    }

    @Override
    public OptionalDouble boundWeight() {
        return OptionalDouble.of(weight);
    }

    @Override
    public boolean followsEstimates() {
        return true;
    }

    @Override
    public BestSoFarRule init(final EObject configuration) {
        weight = evaluator.attributeToDouble(configuration, "weight");
        minimumSamples = evaluator.attributeToInteger(configuration, "minimum-samples");

        return this;
    }

    @Override
    public Optional<OptimisationValue> rankingValue(final Evaluation evaluation) {
        final FitnessBound bound = evaluation.bound();
        final boolean hasEnoughSamples = evaluation.samples().size() >= minimumSamples;
        if(bound == null || !hasEnoughSamples) {
            return Optional.empty();
        }

        final OptimisationValue value = bound.value();

        return Optional.of(value);
    }
}
