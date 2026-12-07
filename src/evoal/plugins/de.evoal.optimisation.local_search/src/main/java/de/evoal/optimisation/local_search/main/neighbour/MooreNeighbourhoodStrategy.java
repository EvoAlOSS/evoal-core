package de.evoal.optimisation.local_search.main.neighbour;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.ecore.misc.EClassifierHelper;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.api.utils.VariableToEObjectHelper;
import de.evoal.languages.interpreter.numeric.NumericConversions;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.local_search.api.neighbour.NeighbourChoosingStrategy;

/**
 * The Moore neighbourhood of a candidate: each numeric feature is decreased by its step size,
 *   kept or increased by its step size. All combinations except the unchanged candidate are
 *   neighbours. Non-numeric features and features with a step size of 0 keep their value in
 *   every neighbour, so m other features give 3<sup>m</sup> - 1 neighbours.
 * <p>
 * Neighbour values have the type of their feature. Neighbours outside of the boundaries of
 *   a feature ({@link FeatureBoundaries}) are skipped. At most 19 features are supported.
 * <p>
 * The neighbours are generated in a new random order for every call of
 *   {@link #neighbours(TypedEObject)} (default) or in a fixed order (configuration
 *   {@code 'neighbour-order'}). The local search moves to the first accepted neighbour.
 *   {@link #randomNeighbour(TypedEObject)} always chooses at random.
 */
@Named(MooreNeighbourhoodStrategy.NAME)
@Dependent
public class MooreNeighbourhoodStrategy implements NeighbourChoosingStrategy {
    /**
     * The name of the literal {@code fixed} of the DL enum {@code 'neighbour-order'}.
     */
    private static final String FIXED_ORDER = "fixed";

    /**
     * The CDI name of the strategy.
     */
    static final String NAME = "de.evoal.optimisation.local_search.optimisation.moore-neighbourhood";

    /**
     * The start of the name of the random stream: the name of the type before 2027.4.0, so that a
     *   run with the same seed still visits the same neighbours, if every feature can change.
     */
    static final String STREAM = "de.evoal.optimisation.local_search.optimisation.manual-strategy";

    @Inject
    private FeatureBoundaries boundaries;

    @Inject
    private AttributeHelper helper;

    /**
     * The generator of the random order and of {@link #randomNeighbour}.
     */
    private RandomGenerator random;

    /**
     * Whether {@link #neighbours} returns the neighbours in a random order ({@code 'neighbour-order'}).
     */
    private boolean randomOrder;

    @Inject
    private RandomService randomService;

    @Inject @Named("search-space")
    private Space space;

    /**
     * The step sizes, already converted to the types of the features.
     */
    private TypedEObject stepValues;

    @Inject
    private VariableToEObjectHelper variableHelper;

    /**
     * @return {@code false} for the identity, i.e., if no feature is changed.
     */
    private static boolean changesCandidate(final int[] operations) {
        return Arrays.stream(operations).anyMatch(operation -> operation != 0);
    }

    /**
     * @return A new candidate with the values of the given one.
     */
    private TypedEObject copyOf(final TypedEObject candidate) {
        final TypedEObject copy = space.newEObject();

        for(final EStructuralFeature feature : space) {
            final Object value = candidate.eGet(feature);
            copy.eSet(feature, value);
        }

        return copy;
    }

    @Override
    public MooreNeighbourhoodStrategy init(final EObject configuration) {
        final List<EObject> stepSizes = helper.lookup(configuration, "step-size");
        stepValues = variableHelper.fromVariables(stepSizes, space);

        final EEnumLiteral order = helper.lookup(configuration, "neighbour-order");
        final String orderName = order.getName();
        randomOrder = !FIXED_ORDER.equals(orderName);

        final String streamName = RandomService.streamName(STREAM, configuration);
        random = randomService.random(streamName);

        return this;
    }

    /**
     * @return Whether the neighbours differ in the feature: it is numeric and has a step size
     *   other than 0.
     */
    private boolean isVariable(final EStructuralFeature feature) {
        final EClassifier type = feature.getEType();
        final boolean isNumeric = EClassifierHelper.isReal(type) || EClassifierHelper.isLongOrShorter(type);
        if(!isNumeric) {
            return false;
        }

        final Object stepValue = stepValues.eGet(feature);

        return NumericConversions.toDouble(stepValue) != 0.0;
    }

    private boolean isWithinBoundaries(final EStructuralFeature feature, final double value) {
        final FeatureBoundaries.Boundaries bounds = boundaries.get(feature);
        final double lower = bounds.lower().doubleValue();
        final double upper = bounds.upper().doubleValue();

        return (bounds.lowerIncluded() ? lower <= value : lower < value)
            && (bounds.upperIncluded() ? value <= upper : value < upper);
    }

