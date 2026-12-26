package de.evoal.optimisation.main.fitness;

import java.util.function.BiConsumer;
import java.util.random.RandomGenerator;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.ecore.misc.EClassifierHelper;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.utils.Requirements;
import de.evoal.languages.interpreter.numeric.NumericConversions;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;
import de.evoal.models.v202704.optimisation.execution.impl.OptimisationFunctionImpl;

/**
 * Optimisation function that assigns random values within their boundaries to the features
 *   of the optimisation space, e.g., for testing algorithms or as a baseline.
 * <p>
 * The values are drawn from the task stream of the evaluation
 *   ({@link RandomService#taskRandom(String)}), so they depend only on the seed, the run and
 *   the index of the evaluation, not on the evaluations before it or on the thread that
 *   computes it. The function keeps no generator and can be evaluated in parallel.
 */
@Dependent
@Named("de.evoal.optimisation.core.random-fitness")
public class RandomFitness extends OptimisationFunctionImpl {
    /**
     * The name of the task stream.
     */
    private static final String STREAM = "de.evoal.optimisation.core.random-fitness";

    @Inject
    private FeatureBoundaries boundaries;

    @Inject
    @Named("optimisation-space")
    private Space optimisationSpace;

    /**
     * Sets random values for all features of the optimisation space.
     */
    private BiConsumer<TypedEObject, RandomGenerator> randomOptimisationValueProducer;

    @Inject
    private RandomService randomService;

    /**
     * The name of the task stream of this instance ({@link RandomService#streamName}).
     */
    private String streamName;

    private void checkFeatureTypes() {
        for(final EStructuralFeature feature : optimisationSpace) {
            final EClassifier classifier = feature.getEType();
            final boolean isNumeric = EClassifierHelper.isNumeric(classifier);

            Requirements.requireTrue(isNumeric, () -> "Representation type " + classifier + " not supported");
        }
    }

    @Override
    public final TypedEObject evaluate(final TypedEObject candidate) {
        final TypedEObject optimisationValue = optimisationSpace.newEObject();

        final RandomGenerator randomness = randomService.taskRandom(streamName);
        randomOptimisationValueProducer.accept(optimisationValue, randomness);

        return optimisationValue;
    }

    @Override
    public RandomFitness init(final EObject configuration) {
        streamName = RandomService.streamName(STREAM, configuration);
        checkFeatureTypes();

        randomOptimisationValueProducer = (object, randomness) -> {};

        for(final EStructuralFeature feature : optimisationSpace) {
            final BiConsumer<TypedEObject, RandomGenerator> producer = producerFor(feature);
            randomOptimisationValueProducer = randomOptimisationValueProducer.andThen(producer);
        }

        return this;
    }

    /**
     * @return A real drawn uniformly between the lowest and the highest value. The interpolation does not
     *   overflow, even for the full range of double, but its rounding can leave the value an ulp outside.
     */
    private static double interpolate(final RandomGenerator randomness, final double lowest, final double highest) {
        final double ratio = randomness.nextDouble();

        return ratio * highest + (1.0 - ratio) * lowest;
    }

    /**
     * {@inheritDoc}
     * <p>
     * Every evaluation draws from its own task stream.
     */
    @Override
    public boolean isThreadSafe() {
        return true;
    }

    /**
     * Creates a producer that sets a random value within the boundaries of the feature.
     */
    private BiConsumer<TypedEObject, RandomGenerator> producerFor(final EStructuralFeature feature) {
        final EClassifier classifier = feature.getEType();
        final FeatureBoundaries.Boundaries bounds = boundaries.get(feature);
        final String name = feature.getName();

        if(EClassifierHelper.isFloat(classifier)) {
            final float lowest = bounds.lowestFloat();
            final float highest = bounds.highestFloat();
            Requirements.requireTrue(lowest <= highest, () -> "Feature '" + name + "' has no valid value.");

            return (object, randomness) -> setRandomFloat(object, feature, randomness, lowest, highest);
        }

        if(EClassifierHelper.isDouble(classifier)) {
            final double lowest = bounds.lowest();
            final double highest = bounds.highest();
            Requirements.requireTrue(lowest <= highest, () -> "Feature '" + name + "' has no valid value.");

            return (object, randomness) -> setRandomDouble(object, feature, randomness, lowest, highest);
        }

        final long lower = bounds.lowestWhole();
        final long upper = bounds.highestWhole();
        Requirements.requireTrue(lower <= upper, () -> "Feature '" + name + "' has no valid value.");

        return (object, randomness) -> setRandomInteger(object, feature, randomness, lower, upper);
    }

    /**
     * Sets a random double value of the feature between the smallest and the largest double within its
     *   bounds.
     */
    private static void setRandomDouble(final TypedEObject object,
                                        final EStructuralFeature feature,
                                        final RandomGenerator randomness,
                                        final double lowest,
                                        final double highest) {
        final double interpolated = interpolate(randomness, lowest, highest);
        final double value = Math.clamp(interpolated, lowest, highest);
        object.eSet(feature, value);
    }

    /**
     * Sets a random float value of the feature between the smallest and the largest float within its
     *   bounds. The cast to float rounds to the nearest float, which can be an excluded bound, so the value
     *   is clamped after the cast.
     */
    private static void setRandomFloat(final TypedEObject object,
                                       final EStructuralFeature feature,
                                       final RandomGenerator randomness,
                                       final float lowest,
                                       final float highest) {
        final double interpolated = interpolate(randomness, lowest, highest);
        final float rounded = (float) interpolated;
        final float value = Math.clamp(rounded, lowest, highest);
        object.eSet(feature, value);
    }

    /**
     * Sets a random integer value of the feature between the bounds, both included.
     */
    private static void setRandomInteger(final TypedEObject object,
                                         final EStructuralFeature feature,
                                         final RandomGenerator randomness,
                                         final long lower,
                                         final long upper) {
        final long value;
        if(upper < Long.MAX_VALUE) {
            value = randomness.nextLong(lower, upper + 1);
        } else if(lower > Long.MIN_VALUE) {
            value = randomness.nextLong(lower - 1, upper) + 1;
        } else {
            value = randomness.nextLong();
        }

        final EClassifier classifier = feature.getEType();
        final Object converted = NumericConversions.toType(value, classifier);
        object.eSet(feature, converted);
    }
}
