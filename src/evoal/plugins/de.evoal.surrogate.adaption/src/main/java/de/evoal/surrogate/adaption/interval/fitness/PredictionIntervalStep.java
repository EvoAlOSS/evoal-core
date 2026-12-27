package de.evoal.surrogate.adaption.interval.fitness;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.ToDoubleBiFunction;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.apache.commons.math3.distribution.NormalDistribution;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.math.EvoalMath;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.ModelFunctionData;
import de.evoal.surrogate.api.function.PredictionInterval;
import de.evoal.surrogate.api.function.PredictionPipeline;
import de.evoal.surrogate.api.function.PredictiveStandardDeviation;
import de.evoal.surrogate.api.io.ModelReader;
import de.evoal.surrogate.smile.api.KernelBasedSVRFunction;

import de.evoal.surrogate.adaption.AdaptionStep;
import de.evoal.surrogate.adaption.interval.model.PredictiveErrorData;

/**
 * Adapts the prediction of a surrogate by the width of its prediction interval (DL type
 *   {@code 'prediction-interval'}): {@code 2 · ŷ² / width}, eq. (24) of Plump et al. (2021) applied to the prediction.
 *   The interval comes from
 * <ul>
 *   <li>the prediction interval of a model that predicts one (e.g. gradient boosting), for every output, with the
 *     coverage of the model,</li>
 *   <li>otherwise the predictive standard deviation σ of a model that provides it (e.g. a Gaussian process):
 *     ŷ ± z · σ for every output,</li>
 *   <li>otherwise the prediction error data of an SVR, calculated during training by {@code 'predictive-error'}: the
 *     approximate prediction interval of De Brabanter et al. (2011, eq. 16), see {@link PredictiveErrorData}.</li>
 * </ul>
 * The quantile is {@code z = Φ⁻¹((1 + confidenceLevel) / 2)} of the standard normal distribution, with the attribute
 *   {@code 'confidence-level'}. A model that predicts its own interval ignores it.
 */
@Dependent
@Named("de.evoal.surrogate.adaption.interval.optimisation.prediction-interval")
public class PredictionIntervalStep extends AdaptionStep {
    /**
     * The message for a surrogate without a reader of its stored information.
     */
    private static final String NO_READER = "The surrogate model has no reader for its stored information.";

    @Inject
    private AttributeHelper attributes;

    /**
     * The quantile {@code z} of the standard normal distribution for the configured confidence level.
     */
    private double quantile;

    /**
     * The width of the prediction interval of an objective at a candidate.
     */
    private IntervalWidth width;

    @Override
    protected double adapt(final TypedEObject candidate, final String objective, final double value) {
        final double intervalWidth = width.of(candidate, objective);

        return adapt(value, intervalWidth);
    }

    /**
     * @param value The (possibly already adapted) prediction.
     * @param width The width of the prediction interval.
     * @return {@code 2 · value² / width}.
     */
    static double adapt(final double value, final double width) {
        return (2 * EvoalMath.square(value)) / width;
    }

    @Override
    public PredictionIntervalStep init(final EObject configuration) {
        final double confidenceLevel = attributes.lookup(configuration, "confidence-level");
        quantile = quantileOf(confidenceLevel);

        return this;
    }

    /**
     * @return The width {@code |restore(upper) − restore(lower)|} of the model's interval, in the original unit: the
     *   model predicts the bounds at the prepared candidate in its own unit, and the steps after the prediction convert
     *   each bound. This is exact for every monotone step.
     */
    static IntervalWidth intervalWidth(final ModelFunction function, final PredictionInterval interval,
                                       final PredictionPipeline pipeline) {
        return intervalWidth(function.getOutput(), interval, pipeline::prepare, pipeline::restore);
    }

    /**
     * @param output The outputs of the model.
     * @param interval The interval of the model.
     * @param prepare The steps before the prediction.
     * @param restore The steps after the prediction, applied to one value of an output.
     * @return The width {@code |restore(upper) − restore(lower)|} of the model's interval at the prepared candidate.
     */
    static IntervalWidth intervalWidth(final Space output, final PredictionInterval interval,
                                       final UnaryOperator<TypedEObject> prepare,
                                       final ToDoubleBiFunction<EStructuralFeature, Double> restore) {
        return (candidate, objective) -> {
            final EStructuralFeature feature = output.find(objective).orElseThrow();
            final TypedEObject prepared = prepare.apply(candidate);
            final PredictionInterval.Interval bounds = interval.interval(prepared, feature);
            final double upper = restore.applyAsDouble(feature, bounds.upper());
            final double lower = restore.applyAsDouble(feature, bounds.lower());

            return Math.abs(upper - lower);
        };
    }

    private static Set<String> namesOf(final Space output) {
        return output.stream()
                     .map(EStructuralFeature::getName)
                     .collect(Collectors.toSet());
    }