    private boolean isWithinBoundaries(final EStructuralFeature feature, final long value) {
        final FeatureBoundaries.Boundaries bounds = boundaries.get(feature);
        final long lower = bounds.lower().longValue();
        final long upper = bounds.upper().longValue();

        return (bounds.lowerIncluded() ? lower <= value : lower < value)
            && (bounds.upperIncluded() ? value <= upper : value < upper);
    }

    @Override
    public Stream<TypedEObject> neighbours(final TypedEObject candidate) {
        return neighbours(candidate, randomOrder);
    }

    private Stream<TypedEObject> neighbours(final TypedEObject candidate, final boolean inRandomOrder) {
        final List<EStructuralFeature> variableFeatures = space.stream()
                                                               .filter(this::isVariable)
                                                               .toList();
        final int numberOfFeatures = variableFeatures.size();
        final int numberOfCombinations = powerOfThree(numberOfFeatures);
        final IntStream indices = inRandomOrder ? RandomOrder.of(numberOfCombinations, random)
                                                : IntStream.range(0, numberOfCombinations);

        return indices.mapToObj(index -> toOperations(index, numberOfFeatures))
                      .filter(MooreNeighbourhoodStrategy::changesCandidate)
                      .map(operations -> toNeighbour(candidate, variableFeatures, operations))
                      .flatMap(Optional::stream);
    }

    /**
     * Calculates {@code base + operation * step} for a single numeric feature.
     *
     * @return The value in the type of the feature or nothing if it is outside of the boundaries.
     */
    private Optional<Object> neighbourValue(final EStructuralFeature feature, final Object base, final int operation) {
        final EClassifier type = feature.getEType();
        final Object stepValue = stepValues.eGet(feature);

        if(EClassifierHelper.isReal(type)) {
            final double step = NumericConversions.toDouble(stepValue);
            final double value = NumericConversions.toDouble(base) + operation * step;
            if(!isWithinBoundaries(feature, value)) {
                return Optional.empty();
            }

            return Optional.of(NumericConversions.toType(value, type));
        }

        final long baseValue = NumericConversions.toLong(base);
        final long step = NumericConversions.toLong(stepValue);
        final long value;
        try {
            // long arithmetic does not overflow silently like int arithmetic
            value = Math.addExact(baseValue, operation * step);
        } catch(final ArithmeticException e) {
            return Optional.empty();
        }

        if(!isWithinBoundaries(feature, value)) {
            return Optional.empty();
        }

        return Optional.of(NumericConversions.toType(value, type));
    }

    /**
     * @return 3 to the power of {@code exponent}. The 'step-size' list has at most 19
     *   elements, and 3^19 still fits into an {@code int}.
     */
    private static int powerOfThree(final int exponent) {
        int result = 1;
        for(int i = 0; i < exponent; i++) {
            result *= 3;
        }

        return result;
    }

    /**
     * The first neighbour of a random order is uniformly distributed over all neighbours,
     *   since every order is equally likely and the neighbours outside of the boundaries are
     *   skipped.
     */
    @Override
    public Optional<TypedEObject> randomNeighbour(final TypedEObject candidate) {
        return neighbours(candidate, true).findFirst();
    }

    /**
     * Creates the neighbour for the given operations.
     *
     * @param base The candidate.
     * @param features The features that the operations change.
     * @param operations The operation (-1, 0 or 1) for every one of the features.
     * @return The neighbour or nothing if a value is outside of the boundaries of its feature.
     */
    private Optional<TypedEObject> toNeighbour(final TypedEObject base,
                                               final List<EStructuralFeature> features,
                                               final int[] operations) {
        final TypedEObject neighbour = copyOf(base);

        for(int i = 0; i < operations.length; i++) {
            final EStructuralFeature feature = features.get(i);
            final Object baseValue = base.eGet(feature);
            final Optional<Object> value = neighbourValue(feature, baseValue, operations[i]);

            if(value.isEmpty()) {
                return Optional.empty();
            }

            neighbour.eSet(feature, value.get());
        }

        return Optional.of(neighbour);
    }

    /**
     * Calculates the combination of -1, 0, and 1 for the given neighbour index (a number
     *   in the base 3). The first feature changes fastest and the all -1 combination comes
     *   last.
     */
    private static int[] toOperations(final int index, final int length) {
        final int[] operations = new int[length];

        int remaining = index + 1;
        for(int i = 0; i < length; i++) {
            operations[i] = remaining % 3 - 1;
            remaining /= 3;
        }

        return operations;
    }
}
