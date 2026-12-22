package de.evoal.surrogate.knn;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.ecore.EObjectPair;
import de.evoal.core.api.ecore.stream.EObjectPairStreamFactory;
import de.evoal.core.api.ecore.stream.EObjectStreamSupplier;
import de.evoal.core.api.ecore.stream.ListBasedEObjectStreamSupplier;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.training.AbstractModelLearner;
import de.evoal.surrogate.api.training.ModelLearner;

/**
 * Learner of the DL type {@code knn}. kNN has no training: the learner keeps the complete
 *   training rows, which the {@link KNNFunction} searches at each prediction.
 */
@Dependent
@Named("de.evoal.surrogate.knn.ml.knn-learner")
@Slf4j
public class KNNLearner extends AbstractModelLearner {
    /**
     * The name of the attribute and of the model-file entry of the number of neighbours.
     */
    public static final String PARAMETER_K = "k";

    /**
     * The name of the attribute and of the model-file entry of the tie-breaking rule.
     */
    public static final String PARAMETER_TIE_BREAKING = "tie-breaking";

    /**
     * The name of the random stream of the tie breaking by randomisation, the DL type of the rule.
     */
    static final String TIE_NUMBERS_STREAM = TieBreaking.RANDOMISATION.getDlType();

    private KNNFunction function;

    @Inject
    private AttributeHelper helper;

    private int k;

    @Inject
    private RandomService random;

    private TieBreaking tieBreaking;

    /**
     * The name of the random stream of the tie breaking ({@link RandomService#streamName}).
     */
    private String tieNumbersStream = TIE_NUMBERS_STREAM;

    private final List<TypedEObject> trainingData = new ArrayList<>();

    /**
     * Creates a learner that is configured by {@link #init(EObject)}.
     */
    public KNNLearner() {
    }

    /**
     * Creates a configured learner, e.g., for tests.
     *
     * @param k The number of neighbours.
     * @param tieBreaking The rule for the rows tied at the k-th distance.
     * @param random The source of the numbers of the tie breaking by randomisation.
     */
    KNNLearner(final int k, final @NonNull TieBreaking tieBreaking, final @NonNull RandomService random) {
        this.k = k;
        this.tieBreaking = tieBreaking;
        this.random = random;
    }

    @Override
    public void add(final TypedEObject features) {
        trainingData.add(features);
    }

    /**
     * @param k The number of neighbours.
     * @param rows The number of complete training rows.
     * @return A warning if k is at least the number of complete training rows: every prediction
     *   then averages all rows, so the model is constant.
     */
    static Optional<String> constantModelWarning(final int k, final int rows) {
        if(k < rows) {
            return Optional.empty();
        }

        return Optional.of("k = " + k + " is at least the number of complete training rows (" + rows + "), so every "
                           + "prediction averages all rows and the kNN model is constant.");
    }

    @Override
    public ModelLearner init(final EObject configuration) throws InitializationException {
        super.init(configuration);

        k = helper.lookup(configuration, KNNLearner.PARAMETER_K);
        final EObject rule = helper.lookup(configuration, KNNLearner.PARAMETER_TIE_BREAKING);
        final String ruleType = DynamicEClassProvider.dlTypeOf(rule);
        tieBreaking = TieBreaking.fromDlType(ruleType);
        tieNumbersStream = RandomService.streamName(TIE_NUMBERS_STREAM, rule);

        return this;
    }

    /**
     * kNN has no training. The learner keeps the inputs and the outputs of the complete training
     *   rows and warns if every prediction averages all of them. For the tie breaking by
     *   randomisation, it draws the number of the query and one number per complete training row
     *   from the random stream of its tie-breaking rule ({@link #TIE_NUMBERS_STREAM} and the path of
     *   the rule).
     *
     * @throws IllegalStateException if no complete training row is left.
     * @throws IllegalArgumentException if a value of a complete training row is not a finite number.
     */
    @Override
    public void learn() {
        final EObjectStreamSupplier objectStream = new ListBasedEObjectStreamSupplier(trainingData);
        final List<EObjectPair> pairs = EObjectPairStreamFactory.createFromList(inputFeatures, outputFeatures,
                                                                                objectStream)
                                                                .get()
                                                                .toList();

        final int rows = pairs.size();
        if(rows == 0) {
            final List<String> outputs = outputFeatures.stream()
                                                       .map(EStructuralFeature::getName)
                                                       .toList();
            throw new IllegalStateException("The kNN model has no complete training row for the outputs " + outputs
                                            + ". Every row misses a value of an input or an output.");
        }

        final double[][] inputs = pairs.stream()
                                       .map(pair -> valuesOf(pair.getFirst(), inputFeatures))
                                       .toArray(double[][]::new);
        final double[][] outputs = pairs.stream()
                                        .map(pair -> valuesOf(pair.getSecond(), outputFeatures))
                                        .toArray(double[][]::new);
        final TieNumbers tieNumbers = tieNumbersOf(rows);
        function = new KNNFunction(inputFeatures, outputFeatures, inputs, outputs, k, tieBreaking, tieNumbers);

        final Optional<String> warning = constantModelWarning(k, rows);
        warning.ifPresent(log::warn);
    }

    /**
     * @param rows The number of complete training rows.
     * @return The numbers of the tie breaking by randomisation, drawn from the random stream of the rule,
     *   {@code null} for the other rules.
     */
    private TieNumbers tieNumbersOf(final int rows) {
        if(tieBreaking != TieBreaking.RANDOMISATION) {
            return null;
        }

        final RandomGenerator numbers = random.random(tieNumbersStream);

        return TieNumbers.draw(rows, numbers);
    }

    /**
     * @return The function of {@link #learn()}.
     * @throws IllegalStateException if {@link #learn()} was not called.
     */
    @Override
    public ModelFunction toFunction() {
        if(function == null) {
            throw new IllegalStateException("The kNN model is not learnt yet.");
        }

        return function;
    }

    /**
     * @return The values of the features of the row, in the order of the space.
     */
    private static double[] valuesOf(final TypedEObject row, final Space features) {
        return features.stream()
                       .mapToDouble(row::eGetAsDouble)
                       .toArray();
    }
}
