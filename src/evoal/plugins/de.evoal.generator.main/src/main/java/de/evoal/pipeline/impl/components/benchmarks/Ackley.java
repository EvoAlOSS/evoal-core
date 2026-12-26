package de.evoal.pipeline.impl.components.benchmarks;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.math.EvoalMath;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.api.model.CalculatingComponent;
import de.evoal.pipeline.api.model.PipelineComponentImpl;

/**
 * The benchmark {@code ackley}: the Ackley function of the read values with the parameters a, b and c,
 *   written into the one written data.
 */
@Dependent
@Named("de.evoal.pipeline.benchmarks.ackley")
@Slf4j
public class Ackley extends CalculatingComponent {
    private double a = 20;

    private double b = 0.2;

    private double c = 6.283185307179586;

    @Inject
    private AttributeEvaluator evaluator;

    @Override
    public @NonNull TypedEObject apply(final @NonNull TypedEObject obj) {

        final double n = getReads().size();

        double sum1 = 0.0;
        double sum2 = 0.0;

        for(final EStructuralFeature variable : getReads()) {
            final double x = obj.eGetAsDouble(variable);

            sum1 += EvoalMath.square(x);
            sum2 += EvoalMath.cos(c * x);
        }

        final double value = -a * EvoalMath.exp(-b * Math.sqrt((1 / n) * sum1)) - EvoalMath.exp((1 / n) * sum2)
                             + a + Math.E;

        obj.eSet(getWrites().iterator().next(), value);

        return obj;
    }

    /**
     * @throws InitializationException if the benchmark reads no value, does not write exactly one value, or reads or
     *   writes the data of an enum or structured data.
     */
    @Override
    public PipelineComponentImpl init(final EObject instance) throws InitializationException {
        super.init(instance);
        BenchmarkCounts.ACKLEY.check(this);

        a = evaluator.attributeToDouble(instance, "a");
        b = evaluator.attributeToDouble(instance, "b");
        c = evaluator.attributeToDouble(instance, "c");

        log.info("Creating Ackley function with parameter a={}, b={} and c={}.", a, b, c);

        return this;
    }

    /**
     * {@inheritDoc}
     * <p>
     * The benchmark only reads its parameters, which {@code init} sets, and changes only the row.
     */
    @Override
    public boolean isThreadSafe() {
        return true;
    }
}
