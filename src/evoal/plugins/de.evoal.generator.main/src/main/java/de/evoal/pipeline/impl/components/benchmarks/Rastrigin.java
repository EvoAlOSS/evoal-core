package de.evoal.pipeline.impl.components.benchmarks;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.math.EvoalMath;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.api.model.CalculatingComponent;
import de.evoal.pipeline.api.model.PipelineComponentImpl;

/**
 * The benchmark {@code rastrigin}: the Rastrigin function of the read values with the parameter a, written
 *   into the one written data.
 */
@Dependent
@Named("de.evoal.pipeline.benchmarks.rastrigin")
public class Rastrigin extends CalculatingComponent {
    private double a;

    @Inject
    private AttributeEvaluator evaluator;

    @Override
    public @NonNull TypedEObject apply(final @NonNull TypedEObject obj) {

        final double n = getReads().size();
        double value = a * n;

        for(final EStructuralFeature ef : getReads()) {
            double read_i = obj.eGetAsDouble(ef);

            value += (EvoalMath.square(read_i) - a * EvoalMath.cos(2 * Math.PI * read_i));
        }

        obj.eSet(getWrites().getFirst(), value);

        return obj;
    }

    @Override
    public PipelineComponentImpl init(final EObject instance) throws InitializationException {
        super.init(instance);

        a = evaluator.attributeToDouble(instance, "a");

        return this;
    }
}
