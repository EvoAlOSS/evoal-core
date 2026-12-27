package de.evoal.optimisation.main.fitness;

import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.ecore.misc.EClassifierHelper;
import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.api.utils.Requirements;
import de.evoal.languages.interpreter.numeric.NumericConversions;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;
import de.evoal.models.v202704.optimisation.execution.impl.OptimisationFunctionImpl;

import de.evoal.optimisation.api.evaluation.EvaluationSource;
import de.evoal.optimisation.api.evaluation.EvaluationSourceProvider;
import de.evoal.optimisation.api.evaluation.WrappingFunction;

/**
 * An optimisation function with noise (DL type {@code 'noisy-function'}): evaluates the
 *   wrapped function and adds Gaussian noise to every objective, {@code v + e}
 *   ({@code additive}) or {@code v * (1 + e)} ({@code multiplicative}), with e drawn from a
 *   normal distribution with mean 0 and the configured standard deviation.
 * <p>
 * The noise comes from the task stream of the evaluation ({@link RandomService#taskRandom}),
 *   so it depends only on the seed, the run and the index of the evaluation. The function
 *   is thread-safe iff the wrapped function is, and it reports the source of the wrapped
 *   function (real or surrogate).
 */
@Dependent
@Named("de.evoal.optimisation.core.noisy-function")
public class NoisyFunction extends OptimisationFunctionImpl implements EvaluationSourceProvider, WrappingFunction {
    /**
     * The name of the task stream.
     */
    private static final String STREAM = "de.evoal.optimisation.core.noisy-function";

    /**
     * The function whose objectives get the noise.
     */
    private OptimisationFunction delegate;

    @Inject
    private AttributeEvaluator evaluator;

    @Inject
    private AttributeHelper helper;

    /**
     * Whether the noise scales the objectives instead of adding to them.
     */
    private boolean multiplicative;

    @Inject
    @Named("optimisation-space")
    private Space optimisationSpace;

    @Inject
    private RandomService randomService;

    /**
     * The standard deviation of the noise.
     */
    private double standardDeviation;

    /**
     * The name of the task stream of this instance ({@link RandomService#streamName}).
     */
    private String streamName;

    /**
     * @return The function whose objectives get the noise.
     */
    @Override
    public List<OptimisationFunction> delegates() {
        return List.of(delegate);
    }

    @Override
    public TypedEObject evaluate(final TypedEObject candidate) {
        final TypedEObject exactObjectives = delegate.evaluate(candidate);
        final TypedEObject objectives = new TypedEObject(exactObjectives);
        final RandomGenerator random = randomService.taskRandom(streamName);

        for(final EAttribute objective : objectives.eClass().getEAllAttributes()) {
            final double value = ((Number) objectives.eGet(objective)).doubleValue();
            final double noise = standardDeviation * random.nextGaussian();
            final double noisyValue = multiplicative ? value * (1.0 + noise) : value + noise;
            final EClassifier type = objective.getEType();
            final Object convertedValue = NumericConversions.toType(noisyValue, type);

            objectives.eSet(objective, convertedValue);
        }

        return objectives;
    }

    @Override
    public Set<EvaluationSource> getEvaluationSources() {
        return EvaluationSource.of(delegate);
    }

    @Override
    public NoisyFunction init(final EObject configuration) {
        streamName = RandomService.streamName(STREAM, configuration);

        for(final EStructuralFeature feature : optimisationSpace) {
            final EClassifier type = feature.getEType();
            final boolean isReal = EClassifierHelper.isReal(type);
            final String name = feature.getName();
            Requirements.requireTrue(isReal,
                                     () -> "The objective '" + name + "' of a 'noisy-function' is not real-valued.");
        }

        final EObject functionConfiguration = helper.lookup(configuration, "function");
        delegate = BeanFactory.createComponent(OptimisationFunction.class, functionConfiguration);

        final EEnumLiteral noise = helper.lookup(configuration, "noise");
        final String noiseName = noise.getName();
        multiplicative = "multiplicative".equals(noiseName);
        standardDeviation = evaluator.attributeToDouble(configuration, "standard-deviation");

        return this;
    }

    /**
     * {@inheritDoc}
     * <p>
     * The noise of every evaluation comes from its own task stream, so the function is
     *   thread-safe iff the wrapped function is.
     */
    @Override
    public boolean isThreadSafe() {
        return delegate.isThreadSafe();
    }
}
