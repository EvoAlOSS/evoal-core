package de.evoal.optimisation.local_search.main.neighbour;

import java.util.List;
import java.util.random.RandomGenerator;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.ecore.info.FeatureBoundaries.Boundaries;
import de.evoal.core.api.ecore.misc.EClassifierHelper;
import de.evoal.core.api.random.Gaussian;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.api.utils.Requirements;
import de.evoal.languages.interpreter.numeric.NumericConversions;

/**
 * Normally distributed values around the current one (DL type {@code 'gaussian-samples'}), as Hutter et al.
 *   (2011) use them. The standard deviation is a share of the range of the feature. A value outside the
 *   boundaries is drawn again.
 * <p>
 * The value of an integer is rounded. One that rounds to the current value moves by 1 in the direction of
 *   the draw, so that an integer with a small range has neighbours, too.
 * <p>
 * A feature with only one value within its boundaries has no neighbours. A feature whose current value is outside
 *   of its boundaries, e.g. in a given initial candidate, has none either. Otherwise the draws could go on
 *   without end.
 * <p>
 * The move by 1 and the two cases without neighbours are EvoAl's own rules.
 */
@Dependent
@Named(GaussianSamples.NAME)
public class GaussianSamples implements NumberNeighbours {
    /**
     * The CDI name and the start of the name of the random stream.
     */
    static final String NAME = "de.evoal.optimisation.local_search.optimisation.gaussian-samples";

    @Inject
    private FeatureBoundaries boundaries;

    /**
     * The number of values per feature.
     */
    private int count;

    @Inject
    private AttributeHelper helper;

    private RandomGenerator random;

    @Inject
    private RandomService randomService;

    /**
     * The standard deviation as a share of the range of a feature.
     */
    private double standardDeviation;

    public GaussianSamples() {
    }

    /**
     * @param boundaries The boundaries of the features.
     * @param count The number of values per feature.
     * @param standardDeviation The standard deviation as a share of the range of a feature.
     * @param random The generator of the values.
     */
    GaussianSamples(final FeatureBoundaries boundaries,
                    final int count,
                    final double standardDeviation,
                    final RandomGenerator random) {
        this.boundaries = boundaries;
        this.count = count;
        this.standardDeviation = standardDeviation;
        this.random = random;
    }

    /**
     * @return The standard deviation of the values of the feature.
     * @throws IllegalArgumentException if the range of the feature is not finite, since every draw would be outside.
     */
    private double deviationOf(final EStructuralFeature feature, final Boundaries bounds) {
        final double range = bounds.upper().doubleValue() - bounds.lower().doubleValue();
        if(!Double.isFinite(range)) {
            throw new IllegalArgumentException("'gaussian-samples' needs a finite range between the boundaries of '"
                                               + feature.getName() + "'.");
        }

        return standardDeviation * range;
    }

    /**
     * Draws until a value is within the boundaries.
     *
     * @param deviation The standard deviation of the values.
     */
    private double drawReal(final Boundaries bounds, final double current, final double deviation) {
        double value;
        do {
            value = current + Gaussian.next(random) * deviation;
        } while(!NumberSteps.isWithin(bounds, value));

        return value;
    }

    /**
     * Draws until a rounded value is within the boundaries.
     *
     * @param deviation The standard deviation of the values.
     */
    private long drawWhole(final Boundaries bounds, final long current, final double deviation) {
        long value;
        do {
            final double change = Gaussian.next(random) * deviation;
            final long roundedChange = Math.round(change);
            final long smallestChange = change < 0.0 ? -1 : 1;
            value = current + (roundedChange == 0 ? smallestChange : roundedChange);
        } while(!NumberSteps.isWithin(bounds, value));

        return value;
    }

    @Override
    public GaussianSamples init(final EObject configuration) {
        final Integer configuredCount = helper.lookup(configuration, "count");
        Requirements.requireTrue(configuredCount >= 1,
                                 () -> "'count' has to be at least 1, but is " + configuredCount + ".");
        count = configuredCount;

        final Double deviation = helper.lookup(configuration, "standard-deviation");
        final boolean isShare = deviation > 0.0 && deviation <= 1.0;
        Requirements.requireTrue(isShare, () -> "'standard-deviation' has to be above 0 and at most 1, but is "
                                                + deviation + ".");
        standardDeviation = deviation;

        final String streamName = RandomService.streamName(NAME, configuration);
        random = randomService.random(streamName);

        return this;
    }

    /**
     * @return The drawn values. One that is too close to the current value to differ from it is left out.
     */
    private Stream<Double> realsAround(final Boundaries bounds, final double current, final double deviation) {
        if(!NumberSteps.isWithin(bounds, current)) {
            return Stream.empty();
        }

        return IntStream.range(0, count)
                        .mapToObj(index -> drawReal(bounds, current, deviation))
                        .filter(value -> value != current);
    }

    @Override
    public List<Object> valuesAround(final EStructuralFeature feature, final Object current) {
        final Boundaries bounds = boundaries.get(feature);
        final double deviation = deviationOf(feature, bounds);
        final EClassifier type = feature.getEType();

        final Stream<? extends Number> values;
        if(EClassifierHelper.isReal(type)) {
            final double value = NumericConversions.toDouble(current);
            values = realsAround(bounds, value, deviation);
        } else {
            final long value = NumericConversions.toLong(current);
            values = wholeNumbersAround(bounds, value, deviation);
        }

        return values.map(value -> NumericConversions.toType(value, type))
                     .toList();
    }

    /**
     * @return The drawn values, none if the feature has no other value next to the current one.
     */
    private Stream<Long> wholeNumbersAround(final Boundaries bounds, final long current, final double deviation) {
        final long next = current + 1;
        final long previous = current - 1;
        final boolean hasOtherValue = NumberSteps.isWithin(bounds, next) || NumberSteps.isWithin(bounds, previous);
        if(!NumberSteps.isWithin(bounds, current) || !hasOtherValue) {
            return Stream.empty();
        }

        return IntStream.range(0, count)
                        .mapToObj(index -> drawWhole(bounds, current, deviation));
    }
}
