package de.evoal.optimisation.main.stopping;

import java.util.OptionalLong;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.optimisation.execution.TerminationCriterion;
import de.evoal.models.v202704.optimisation.execution.impl.TerminationCriterionImpl;
import de.evoal.models.v202704.optimisation.memory.Iteration;

import de.evoal.optimisation.api.run.IterationBudgetReporting;

/**
 * Stops the search when the number of the iteration reaches {@code maximum-iterations} (DL type
 *   {@code 'iteration-count'}). Iteration 0 is the initial population, so the run records the iterations 0
 *   to {@code maximum-iterations}, which is the iteration maximum the criterion reports
 *   ({@link IterationBudgetReporting}).
 */
@Slf4j
@Dependent
@Named("de.evoal.optimisation.core.iteration-count")
public class IterationCountCriterion extends TerminationCriterionImpl implements IterationBudgetReporting {
    @Inject
    private AttributeEvaluator evaluator;

    /**
     * The number of the iteration that stops the search.
     */
    private int maxIterations;

    @Override
    public TerminationCriterion init(final EObject configuration) throws InitializationException {
        maxIterations = evaluator.attributeToInteger(configuration, "maximum-iterations");

        return this;
    }

    /**
     * @return {@code maximum-iterations}, the number of the iteration that stops the search.
     */
    @Override
    public OptionalLong maximumIteration() {
        return OptionalLong.of(maxIterations);
    }

    @Override
    public boolean shouldTerminate(final Iteration iteration) {
        final int number = iteration.getNumber();
        log.debug("Check termination {} >= {}.", number, maxIterations);

        return number >= maxIterations;
    }
}
