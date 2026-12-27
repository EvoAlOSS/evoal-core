package de.evoal.optimisation.main.fitness;

import java.util.List;
import java.util.Set;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.cdi.ConfigurationValue;
import de.evoal.languages.v202704.ol.ProblemInstance;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;
import de.evoal.models.v202704.optimisation.execution.impl.OptimisationFunctionImpl;
import de.evoal.models.v202704.optimisation.model.Problem;

import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;
import de.evoal.optimisation.api.evaluation.EvaluationSource;
import de.evoal.optimisation.api.evaluation.EvaluationSourceProvider;
import de.evoal.optimisation.api.evaluation.WrappingFunction;

/**
 * The optimisation function of the problem, as the algorithm names it (DL type
 *   {@code 'problem-function'}). It creates the {@code optimisation-function} of the problem and
 *   evaluates every candidate with it.
 */
@Dependent
@Named("de.evoal.optimisation.core.problem-function")
@Slf4j
public class ProblemOptimisationFunction extends OptimisationFunctionImpl
                                         implements EvaluationSourceProvider, WrappingFunction {
    /**
     * The optimisation function of the problem.
     */
    private OptimisationFunction delegate;

    @Inject
    @ConfigurationValue(entry = OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION, access = "problem")
    private EObject problemConfiguration;

    /**
     * @return The optimisation function of the problem.
     */
    @Override
    public List<OptimisationFunction> delegates() {
        return List.of(delegate);
    }

    @Override
    public TypedEObject evaluate(final TypedEObject candidate) {
        return delegate.evaluate(candidate);
    }

    /**
     * {@inheritDoc}
     * <p>
     * The problem function counts as the function of the problem, e.g. as a surrogate
     *   prediction if the problem maps with a 'surrogate'.
     */
    @Override
    public Set<EvaluationSource> getEvaluationSources() {
        return EvaluationSource.of(delegate);
    }

    @Override
    public OptimisationFunction init(final EObject config) {
        problemConfiguration = ((Problem)problemConfiguration).getOptimisationFunction();
        delegate = BeanFactory.createComponent(OptimisationFunction.class, problemConfiguration);

        return this;
    }

    /**
     * {@inheritDoc}
     * <p>
     * The problem function only delegates, so it is thread-safe iff its delegate is.
     */
    @Override
    public boolean isThreadSafe() {
        return delegate.isThreadSafe();
    }
}
