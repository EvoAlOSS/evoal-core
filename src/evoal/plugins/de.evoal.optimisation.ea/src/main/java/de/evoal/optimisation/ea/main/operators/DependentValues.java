package de.evoal.optimisation.ea.main.operators;

import java.util.List;
import java.util.random.RandomGenerator;
import java.util.stream.IntStream;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.info.FeatureBoundaries.Boundaries;
import de.evoal.core.api.ecore.misc.EClassifierHelper;

import de.evoal.optimisation.api.builder.AttributeSlots.Slot;
import de.evoal.optimisation.api.builder.ValueDrawer;
import de.evoal.optimisation.ea.api.genotype.ModelGenes;

/**
 * What a mutation does with the numbers of an object whose boundaries follow the data that the object
 *   refers to ({@code @WithinBoundariesOf} with {@code self}), when it gives the object other data (DL
 *   enumeration {@code 'dependent-values'}).
 */
public enum DependentValues {
    /**
     * A number outside the new boundaries is drawn again, one that fits is kept.
     */
    REDRAW("redraw"),

    /**
     * A number keeps its relative position between the boundaries.
     */
    RESCALE("rescale"),

    /**
     * The mutation keeps the numbers, and the boundary handling of the algorithm brings them back.
     */
    BOUNDARY_HANDLING("boundary-handling");

    /**
     * The name of the literal in the DL.
     */
    private final String literal;

    DependentValues(final String literal) {
        this.literal = literal;
    }

    private static boolean isWithin(final Number value, final Boundaries bounds) {
        final double number = value.doubleValue();

        return number >= bounds.lower().doubleValue() && number <= bounds.upper().doubleValue();
    }

    /**
     * @param literal The name of a literal of the DL enumeration {@code 'dependent-values'}.
     * @return What the mutation does with the dependent numbers.
     * @throws IllegalArgumentException if the literal is unknown.
     */
    public static DependentValues of(final String literal) {
        for(final DependentValues candidate : values()) {
            if(candidate.literal.equals(literal)) {
                return candidate;
            }
        }

        throw new IllegalArgumentException("Unknown dependent values '" + literal + "'.");
    }

    /**
     * @param value A number within the old boundaries.
     * @param before The old inclusive boundaries.
     * @param after The new inclusive boundaries.
     * @return The number at the same relative position between the new boundaries, the middle of them if the
     *   old ones allow a single value.
     */
    static double rescaled(final double value, final Boundaries before, final Boundaries after) {
        final double position = positionOf(value, before);
        final double lower = after.lower().doubleValue();
        final double upper = after.upper().doubleValue();
        final double rescaled = position * upper + (1.0 - position) * lower;

        // rounding may leave the number an ulp outside
        return Math.clamp(rescaled, lower, upper);
    }

    /**
     * @return The relative position of the number between the boundaries, from 0 to 1.
     */
    private static double positionOf(final double value, final Boundaries bounds) {
        final double lower = bounds.lower().doubleValue();
        final double upper = bounds.upper().doubleValue();
        if(lower == upper) {
            return 0.5;
        }

        // the range of very large boundaries is no double, half of it is
        final double range = upper - lower;
        final double position = Double.isInfinite(range) ? (value / 2.0 - lower / 2.0) / (upper / 2.0 - lower / 2.0)
                                                         : (value - lower) / range;

        return Math.clamp(position, 0.0, 1.0);
    }

    /**
     * Gives the object of a reference other data and treats the numbers whose boundaries follow it.
     *
     * @param reference The slot of the reference.
     * @param data The new data.
     * @param context The context of the models.
     * @param random The random numbers of the mutation.
     */
    void setReference(final Slot reference, final EStructuralFeature data, final ModelGenes.Context context,
                      final RandomGenerator random) {
        final EObject object = reference.object();
        final EClass type = object.eClass();
        final EStructuralFeature feature = reference.attribute();
        final ValueDrawer values = context.values();
        final List<EAttribute> dependents = values.dependentsOf(type, feature)
                                                  .stream()
                                                  .filter(attribute -> !context.types().isOptional(attribute)
                                                                       || object.eIsSet(attribute))
                                                  .toList();
        final Object current = reference.get();
        final boolean keepsNumbers = this == BOUNDARY_HANDLING || data.equals(current);
        if(keepsNumbers) {
            reference.set(data);
            return;
        }

        final List<Boundaries> before = dependents.stream()
                                                  .map(attribute -> values.boundariesOf(object, attribute))
                                                  .toList();
        reference.set(data);

        for(int i = 0; i < dependents.size(); ++i) {
            final EAttribute attribute = dependents.get(i);
            final Boundaries old = before.get(i);
            for(final Slot slot : slotsOf(object, attribute)) {
                treat(slot, old, values, random);
            }
        }
    }

    /**
     * @return The values of the attribute in the object, one slot per element of an array.
     */
    private static List<Slot> slotsOf(final EObject object, final EAttribute attribute) {
        if(!attribute.isMany()) {
            return List.of(new Slot(object, attribute, -1));
        }

        final List<?> elements = (List<?>) object.eGet(attribute);

        final int numberOfElements = elements.size();

        return IntStream.range(0, numberOfElements)
                        .mapToObj(index -> new Slot(object, attribute, index))
                        .toList();
    }

    /**
     * Treats a number after its object got other data.
     */
    private void treat(final Slot slot, final Boundaries before, final ValueDrawer values,
                       final RandomGenerator random) {
        final EObject object = slot.object();
        final EStructuralFeature attribute = slot.attribute();
        final Boundaries after = values.boundariesOf(object, attribute);
        final Number value = (Number) slot.get();

        if(this == RESCALE) {
            final double old = value.doubleValue();
            final double rescaled = rescaled(old, before, after);
            final EClassifier type = attribute.getEType();
            final Object number = toNumber(rescaled, type);
            slot.set(number);
        } else if(!isWithin(value, after)) {
            final Object drawn = values.draw(object, attribute, random);
            slot.set(drawn);
        }
    }

    private static Object toNumber(final double value, final EClassifier type) {
        // the boundaries of an int are whole numbers in the range of int, so its rounded value keeps them
        if(EClassifierHelper.isInteger(type)) {
            return (int) Math.round(value);
        }

        return value;
    }

    @Override
    public String toString() {
        return literal;
    }
}
