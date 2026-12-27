package de.evoal.core.api.ecore.info;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.enterprise.context.ApplicationScoped;

import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.util.EcoreUtil;

import de.evoal.languages.interpreter.numeric.NumericConversions;

import de.evoal.core.api.ecore.misc.EClassifierHelper;

/**
 * The boundaries of numeric features. A feature's boundaries come from its boundary annotation
 *   ({@link #annotate}), a side without boundary uses the range of the feature's type. A value
 *   is within the boundaries if it lies between them and equals no excluded bound, and
 *   {@link Boundaries} gives the smallest and largest such values. Code that needs the values
 *   within takes them from there instead of reading the bounds and the flags itself.
 * <p>
 * The boundaries are cached per feature. The cache is safe for several threads, e.g., the
 *   parallel movers of a particle swarm. Features are annotated when their class is built,
 *   before any {@link #get}: a feature annotated after its first {@code get} keeps the cached
 *   boundaries.
 */
@ApplicationScoped
public class FeatureBoundaries {
    /**
     * Boundaries of a numeric feature.
     * <p>
     * A value is within the boundaries if it lies between them and equals no excluded bound. The
     *   methods give the values within for reals ({@link #lowest()}, {@link #highest()},
     *   {@link #contains(double)}, {@link #clamp(double)}), for {@code float} values
     *   ({@link #lowestFloat()}, {@link #highestFloat()}) and for whole numbers
     *   ({@link #lowestWhole()}, {@link #highestWhole()}). A caller that needs a valid value
     *   checks that the lowest is not above the highest one.
     *
     * @param lower The lower bound.
     * @param lowerIncluded If the lower bound itself is a valid value.
     * @param upper The upper bound.
     * @param upperIncluded If the upper bound itself is a valid value.
     */
    public record Boundaries(Number lower, boolean lowerIncluded, Number upper, boolean upperIncluded) {
        /**
         * @param value A real value.
         * @return The value moved onto the nearest real within the boundaries, between
         *   {@link #lowest()} and {@link #highest()}. NaN stays NaN.
         * @throws IllegalArgumentException if no real lies within the boundaries.
         */
        public double clamp(final double value) {
            final double lowest = lowest();
            final double highest = highest();

            return Math.clamp(value, lowest, highest);
        }

        /**
         * @param value A real value.
         * @return {@code true} iff the value is within the boundaries, never for NaN.
         */
        public boolean contains(final double value) {
            final double lowest = lowest();
            final double highest = highest();

            return lowest <= value && value <= highest;
        }

        /**
         * @return The largest real within the boundaries: the upper bound if it is included,
         *   else the next smaller {@code double}.
         */
        public double highest() {
            final double bound = upper.doubleValue();

            return highest(bound, upperIncluded);
        }

        /**
         * @param bound An upper bound.
         * @param included If the bound itself is a valid value.
         * @return The largest real within the bound.
         */
        public static double highest(final double bound, final boolean included) {
            return included ? bound : Math.nextDown(bound);
        }

        /**
         * @return The largest {@code float} within the boundaries, e.g. {@code Math.nextDown(1.0f)} for an
         *   excluded 1.0: the upper bound rounded to a {@code float}, or the next smaller {@code float} if the
         *   rounded bound is not within the boundaries.
         */
        public float highestFloat() {
            final double bound = upper.doubleValue();
            final float rounded = (float) bound;
            final boolean isOutside = upperIncluded ? rounded > bound : rounded >= bound;

            return isOutside ? Math.nextDown(rounded) : rounded;
        }

        /**
         * @return The largest whole number within the boundaries. A bound of an integer type is
         *   taken exactly, a real one is rounded down. An excluded whole bound gives the next
         *   smaller number.
         */
        public long highestWhole() {
            if(isWhole(upper)) {
                final long bound = upper.longValue();

                return upperIncluded ? bound : bound - 1;
            }

            final double bound = upper.doubleValue();

            return (long) highestWhole(bound, upperIncluded);
        }

        /**
         * @param bound An upper bound.
         * @param included If the bound itself is a valid value.
         * @return The largest whole number within the bound, as a {@code double}: the bound
         *   rounded down, one less if it is whole and excluded.
         */
        public static double highestWhole(final double bound, final boolean included) {
            final double rounded = Math.floor(bound);
            final boolean excludesRounded = rounded == bound && !included;

            return excludesRounded ? rounded - 1.0 : rounded;
        }

        /**
         * @return {@code true} iff the bound has an integer type, whose {@code long} value is exact.
         */
        private static boolean isWhole(final Number bound) {
            return bound instanceof Long || bound instanceof Integer || bound instanceof Short || bound instanceof Byte;
        }

