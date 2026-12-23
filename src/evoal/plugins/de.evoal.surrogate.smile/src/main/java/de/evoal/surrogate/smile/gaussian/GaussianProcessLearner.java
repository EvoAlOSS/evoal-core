package de.evoal.surrogate.smile.gaussian;

import java.util.HashMap;
import java.util.Map;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;

import smile.math.kernel.MercerKernel;
import smile.regression.GaussianProcessRegression;

import de.evoal.core.api.reproducibility.ReproducibilityProtocol;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.training.ModelLearner;

import de.evoal.surrogate.smile.AbstractSmileLearner;
import de.evoal.surrogate.smile.KernelFactory;

/**
 * Learns a {@code 'gaussian-process'}: Smile's Gaussian process regression on the training rows as the preparation
 *   steps leave them, without a normalisation of its own. With {@code 'iterations'} > 0 it fits the hyperparameters
 *   of the kernel and the noise. If that fit fails, it keeps the configured kernel and noise and warns, unless the
 *   configured kernel and noise fail as well, whose error then stops the training.
 */
@Dependent
@Named("de.evoal.surrogate.smile.ml.gaussian-process-learner")
@Slf4j
public class GaussianProcessLearner extends AbstractSmileLearner {
    /**
     * The attribute of the maximum number of iterations of the fit.
     */
    public static final String MLL_ITERATIONS_PARAMETER = "iterations";

    /**
     * The attribute of the noise.
     */
    public static final String MLL_NOISE_PARAMETER = "noise";

    /**
     * The attribute of the tolerance of the fit.
     */
    public static final String MLL_TOLERANCE_PARAMETER = "tolerance";

    /**
     * The model for messages.
     */
    private static final String MODEL = "the Gaussian process";

    /**
     * The parameters of the learner as the model file stores them.
     */
    private final Map<String, Object> configuration = new HashMap<>();

    @Inject
    private AttributeHelper helper;

    /**
     * The maximum number of iterations of the fit of the hyperparameters, 0 keeps the configured kernel and noise.
     */
    private int iterations;

    /**
     * The noise variance added to the diagonal of the kernel matrix.
     */
    private double noise;

    /**
     * The learned regression model.
     */
    private GaussianProcessRegression<double[]> regression;

    @Inject
    private ReproducibilityProtocol reproducibility;

    /**
     * The tolerance of the fit of the hyperparameters.
     */
    private double tolerance;

    /**
     * Creates the learner, which {@link #init(EObject)} configures.
     */
    public GaussianProcessLearner() {
        super(MODEL);
    }

    /**
     * Creates a configured learner, e.g. for tests.
     *
     * @param noise The noise variance added to the diagonal of the kernel matrix.
     * @param tolerance The tolerance of the fit of the hyperparameters.
     * @param iterations The maximum number of iterations of the fit, 0 keeps the configured kernel and noise.
     * @param kernel The kernel configuration as {@link KernelFactory#toKernelConfiguration} gives it.
     */
    GaussianProcessLearner(final double noise, final double tolerance, final int iterations,
                           final Map<String, Object> kernel) {
        this();

        this.noise = noise;
        this.tolerance = tolerance;
        this.iterations = iterations;
        this.reproducibility = new ReproducibilityProtocol();

        this.configuration.put(MLL_ITERATIONS_PARAMETER, iterations);
        this.configuration.put(KernelFactory.KERNEL_PARAMETER, kernel);
        this.configuration.put(MLL_NOISE_PARAMETER, noise);
        this.configuration.put(MLL_TOLERANCE_PARAMETER, tolerance);
    }

    /**
     * Fits Smile's Gaussian process regression. Smile does not normalise the output: the preparation steps do.
     *
     * @param inputs The prepared training inputs.
     * @param outputs The prepared training outputs.
     * @param kernel The configured kernel.
     * @param maxIterations The maximum number of iterations of the fit of the hyperparameters, 0 switches it off.
     * @param kernelName The name of the kernel for messages.
     * @return The regression.
     * @throws IllegalStateException naming the model, the kernel and the noise if the kernel matrix plus the noise is
     *   not positive definite, which Smile reports as a failing Cholesky decomposition.
     */
    private GaussianProcessRegression<double[]> fit(final double[][] inputs, final double[] outputs,
                                                    final MercerKernel<double[]> kernel, final int maxIterations,
                                                    final String kernelName) {
        final GaussianProcessRegression.Options options =
                new GaussianProcessRegression.Options(noise, false, tolerance, maxIterations);

        try {
            return GaussianProcessRegression.fit(inputs, outputs, kernel, options);
        } catch(final ArithmeticException e) {
            throw new IllegalStateException("The kernel matrix of " + MODEL + " with the kernel " + kernelName
                                            + " plus the noise " + noise + " is not positive definite ("
                                            + e.getMessage() + "). Raise 'noise' or choose a positive definite "
                                            + "kernel.", e);
        }
    }

    @Override
    public ModelLearner init(final EObject configuration) throws InitializationException {
        super.init(configuration);

        noise = helper.lookup(configuration, MLL_NOISE_PARAMETER);
        tolerance = helper.lookup(configuration, MLL_TOLERANCE_PARAMETER);
        iterations = helper.lookup(configuration, MLL_ITERATIONS_PARAMETER);

        final EObject kernel = helper.lookup(configuration, KernelFactory.KERNEL_PARAMETER);
        final Map<String, Object> kernelConfiguration = KernelFactory.toKernelConfiguration(kernel);

        this.configuration.put(MLL_ITERATIONS_PARAMETER, iterations);
        this.configuration.put(KernelFactory.KERNEL_PARAMETER, kernelConfiguration);
        this.configuration.put(MLL_NOISE_PARAMETER, noise);
        this.configuration.put(MLL_TOLERANCE_PARAMETER, tolerance);

        return this;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void learn() {
        log.info("Fitting a Gaussian process from {} to {}.", inputFeatures, outputFeatures);
        requireFeatures();

        final double[][] sourceArray = toInputMatrix();
        final double[] targetArray = toOutputVector();
        log.info("Using {} points for regression.", sourceArray.length);

        final Map<String, Object> kernelMap = (Map<String, Object>) configuration.get(KernelFactory.KERNEL_PARAMETER);
        if(KernelFactory.usesHellingerKernel(kernelMap)) {
            requireNonNegativeInputs(sourceArray);
        }
        final MercerKernel<double[]> mercerKernel = KernelFactory.toKernel(kernelMap);

        reproducibility.reportNativeLibraries("gaussian-process");
        final String kernelName = KernelFactory.toKernelName(kernelMap);

        try {
            regression = fit(sourceArray, targetArray, mercerKernel, iterations, kernelName);
        } catch(final RuntimeException e) {
            if(iterations == 0) {
                throw e;
            }

            // only if the configured kernel and noise give a model, the failed fit is worth a warning
            regression = fit(sourceArray, targetArray, mercerKernel, 0, kernelName);
            log.warn("Fitting the hyperparameters of the kernel {} and the noise of {} failed ({}). The model keeps "
                     + "the configured kernel and the noise {}.", kernelName, MODEL, e.getMessage(), noise, e);
        }

        log.info("Gaussian process with kernel {}, noise {} and log marginal likelihood {}.", regression.kernel,
                 regression.noise, regression.L);
    }

    @Override
    public @NonNull ModelFunction toFunction() {
        return new GaussianProcessFunction(inputFeatures, outputFeatures, regression, configuration);
    }
}
