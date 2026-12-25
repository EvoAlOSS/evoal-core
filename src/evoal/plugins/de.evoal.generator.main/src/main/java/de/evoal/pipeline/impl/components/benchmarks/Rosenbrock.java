package de.evoal.pipeline.impl.components.benchmarks;

import java.util.Iterator;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.NonNull;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.math.EvoalMath;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.pipeline.api.model.CalculatingComponent;

/**
 * The benchmark {@code rosenbrock}: the chained Rosenbrock function of the read values, written into the one
 *   written data.
 */
@Dependent
@Named("de.evoal.pipeline.benchmarks.rosenbrock")
public class Rosenbrock extends CalculatingComponent {
    @Override
    public @NonNull TypedEObject apply(final @NonNull TypedEObject obj) {
        double value = 0.0;

        final Iterator<EStructuralFeature> iter = getReads().iterator();
        EStructuralFeature ps_i = iter.next();

        while(iter.hasNext()) {
            final EStructuralFeature ps_n = iter.next();

            double read_i = obj.eGetAsDouble(ps_i);
            double read_n = obj.eGetAsDouble(ps_n);

            final double valley = read_n - EvoalMath.square(read_i);
            final double offset = 1 - read_i;
            value += 100 * EvoalMath.square(valley) + EvoalMath.square(offset);
            ps_i = ps_n;
        }

        obj.eSet(getWrites().iterator().next(), value);

        return obj;
    }
}
