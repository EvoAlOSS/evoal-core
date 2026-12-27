package de.evoal.surrogate.adaption.interval;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.ToDoubleBiFunction;
import java.util.function.UnaryOperator;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.apache.commons.math3.distribution.NormalDistribution;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.math.EvoalMath;
import de.evoal.core.api.reproducibility.ReproducibilityProtocol;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.optimisation.api.fitness.FitnessContext;
import de.evoal.optimisation.api.fitness.Goal;
import de.evoal.optimisation.api.fitness.TargetDistance;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.ModelFunctionData;
import de.evoal.surrogate.api.function.PredictionInterval;
import de.evoal.surrogate.api.function.PredictionPipeline;
import de.evoal.surrogate.api.function.PredictiveStandardDeviation;
import de.evoal.surrogate.api.io.ModelReader;
import de.evoal.surrogate.smile.api.KernelBasedSVRFunction;

import de.evoal.surrogate.adaption.api.AdaptionStep;

/**
 * Adapts the prediction of a surrogate by the width of its prediction interval (DL type
 *   {@code 'prediction-interval'}): {@code 2 · v² / width}, eq. (24) of Plump et al. (2021). For a target goal
 *   {@code v} is the absolute distance {@code |ŷ − t|} of the prediction from the target, which is eq. (24) exactly.
 *   The step accepts a target goal only with the distance {@code 'distance'}, since the width has the unit of the
 *   output. {@code evoal-lang} rejects another distance before the run with the same message
 *   ({@code checks/types/surrogate-adaption.ts}), so the step only guards what it cannot decide. For a minimise or
 *   maximise goal {@code v} is the value of the objective, an extension of EvoAl beyond the paper with its limits:
 *   for {@code maximise} the effect is inverted, and the sign of a negative value is lost. In a chain of adaptions
 *   {@code v} is the result of the previous step. The interval comes from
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
 * <p>
 * The step adapts the goals among the outputs of the surrogate, which it finds as the optimisation function or as the
 *   function of a {@code 'problem-function'} (see {@link AdaptionStep}). Every such goal needs an interval: a goal
 *   without one stops the run at its start. An output that is no goal does not matter, e.g. the k-nearest-neighbour
 *   part of a {@code 'multi-model'}. If a goal uses σ, the step reports the native numeric libraries in the
 *   description of the run: the σ of a Gaussian process uses LAPACK.
 */
@Dependent
@Named("de.evoal.surrogate.adaption.interval.optimisation.prediction-interval")
public class PredictionIntervalStep extends AdaptionStep {
    /**
     * The bean name of the absolute distance {@code 'distance'}, the only distance of a target goal that the step
     *   adapts.
     */
    private static final String ABSOLUTE_DISTANCE = "de.evoal.optimisation.core.distance";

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
     * The protocol of the parts of the run that may not be reproducible on other platforms.
     */
    @Inject
    private ReproducibilityProtocol reproducibility;

    /**
     * The width of the prediction interval of an objective at a candidate.
     */
    private IntervalWidth width;

    @Override
    protected double adapt(final FitnessContext context, final Goal goal, final double value) {
        final TypedEObject candidate = context.input();
        final String objective = goal.name();
        final double intervalWidth = width.of(candidate, objective);

        return adapt(value, intervalWidth);
    }

