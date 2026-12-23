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
 * Learns a {@code 'gaussian-process'}: Smile's Gaussian process regression on the training rows. With
 *   {@code 'iterations'} > 0 it fits the hyperparameters of the kernel and the noise, and if that fit fails, it uses
 *   the configured kernel and noise.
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
     * The attribute that switches the normalisation of the output on.
     */
    public static final String MLL_NORMALIZE_PARAMETER = "normalize";

    /**
     * The attribute of the tolerance of the fit.
     */
    public static final String MLL_TOLERANCE_PARAMETER = "tolerance";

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
     * Whether Smile centres the output and scales it to variance 1.
     */
    private boolean normalize;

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
        super("the Gaussian process");
    }

    @Override
    public ModelLearner init(final EObject configuration) throws InitializationException {
        super.init(configuration);

        noise = helper.lookup(configuration, MLL_NOISE_PARAMETER);
        tolerance = helper.lookup(configuration, MLL_TOLERANCE_PARAMETER);
        normalize = helper.lookup(configuration, MLL_NORMALIZE_PARAMETER);
        iterations = helper.lookup(configuration, MLL_ITERATIONS_PARAMETER);

        final EObject kernel = helper.lookup(configuration, KernelFactory.KERNEL_PARAMETER);
        final Map<String, Object> kernelConfiguration = KernelFactory.toKernelConfiguration(kernel);

        this.configuration.put(MLL_ITERATIONS_PARAMETER, iterations);
        this.configuration.put(KernelFactory.KERNEL_PARAMETER, kernelConfiguration);
        this.configuration.put(MLL_NOISE_PARAMETER, noise);
        this.configuration.put(MLL_NORMALIZE_PARAMETER, normalize);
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
        GaussianProcessRegression.Options options =
                new GaussianProcessRegression.Options(noise, normalize, tolerance, iterations);

        try {
            regression = GaussianProcessRegression.fit(sourceArray, targetArray, mercerKernel, options);
        } catch(final RuntimeException e) {
            if(iterations == 0) {
                throw e;
            }

            log.warn("Fitting the kernel hyperparameters and the noise failed ({}); using the configured kernel and "
                     + "noise instead.", e.getMessage(), e);
            options = new GaussianProcessRegression.Options(noise, normalize, tolerance, 0);
            regression = GaussianProcessRegression.fit(sourceArray, targetArray, mercerKernel, options);
        }

        log.info("Gaussian process with kernel {}, noise {} and log marginal likelihood {}.", regression.kernel,
                 regression.noise, regression.L);
    }

    @Override
    public @NonNull ModelFunction toFunction() {
        return new GaussianProcessFunction(inputFeatures, outputFeatures, regression, configuration);
    }
}
