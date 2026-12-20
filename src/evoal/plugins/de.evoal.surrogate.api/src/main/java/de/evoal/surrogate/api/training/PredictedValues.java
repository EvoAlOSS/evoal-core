package de.evoal.surrogate.api.training;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.stream.EObjectPairStreamSupplier;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.surrogate.api.function.ModelFunctionData;
import de.evoal.surrogate.api.function.PredictionInterval;
import de.evoal.surrogate.api.function.PredictionPipeline;

/**
 * The actual and the predicted values of one output feature, for comparing a surrogate with
 *   its data.
 *
 * @param actual The values of the data.
 * @param predicted The values the surrogate predicts for the same inputs, in the same order.
 * @param bounds The bounds of the prediction intervals for the same inputs, if the surrogate
 *   predicts an interval.
 * @param trainingMeans For each value, the mean of the feature in the rows that the surrogate which
 *   predicted it learned from, in the original unit. Pooled values come from the surrogates of
 *   different parts, so the mean can differ from value to value. Empty if a surrogate has no
 *   means, e.g. one that is loaded from a file.
 */
public record PredictedValues(double[] actual, double[] predicted, Optional<Bounds> bounds,
                              Optional<double[]> trainingMeans) {
    /**
     * The bounds of the prediction intervals, in the original unit of the feature.
     *
     * @param lower The lower bounds, in the order of the values.
     * @param upper The upper bounds, in the order of the values, each at least its lower bound.
     */
    public record Bounds(double[] lower, double[] upper) {
    }

    /**
     * The values of a surrogate without prediction interval and without the means of its training rows.
     */
    public PredictedValues(final double[] actual, final double[] predicted) {
        this(actual, predicted, Optional.empty());
    }

    /**
     * The values of a surrogate without the means of its training rows.
     */
    public PredictedValues(final double[] actual, final double[] predicted, final Optional<Bounds> bounds) {
        this(actual, predicted, bounds, Optional.empty());
    }

    /**
     * Predicts the outputs of every input of the data through the prediction pipeline of the
     *   surrogate (in the original unit) and collects the values per output feature. For a
     *   surrogate that predicts an interval, the bounds are collected as well: the model gives
     *   them at the prepared input, and the steps after the prediction convert each bound into the
     *   original unit (a decreasing step swaps them). Every value gets the mean of its feature in
     *   the training rows of the surrogate, if the surrogate has it.
     *
     * @param function The trained surrogate.
     * @param data Pairs of input and expected output.
     * @return The values per output feature, in the order of the output space.
     */
    public static Map<EStructuralFeature, PredictedValues> collect(final ModelFunctionData function,
                                                                   final EObjectPairStreamSupplier data) {
        final Space outputSpace = function.function().getOutput();

        final Map<EStructuralFeature, List<Double>> actual = new LinkedHashMap<>();
        final Map<EStructuralFeature, List<Double>> predicted = new LinkedHashMap<>();
        final Map<EStructuralFeature, List<Double>> lower = new LinkedHashMap<>();
        final Map<EStructuralFeature, List<Double>> upper = new LinkedHashMap<>();
        for (final EStructuralFeature feature : outputSpace) {
            actual.put(feature, new ArrayList<>());
            predicted.put(feature, new ArrayList<>());
            lower.put(feature, new ArrayList<>());
            upper.put(feature, new ArrayList<>());
        }

        final Optional<PredictionInterval> interval = function.function() instanceof PredictionInterval i
                                                      ? Optional.of(i)
                                                      : Optional.empty();
        final PredictionPipeline pipeline = function.pipeline();

        data.get().forEach(pair -> {
            final TypedEObject expected = pair.getSecond();
            final TypedEObject calculated = new TypedEObject(expected.eSpace());

            function.predict(pair.getFirst(), calculated);

            for (final EStructuralFeature feature : outputSpace) {
                actual.get(feature).add(expected.eGetAsDouble(feature));
                predicted.get(feature).add(calculated.eGetAsDouble(feature));
            }

            interval.ifPresent(model -> {
                final TypedEObject prepared = pipeline.prepare(pair.getFirst());
                for (final EStructuralFeature feature : outputSpace) {
                    if(!model.providesInterval(feature)) {
                        continue;
                    }
                    final PredictionInterval.Interval bounds = model.interval(prepared, feature);
                    final double first = pipeline.restore(feature, bounds.lower());
                    final double second = pipeline.restore(feature, bounds.upper());
                    lower.get(feature).add(Math.min(first, second));
                    upper.get(feature).add(Math.max(first, second));
                }
            });
        });

        final Map<EStructuralFeature, PredictedValues> result = new LinkedHashMap<>();
        for (final EStructuralFeature feature : outputSpace) {
            final Optional<Bounds> bounds = interval.filter(model -> model.providesInterval(feature))
                                                    .map(model -> boundsOf(lower.get(feature), upper.get(feature)));
            final double[] actualValues = toArray(actual.get(feature));
            final Optional<double[]> trainingMeans = Optional.ofNullable(function.trainingMeans().get(feature))
                                                             .map(mean -> filled(actualValues.length, mean));
            final double[] predictedValues = toArray(predicted.get(feature));
            result.put(feature, new PredictedValues(actualValues, predictedValues, bounds, trainingMeans));
        }

        return result;
    }

    /**
     * Concatenates the values of several data sets, e.g. the held-out rows of the parts of a
     *   resampling scheme, each with the prediction of its own surrogate.
     *
     * @param parts The values per output feature of each data set, all with the same features.
     * @return The values per output feature, the values of the data sets one after the other,
     *   with bounds only if every data set has bounds, and with the means of the training rows only
     *   if every data set has them.
     */
    public static Map<EStructuralFeature, PredictedValues> pool(
            final List<Map<EStructuralFeature, PredictedValues>> parts) {
        final Map<EStructuralFeature, List<PredictedValues>> features = new LinkedHashMap<>();
        for(final Map<EStructuralFeature, PredictedValues> part : parts) {
            part.forEach((feature, values) -> features.computeIfAbsent(feature, key -> new ArrayList<>())
                                                      .add(values));
        }

        final Map<EStructuralFeature, PredictedValues> result = new LinkedHashMap<>();
        features.forEach((feature, values) -> {
            final Optional<Bounds> bounds = values.stream().allMatch(v -> v.bounds().isPresent())
                                            ? Optional.of(new Bounds(concat(values, v -> v.bounds().get().lower()),
                                                                     concat(values, v -> v.bounds().get().upper())))
                                            : Optional.empty();
            final Optional<double[]> trainingMeans = values.stream().allMatch(v -> v.trainingMeans().isPresent())
                                                     ? Optional.of(concat(values, v -> v.trainingMeans().get()))
                                                     : Optional.empty();
            final double[] actual = concat(values, PredictedValues::actual);
            final double[] predicted = concat(values, PredictedValues::predicted);
            result.put(feature, new PredictedValues(actual, predicted, bounds, trainingMeans));
        });

        return result;
    }

    private static Bounds boundsOf(final List<Double> lower, final List<Double> upper) {
        return new Bounds(toArray(lower), toArray(upper));
    }

    private static double[] concat(final List<PredictedValues> values,
                                   final Function<PredictedValues, double[]> array) {
        return values.stream()
                     .map(array)
                     .flatMapToDouble(Arrays::stream)
                     .toArray();
    }

    private static double[] filled(final int length, final double value) {
        final double[] result = new double[length];
        Arrays.fill(result, value);

        return result;
    }

    private static double[] toArray(final List<Double> values) {
        return values.stream().mapToDouble(Double::doubleValue).toArray();
    }
}