    /**
     * @throws IllegalStateException if the surrogate predicts no interval, provides no predictive standard deviation
     *   and is no SVR with prediction error data.
     */
    @Override
    protected Set<String> prepare() {
        final ModelFunctionData surrogate = surrogate();
        final ModelFunction function = surrogate.function();
        final PredictionPipeline pipeline = surrogate.pipeline();

        if(function instanceof PredictionInterval || function instanceof PredictiveStandardDeviation) {
            width = widthPerOutput(function, pipeline, quantile);

            return namesOf(function.getOutput());
        }

        if(!(function instanceof KernelBasedSVRFunction svrFunction)) {
            throw new IllegalStateException("The prediction-interval adaption requires a surrogate with a prediction"
                                            + " interval (e.g. gradient boosting), a predictive standard deviation"
                                            + " (e.g. a Gaussian process) or an SVR surrogate, but the surrogate is '"
                                            + function.getClass().getName() + "'.");
        }

        final ModelReader<?, ?> reader = surrogate.reader()
                                                  .orElseThrow(() -> new IllegalStateException(NO_READER));
        final PredictiveErrorData errorData = PredictiveErrorData.from(reader);
        width = (candidate, objective) -> errorData.width(candidate, objective, svrFunction, pipeline, quantile);

        return namesOf(svrFunction.getOutput());
    }

    /**
     * @param confidenceLevel The confidence level of the interval, in (0, 1).
     * @return The quantile {@code z = Φ⁻¹((1 + confidenceLevel) / 2)} of the standard normal distribution, so that
     *   {@code ŷ ± z · σ} is a two-sided interval with the confidence level.
     */
    static double quantileOf(final double confidenceLevel) {
        final double probability = (1.0 + confidenceLevel) / 2.0;

        return new NormalDistribution(0.0, 1.0).inverseCumulativeProbability(probability);
    }

    /**
     * @param quantile The quantile {@code z} of the standard normal distribution.
     * @return The width {@code 2 · z · σ} of the interval ŷ ± z · σ, in the original unit: the model computes σ' at the
     *   prepared candidate in its own unit, and σ = |dy/dy'| · σ' with the slope of the steps after the prediction at
     *   the model's prediction y' (exact for affine steps).
     */
    static IntervalWidth standardDeviationWidth(final ModelFunction function,
                                                final PredictiveStandardDeviation deviation,
                                                final PredictionPipeline pipeline,
                                                final double quantile) {
        final Space output = function.getOutput();

        return (candidate, objective) -> {
            final EStructuralFeature feature = output.find(objective).orElseThrow();
            final TypedEObject point = pipeline.prepare(candidate);
            double slope = 1.0;
            if(pipeline.hasPostparation()) {
                final TypedEObject predicted = output.newEObject();
                function.apply(point, predicted);
                slope = pipeline.slope(feature, predicted.eGetAsDouble(feature));
            }

            return 2 * quantile * Math.abs(slope) * deviation.standardDeviation(point, feature);
        };
    }

    @Override
    public String toString() {
        return "prediction-interval";
    }

    /**
     * @param quantile The quantile {@code z} of the standard normal distribution for a predictive standard deviation.
     * @return For every output, the width of the model's prediction interval if the model predicts one for the output,
     *   otherwise the width from its predictive standard deviation.
     * @throws IllegalStateException if an output has neither, e.g. a part of a multi-model without both.
     */
    static IntervalWidth widthPerOutput(final ModelFunction function, final PredictionPipeline pipeline,
                                        final double quantile) {
        final IntervalWidth byInterval = function instanceof PredictionInterval interval
                                         ? intervalWidth(function, interval, pipeline)
                                         : null;
        final IntervalWidth byDeviation = function instanceof PredictiveStandardDeviation deviation
                                          ? standardDeviationWidth(function, deviation, pipeline, quantile)
                                          : null;

        final Map<String, IntervalWidth> widths = new HashMap<>();
        for(final EStructuralFeature output : function.getOutput()) {
            final boolean hasInterval = byInterval != null && ((PredictionInterval) function).providesInterval(output);
            final boolean hasDeviation = byDeviation != null
                                         && ((PredictiveStandardDeviation) function).providesStandardDeviation(output);
            if(hasInterval) {
                widths.put(output.getName(), byInterval);
            } else if(hasDeviation) {
                widths.put(output.getName(), byDeviation);
            } else {
                throw new IllegalStateException("The prediction-interval adaption requires a prediction interval or a"
                                                + " predictive standard deviation of every output, but the surrogate"
                                                + " has none for '" + output.getName() + "'.");
            }
        }

        return (candidate, objective) -> widths.get(objective).of(candidate, objective);
    }

    /**
     * The width of the prediction interval of an objective at a candidate.
     */
    @FunctionalInterface
    interface IntervalWidth {
        /**
         * @param candidate The candidate (a point of the search space).
         * @param objective The name of the objective, an output of the surrogate.
         * @return The width of the prediction interval.
         */
        double of(TypedEObject candidate, String objective);
    }
}
