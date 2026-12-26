package de.evoal.optimisation.ea.main.correlation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.ecore.misc.EClassifierHelper;
import de.evoal.languages.interpreter.numeric.NumericConversions;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.optimisation.api.correlations.Correlation;
import de.evoal.optimisation.api.correlations.CorrelationKind;

/**
 * Selects the correlations of the DDL that the correlation-aware operators use and transfers
 *   the changes of a mutation along them, at the level of features and independent of the
 *   representation of the genes. The {@link Linkage} of the crossover uses the same
 *   correlations.
 * <p>
 * A correlation is used if its absolute coefficient is at least the minimum, its features
 *   have an order (not nominal, not boolean) and both have a finite range: the bounds of the
 *   DDL. An integer feature without bounds uses the range of its type (reported as a
 *   warning), an ordinal enum the positions of its literals, a pair with an unbounded real
 *   feature is skipped (reported as a warning).
 * <p>
 * The change of a feature f is normalised by its range, Δf / range(f), and transferred to a
 *   correlated feature g as Δg = rho · Δf / range(f) · range(g). For a pair with an ordinal
 *   feature, the normalised position is used as the normalised rank, so the shift is the same
 *   and integer features are rounded to whole ranks. A written value is rounded for integer
 *   and enum features and clamped to the largest or smallest value within the bounds, so it is
 *   never an excluded bound.
 */
@Slf4j
public final class CorrelationTransfer {
    /**
     * The normalisation range and the clamping bounds of a feature.
     *
     * @param lower The lower bound.
     * @param upper The upper bound.
     * @param lowest The smallest value that may be written.
     * @param highest The largest value that may be written.
     * @param integer Whether the feature has integer values, for an enum the positions of its
     *   literals.
     */
    private record FeatureRange(double lower, double upper, double lowest, double highest, boolean integer) {
        double width() {
            return upper - lower;
        }

        double fit(final double value) {
            final double rounded = integer ? Math.rint(value) : value;

            return Math.min(Math.max(rounded, lowest), highest);
        }
    }

    /**
     * The used correlations, in the order of the DDL.
     */
    private final List<Correlation> correlations;

    /**
     * The range of every feature of a used correlation.
     */
    private final Map<EStructuralFeature, FeatureRange> ranges = new HashMap<>();

    /**
     * @param all The correlations of the problem, in the order of the DDL.
     * @param minimum The smallest absolute coefficient that is used, in [0, 1].
     * @param boundaries The bounds of the features in the DDL.
     * @param operator The name of the operator, for the warnings.
     */
    public CorrelationTransfer(final List<Correlation> all, final double minimum, final FeatureBoundaries boundaries,
                               final String operator) {
        final List<Correlation> used = new ArrayList<>();

        for(final Correlation correlation : all) {
            if(Math.abs(correlation.coefficient()) < minimum || correlation.kind() == CorrelationKind.NOMINAL) {
                continue;
            }

            final Optional<FeatureRange> first = rangeOf(correlation.first(), boundaries, correlation, operator);
            final Optional<FeatureRange> second = rangeOf(correlation.second(), boundaries, correlation, operator);
            if(first.isEmpty() || second.isEmpty()) {
                continue;
            }

            ranges.put(correlation.first(), first.get());
            ranges.put(correlation.second(), second.get());
            used.add(correlation);
        }

        this.correlations = List.copyOf(used);
    }

    /**
     * @return The features of the used correlations.
     */
    public Set<EStructuralFeature> features() {
        return Set.copyOf(ranges.keySet());
    }

    /**
     * @return The used correlations, in the order of the DDL.
     */
    public List<Correlation> correlations() {
        return correlations;
    }

