package de.evoal.core.api.ecore.info;

import java.util.List;
import java.util.Optional;
import java.util.function.BinaryOperator;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import de.evoal.languages.interpreter.numeric.NumericConversions;
import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.BaseDataDescription;
import de.evoal.languages.v202704.base.definitions.Constrained;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.definitions.EnumDataDescription;
import de.evoal.languages.v202704.base.definitions.RepresentationType;
import de.evoal.languages.v202704.base.definitions.TypedBaseDataDescription;
import de.evoal.languages.v202704.base.expressions.Instance;

/**
 * Extracts the boundaries of a data description from its {@code @LowerBoundary} and
 *   {@code @UpperBoundary} constraints (types of the DL module {@code de.evoal.core.constraints}).
 *   Annotations of the data description and of its data type are considered. Other
 *   annotations are ignored.
 *
 * The extractor works on the parsed model and is used while creating the space classes and
 *   the classes of DL types.
 */
@Slf4j
public final class BoundaryExtractor {
    /**
     * Name of the DL module that defines the boundary constraints.
     */
    public static final String CONSTRAINTS_MODULE = "de.evoal.core.constraints";

    public static final String LOWER_BOUNDARY = "LowerBoundary";
    public static final String UPPER_BOUNDARY = "UpperBoundary";

    /**
     * A single bound.
     *
     * @param value The bound.
     * @param inclusive If the bound itself is a valid value.
     */
    public record Bound(double value, boolean inclusive) {}

    /**
     * The extracted boundaries. A missing side is unbounded.
     */
    public record Extracted(Optional<Bound> lower, Optional<Bound> upper) {
        public boolean isEmpty() {
            return lower.isEmpty() && upper.isEmpty();
        }
    }

    private BoundaryExtractor() {
    }

    /**
     * Extracts the boundaries of the given data description: its own boundaries and those of
     *   its data type or enum, the tighter one on each side. The representation belongs to the data,
     *   so one type serves real and integer data: for integer data, the boundaries of the type
     *   are rounded inwards to whole numbers, e.g. {@code -273.15} to {@code -273} (inclusive),
     *   which allows the same integers. The data's own boundaries are not rounded, since they
     *   are written for that data.
     *
     * @throws IllegalStateException if the boundaries contradict each other.
     */
    public static Extracted extract(final @NonNull DataDescription description) {
        final String subject = "data '" + description.getName() + "'";
        final Extracted own = extract(description.getConstraints(), subject);
        final Constrained type = typeOf(description);
        if(type == null) {
            return own;
        }

        final Extracted ofType = extract(type.getConstraints(), subject);
        final boolean isInteger = ((BaseDataDescription) description).getRepresentation() == RepresentationType.INTEGER;
        final Extracted forData = isInteger ? toWholeNumbers(ofType) : ofType;

        return tighter(own, forData, subject);
    }

    /**
     * Extracts the boundaries of the given attribute of a DL type.
     *
     * @throws IllegalStateException if the boundaries contradict each other.
     */
    public static Extracted extract(final @NonNull AttributeDefinition attribute) {
        return extract(attribute.getConstraints(), "attribute '" + attribute.getName() + "'");
    }

    /**
     * Extracts the boundaries from the given constraints.
     *
     * @param constraints The constraints of the element.
     * @param subject The element in messages, e.g. {@code data 'x'}.
     * @throws IllegalStateException if the boundaries contradict each other.
     */
    private static Extracted extract(final List<Instance> constraints, final String subject) {
        Optional<Bound> lower = Optional.empty();
        Optional<Bound> upper = Optional.empty();

        for(final Instance instance : ConstraintAnnotations.annotationsOf(constraints, LOWER_BOUNDARY)) {
            final Bound bound = toBound(instance, subject);
            lower = Optional.of(lower.map(b -> tighterLower(b, bound)).orElse(bound));
        }

        for(final Instance instance : ConstraintAnnotations.annotationsOf(constraints, UPPER_BOUNDARY)) {
            final Bound bound = toBound(instance, subject);
            upper = Optional.of(upper.map(b -> tighterUpper(b, bound)).orElse(bound));
        }

        requireConsistent(lower, upper, subject);

        return new Extracted(lower, upper);
    }

