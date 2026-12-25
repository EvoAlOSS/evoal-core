package de.evoal.pipeline.impl.components.benchmarks;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.NonNull;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.math.EvoalMath;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.pipeline.api.model.CalculatingComponent;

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
        int counter = 1;

        for(final EStructuralFeature feat : getReads()) {
            double read_i = obj.eGetAsDouble(feat);

            value += EvoalMath.square(read_i) * counter++;
        }


        obj.eSet(getWrites().iterator().next(), value);

        return obj;
    }
}