    /**
     * Propagates the changes of a mutation along the correlations.
     * <p>
     * The primary changes are the features of the used correlations whose values differ
     *   between {@code before} and {@code after}. In every step, the correlations are visited in
     *   the order of the DDL. A correlation with a feature changed in the previous step
     *   transfers its change to the other feature, unless that one already changed in this
     *   operation. A feature with several changed partners therefore takes the change of the
     *   first correlation. Step 1 transfers the primary changes, step n the changes of step
     *   n - 1. A ranged correlation applies if the source (before its change) and the target
     *   (before the transfer) lie in its ranges.
     *
     * @param before The candidate before the mutation.
     * @param after The candidate after the mutation, into which the propagated values are written.
     * @param depth The number of steps, at least 1.
     * @return The propagated changes, e.g. {@code x:2 from x:1 (0.9)}, in their order, empty if
     *   nothing was propagated.
     */
    public List<String> propagate(final TypedEObject before, final TypedEObject after, final int depth) {
        final Map<EStructuralFeature, Double> changes = new LinkedHashMap<>();
        for(final EStructuralFeature feature : ranges.keySet().stream().sorted(this::byDdlOrder).toList()) {
            final double change = valueOf(after, feature) - valueOf(before, feature);
            if(change != 0.0) {
                changes.put(feature, change);
            }
        }

        final Set<EStructuralFeature> changed = new LinkedHashSet<>(changes.keySet());
        final List<String> propagated = new ArrayList<>();

        Map<EStructuralFeature, Double> frontier = changes;
        for(int step = 1; step <= depth && !frontier.isEmpty(); ++step) {
            final Map<EStructuralFeature, Double> next = new LinkedHashMap<>();

            for(final Correlation correlation : correlations) {
                for(final EStructuralFeature source : List.of(correlation.first(), correlation.second())) {
                    final EStructuralFeature target = correlation.partnerOf(source).orElseThrow();
                    if(!frontier.containsKey(source) || changed.contains(target)) {
                        continue;
                    }

                    final double sourceBefore = valueOf(after, source) - frontier.get(source);
                    final double targetBefore = valueOf(after, target);
                    final double firstValue = source == correlation.first() ? sourceBefore : targetBefore;
                    final double secondValue = source == correlation.first() ? targetBefore : sourceBefore;
                    if(!correlation.appliesTo(firstValue, secondValue)) {
                        continue;
                    }

                    final FeatureRange sourceRange = ranges.get(source);
                    final FeatureRange targetRange = ranges.get(target);
                    final double shift = correlation.coefficient() * frontier.get(source) / sourceRange.width()
                                         * targetRange.width();
                    final double written = targetRange.fit(targetBefore + shift);

                    changed.add(target);
                    if(written != targetBefore) {
                        write(after, target, written);
                        next.put(target, written - targetBefore);
                        propagated.add(target.getName() + " from " + source.getName() + " ("
                                       + correlation.coefficient() + ")");
                    }
                }
            }

            frontier = next;
        }

        return propagated;
    }

    private int byDdlOrder(final EStructuralFeature first, final EStructuralFeature second) {
        return Integer.compare(firstUse(first), firstUse(second));
    }

    private static Optional<FeatureRange> finite(final FeatureRange range, final EStructuralFeature feature,
                                                 final Correlation correlation, final String operator) {
        if(!(range.width() > 0.0) || Double.isInfinite(range.width())) {
            log.warn("The '{}' skips the {}: '{}' has no finite range.", operator, correlation, feature.getName());
            return Optional.empty();
        }

        return Optional.of(range);
    }

    private int firstUse(final EStructuralFeature feature) {
        for(int i = 0; i < correlations.size(); ++i) {
            final Correlation correlation = correlations.get(i);
            if(correlation.first() == feature) {
                return 2 * i;
            }
            if(correlation.second() == feature) {
                return 2 * i + 1;
            }
        }

        return Integer.MAX_VALUE;
    }

    private static Optional<FeatureRange> rangeOf(final EStructuralFeature feature, final FeatureBoundaries boundaries,
                                                  final Correlation correlation, final String operator) {
        if(feature.getEType() instanceof EEnum eEnum) {
            final double last = eEnum.getELiterals().size() - 1.0;
            final FeatureRange positions = new FeatureRange(0.0, last, 0.0, last, true);

            return finite(positions, feature, correlation, operator);
        }

        if(!EClassifierHelper.isNumeric(feature.getEType())) {
            log.warn("The '{}' skips the {}: '{}' is not numeric.", operator, correlation, feature.getName());
            return Optional.empty();
        }

        final boolean integer = EClassifierHelper.isLongOrShorter(feature.getEType());
        if(!FeatureBoundaries.isBounded(feature)) {
            if(!integer) {
                log.warn("The '{}' skips the {}: the real feature '{}' has no lower and upper bound in the DDL.",
                         operator, correlation, feature.getName());
                return Optional.empty();
            }

            log.warn("The '{}' normalises the changes of '{}' by the range of its type, since it has no lower and "
                     + "upper bound in the DDL.", operator, feature.getName());
        }

        final FeatureBoundaries.Boundaries bounds = boundaries.get(feature);
        final double lower = bounds.lower().doubleValue();
        final double upper = bounds.upper().doubleValue();
        final double lowest = integer ? bounds.lowestWhole() : bounds.lowest();
        final double highest = integer ? bounds.highestWhole() : bounds.highest();

        return finite(new FeatureRange(lower, upper, lowest, highest, integer), feature, correlation, operator);
    }

    /**
     * @return The value of the feature, for an enum the position of the literal.
     */
    private static double valueOf(final TypedEObject candidate, final EStructuralFeature feature) {
        final Object value = candidate.eGet(feature);

        return EClassifierHelper.toNumber(value)
                                .doubleValue();
    }

    private static void write(final TypedEObject candidate, final EStructuralFeature feature, final double value) {
        final Object written = feature.getEType() instanceof EEnum eEnum
                               ? eEnum.getELiterals().get((int) value)
                               : NumericConversions.toType(value, feature.getEType());

        candidate.eSet(feature, written);
    }
}
