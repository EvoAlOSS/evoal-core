package de.evoal.surrogate.main.gof;

import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.interpreter.InterpreterState;

import de.evoal.surrogate.api.training.PredictedValues;
import de.evoal.surrogate.api.training.SurrogateInformationCalculator;

/**
 * A goodness-of-fit measure: compares the predictions of the surrogate with the actual values
 *   of the assessed data set (the training data while learning, the test data while testing,
 *   the held-out rows of a resampling scheme) and records one value per output feature in the
 *   {@link de.evoal.surrogate.api.training.GoodnessOfFit}. If the data set comes with its
 *   predictions ({@link de.evoal.surrogate.api.training.GoodnessOfFit#predictions()}), the
 *   measure uses them instead of predicting with the surrogate.
 */
@Slf4j
public abstract class GoodnessOfFitMeasure extends SurrogateInformationCalculator {
    @Override
    protected final boolean describesTrainingData() {
        return false;
    }

    @Override
    public final Optional<Object> calculate(final InterpreterState context, final Object[] arguments) {
        readArguments(arguments);

        final String dataSet = goodnessOfFit.dataSet();
        final Optional<Map<EStructuralFeature, PredictedValues>> predictions = goodnessOfFit.predictions();
        final Map<EStructuralFeature, PredictedValues> values =
                predictions.orElseGet(() -> PredictedValues.collect(functionData, assessedData()));

        for(final Map.Entry<EStructuralFeature, PredictedValues> entry : values.entrySet()) {
            final String feature = entry.getKey().getName();
            final OptionalDouble value = measure(entry.getValue());

            if(value.isEmpty()) {
                if(predictions.isPresent()) {
                    // the caller that predicted reports it, e.g. once per resampling scheme
                    log.debug("{} of {} is undefined on the {} data: {}.", this, feature, dataSet, whyUndefined());
                } else {
                    log.warn("{} of {} is undefined on the {} data: {}.", this, feature, dataSet, whyUndefined());
                }
                continue;
            }

            if(predictions.isPresent()) {
                log.debug("{} of {} on the {} data: {}", this, feature, dataSet, value.getAsDouble());
            } else {
                log.info("{} of {} on the {} data: {}", this, feature, dataSet, value.getAsDouble());
            }
            goodnessOfFit.record(entry.getKey(), qualifiedName(), dataSet, value.getAsDouble());
        }

        return Optional.empty();
    }

    /**
     * @return The key of the values of the measure: the qualified name of its DL function, followed by
     *   its argument for a measure with a parameter, e.g. {@code de.evoal.surrogate.ml.rrse(training)}.
     */
    protected abstract String qualifiedName();

    /**
     * Calculates the measure of one output feature.
     *
     * @param values The actual and the predicted values of the feature.
     * @return The value, or empty if the measure is undefined for these values.
     */
    protected abstract OptionalDouble measure(final PredictedValues values);

    /**
     * Reads the arguments of the call before the measure runs, e.g. the mean of {@code rrse}. A
     *   measure without parameters has nothing to read: {@code evoal-lang} rejects a call with
     *   arguments.
     *
     * @param arguments The values of the arguments of the call.
     */
    protected void readArguments(final Object[] arguments) {
    }

    /**
     * @return Why the measure can be undefined, for the warning.
     */
    protected abstract String whyUndefined();
}