        /**
         * @return The smallest real within the boundaries: the lower bound if it is included,
         *   else the next larger {@code double}.
         */
        public double lowest() {
            final double bound = lower.doubleValue();

            return lowest(bound, lowerIncluded);
        }

        /**
         * @param bound A lower bound.
         * @param included If the bound itself is a valid value.
         * @return The smallest real within the bound.
         */
        public static double lowest(final double bound, final boolean included) {
            return included ? bound : Math.nextUp(bound);
        }

        /**
         * @return The smallest {@code float} within the boundaries, e.g. {@code Math.nextUp(0.0f)} for an
         *   excluded 0.0: the lower bound rounded to a {@code float}, or the next larger {@code float} if the
         *   rounded bound is not within the boundaries.
         */
        public float lowestFloat() {
            final double bound = lower.doubleValue();
            final float rounded = (float) bound;
            final boolean isOutside = lowerIncluded ? rounded < bound : rounded <= bound;

            return isOutside ? Math.nextUp(rounded) : rounded;
        }

        /**
         * @return The smallest whole number within the boundaries. A bound of an integer type is
         *   taken exactly, a real one is rounded up. An excluded whole bound gives the next
         *   larger number.
         */
        public long lowestWhole() {
            if(isWhole(lower)) {
                final long bound = lower.longValue();

                return lowerIncluded ? bound : bound + 1;
            }

            final double bound = lower.doubleValue();

            return (long) lowestWhole(bound, lowerIncluded);
        }

        /**
         * @param bound A lower bound.
         * @param included If the bound itself is a valid value.
         * @return The smallest whole number within the bound, as a {@code double}: the bound
         *   rounded up, one more if it is whole and excluded.
         */
        public static double lowestWhole(final double bound, final boolean included) {
            final double rounded = Math.ceil(bound);
            final boolean excludesRounded = rounded == bound && !included;

            return excludesRounded ? rounded + 1.0 : rounded;
        }
    }

    /**
     * Source of the annotation that stores the boundaries of a feature. Its details are
     *   {@link #LOWER}, {@link #LOWER_INCLUSIVE}, {@link #UPPER}, and {@link #UPPER_INCLUSIVE}.
     *   Only the bounded sides are present. The values are stored as literals of the
     *   feature's type.
     */
    public static final String BOUNDARIES_SOURCE = "https://evoal.de/v202704/models/core/boundaries";

    public static final String LOWER = "lower";
    public static final String LOWER_INCLUSIVE = "lowerInclusive";
    public static final String UPPER = "upper";
    public static final String UPPER_INCLUSIVE = "upperInclusive";

    /**
     * The boundaries read so far, per feature.
     */
    private final Map<EStructuralFeature, Boundaries> cache = new ConcurrentHashMap<>();

    /**
     * Sets the boundaries of a feature without annotating it, for tests.
     *
     * @param feature The feature.
     * @param boundaries Its boundaries.
     */
    public void add(final EStructuralFeature feature, final Boundaries boundaries) {
        cache.put(feature, boundaries);
    }

    /**
     * @return {@code true} iff the boundaries of the feature are cached, for tests.
     */
    public boolean contains(final EStructuralFeature feature) {
        return cache.containsKey(feature);
    }

    /**
     * @return The boundary annotation of the feature, if it has one (see {@link #BOUNDARIES_SOURCE}).
     */
    public static Optional<EAnnotation> annotationOf(final EStructuralFeature feature) {
        return AnnotationSources.annotationOf(feature, BOUNDARIES_SOURCE);
    }

    /**
     * @return {@code true} if the feature has a lower boundary in its data description. The range
     *   of the feature's type does not count as a boundary.
     */
    public static boolean hasLower(final EStructuralFeature feature) {
        return hasDetail(feature, LOWER);
    }

    /**
     * @return {@code true} if the feature has an upper boundary in its data description. The range
     *   of the feature's type does not count as a boundary.
     */
    public static boolean hasUpper(final EStructuralFeature feature) {
        return hasDetail(feature, UPPER);
    }

    /**
     * @return {@code true} if the boundary annotation of the feature has the detail.
     */
    private static boolean hasDetail(final EStructuralFeature feature, final String detail) {
        return annotationOf(feature).map(EAnnotation::getDetails)
                                    .filter(details -> details.containsKey(detail))
                                    .isPresent();
    }

    /**
     * @return {@code true} if the feature has a lower and an upper boundary in its data
     *   description. The range of the feature's type does not count as a boundary.
     */
    public static boolean isBounded(final EStructuralFeature feature) {
        return hasLower(feature) && hasUpper(feature);
    }

    /**
     * Returns the boundaries of the feature. They are read from the feature's boundary
     *   annotation (see {@link #annotate}). A side without boundary uses the range of the
     *   feature's type.
     */
    public Boundaries get(final EStructuralFeature feature) {
        return cache.computeIfAbsent(feature, FeatureBoundaries::fromAnnotation);
    }

