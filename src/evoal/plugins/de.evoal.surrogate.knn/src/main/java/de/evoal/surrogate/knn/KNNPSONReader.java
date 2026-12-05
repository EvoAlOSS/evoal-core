package de.evoal.surrogate.knn;

import de.evoal.core.api.ecore.EObjectPair;
import de.evoal.core.api.ecore.stream.EObjectPairStreamFactory;
import de.evoal.core.api.ecore.stream.EObjectPairStreamSupplier;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.io.pson.AbstractPSONReader;
import de.evoal.surrogate.api.io.pson.Parameter;
import de.evoal.surrogate.api.io.pson.SurrogateConfiguration;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Optional;

@Named("de.evoal.surrogate.knn.ml.knn-reader-pson")
@Dependent
@Slf4j
public class KNNPSONReader extends AbstractPSONReader {
    public static final String PARAMETER_TRAINING = "training";

    /**
     * The model-file entry of the number z of the query, tie breaking by randomisation only.
     */
    public static final String PARAMETER_TIE_QUERY = "tie-breaking-query";

    /**
     * The model-file entry of the numbers Z_i of the training rows, tie breaking by
     *   randomisation only.
     */
    public static final String PARAMETER_TIE_ROWS = "tie-breaking-rows";

    @Override
    public @NonNull ModelFunction load() {
        final SurrogateConfiguration configuration = storage
                .getConfiguration()
                .get();

        final int k = (int)configuration.getState()
                        .stream()
                        .filter(p -> KNNLerner.PARAMETER_K.equals(p.getName()))
                        .map(Parameter::getValue)
                        .findFirst()
                        .get();

        // TODO Perhaps, we should store the training data along-side the model.
        //  Currently, we are it storing multiple times.
        final List<EObjectPair> training = (List<EObjectPair>) configuration.getState()
                        .stream()
                        .filter(p -> KNNPSONReader.PARAMETER_TRAINING.equals(p.getName()))
                        .map(Parameter::getValue)
                        .findFirst()
                        .get();


        final EObjectPairStreamSupplier pairSupplier = EObjectPairStreamFactory.createFromList(getInput(), getOutput(), training);

        final TieBreaking tieBreaking = tieBreakingOf(configuration);
        final TieNumbers tieNumbers = tieBreaking == TieBreaking.RANDOMISATION ? tieNumbersOf(configuration) : null;

        return new KNNFunction(getInput(), getOutput(), pairSupplier, k, tieBreaking, tieNumbers);
    }

    /**
     * @return The numbers of the tie breaking by randomisation that the model file stores.
     * @throws IllegalStateException if the model file stores none.
     */
    private TieNumbers tieNumbersOf(final SurrogateConfiguration configuration) {
        final Optional<Object> query = valueOf(configuration, PARAMETER_TIE_QUERY);
        final Optional<Object> rows = valueOf(configuration, PARAMETER_TIE_ROWS);
        final boolean missing = query.isEmpty() || rows.isEmpty();
        if(missing) {
            final String model = storage.getFile()
                                        .map(file -> "file '" + file + "'")
                                        .orElse("in memory");
            final String rule = TieBreaking.RANDOMISATION.getDlType();
            throw new IllegalStateException("The kNN model " + model + " uses the tie breaking '" + rule
                                            + "' but stores no numbers for it ('" + PARAMETER_TIE_QUERY + "' and '"
                                            + PARAMETER_TIE_ROWS + "'). Train the model again.");
        }

        return new TieNumbers((Double) query.get(), (double[]) rows.get());
    }

    private static Optional<Object> valueOf(final SurrogateConfiguration configuration, final String name) {
        return configuration.getState()
                            .stream()
                            .filter(p -> name.equals(p.getName()))
                            .map(Parameter::getValue)
                            .findFirst();
    }

    /**
     * @return The tie-breaking rule that the model file stores. A model file written before the
     *   rule could be chosen has none and predicts as then, with {@link TieBreaking#BY_INDICES}.
     */
    private TieBreaking tieBreakingOf(final SurrogateConfiguration configuration) {
        return configuration.getState()
                            .stream()
                            .filter(p -> KNNLerner.PARAMETER_TIE_BREAKING.equals(p.getName()))
                            .map(p -> TieBreaking.fromDlType((String) p.getValue()))
                            .findFirst()
                            .orElseGet(KNNPSONReader::fallbackTieBreaking);
    }

    private static TieBreaking fallbackTieBreaking() {
        final String rule = TieBreaking.BY_INDICES.getDlType();
        log.warn("The kNN model file stores no tie-breaking, so the model predicts with '{}' as before. "
                 + "Train the model again to choose a rule.", rule);

        return TieBreaking.BY_INDICES;
    }
}
