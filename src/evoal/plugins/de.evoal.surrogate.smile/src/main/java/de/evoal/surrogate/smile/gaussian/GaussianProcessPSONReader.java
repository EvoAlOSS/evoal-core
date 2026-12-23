package de.evoal.surrogate.smile.gaussian;

import java.util.Map;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import smile.math.kernel.MercerKernel;
import smile.regression.GaussianProcessRegression;
import smile.tensor.Cholesky;
import smile.tensor.DenseMatrix;
import smile.tensor.Vector;

import de.evoal.models.core.ecore.Space;
import de.evoal.surrogate.api.function.ModelFunction;

import de.evoal.surrogate.smile.AbstractSmilePSONReader;
import de.evoal.surrogate.smile.KernelFactory;

/**
 * Reads a {@code 'gaussian-process'} from a PSON model file, whose state {@link GaussianProcessPSONWriter} describes.
 */
@Named("de.evoal.surrogate.smile.ml.gaussian-process-reader-pson")
@Dependent
@Slf4j
public class GaussianProcessPSONReader extends AbstractSmilePSONReader {
    /**
     * @param kernel The kernel of the stored Gaussian process.
     * @param regressors The stored regressors.
     * @param noise The stored noise.
     * @param kernelName The name of the kernel for messages.
     * @param model The model file for messages.
     * @return The Cholesky factor of K + noise · I.
     * @throws IllegalStateException naming the model file, the kernel and the noise if K + noise · I is not positive
     *   definite.
     */
    private static Cholesky cholesky(final MercerKernel<double[]> kernel, final double[][] regressors,
                                     final double noise, final String kernelName, final String model) {
        final DenseMatrix matrix = kernel.K(regressors);
        for(int i = 0; i < regressors.length; ++i) {
            matrix.add(i, i, noise);
        }

        try {
            return matrix.cholesky();
        } catch(final ArithmeticException e) {
            throw new IllegalStateException("The kernel matrix of the Gaussian process of the " + model + " with the "
                                            + "kernel " + kernelName + " plus the noise " + noise + " is not positive "
                                            + "definite (" + e.getMessage() + "). Train the model again.", e);
        }
    }

    /**
     * @throws IllegalStateException naming the model file and the entry if an entry is missing or has another type,
     *   or if the kernel matrix of the stored Gaussian process plus its noise is not positive definite.
     */
    @Override
    @SuppressWarnings("unchecked")
    protected @NonNull ModelFunction read(final int revision) {
        final Entries model = readModel(storage);
        final Entries parameters = model.nested(GaussianProcessPSONWriter.PARAMETERS);
        final Entries regression = model.nested(GaussianProcessPSONWriter.REGRESSION);

        final Map<String, Object> parameterMap = (Map<String, Object>) parameters.values();
        final Map<String, Object> kernelMap = parameters.get(KernelFactory.KERNEL_PARAMETER, Map.class);
        final GaussianProcessRegression<double[]> restored = toRegression(kernelMap, regression);
        final Space input = getInput();
        final Space output = getOutput();

        return new GaussianProcessFunction(input, output, restored, parameterMap);
    }

    /**
     * @param weights The stored weights: an array, or a one-column matrix (files written with Smile 5 before the
     *   weights were stored as an array).
     * @return The weights as an array.
     */
    private static double[] toArray(final Object weights) {
        if(weights instanceof double[] array) {
            return array;
        }

        if(weights instanceof DenseMatrix matrix && matrix.ncol() == 1) {
            final double[] array = new double[matrix.nrow()];
            for(int i = 0; i < array.length; ++i) {
                array[i] = matrix.get(i, 0);
            }
            return array;
        }

        throw new IllegalStateException("The weights of the Gaussian process are neither an array nor a column "
                                        + "vector.");
    }

    /**
     * Restores the regression of a model file. The Cholesky factor of K + noise · I, which the predictive standard
     *   deviation needs, is recomputed from the regressors instead of being stored (n² values). The fit computed the
     *   same factor.
     *
     * @param kernelConfiguration The configuration of the kernel of the MLL file (see
     *   {@link KernelFactory#toKernelConfiguration}).
     * @param regression The stored regression (see {@link GaussianProcessPSONWriter#toConfiguration}).
     * @return The regression with the fitted kernel, if the hyperparameters are stored.
     * @throws IllegalStateException naming the model file and the entry if an entry is missing or has another type,
     *   or naming the model file, the kernel and the noise if K + noise · I is not positive definite.
     */
    static GaussianProcessRegression<double[]> toRegression(final Map<String, Object> kernelConfiguration,
                                                            final Entries regression) {
        final MercerKernel<double[]> configured = KernelFactory.toKernel(kernelConfiguration);
        final MercerKernel<double[]> kernel = regression.find(GaussianProcessPSONWriter.HYPERPARAMETERS,
                                                              double[].class)
                                                        .map(configured::of)
                                                        .orElse(configured);
        log.info("Gaussian process with kernel {}.", kernel);

        final double[][] regressors = regression.get(GaussianProcessPSONWriter.REGRESSORS, double[][].class);
        final Object storedWeights = regression.get(GaussianProcessPSONWriter.WEIGHTS, Object.class);
        final double[] weightArray = toArray(storedWeights);
        final Vector weights = Vector.column(weightArray);
        final double noise = regression.get(GaussianProcessPSONWriter.NOISE, Double.class);
        final double mean = regression.get(GaussianProcessPSONWriter.MEAN, Double.class);
        final double sd = regression.get(GaussianProcessPSONWriter.SD, Double.class);
        final double logMarginalLikelihood = regression.find(GaussianProcessPSONWriter.LOG_MARGINAL_LIKELIHOOD,
                                                             Double.class)
                                                       .orElse(Double.NaN);
        final String kernelName = KernelFactory.toKernelName(kernelConfiguration);
        final Cholesky cholesky = cholesky(kernel, regressors, noise, kernelName, regression.model());

        return new GaussianProcessRegression<>(kernel, regressors, weights, noise, mean, sd, cholesky,
                                               logMarginalLikelihood);
    }
}
