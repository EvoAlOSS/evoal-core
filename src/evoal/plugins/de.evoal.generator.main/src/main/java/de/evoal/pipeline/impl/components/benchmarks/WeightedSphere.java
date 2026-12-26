package de.evoal.pipeline.impl.components.benchmarks;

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
 * The benchmark {@code 'weighted-sphere'}: the sum of i times the square of the i-th read value, written into
 *   the one written data.
 */
@Dependent
@Named("de.evoal.pipeline.benchmarks.weighted-sphere")
public class WeightedSphere extends CalculatingComponent {
    @Override
    public @NonNull TypedEObject apply(final @NonNull TypedEObject obj) {
        double value = 0.0;
        int i = 1;

        for(final EStructuralFeature variable : getReads()) {
            final double x = obj.eGetAsDouble(variable);

            value += i * EvoalMath.square(x);
            ++i;
        }

        obj.eSet(getWrites().getFirst(), value);

        return obj;
    }

    /**
     * @throws InitializationException if the benchmark reads no value, does not write exactly one value, or reads or
     *   writes the data of an enum or structured data.
     */
    @Override
    public PipelineComponentImpl init(final EObject configuration) throws InitializationException {
        super.init(configuration);
        BenchmarkCounts.WEIGHTED_SPHERE.check(this);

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
