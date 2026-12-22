package de.evoal.surrogate.knn;

import java.util.ArrayList;
import java.util.List;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.NonNull;

import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.io.pson.AbstractPSONWriter;
import de.evoal.surrogate.api.io.pson.Parameter;
import de.evoal.surrogate.api.io.pson.SurrogateConfiguration;

/**
 * Writes a kNN model into a PSON model file, in the format revision {@link KNNPSONReader#FORMAT_REVISION}. The
 *   state of the file holds
 * <ul>
 *   <li>{@code k} and {@code tie-breaking}, the DL type of the rule,</li>
 *   <li>for the tie breaking by randomisation also {@code tie-breaking-query} and {@code tie-breaking-rows},</li>
 *   <li>{@code training-inputs} and {@code training-outputs}: the inputs and the outputs of the training rows as
 *     the learner got them, after the preparation steps, one row per training row and one column per feature of
 *     {@code inputFeatures} and {@code outputFeatures} of the file, in their order.</li>
 * </ul>
 */
@Dependent
@Named("de.evoal.surrogate.knn.ml.knn-writer-pson")
public class KNNPSONWriter extends AbstractPSONWriter {
    @Override
    public int getFormatRevision() {
        return KNNPSONReader.FORMAT_REVISION;
    }

    /**
     * @return The entries of the numbers of the tie breaking by randomisation.
     */
    private static List<Parameter> tieParameters(final TieNumbers numbers) {
        final double query = numbers.query();
        final double[] rows = numbers.rows();

        return List.of(new Parameter(KNNPSONReader.PARAMETER_TIE_QUERY, query),
                       new Parameter(KNNPSONReader.PARAMETER_TIE_ROWS, rows));
    }

    @Override
    protected void toConfiguration(final @NonNull ModelFunction function,
                                   final @NonNull SurrogateConfiguration configuration) {
        final KNNFunction knnFunction = (KNNFunction) function;
        final int k = knnFunction.getK();
        final String rule = knnFunction.getTieBreaking().getDlType();
        final double[][] inputs = knnFunction.getTrainingInputs();
        final double[][] outputs = knnFunction.getTrainingOutputs();

        final List<Parameter> parameters = new ArrayList<>();
        parameters.add(new Parameter(KNNLearner.PARAMETER_K, k));
        parameters.add(new Parameter(KNNLearner.PARAMETER_TIE_BREAKING, rule));
        knnFunction.getTieNumbers()
                   .map(KNNPSONWriter::tieParameters)
                   .ifPresent(parameters::addAll);
        parameters.add(new Parameter(KNNPSONReader.PARAMETER_TRAINING_INPUTS, inputs));
        parameters.add(new Parameter(KNNPSONReader.PARAMETER_TRAINING_OUTPUTS, outputs));

        configuration.getState()
                     .addAll(parameters);
    }
}
