package de.evoal.optimisation.main.evaluation;

import java.util.Optional;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;

import de.evoal.optimisation.api.evaluation.BestSoFarRule;
import de.evoal.optimisation.api.fitness.Evaluation;

/**
 * The best candidate so far is the candidate with the best optimisation value of its latest
 *   evaluation, among the candidates with at least {@code minimum-samples} samples (DL type
 *   {@code 'best-current-estimate'}).
 */
@Dependent
@Named("de.evoal.optimisation.core.best-current-estimate")
public class BestCurrentEstimate implements BestSoFarRule {
    @Inject
    private AttributeEvaluator evaluator;

    /**
     * The number of samples a candidate needs to compete.
     */
    private int minimumSamples;

    /**
     * Creates a rule whose configuration is read in {@link #init(EObject)}.
     */
    public BestCurrentEstimate() {
    }

    /**
     * Creates a configured rule, e.g., for tests.
     *
     * @param minimumSamples The number of samples a candidate needs to compete.
     */
    public BestCurrentEstimate(final int minimumSamples) {
        this.minimumSamples = minimumSamples;
    }

    @Override
    public boolean followsEstimates() {
        return true;
    }

    @Override
    public BestSoFarRule init(final EObject configuration) {
        minimumSamples = evaluator.attributeToInteger(configuration, "minimum-samples");

        return this;
    }

    @Override
    public Optional<OptimisationValue> rankingValue(final Evaluation evaluation) {
        final boolean hasEnoughSamples = evaluation.samples().size() >= minimumSamples;
        if(!hasEnoughSamples) {
            return Optional.empty();
        }

        final OptimisationValue value = evaluation.value();

        return Optional.of(value);
    }
}
