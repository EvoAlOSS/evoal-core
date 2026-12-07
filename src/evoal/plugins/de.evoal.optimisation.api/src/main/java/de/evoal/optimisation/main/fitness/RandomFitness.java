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
import de.evoal.languages.model.interpreter.numeric.NumericConversions;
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
            final boolean isBoolean = EClassifierHelper.isBoolean(classifier);

            Requirements.requireTrue(isNumeric || isBoolean, "Representation type " + classifier + " not supported");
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

        if(EClassifierHelper.isBoolean(classifier)) {
            return (object, randomness) -> setRandomBoolean(object, feature, randomness);
        }

        final FeatureBoundaries.Boundaries bounds = boundaries.get(feature);

        if(EClassifierHelper.isReal(classifier)) {
            final double lower = bounds.lower().doubleValue();
            final double upper = bounds.upper().doubleValue();

            return (object, randomness) -> setRandomReal(object, feature, randomness, lower, upper);
        }

        final long lower = bounds.lower().longValue() + (bounds.lowerIncluded() ? 0 : 1);
        final long upper = bounds.upper().longValue() - (bounds.upperIncluded() ? 0 : 1);
        final String name = feature.getName();
        Requirements.requireTrue(lower <= upper, "Feature '" + name + "' has no valid value.");

        return (object, randomness) -> setRandomInteger(object, feature, randomness, lower, upper);
    }

    /**
     * Sets a random boolean value of the feature.
     */
    private static void setRandomBoolean(final TypedEObject object,
                                         final EStructuralFeature feature,
                                         final RandomGenerator randomness) {
        final boolean value = randomness.nextBoolean();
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

    /**
     * Sets a random real value of the feature between the bounds.
     */
    private static void setRandomReal(final TypedEObject object,
                                      final EStructuralFeature feature,
                                      final RandomGenerator randomness,
                                      final double lower,
                                      final double upper) {
        // interpolation does not overflow, even for the full range of double
        final double ratio = randomness.nextDouble();
        final double value = ratio * upper + (1.0 - ratio) * lower;
        final EClassifier classifier = feature.getEType();

        if(EClassifierHelper.isFloat(classifier)) {
            object.eSet(feature, (float) value);
        } else {
            object.eSet(feature, value);
        }
    }
}