    /**
     * A value of 0 gives 0 whatever the width, the limit of {@code 2 · v² / width} for {@code v → 0}, also for the
     *   width 0. The width 0 with another value gives +∞.
     *
     * @param value The (possibly already adapted) value: the distance from the target of a target goal or the value of
     *   the objective of a minimise or maximise goal.
     * @param width The width of the prediction interval.
     * @return {@code 2 · value² / width}, 0 for the value 0.
     */
    static double adapt(final double value, final double width) {
        if(value == 0.0) {
            return 0.0;
        }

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
        final Space outputs = function.getOutput();

        return intervalWidth(outputs, interval, pipeline::prepare, pipeline::restore);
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

    /**
     * The step checks the type of the surrogate also without an adapted goal, but then reads none of its stored
     *   information.
     *
     * @throws IllegalArgumentException if an adapted target goal has another distance than {@code 'distance'}, naming
     *   the goal and its distance.
     * @throws IllegalStateException if the surrogate predicts no interval, provides no predictive standard deviation
     *   and is no SVR, or if a goal is adapted and the SVR has no prediction error data or the surrogate has neither
     *   an interval nor σ for an adapted goal.
     */
    @Override
    protected Set<String> prepare(final List<Goal> goals) {
        final ModelFunctionData surrogate = surrogate();
        final ModelFunction function = surrogate.function();
        final PredictionPipeline pipeline = surrogate.pipeline();
        final Space outputs = function.getOutput();
        final Set<String> adaptedGoals = goalsAmongOutputs(goals, outputs);
        requireAbsoluteDistances(goals, adaptedGoals);
        final boolean ownWidth = function instanceof PredictionInterval
                                 || function instanceof PredictiveStandardDeviation;
        if(!ownWidth && !(function instanceof KernelBasedSVRFunction)) {
            throw new IllegalStateException("The prediction-interval adaption requires a surrogate with a prediction"
                                            + " interval (e.g. gradient boosting), a predictive standard deviation"
                                            + " (e.g. a Gaussian process) or an SVR surrogate, but the surrogate is '"
                                            + function.getClass().getName() + "'.");
        }

        if(adaptedGoals.isEmpty()) {
            return adaptedGoals;
        }

        if(ownWidth) {
            width = widthPerGoal(function, pipeline, quantile, adaptedGoals, reproducibility);

            return adaptedGoals;
        }

        final KernelBasedSVRFunction svrFunction = (KernelBasedSVRFunction) function;
        final ModelReader<?, ?> reader = surrogate.reader()
                                                  .orElseThrow(() -> new IllegalStateException(NO_READER));
        final PredictiveErrorData errorData = PredictiveErrorData.from(reader);
        width = (candidate, objective) -> errorData.width(candidate, objective, svrFunction, pipeline, quantile);

        return adaptedGoals;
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
     * @throws IllegalArgumentException if the target goal has another distance than {@code 'distance'}, naming the
     *   goal and its distance.
     */
    private static void requireAbsoluteDistance(final Goal.Target goal) {
        final TargetDistance distance = goal.distance();
        final Optional<String> beanName = beanNameOf(distance);
        final boolean isAbsolute = beanName.filter(ABSOLUTE_DISTANCE::equals)
                                           .isPresent();
        if(isAbsolute) {
            return;
        }

        final String objective = goal.name();
        final String type = typeNameOf(distance);
        throw new IllegalArgumentException("'prediction-interval' adapts the target goal of '" + objective + "' only"
                                           + " with the distance 'distance', but it has " + type + ". The width of"
                                           + " the interval has the unit of the output, like the absolute distance"
                                           + " from the target, but not like a squared or a relative distance.");
    }

    /**
     * The width of the interval has the unit of the output, and so has the absolute distance {@code |ŷ − t|} from the
     *   target {@code t} that eq. (24) of Plump et al. (2021) compares with it. A squared or a relative distance has
     *   another unit.
     *
     * @param goals The goals of the fitness.
     * @param adaptedGoals The names of the adapted goals.
     * @throws IllegalArgumentException if an adapted target goal has another distance than {@code 'distance'}, naming
     *   the goal and its distance.
     */
    static void requireAbsoluteDistances(final List<Goal> goals, final Set<String> adaptedGoals) {
        goals.stream()
             .filter(Goal.Target.class::isInstance)
             .map(Goal.Target.class::cast)
             .filter(target -> adaptedGoals.contains(target.name()))
             .forEach(PredictionIntervalStep::requireAbsoluteDistance);
    }

    /**
     * @param function The model.
     * @param slope The slope of the steps after the prediction for an output, at a value of the model itself.
     * @param point The prepared candidate, as the model sees it.
     * @param feature The output.
     * @return The slope at the model's prediction for the output at the prepared candidate.
     */
    static double slopeAtPrediction(final ModelFunction function,
                                    final ToDoubleBiFunction<EStructuralFeature, Double> slope,
                                    final TypedEObject point, final EStructuralFeature feature) {
        final Space output = function.getOutput();
        final TypedEObject predicted = output.newEObject();
        function.apply(point, predicted);
        final double prediction = predicted.eGetAsDouble(feature);

        return slope.applyAsDouble(feature, prediction);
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
        final ToDoubleBiFunction<TypedEObject, EStructuralFeature> slope = pipeline.hasPostparation()
                ? (point, feature) -> slopeAtPrediction(function, pipeline::slope, point, feature)
                : (point, feature) -> 1.0;

        final Space outputs = function.getOutput();

        return standardDeviationWidth(outputs, deviation, pipeline::prepare, slope, quantile);
    }

    /**
     * @param output The outputs of the model.
     * @param deviation The predictive standard deviation of the model.
     * @param prepare The steps before the prediction.
     * @param slope The slope dy/dy' of the steps after the prediction for an output at the prepared candidate.
     * @param quantile The quantile {@code z} of the standard normal distribution.
     * @return The width {@code 2 · z · |dy/dy'| · σ'} with σ' of the model at the prepared candidate.
     */
    static IntervalWidth standardDeviationWidth(final Space output, final PredictiveStandardDeviation deviation,
                                                final UnaryOperator<TypedEObject> prepare,
                                                final ToDoubleBiFunction<TypedEObject, EStructuralFeature> slope,
                                                final double quantile) {
        return (candidate, objective) -> {
            final EStructuralFeature feature = output.find(objective).orElseThrow();
            final TypedEObject point = prepare.apply(candidate);
            final double slopeAtPoint = slope.applyAsDouble(point, feature);
            final double standardDeviation = deviation.standardDeviation(point, feature);

            return 2 * quantile * Math.abs(slopeAtPoint) * standardDeviation;
        };
    }

    @Override
    public String toString() {
        return "prediction-interval";
    }

    /**
     * @param quantile The quantile {@code z} of the standard normal distribution for a predictive standard deviation.
     * @param goals The names of the adapted goals, outputs of the model.
     * @param reproducibility Gets the report of the native numeric libraries if a goal uses σ.
     * @return For every goal, the width of the model's prediction interval if the model predicts one for the goal,
     *   otherwise the width from its predictive standard deviation. The other outputs have no width.
     * @throws IllegalStateException if a goal has neither, e.g. the output of a part of a multi-model without both,
     *   naming the goal.
     */
    static IntervalWidth widthPerGoal(final ModelFunction function, final PredictionPipeline pipeline,
                                      final double quantile, final Set<String> goals,
                                      final ReproducibilityProtocol reproducibility) {
        final IntervalWidth byInterval = function instanceof PredictionInterval interval
                                         ? intervalWidth(function, interval, pipeline)
                                         : null;
        final IntervalWidth byDeviation = function instanceof PredictiveStandardDeviation deviation
                                          ? standardDeviationWidth(function, deviation, pipeline, quantile)
                                          : null;

        final Map<String, IntervalWidth> widths = new HashMap<>();
        for(final EStructuralFeature output : function.getOutput()) {
            final String name = output.getName();
            if(!goals.contains(name)) {
                continue;
            }

            final boolean hasInterval = byInterval != null && ((PredictionInterval) function).providesInterval(output);
            final boolean hasDeviation = byDeviation != null
                                         && ((PredictiveStandardDeviation) function).providesStandardDeviation(output);
            if(hasInterval) {
                widths.put(name, byInterval);
            } else if(hasDeviation) {
                widths.put(name, byDeviation);
                reproducibility.reportNativeLibraries("prediction-interval");
            } else {
                throw new IllegalStateException("The prediction-interval adaption requires a prediction interval or a"
                                                + " predictive standard deviation of every adapted goal, but the"
                                                + " surrogate has none for the goal '" + name + "'.");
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
