package de.evoal.surrogate.smile.boosting;

import java.util.function.ToLongFunction;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;

import smile.base.cart.Loss;
import smile.data.DataFrame;
import smile.data.formula.Formula;
import smile.math.MathEx;
import smile.regression.GradientTreeBoost;

import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.io.onnx.IntervalONNXFunction;
import de.evoal.surrogate.api.training.ModelLearner;

import de.evoal.surrogate.smile.AbstractSmileLearner;

/**
 * Learns a 'gradient-boosting' model: three Smile gradient boosting models with the same
 *   attributes, for the prediction (least squares for the mean, the 0.5 quantile for the
 *   median), the lower bound (quantile (1 − coverage) / 2) and the upper bound (quantile
 *   (1 + coverage) / 2).
 * <p>
 * Smile draws the rows of each tree from the random generator of the training thread, which
 *   the learner seeds before each fit with a seed of the {@link RandomService}: with
 *   {@code shared} rows all three fits use the same seed, so tree t of each model is fitted on
 *   the same rows, and with {@code independent} rows each fit has its own seed. The stream
 *   is named after the configuration of the learner ({@link RandomService#streamName}).
 */
@Dependent
@Named("de.evoal.surrogate.smile.ml.gradient-boosting-learner")
@Slf4j
public class GradientBoostingLearner extends AbstractSmileLearner {
    /**
     * The start of the name of the random stream of the fits, the DL type.
     */
    static final String STREAM = GradientBoostingFunction.MODEL_NAME;

    /**
     * The response column of the training data.
     */
    private static final String RESPONSE = "y";

    /**
     * The trained model.
     */
    private GradientBoostingFunction function;

    @Inject
    private AttributeHelper helper;

    @Inject
    private RandomService random;

    /**
     * The attributes of the model.
     */
    private Settings settings;

    /**
     * The name of the random stream of this learner ({@link RandomService#streamName}), so two
     *   learners of one MLL file draw different rows.
     */
    private String stream;

    /**
     * Creates the learner, which {@link #init(EObject)} configures.
     */
    public GradientBoostingLearner() {
        super("the gradient boosting model");
    }

    /**
     * @return The training data with the columns {@code x0}, ..., {@code x(n-1)} and the response.
     */
    private static DataFrame dataFrame(final int inputs, final double[][] sources, final double[] targets) {
        final double[][] rows = new double[sources.length][];
        for(int i = 0; i < sources.length; ++i) {
            rows[i] = new double[inputs + 1];
            System.arraycopy(sources[i], 0, rows[i], 0, inputs);
            rows[i][inputs] = targets[i];
        }

        final String[] names = new String[inputs + 1];
        for(int i = 0; i < inputs; ++i) {
            names[i] = GradientBoostingFunction.columnName(i);
        }
        names[inputs] = RESPONSE;

        return DataFrame.of(rows, names);
    }

    /**
     * Fits the three models.
     *
     * @param input The input features.
     * @param output The single output feature.
     * @param sources The inputs of the training rows, in the order of the input space.
     * @param targets The output of the training rows.
     * @param settings The attributes of the model.
     * @param seeds The seed of the learner's random stream with a suffix ({@link #streamOf}).
     * @return The trained model.
     */
    static GradientBoostingFunction fit(final Space input, final Space output, final double[][] sources,
                                        final double[] targets, final Settings settings,
                                        final ToLongFunction<String> seeds) {
        final DataFrame data = dataFrame(input.size(), sources, targets);
        final Formula formula = Formula.lhs(RESPONSE);
        final double alpha = (1.0 - settings.coverage()) / 2.0;
        final double upperQuantile = 1.0 - alpha;

        final Loss predictionLoss = settings.median() ? Loss.quantile(0.5) : Loss.ls();
        final Loss lowerLoss = Loss.quantile(alpha);
        final Loss upperLoss = Loss.quantile(upperQuantile);
        final String predictionStream = streamOf(settings, "prediction");
        final String lowerStream = streamOf(settings, "lower");
        final String upperStream = streamOf(settings, "upper");
        final long predictionSeed = seeds.applyAsLong(predictionStream);
        final long lowerSeed = seeds.applyAsLong(lowerStream);
        final long upperSeed = seeds.applyAsLong(upperStream);

        final GradientTreeBoost prediction = fit(formula, data, predictionLoss, settings, predictionSeed);
        final GradientTreeBoost lower = fit(formula, data, lowerLoss, settings, lowerSeed);
        final GradientTreeBoost upper = fit(formula, data, upperLoss, settings, upperSeed);

        final String pointPrediction = settings.median() ? IntervalONNXFunction.MEDIAN : IntervalONNXFunction.MEAN;
        log.info("Fitted {} trees per model: prediction ({}), lower bound (quantile {}) and upper bound (quantile {}).",
                 settings.trees(), pointPrediction, alpha, upperQuantile);

        return new GradientBoostingFunction(input, output, prediction, lower, upper, settings.shrinkage(),
                                            settings.coverage(), pointPrediction);
    }

