package de.evoal.surrogate.adaption.density;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.EObjectPair;
import de.evoal.core.api.ecore.stream.EObjectPairStreamFactory;
import de.evoal.core.api.ecore.stream.EObjectPairStreamSupplier;
import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.io.ModelWriter;
import de.evoal.surrogate.api.io.pson.Parameter;
import de.evoal.surrogate.api.training.SurrogateInformationCalculator;

/**
 * Calculates the density of every input and output feature of the trained surrogate from the
 *   training rows and stores it as information of the feature with the model. The rows are
 *   read once, and rows with a missing value are left out for all features.
 */
public abstract class AbstractDensityEstimation extends SurrogateInformationCalculator {
    /**
     * The name of the DL function, for messages.
     */
    private final String name;

    /**
     * @param name The name of the DL function, for messages.
     */
    protected AbstractDensityEstimation(final String name) {
        this.name = name;
    }

    /**
     * @throws IllegalStateException if the model has no writer for its information, or if a feature has fewer than
     *   two training values.
     */
    @Override
    public Optional<Object> calculate(final InterpreterState context, final Object[] arguments) {
        readArguments(arguments);

        final ModelFunction function = functionData.function();
        final Space inputs = function.getInput();
        final Space outputs = function.getOutput();
        final EObjectPairStreamSupplier assessed = assessedData();
        final List<EObjectPair> rows = EObjectPairStreamFactory.createFromList(inputs, outputs, assessed)
                                                               .get()
                                                               .toList();
        final ModelWriter writer = functionData.writer()
                                               .orElseThrow(() -> new IllegalStateException("The model has no writer"
                                                                                            + " for its information."));

        for(final EStructuralFeature feature : inputs) {
            store(rows, EObjectPair::getFirst, feature,
                  parameter -> writer.addInputFeatureInformation(feature, parameter));
        }

        for(final EStructuralFeature feature : outputs) {
            store(rows, EObjectPair::getSecond, feature,
                  parameter -> writer.addOutputFeatureInformation(feature, parameter));
        }

        return Optional.empty();
    }

    /**
     * @param values The training values of one feature, at least two.
     * @return The density of the values.
     */
    protected abstract DensityData calculateDensityData(final double[] values);

    /**
     * Reads the arguments of the call in {@code specify gof}.
     *
     * @param arguments The arguments of the DL function.
     */
    protected abstract void readArguments(final Object[] arguments);

    /**
     * Both densities need a variance, so at least two training values.
     *
     * @throws IllegalStateException naming the feature and the estimation if there are fewer
     *   than two values.
     */
    static void requireTwoValues(final double[] values, final String feature, final String estimation) {
        if(values.length < 2) {
            final String found = values.length == 1 ? "is one." : "are none.";
            throw new IllegalStateException("'" + estimation + "' needs at least two complete training rows to "
                                            + "estimate the density of '" + feature + "', but there " + found);
        }
    }

    /**
     * Calculates the density of the training values of a feature and stores it.
     *
     * @param rows The training rows.
     * @param side The inputs or the outputs of a row.
     * @param feature The feature.
     * @param appender Adds one parameter to the information of the feature.
     * @throws IllegalStateException if the feature has fewer than two training values.
     */
    private void store(final List<EObjectPair> rows,
                       final Function<EObjectPair, TypedEObject> side,
                       final EStructuralFeature feature,
                       final Consumer<Parameter> appender) {
        final double[] values = valuesOf(rows, side, feature);
        final String featureName = feature.getName();
        requireTwoValues(values, featureName, name);

        final DensityData density = calculateDensityData(values);
        density.attachTo(appender);
    }

    /**
     * @return The values of a feature in the order of the rows.
     */
    static double[] valuesOf(final List<EObjectPair> rows,
                             final Function<EObjectPair, TypedEObject> side,
                             final EStructuralFeature feature) {
        return rows.stream()
                   .mapToDouble(pair -> side.apply(pair).eGetAsDouble(feature))
                   .toArray();
    }
}
