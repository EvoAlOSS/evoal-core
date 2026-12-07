package de.evoal.optimisation.main.evaluation;

import java.util.Optional;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;

import de.evoal.models.v202704.optimisation.execution.OptimisationValue;

import de.evoal.optimisation.api.evaluation.BestSoFarRule;
import de.evoal.optimisation.api.fitness.Evaluation;

/**
 * The best candidate so far is the member with the best optimisation value ever recorded
 *   (DL type {@code 'best-record'}, the default).
 */
@Dependent
@Named("de.evoal.optimisation.core.best-record")
public class BestRecord implements BestSoFarRule {
    /**
     * The rule without configuration, e.g., for the strategy {@code 'single-evaluation'}.
     */
    public static final BestSoFarRule INSTANCE = new BestRecord();

    @Override
    public boolean followsEstimates() {
        return false;
    }

    @Override
    public BestSoFarRule init(final EObject configuration) {
        return this;
    }

    @Override
    public Optional<OptimisationValue> rankingValue(final Evaluation evaluation) {
        final OptimisationValue value = evaluation.value();

        return Optional.of(value);
    }
}