    private static GradientTreeBoost fit(final Formula formula, final DataFrame data, final Loss loss,
                                         final Settings settings, final long seed) {
        final GradientTreeBoost.Options options = new GradientTreeBoost.Options(loss, settings.trees(),
                                                                                settings.maxDepth(),
                                                                                settings.maxNodes(),
                                                                                settings.nodeSize(),
                                                                                settings.shrinkage(),
                                                                                settings.samplingFraction(),
                                                                                null, null);

        // Smile draws the rows of each tree from the generator of this thread
        MathEx.setSeed(seed);

        return GradientTreeBoost.fit(formula, data, options);
    }

    @Override
    public ModelLearner init(final EObject configuration) throws InitializationException {
        super.init(configuration);

        stream = RandomService.streamName(STREAM, configuration);

        final EEnumLiteral pointPrediction = helper.lookup(configuration, "point-prediction");
        final EEnumLiteral rowSampling = helper.lookup(configuration, "row-sampling");
        final boolean median = IntervalONNXFunction.MEDIAN.equals(pointPrediction.getName());
        final boolean sharedRows = "shared".equals(rowSampling.getName());
        settings = new Settings(median,
                                helper.lookup(configuration, "number-trees"),
                                helper.lookup(configuration, "shrinkage"),
                                helper.lookup(configuration, "max-depth"),
                                helper.lookup(configuration, "max-nodes"),
                                helper.lookup(configuration, "node-size"),
                                helper.lookup(configuration, "sampling-fraction"),
                                sharedRows,
                                helper.lookup(configuration, "coverage"));

        return this;
    }

    @Override
    public void learn() {
        log.info("Fitting gradient boosting with a prediction interval from {} to {}.", inputFeatures,
                 outputFeatures);
        requireFeatures();

        final double[][] sources = toInputMatrix();
        final double[] targets = toOutputVector();

        log.info("Using {} points for regression.", sources.length);
        final ToLongFunction<String> seeds = suffix -> random.seedFor(stream + suffix);
        function = fit(inputFeatures, outputFeatures, sources, targets, settings, seeds);
    }

    /**
     * @return The suffix of the learner's random stream for a model: none for all three models
     *   with shared rows, one per model otherwise.
     */
    static String streamOf(final Settings settings, final String model) {
        return settings.sharedRows() ? "" : "/" + model;
    }

    @Override
    public @NonNull ModelFunction toFunction() {
        return function;
    }

    /**
     * The attributes of the model.
     *
     * @param median Whether the prediction is the median (otherwise the mean).
     * @param trees The number of trees of each model.
     * @param shrinkage The weight of each tree.
     * @param maxDepth The maximum depth of a tree.
     * @param maxNodes The maximum number of leaves of a tree.
     * @param nodeSize The minimum number of rows in a leaf.
     * @param samplingFraction The share of the rows each tree is fitted on.
     * @param sharedRows Whether tree t of each model is fitted on the same rows.
     * @param coverage The coverage of the prediction interval.
     */
    record Settings(boolean median, int trees, double shrinkage, int maxDepth, int maxNodes, int nodeSize,
                    double samplingFraction, boolean sharedRows, double coverage) {
    }
}
