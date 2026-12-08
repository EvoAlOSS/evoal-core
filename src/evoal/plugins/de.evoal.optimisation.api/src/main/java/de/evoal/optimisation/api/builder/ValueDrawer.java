package de.evoal.optimisation.api.builder;

import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

import lombok.NonNull;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;

import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.ecore.misc.EClassifierHelper;

/**
 * Draws a random value for an attribute: a real number uniformly within its boundaries, an
 *   integer uniformly among the integers within its boundaries, a boolean and an enum literal
 *   uniformly. A side without boundary uses the range of the attribute's type. The draws are the
 *   ones the random population made for tabular search spaces before models were supported, so
 *   the same seed gives the same tabular candidates.
 */
public final class ValueDrawer {
    /**
     * The boundaries of the numeric attributes.
     */
    private final FeatureBoundaries boundaries;

    /**
     * @param boundaries The boundaries of the numeric attributes.
     */
    public ValueDrawer(final @NonNull FeatureBoundaries boundaries) {
        this.boundaries = boundaries;
    }

    /**
     * Draws a value for the attribute. The attribute has to pass {@link #problemOf}.
     *
     * @param attribute The attribute.
     * @param randomness The source of the random numbers.
     * @return The value, of the Java type of the attribute.
     */
    public Object draw(final @NonNull EAttribute attribute, final @NonNull RandomGenerator randomness) {
        final EClassifier type = attribute.getEType();

        if(EClassifierHelper.isBoolean(type)) {
            return randomness.nextBoolean();
        }

        if(type instanceof EEnum eEnum) {
            return drawLiteral(eEnum, randomness);
        }

        final FeatureBoundaries.Boundaries bounds = boundaries.get(attribute);

        if(EClassifierHelper.isDouble(type)) {
            final double lower = bounds.lower().doubleValue();
            final double upper = bounds.upper().doubleValue();

            // interpolation does not overflow, even for the full range of double
            final double ratio = randomness.nextDouble();

            return ratio * upper + (1.0 - ratio) * lower;
        }

        // integer: the bounds are within the int range, so long arithmetic cannot overflow
        final long lower = lowestInteger(bounds);
        final long upper = highestInteger(bounds);

        return (int) randomness.nextLong(lower, upper + 1);
    }

    private static Object drawLiteral(final EEnum eEnum, final RandomGenerator randomness) {
        final List<EEnumLiteral> literals = eEnum.getELiterals();
        final int numberOfLiterals = literals.size();
        final int index = randomness.nextInt(numberOfLiterals);

        return literals.get(index)
                       .getInstance();
    }

    private static long highestInteger(final FeatureBoundaries.Boundaries bounds) {
        final long upper = bounds.upper().longValue();

        return bounds.upperIncluded() ? upper : upper - 1;
    }

    private static long lowestInteger(final FeatureBoundaries.Boundaries bounds) {
        final long lower = bounds.lower().longValue();

        return bounds.lowerIncluded() ? lower : lower + 1;
    }

    /**
     * @param lower The lowest value.
     * @param upper The highest value.
     * @param current The value that is not drawn.
     * @param randomness The source of the random numbers.
     * @return A value drawn uniformly from the other values, the current one if there is no other.
     */
    public static long drawOther(final long lower,
                                 final long upper,
                                 final long current,
                                 final @NonNull RandomGenerator randomness) {
        if(current < lower || current > upper) {
            return randomness.nextLong(lower, upper + 1);
        }

        if(lower == upper) {
            return current;
        }

        final long drawn = randomness.nextLong(lower, upper);

        return drawn < current ? drawn : drawn + 1;
    }

    /**
     * Draws a value other than the current one for the attribute, which has to pass
     *   {@link #problemOf}. An attribute with a single possible value keeps it. A real attribute
     *   gets any value, since it practically never gets the same one again.
     *
     * @param attribute The attribute.
     * @param current The current value.
     * @param randomness The source of the random numbers.
     * @return The value, of the Java type of the attribute.
     */
    public Object drawOther(final @NonNull EAttribute attribute,
                            final @NonNull Object current,
                            final @NonNull RandomGenerator randomness) {
        final EClassifier type = attribute.getEType();

        if(EClassifierHelper.isBoolean(type)) {
            return !((Boolean) current);
        }

        if(type instanceof EEnum eEnum) {
            final List<EEnumLiteral> literals = eEnum.getELiterals();
            final int position = positionOf(current, literals);
            final int other = (int) drawOther(0, literals.size() - 1, position, randomness);

            return literals.get(other)
                           .getInstance();
        }

        if(EClassifierHelper.isInteger(type)) {
            final FeatureBoundaries.Boundaries bounds = boundaries.get(attribute);
            final long lower = lowestInteger(bounds);
            final long upper = highestInteger(bounds);

            return (int) drawOther(lower, upper, (Integer) current, randomness);
        }

        return draw(attribute, randomness);
    }

    private static int positionOf(final Object literal, final List<EEnumLiteral> literals) {
        return literals.stream()
                       .map(EEnumLiteral::getInstance)
                       .toList()
                       .indexOf(literal);
    }

    /**
     * @return Why no value can be drawn for the attribute, or empty if one can: its type is no
     *   boolean, int, real or enum, or an integer attribute has no integer within its boundaries.
     */
    public Optional<String> problemOf(final @NonNull EAttribute attribute) {
        final EClassifier type = attribute.getEType();
        final String name = attribute.getName();
        final boolean isDrawable = EClassifierHelper.isBoolean(type)
                                   || EClassifierHelper.isDouble(type)
                                   || EClassifierHelper.isInteger(type)
                                   || type instanceof EEnum;
        if(!isDrawable) {
            final String typeName = type.getName();

            return Optional.of("'" + name + "' has the type " + typeName + ", for which no random value can be drawn");
        }

        if(type instanceof EEnum eEnum && eEnum.getELiterals().isEmpty()) {
            return Optional.of("'" + name + "' has an enum without literals");
        }

        if(EClassifierHelper.isInteger(type)) {
            final FeatureBoundaries.Boundaries bounds = boundaries.get(attribute);
            final long lower = lowestInteger(bounds);
            final long upper = highestInteger(bounds);
            if(lower > upper) {
                return Optional.of("'" + name + "' has no valid value");
            }
        }

        return Optional.empty();
    }
}