    /**
     * Attaches the extracted boundaries to the feature. The bounds are converted to the type
     *   of the feature without loss (e.g., a bound of 0.5 for an integer feature is rejected).
     *
     * @throws IllegalStateException if the boundaries cannot be represented by the feature's type.
     */
    public static void annotate(final EStructuralFeature feature, final BoundaryExtractor.Extracted boundaries) {
        if(boundaries.isEmpty()) {
            return;
        }

        if(!NumericConversions.isNumeric(feature.getEType())) {
            throw new IllegalStateException("Boundaries are only supported for numeric data, but data '" + feature.getName() + "' is of type " + feature.getEType().getName() + ".");
        }

        final EAnnotation annotation = EcoreFactory.eINSTANCE.createEAnnotation();
        annotation.setSource(BOUNDARIES_SOURCE);

        boundaries.lower().ifPresent(b -> {
            annotation.getDetails().put(LOWER, toLiteral(feature, b.value()));
            annotation.getDetails().put(LOWER_INCLUSIVE, Boolean.toString(b.inclusive()));
        });
        boundaries.upper().ifPresent(b -> {
            annotation.getDetails().put(UPPER, toLiteral(feature, b.value()));
            annotation.getDetails().put(UPPER_INCLUSIVE, Boolean.toString(b.inclusive()));
        });

        feature.getEAnnotations().add(annotation);
    }

    private static String toLiteral(final EStructuralFeature feature, final double value) {
        final EDataType type = (EDataType) feature.getEType();
        try {
            return EcoreUtil.convertToString(type, NumericConversions.toType(value, type));
        } catch(final IllegalArgumentException e) {
            throw new IllegalStateException("Invalid boundary for data '" + feature.getName() + "': " + e.getMessage(), e);
        }
    }

    private static Boundaries fromAnnotation(final EStructuralFeature feature) {
        final Boundaries defaults = createBoundaries(feature);
        final Optional<EAnnotation> annotation = annotationOf(feature);
        if(annotation.isEmpty()) {
            return defaults;
        }

        final EDataType type = (EDataType) feature.getEType();
        final Map<String, String> details = annotation.get()
                                                      .getDetails()
                                                      .map();

        Number lower = defaults.lower();
        boolean lowerIncluded = defaults.lowerIncluded();
        if(details.containsKey(LOWER)) {
            lower = (Number) EcoreUtil.createFromString(type, details.get(LOWER));
            lowerIncluded = Boolean.parseBoolean(details.get(LOWER_INCLUSIVE));
        }

        Number upper = defaults.upper();
        boolean upperIncluded = defaults.upperIncluded();
        if(details.containsKey(UPPER)) {
            upper = (Number) EcoreUtil.createFromString(type, details.get(UPPER));
            upperIncluded = Boolean.parseBoolean(details.get(UPPER_INCLUSIVE));
        }

        return new Boundaries(lower, lowerIncluded, upper, upperIncluded);
    }

    private static Boundaries createBoundaries(final EStructuralFeature feature) {
        final EClassifier type = feature.getEType();

        if(EClassifierHelper.isLong(type)) {
            return new Boundaries(Long.MIN_VALUE, true, Long.MAX_VALUE, true);
        } else if(EClassifierHelper.isInteger(type)) {
            return new Boundaries(Integer.MIN_VALUE, true, Integer.MAX_VALUE, true);
        } else if(EClassifierHelper.isShort(type)) {
            return new Boundaries(Short.MIN_VALUE, true, Short.MAX_VALUE, true);
        } else if(EClassifierHelper.isByte(type)) {
            return new Boundaries(Byte.MIN_VALUE, true, Byte.MAX_VALUE, true);
        } else if(EClassifierHelper.isDouble(type)) {
            return new Boundaries(-Double.MAX_VALUE, true, Double.MAX_VALUE, true);
        } else if(EClassifierHelper.isFloat(type)) {
            return new Boundaries(-Float.MAX_VALUE, true, Float.MAX_VALUE, true);
        } else {
            throw new IllegalStateException("Unsupported type " + feature.getEType().getName());
        }
    }


    @Override
    public String toString() {
        final StringBuilder builder = new StringBuilder();
        builder.append("FeatureBoundaries [");
        for(final Map.Entry<EStructuralFeature, Boundaries> entry : cache.entrySet()) {
            builder.append(entry.getValue().lower);
            builder.append(" < ");
            builder.append(entry.getKey().getName());
            builder.append(" < ");
            builder.append(entry.getValue().upper);
            builder.append(", ");
        }

        builder.append("]");

        return builder.toString();
    }
}
