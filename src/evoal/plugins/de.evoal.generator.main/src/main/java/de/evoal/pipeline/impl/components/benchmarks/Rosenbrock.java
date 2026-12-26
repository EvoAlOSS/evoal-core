package de.evoal.pipeline.impl.components.benchmarks;

import java.util.Iterator;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.NonNull;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.math.EvoalMath;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.api.model.CalculatingComponent;
import de.evoal.pipeline.api.model.PipelineComponentImpl;

/**
 * The benchmark {@code rosenbrock}: the chained Rosenbrock function of the n >= 2 read values, written into the one
 *   written data.
 */
@Dependent
@Named("de.evoal.pipeline.benchmarks.rosenbrock")
public class Rosenbrock extends CalculatingComponent {
    @Override
    public @NonNull TypedEObject apply(final @NonNull TypedEObject obj) {
        double value = 0.0;

        final Iterator<EStructuralFeature> variables = getReads().iterator();
        EStructuralFeature variable = variables.next();

        while(variables.hasNext()) {
            final EStructuralFeature nextVariable = variables.next();

            final double x = obj.eGetAsDouble(variable);
            final double nextX = obj.eGetAsDouble(nextVariable);

            final double valley = nextX - EvoalMath.square(x);
            final double offset = 1 - x;
            value += 100 * EvoalMath.square(valley) + EvoalMath.square(offset);
            variable = nextVariable;
        }

        obj.eSet(getWrites().iterator().next(), value);

        return obj;
    }

    /**
     * @throws InitializationException if the benchmark reads fewer than two values, does not write exactly one value,
     *   or reads or writes the data of an enum or structured data.
     */
    @Override
    public PipelineComponentImpl init(final EObject configuration) throws InitializationException {
        super.init(configuration);
        BenchmarkCounts.ROSENBROCK.check(this);

        return this;
    }

    /**
     * {@inheritDoc}
     * <p>
     * The benchmark has no state and changes only the row.
     */
    @Override
    public boolean isThreadSafe() {
        return true;
    }
}
