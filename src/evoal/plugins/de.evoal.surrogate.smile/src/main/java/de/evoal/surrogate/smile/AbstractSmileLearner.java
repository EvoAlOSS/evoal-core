package de.evoal.surrogate.smile;

import java.util.ArrayList;
import java.util.List;

import lombok.NonNull;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.training.AbstractModelLearner;

/**
 * Base of the learners of surrogate.smile, whose models learn exactly one output from at least one input. The learner
 *   keeps a copy of every training row and gives Smile the inputs as a matrix and the output as a vector, in the
 *   order of the rows and of the input features.
 */
public abstract class AbstractSmileLearner extends AbstractModelLearner {
    /**
     * The model for messages, e.g. {@code the Gaussian process}.
     */
    private final String model;

    /**
     * Copies of the training rows, in the order in which they were added.
     */
    private final List<TypedEObject> trainingData = new ArrayList<>();

    /**
     * @param model The model for messages, e.g. {@code the Gaussian process}.
     */
    protected AbstractSmileLearner(final @NonNull String model) {
        this.model = model;
    }

    /**
     * Keeps a copy of the row, so that a later change of the row does not change the training data.
     */
    @Override
    public void add(final TypedEObject features) {
        final TypedEObject copy = features.copy();

        trainingData.add(copy);
    }

    /**
     * @return The model for the start of a sentence, e.g. {@code The Gaussian process}.
     */
    private String capitalised() {
        final String first = model.substring(0, 1)
                                  .toUpperCase();

        return first + model.substring(1);
    }

    /**
     * @return The number of training rows.
     */
    protected int getNumberOfRows() {
        return trainingData.size();
    }

    /**
     * Checks the features of the model: exactly one output and at least one input. Langium checks them for a DSL
     *   file, so this is the guard of the Java API.
     *
     * @throws IllegalArgumentException naming the model if it has no input or not exactly one output.
     */
    protected void requireFeatures() {
        if(inputFeatures.isEmpty()) {
            throw new IllegalArgumentException("The input features of " + model + " are empty, but it needs at least "
                                               + "one.");
        }

        if(outputFeatures.size() != 1) {
            final List<String> names = outputFeatures.stream()
                                                     .map(EStructuralFeature::getName)
                                                     .toList();
            throw new IllegalArgumentException(capitalised() + " predicts exactly one output, but its output features "
                                               + "are " + names + ".");
        }
    }

    /**
     * The Hellinger kernel is only defined on non-negative inputs. The check runs on the training inputs after the
     *   preparation steps, e.g. a {@code 'z-score-normalisation'}, so that a negative input stops the training instead
     *   of a later prediction.
     *
     * @param inputs The prepared training inputs, one row per training row.
     * @throws IllegalArgumentException naming the input and the row if a training input is negative.
     */
    protected void requireNonNegativeInputs(final double[][] inputs) {
        final List<String> names = inputFeatures.stream()
                                                .map(EStructuralFeature::getName)
                                                .toList();

        for(int row = 0; row < inputs.length; ++row) {
            for(int feature = 0; feature < inputs[row].length; ++feature) {
                if(inputs[row][feature] < 0.0) {
                    final String name = names.get(feature);
                    final double value = inputs[row][feature];
                    final int number = row + 1;
                    throw new IllegalArgumentException("The Hellinger kernel of " + model + " needs non-negative "
                                                       + "inputs, but the input '" + name + "' of training row "
                                                       + number + " is " + value + " after the preparation steps.");
                }
            }
        }
    }

    /**
     * @return The inputs of the training rows, one row per training row and one column per input feature.
     */
    protected double[][] toInputMatrix() {
        return trainingData.stream()
                           .map(row -> valuesOf(row, inputFeatures))
                           .toArray(double[][]::new);
    }

    /**
     * @return The output of the training rows, one value per training row.
     */
    protected double[] toOutputVector() {
        final EStructuralFeature output = outputFeatures.iterator()
                                                        .next();

        return trainingData.stream()
                           .mapToDouble(row -> row.eGetAsDouble(output))
                           .toArray();
    }

    /**
     * @return The values of the features in the row, in the order of the features.
     */
    private static double[] valuesOf(final TypedEObject row, final Space features) {
        return features.stream()
                       .mapToDouble(row::eGetAsDouble)
                       .toArray();
    }
}
