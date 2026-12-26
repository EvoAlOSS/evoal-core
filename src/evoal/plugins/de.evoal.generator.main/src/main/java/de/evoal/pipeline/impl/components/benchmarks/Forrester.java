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
 * The one-dimensional Forrester function (DL type {@code forrester}, A. I. J. Forrester,
 *   A. Sóbester, A. J. Keane: Engineering Design via Surrogate Modelling. Wiley, 2008)
 *   f(x) = (6x - 2)^2 sin(12x - 4) on [0, 1]. It has a local minimum near x = 0.14 and the
 *   global minimum f(0.7572) = -6.0207. The benchmark reads x and writes f(x). Values outside
 *   [0, 1] are computed by the same formula.
 */
@Dependent
@Named("de.evoal.pipeline.benchmarks.forrester")
public class Forrester extends CalculatingComponent {
    @Override
    public @NonNull TypedEObject apply(final @NonNull TypedEObject obj) {
        final EStructuralFeature variable = getReads().getFirst();
        final EStructuralFeature written = getWrites().getFirst();
        final double x = obj.eGetAsDouble(variable);
        final double result = value(x);
        obj.eSet(written, result);

        return obj;
    }

    /**
     * @throws InitializationException if the benchmark does not read exactly one variable and write exactly one
     *   value, or reads or writes the data of an enum or structured data.
     */
    @Override
    public PipelineComponentImpl init(final EObject configuration) throws InitializationException {
        super.init(configuration);
        BenchmarkCounts.FORRESTER.check(this);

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

    /**
     * @return f(x) = (6x - 2)^2 sin(12x - 4).
     */
    static double value(final double x) {
        return EvoalMath.square(6.0 * x - 2.0) * EvoalMath.sin(12.0 * x - 4.0);
    }
}
