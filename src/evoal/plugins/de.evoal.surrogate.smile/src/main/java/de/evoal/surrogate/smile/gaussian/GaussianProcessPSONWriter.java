package de.evoal.surrogate.smile.gaussian;

import java.util.HashMap;
import java.util.Map;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.NonNull;

import smile.regression.GaussianProcessRegression;

import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.io.pson.AbstractPSONWriter;
import de.evoal.surrogate.api.io.pson.Parameter;
import de.evoal.surrogate.api.io.pson.SurrogateConfiguration;

import de.evoal.surrogate.smile.AbstractSmilePSONReader;

/**
 * Writes a {@code 'gaussian-process'} to a PSON model file. The state entry {@value AbstractSmilePSONReader#MODEL}
 *   holds the parameters of the learner ({@value #PARAMETERS}) and the fitted regression ({@value #REGRESSION}).
 */
@Named("de.evoal.surrogate.smile.ml.gaussian-process-writer-pson")
@Dependent
public class GaussianProcessPSONWriter extends AbstractPSONWriter {
    /**
     * The key of the hyperparameters of the kernel after fitting ({@code MercerKernel.hyperparameters()}) in
     *   {@value #REGRESSION}. Older model files lack them, their kernel is the configured one.
     */
    public static final String HYPERPARAMETERS = "hyperparameters";

    /**
     * The key of the log marginal likelihood of the training data under the fitted model in {@value #REGRESSION}, the
     *   measure that fitting the hyperparameters maximises. Older model files lack it.
     */
    public static final String LOG_MARGINAL_LIKELIHOOD = "log-marginal-likelihood";

    /**
     * The key of the mean of the output in {@value #REGRESSION}.
     */
    public static final String MEAN = "mean";

    /**
     * The key of the fitted noise in {@value #REGRESSION}.
     */
    public static final String NOISE = "noise";

    /**
     * The key of the parameters of the learner in the model.
     */
    public static final String PARAMETERS = "parameters";

    /**
     * The key of the regression in the model.
     */
    public static final String REGRESSION = "regression";

    /**
     * The key of the training inputs in {@value #REGRESSION}.
     */
    public static final String REGRESSORS = "regressors";

    /**
     * The key of the standard deviation of the output in {@value #REGRESSION}.
     */
    public static final String SD = "sd";

    /**
     * The key of the weights of the training inputs in {@value #REGRESSION}.
     */
    public static final String WEIGHTS = "weights";

    @Override
    protected void toConfiguration(final @NonNull ModelFunction function,
                                   final @NonNull SurrogateConfiguration configuration) {
        final GaussianProcessFunction process = (GaussianProcessFunction) function;
        final Map<String, Object> parameters = process.getParameters();
        final GaussianProcessRegression<double[]> fitted = process.getRegression();
        final Map<String, Object> regression = toConfiguration(fitted);

        final Map<String, Object> modelConfiguration = new HashMap<>();
        modelConfiguration.put(PARAMETERS, parameters);
        modelConfiguration.put(REGRESSION, regression);

        final Parameter model = Parameter.builder()
                                         .name(AbstractSmilePSONReader.MODEL)
                                         .value(modelConfiguration)
                                         .build();
        configuration.getState()
                     .add(model);
    }

    /**
     * @param regression The fitted Gaussian process.
     * @return Its state in the model file: the training inputs, the weights, the noise, the mean and the standard
     *   deviation of the output, the fitted hyperparameters of the kernel and the log marginal likelihood.
     */
    static Map<String, Object> toConfiguration(final GaussianProcessRegression<double[]> regression) {
        final Map<String, Object> result = new HashMap<>();
        final double[] weights = regression.w.toArray(new double[0]);
        final double[] hyperparameters = regression.kernel.hyperparameters();

        result.put(REGRESSORS, regression.regressors);
        result.put(WEIGHTS, weights);
        result.put(NOISE, regression.noise);
        result.put(MEAN, regression.mean);
        result.put(SD, regression.sd);
        // the kernel of the MLL file with fitted hyperparameters ('iterations' > 0)
        result.put(HYPERPARAMETERS, hyperparameters);
        result.put(LOG_MARGINAL_LIKELIHOOD, regression.L);

        return result;
    }
}
