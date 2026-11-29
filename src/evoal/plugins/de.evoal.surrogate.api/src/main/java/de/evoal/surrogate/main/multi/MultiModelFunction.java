package de.evoal.surrogate.main.multi;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.ecore.EStructuralFeature;

import lombok.Getter;
import lombok.NonNull;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.PredictionInterval;
import de.evoal.surrogate.api.function.PredictiveStandardDeviation;

/**
 * A model whose parts are models of their own (DL type {@code 'multi-model'}). Every output
 *   belongs to exactly one part, which predicts it. The parts share the features of the whole
 *   model: a part reads its inputs from the input of the whole model and writes its outputs into
 *   its output.
 * <p>
 * The predictive standard deviation and the prediction interval of an output come from its part,
 *   if the part has them ({@link #providesStandardDeviation}, {@link #providesInterval}).
 */
public class MultiModelFunction extends ModelFunction implements PredictiveStandardDeviation, PredictionInterval {
    /**
     * The model name of the multi-model.
     */
    public static final String MODEL_NAME = "de.evoal.surrogate.ml.multi-model";

    /**
     * The parts, in the order of the configuration.
     */
    @Getter
    private final List<ModelFunction> parts;

    /**
     * The part of every output, by the name of the output.
     */
    private final Map<String, ModelFunction> partOfOutput = new HashMap<>();

    /**
     * @param input The inputs of the whole model.
     * @param output The outputs of the whole model.
     * @param parts The parts. Their inputs are inputs and their outputs are outputs of the whole
     *   model.
     * @throws IllegalArgumentException if an output belongs to no part or to several parts, or a
     *   part uses a feature that is not one of the whole model.
     */
    public MultiModelFunction(final @NonNull Space input, final @NonNull Space output, final @NonNull List<ModelFunction> parts) {
        super(MODEL_NAME, input, output);
        this.parts = List.copyOf(parts);

        for(final ModelFunction part : this.parts) {
            for(final EStructuralFeature feature : part.getInput()) {
                if(input.find(feature.getName()).isEmpty()) {
                    throw new IllegalArgumentException("The input '" + feature.getName() + "' of a part is no input of the multi-model.");
                }
            }
            for(final EStructuralFeature feature : part.getOutput()) {
                if(output.find(feature.getName()).isEmpty()) {
                    throw new IllegalArgumentException("The output '" + feature.getName() + "' of a part is no output of the multi-model.");
                }
                if(partOfOutput.put(feature.getName(), part) != null) {
                    throw new IllegalArgumentException("The output '" + feature.getName() + "' belongs to several parts of the multi-model.");
                }
            }
        }

        for(final EStructuralFeature feature : output) {
            if(!partOfOutput.containsKey(feature.getName())) {
                throw new IllegalArgumentException("The output '" + feature.getName() + "' belongs to no part of the multi-model.");
            }
        }
    }

    /**
     * Every part predicts its outputs.
     */
    @Override
    public void apply(final @NonNull TypedEObject input, final @NonNull TypedEObject output) {
        for(final ModelFunction part : parts) {
            part.apply(input, output);
        }
    }

    /**
     * @return {@code true} iff all parts are thread-safe.
     */
    @Override
    public boolean isThreadSafe() {
        return parts.stream().allMatch(ModelFunction::isThreadSafe);
    }

    /**
     * @return The part that predicts the output.
     * @throws IllegalArgumentException if the feature is no output of the model.
     */
    public ModelFunction partOf(final @NonNull EStructuralFeature output) {
        final ModelFunction part = partOfOutput.get(output.getName());
        if(part == null) {
            throw new IllegalArgumentException("'" + output.getName() + "' is no output of the multi-model.");
        }

        return part;
    }

    @Override
    public boolean providesStandardDeviation(final @NonNull EStructuralFeature output) {
        return partOf(output) instanceof PredictiveStandardDeviation deviation && deviation.providesStandardDeviation(output);
    }

    /**
     * @throws IllegalStateException if the part of the output has no predictive standard deviation.
     */
    @Override
    public double standardDeviation(final @NonNull TypedEObject input, final @NonNull EStructuralFeature output) {
        if(!providesStandardDeviation(output)) {
            throw new IllegalStateException("The part of the output '" + output.getName() + "' has no predictive standard deviation.");
        }

        return ((PredictiveStandardDeviation) partOf(output)).standardDeviation(input, output);
    }

    @Override
    public boolean providesInterval(final @NonNull EStructuralFeature output) {
        return partOf(output) instanceof PredictionInterval interval && interval.providesInterval(output);
    }

    /**
     * @throws IllegalStateException if the part of the output predicts no interval.
     */
    @Override
    public Interval interval(final @NonNull TypedEObject input, final @NonNull EStructuralFeature output) {
        return withInterval(output).interval(input, output);
    }

    /**
     * @throws IllegalStateException if the part of the output predicts no interval.
     */
    @Override
    public double coverage(final @NonNull EStructuralFeature output) {
        return withInterval(output).coverage(output);
    }

    private PredictionInterval withInterval(final EStructuralFeature output) {
        if(!providesInterval(output)) {
            throw new IllegalStateException("The part of the output '" + output.getName() + "' predicts no interval.");
        }

        return (PredictionInterval) partOf(output);
    }
}
