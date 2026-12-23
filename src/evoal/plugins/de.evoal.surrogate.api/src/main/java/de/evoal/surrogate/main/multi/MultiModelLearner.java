package de.evoal.surrogate.main.multi;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.ModelFunctionFactory;
import de.evoal.surrogate.api.training.AbstractModelLearner;
import de.evoal.surrogate.api.training.ModelLearner;
import de.evoal.surrogate.main.training.ModelLearnerFactory;

/**
 * Learns a multi-model (DL type {@code 'multi-model'}): one learner per part, each with the
 *   part's inputs and its outputs. Without {@code 'inputs'}, the part uses all inputs of the
 *   multi-model, those of its learner, otherwise those of the learning task.
 *   Every row of the training data goes to every part.
 */
@Dependent
@Named("de.evoal.surrogate.ml.multi-model-learner")
@Slf4j
public class MultiModelLearner extends AbstractModelLearner {
    /**
     * The formats in which a part can be stored in the file of a multi-model, in the order of
     *   preference.
     */
    static final List<String> PART_FORMATS = List.of("pson", "onnx");

    @Inject
    private AttributeHelper helper;

    @Inject
    private ModelLearnerFactory learnerFactory;

    @Inject
    private ModelFunctionFactory functionFactory;

    /**
     * The learners of the parts, in the order of the configuration.
     */
    private final List<ModelLearner> parts = new ArrayList<>();

    /**
     * @throws InitializationException if an output of the learning task belongs to no part or to
     *   several parts, a part uses a feature that is no input or output of the task, or the
     *   model of a part can be stored neither as PSON nor as ONNX.
     */
    @Override
    public ModelLearner init(final EObject configuration) throws InitializationException {
        final List<EObject> partConfigurations = helper.lookup(configuration, "parts");
        if(partConfigurations == null || partConfigurations.isEmpty()) {
            throw new InitializationException("A multi-model needs at least one part.");
        }

        final Set<String> learnedOutputs = new HashSet<>();
        for(final EObject part : partConfigurations) {
            final Space inputs = partInputs(part);
            final Space outputs = features(outputFeatures, helper.lookup(part, "outputs"), "output");
            if(outputs.isEmpty()) {
                throw new InitializationException("A part of the multi-model learns no output.");
            }
            for(final EStructuralFeature output : outputs) {
                if(!learnedOutputs.add(output.getName())) {
                    throw new InitializationException("The output '" + output.getName() + "' belongs to several parts of the multi-model.");
                }
            }

            final EObject model = helper.lookup(part, "model");
            requireStorableAsPart(DynamicEClassProvider.dlTypeOf(model));

            log.info("Creating the part of the multi-model for {} from {}.", outputs, inputs);
            parts.add(learnerFactory.create(model, inputs, outputs));
        }

        for(final EStructuralFeature output : outputFeatures) {
            if(!learnedOutputs.contains(output.getName())) {
                throw new InitializationException("The output '" + output.getName() + "' belongs to no part of the multi-model.");
            }
        }

        return this;
    }

    /**
     * @return The inputs of the part: its {@code 'inputs'}. Without it, the part uses all inputs of the
     *   multi-model, those of its learner, otherwise those of the learning task.
     */
    private Space partInputs(final EObject part) throws InitializationException {
        final List<EStructuralFeature> inputs = helper.lookup(part, "inputs");
        if(inputs == null || inputs.isEmpty()) {
            return inputFeatures;
        }

        return features(inputFeatures, inputs, "input");
    }

    /**
     * @return The features of the space with the names of the given features, in their order.
     * @throws InitializationException if a feature is not in the space.
     */
    private static Space features(final Space space, final List<EStructuralFeature> features, final String kind) throws InitializationException {
        final List<EStructuralFeature> found = new ArrayList<>();
        for(final EStructuralFeature feature : features) {
            final EStructuralFeature match = space.find(feature.getName())
                                                  .orElseThrow(() -> new InitializationException("The " + kind + " '" + feature.getName()
                                                                     + "' of a part is no " + kind + " of the learning task."));
            found.add(match);
        }

        return space.subSpace(found);
    }

    /**
     * @throws InitializationException if the model type can be stored neither as PSON nor as ONNX.
     */
    private void requireStorableAsPart(final String modelName) throws InitializationException {
        final List<String> formats = functionFactory.writableFormats(modelName);
        if(PART_FORMATS.stream().noneMatch(formats::contains)) {
            throw new InitializationException("The model type '" + modelName + "' cannot be a part of a multi-model: a part has to be"
                                              + " stored as " + String.join(" or ", PART_FORMATS) + ", but it supports "
                                              + (formats.isEmpty() ? "no format" : String.join(", ", formats)) + ".");
        }
    }

    @Override
    public void add(final TypedEObject features) {
        for(final ModelLearner part : parts) {
            part.add(features);
        }
    }

    @Override
    public void learn() {
        for(final ModelLearner part : parts) {
            part.learn();
        }
    }

    @Override
    public @NonNull ModelFunction toFunction() {
        final List<ModelFunction> functions = parts.stream()
                                                   .map(ModelLearner::toFunction)
                                                   .toList();

        return new MultiModelFunction(inputFeatures, outputFeatures, functions);
    }
}
