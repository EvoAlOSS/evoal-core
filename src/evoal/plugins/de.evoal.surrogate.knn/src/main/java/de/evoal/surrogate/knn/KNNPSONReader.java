package de.evoal.surrogate.knn;

import java.util.List;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.NonNull;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.models.core.ecore.Space;
import de.evoal.surrogate.api.io.pson.AbstractPSONReader;

/**
 * Reads a kNN model from a PSON model file of the format revision {@link #FORMAT_REVISION}, whose state
 *   {@link KNNPSONWriter} describes. The columns of the training rows are matched with the features by position, in
 *   the order of {@code inputFeatures} and {@code outputFeatures} of the file. A file of the first revision, which
 *   stored every training row twice as an {@code object-pair} with all features of the data, stops with an error
 *   that asks to train the model again.
 */
@Named("de.evoal.surrogate.knn.ml.knn-reader-pson")
@Dependent
@SuppressWarnings("rawtypes")
public class KNNPSONReader extends AbstractPSONReader {
    /**
     * The format revision of the kNN model files: 1 stored the training rows as {@code object-pair}s in the entry
     *   {@code training}, 2 stores them as the matrices {@value #PARAMETER_TRAINING_INPUTS} and
     *   {@value #PARAMETER_TRAINING_OUTPUTS}.
     */
    public static final int FORMAT_REVISION = 2;

    /**
     * The model-file entry of the number z of the query, tie breaking by randomisation only.
     */
    public static final String PARAMETER_TIE_QUERY = "tie-breaking-query";

    /**
     * The model-file entry of the numbers Z_i of the training rows, tie breaking by
     *   randomisation only.
     */
    public static final String PARAMETER_TIE_ROWS = "tie-breaking-rows";

    /**
     * The model-file entry of the inputs of the training rows, one row per training row and one column per input.
     */
    public static final String PARAMETER_TRAINING_INPUTS = "training-inputs";

    /**
     * The model-file entry of the outputs of the training rows, one row per training row and one column per output.
     */
    public static final String PARAMETER_TRAINING_OUTPUTS = "training-outputs";

    @Override
    public int getFormatRevision() {
        return FORMAT_REVISION;
    }

    /**
     * @throws IllegalStateException naming the model file and the entry if an entry is missing or has the wrong
     *   type, if the sizes of the entries do not fit each other or the features, or if they hold no valid kNN model.
     */
    @Override
    protected @NonNull KNNFunction read(final int revision) {
        final int k = readStateEntry(storage, KNNLerner.PARAMETER_K, Integer.class);
        final TieBreaking tieBreaking = tieBreakingOf();
        final double[][] inputs = readStateEntry(storage, PARAMETER_TRAINING_INPUTS, double[][].class);
        final double[][] outputs = readStateEntry(storage, PARAMETER_TRAINING_OUTPUTS, double[][].class);
        final Space input = getInput();
        final Space output = getOutput();

        requireRows(PARAMETER_TRAINING_INPUTS, inputs, input);
        requireRows(PARAMETER_TRAINING_OUTPUTS, outputs, output);
        requireSameNumberOfRows(PARAMETER_TRAINING_OUTPUTS, outputs.length, inputs.length);
        final TieNumbers tieNumbers = tieBreaking == TieBreaking.RANDOMISATION ? tieNumbersOf(inputs.length) : null;

        try {
            return new KNNFunction(input, output, inputs, outputs, k, tieBreaking, tieNumbers);
        } catch(final IllegalArgumentException e) {
            throw invalid(e);
        }
    }

    /**
     * @return The exception for a model file whose entries hold no valid kNN model, naming the file.
     */
    private IllegalStateException invalid(final IllegalArgumentException cause) {
        final String model = describe(storage);

        return new IllegalStateException("The " + model + " holds no valid kNN model. " + cause.getMessage()
                                         + " Train the model again.", cause);
    }

    /**
     * @param name The entry of the matrix.
     * @param rows The rows of the matrix.
     * @param features The features of its columns.
     * @throws IllegalStateException naming the model file and the entry if the matrix has no row or its rows have
     *   another number of columns than there are features.
     */
    private void requireRows(final String name, final double[][] rows, final Space features) {
        final String model = describe(storage);
        if(rows.length == 0) {
            throw new IllegalStateException("The entry '" + name + "' of the " + model + " has no row. Train the "
                                            + "model again.");
        }

        final int columns = rows[0].length;
        final int expected = features.size();
        if(columns != expected) {
            final List<String> names = features.stream()
                                               .map(EStructuralFeature::getName)
                                               .toList();
            throw new IllegalStateException("The entry '" + name + "' of the " + model + " has " + columns
                                            + " columns, but the model has the " + expected + " features " + names
                                            + ". Train the model again.");
        }
    }

    /**
     * @param name The entry with one value per training row.
     * @param size The number of its values.
     * @param rows The number of rows of {@value #PARAMETER_TRAINING_INPUTS}.
     * @throws IllegalStateException naming the model file and both entries if the numbers differ.
     */
    private void requireSameNumberOfRows(final String name, final int size, final int rows) {
        if(size != rows) {
            final String model = describe(storage);
            throw new IllegalStateException("The entry '" + name + "' of the " + model + " has " + size + " rows, "
                                            + "but '" + PARAMETER_TRAINING_INPUTS + "' has " + rows + ". Train the "
                                            + "model again.");
        }
    }

    /**
     * @return The tie-breaking rule that the model file stores.
     * @throws IllegalStateException naming the model file and the entry if the entry is missing, no string or no
     *   known rule.
     */
    private TieBreaking tieBreakingOf() {
        final String rule = readStateEntry(storage, KNNLerner.PARAMETER_TIE_BREAKING, String.class);

        try {
            return TieBreaking.fromDlType(rule);
        } catch(final IllegalArgumentException e) {
            throw invalid(e);
        }
    }

    /**
     * @param rows The number of training rows.
     * @return The numbers of the tie breaking by randomisation that the model file stores.
     * @throws IllegalStateException naming the model file and the entry if an entry is missing or has the wrong
     *   type, if the number of rows does not fit, or if a number is outside [0, 1].
     */
    private TieNumbers tieNumbersOf(final int rows) {
        final double query = readStateEntry(storage, PARAMETER_TIE_QUERY, Double.class);
        final double[] numbers = readStateEntry(storage, PARAMETER_TIE_ROWS, double[].class);
        requireSameNumberOfRows(PARAMETER_TIE_ROWS, numbers.length, rows);

        try {
            return new TieNumbers(query, numbers);
        } catch(final IllegalArgumentException e) {
            throw invalid(e);
        }
    }
}
