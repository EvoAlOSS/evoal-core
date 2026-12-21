package de.evoal.optimisation.local_search.main.neighbour;

import java.util.Optional;

import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.info.FeatureBoundaries.Boundaries;
import de.evoal.core.api.ecore.misc.EClassifierHelper;
import de.evoal.languages.interpreter.numeric.NumericConversions;

/**
 * Moves the value of a numeric feature by a step and keeps it within the boundaries of the feature.
 */
final class NumberSteps {
    private NumberSteps() {
    }

    /**
     * @return Whether the value is within the boundaries.
     */
    static boolean isWithin(final Boundaries boundaries, final double value) {
        final double lower = boundaries.lower().doubleValue();
        final double upper = boundaries.upper().doubleValue();

        return (boundaries.lowerIncluded() ? lower <= value : lower < value)
            && (boundaries.upperIncluded() ? value <= upper : value < upper);
    }

    /**
     * @return Whether the whole number is within the boundaries.
     */
    static boolean isWithin(final Boundaries boundaries, final long value) {
        final long lower = boundaries.lower().longValue();
        final long upper = boundaries.upper().longValue();

        return (boundaries.lowerIncluded() ? lower <= value : lower < value)
            && (boundaries.upperIncluded() ? value <= upper : value < upper);
    }

    /**
     * Calculates {@code base + direction * step}.
     *
     * @param feature The numeric feature.
     * @param boundaries The boundaries of the feature.
     * @param base The value to start from.
     * @param direction 1 for a step up, -1 for a step down, 0 for no step.
     * @param step The size of the step, in the type of the feature.
     * @return The value in the type of the feature or nothing if it is outside of the boundaries.
     */
    static Optional<Object> move(final EStructuralFeature feature,
                                 final Boundaries boundaries,
                                 final Object base,
                                 final int direction,
                                 final Object step) {
        final EClassifier type = feature.getEType();

        if(EClassifierHelper.isReal(type)) {
            final double stepSize = NumericConversions.toDouble(step);
            final double value = NumericConversions.toDouble(base) + direction * stepSize;
            if(!isWithin(boundaries, value)) {
                return Optional.empty();
            }

            final Object moved = NumericConversions.toType(value, type);

            return Optional.of(moved);
        }

        final long baseValue = NumericConversions.toLong(base);
        final long stepSize = NumericConversions.toLong(step);
        final long change = direction * stepSize;
        final long value;
        try {
            // long arithmetic does not overflow silently like int arithmetic
            value = Math.addExact(baseValue, change);
        } catch(final ArithmeticException e) {
            return Optional.empty();
        }

        if(!isWithin(boundaries, value)) {
            return Optional.empty();
        }

        final Object moved = NumericConversions.toType(value, type);

        return Optional.of(moved);
    }
}