    private static void requireConsistent(final Optional<Bound> lower, final Optional<Bound> upper,
                                          final String subject) {
        if(lower.isEmpty() || upper.isEmpty()) {
            return;
        }

        final Bound l = lower.get();
        final Bound u = upper.get();
        final boolean sameValueOneExcluded = l.value() == u.value() && !(l.inclusive() && u.inclusive());
        if(l.value() > u.value() || sameValueOneExcluded) {
            throw new IllegalStateException("The boundaries of " + subject
                                            + " are contradicting: lower " + l + ", upper " + u + ".");
        }
    }

    /**
     * @return The tighter boundary of both on each side.
     * @throws IllegalStateException if the result contradicts itself.
     */
    private static Extracted tighter(final Extracted first, final Extracted second, final String subject) {
        final Optional<Bound> lower = tighter(first.lower(), second.lower(), BoundaryExtractor::tighterLower);
        final Optional<Bound> upper = tighter(first.upper(), second.upper(), BoundaryExtractor::tighterUpper);
        requireConsistent(lower, upper, subject);

        return new Extracted(lower, upper);
    }

    private static Optional<Bound> tighter(final Optional<Bound> first, final Optional<Bound> second,
                                           final BinaryOperator<Bound> choice) {
        if(first.isEmpty()) {
            return second;
        }
        if(second.isEmpty()) {
            return first;
        }

        final Bound chosen = choice.apply(first.get(), second.get());

        return Optional.of(chosen);
    }

    private static Bound tighterLower(final Bound a, final Bound b) {
        if(a.value() != b.value()) {
            return a.value() > b.value() ? a : b;
        }

        return a.inclusive() ? b : a;
    }

    private static Bound tighterUpper(final Bound a, final Bound b) {
        if(a.value() != b.value()) {
            return a.value() < b.value() ? a : b;
        }

        return a.inclusive() ? b : a;
    }

    private static Bound toBound(final Instance instance, final String subject) {
        final Object boundary = ConstraintAnnotations.valueOf(instance, "boundary");
        if(boundary == null) {
            throw new IllegalStateException("Boundary constraint of " + subject + " has no 'boundary'.");
        }

        final double value;
        try {
            value = NumericConversions.toDouble(boundary);
        } catch(final IllegalArgumentException e) {
            throw new IllegalStateException("Boundary of " + subject + " is not a number: " + e.getMessage(), e);
        }

        final Object inclusive = ConstraintAnnotations.valueOf(instance, "inclusive");
        return new Bound(value, inclusive == null || Boolean.TRUE.equals(inclusive));
    }

    /**
     * @return The boundaries rounded inwards to the nearest whole numbers, both inclusive.
     */
    static Extracted toWholeNumbers(final Extracted boundaries) {
        final Optional<Bound> lower = boundaries.lower()
                                                .map(BoundaryExtractor::wholeLower);
        final Optional<Bound> upper = boundaries.upper()
                                                .map(BoundaryExtractor::wholeUpper);

        return new Extracted(lower, upper);
    }

    /**
     * @return The data type or the enum of the data, {@code null} if it has none.
     */
    private static Constrained typeOf(final DataDescription description) {
        return switch(description) {
            case TypedBaseDataDescription typed -> typed.getType();
            case EnumDataDescription enumData -> enumData.getType();
            default -> null;
        };
    }

    private static Bound wholeLower(final Bound bound) {
        final double rounded = Math.ceil(bound.value());
        final boolean excludesRounded = rounded == bound.value() && !bound.inclusive();
        final double smallest = excludesRounded ? rounded + 1.0 : rounded;

        return new Bound(smallest, true);
    }

    private static Bound wholeUpper(final Bound bound) {
        final double rounded = Math.floor(bound.value());
        final boolean excludesRounded = rounded == bound.value() && !bound.inclusive();
        final double largest = excludesRounded ? rounded - 1.0 : rounded;

        return new Bound(largest, true);
    }
}
