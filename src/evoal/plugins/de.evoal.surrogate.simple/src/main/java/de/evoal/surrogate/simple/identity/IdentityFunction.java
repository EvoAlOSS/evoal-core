package de.evoal.surrogate.simple.identity;

import java.util.List;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.function.ModelFunction;

/**
 * The model {@code identity}: predicts the i-th output feature as the value of the i-th input
 *   feature, in the order of the learning task. The inputs and the outputs need the same number
 *   of features, and the features at the same position need the same type.
 */
@Slf4j
public class IdentityFunction extends ModelFunction {
    /**
     * The name of the model.
     */
    public static final String NAME = "de.evoal.surrogate.simple.ml.identity";

    /**
     * The input features in the order of the learning task.
     */
    private final List<EStructuralFeature> inputs;

    /**
     * The output features in the order of the learning task, the i-th one receives the i-th input.
     */
    private final List<EStructuralFeature> outputs;

    /**
     * Creates the identity from the inputs to the outputs, position by position.
     *
     * @param input The input features in the order of the learning task.
     * @param output The output features in the order of the learning task.
     * @throws IllegalArgumentException if the numbers of features differ or the features at one
     *   position have different types, see {@link #requireMappable}.
     */
    public IdentityFunction(final @NonNull Space input, final @NonNull Space output) {
        super(NAME, input, output);

        requireMappable(input, output);
        this.inputs = List.copyOf(input);
        this.outputs = List.copyOf(output);

        log.info("Using identity mapping from {} to {}.", input, output);
    }

    @Override
    public void apply(final @NonNull TypedEObject input, final @NonNull TypedEObject output) {
        for(int i = 0; i < inputs.size(); ++i) {
            final EStructuralFeature from = inputs.get(i);
            final EStructuralFeature to = outputs.get(i);
            final Object value = input.eGet(from);
            output.eSet(to, value);
        }
    }

    /**
     * {@inheritDoc}
     * <p>
     * The identity has no state.
     */
    @Override
    public boolean isThreadSafe() {
        return true;
    }

    private static List<String> names(final List<EStructuralFeature> features) {
        return features.stream()
                       .map(EStructuralFeature::getName)
                       .toList();
    }

    /**
     * Checks that the identity can map the inputs to the outputs position by position.
     *
     * @param input The input features in the order of the learning task.
     * @param output The output features in the order of the learning task.
     * @throws IllegalArgumentException naming the features if the numbers of features differ, or
     *   naming the pair if the features at one position have different types.
     */
    public static void requireMappable(final @NonNull Space input, final @NonNull Space output) {
        final List<EStructuralFeature> inputs = List.copyOf(input);
        final List<EStructuralFeature> outputs = List.copyOf(output);

        if(inputs.size() != outputs.size()) {
            final List<String> inputNames = names(inputs);
            final List<String> outputNames = names(outputs);
            throw new IllegalArgumentException("The model 'identity' maps the i-th input to the i-th output and "
                    + "needs as many outputs as inputs, but has the inputs " + inputNames + " and the outputs "
                    + outputNames + ".");
        }

        for(int i = 0; i < inputs.size(); ++i) {
            final EStructuralFeature from = inputs.get(i);
            final EStructuralFeature to = outputs.get(i);

            if(from.getEType() == null || !from.getEType().equals(to.getEType())) {
                final String fromType = typeName(from);
                final String toType = typeName(to);
                throw new IllegalArgumentException("The model 'identity' maps the input '" + from.getName()
                        + "' of type " + fromType + " to the output '" + to.getName() + "' of type " + toType
                        + ", but the types must be equal.");
            }
        }
    }

    private static String typeName(final EStructuralFeature feature) {
        return feature.getEType() == null ? "none" : feature.getEType().getName();
    }
}
