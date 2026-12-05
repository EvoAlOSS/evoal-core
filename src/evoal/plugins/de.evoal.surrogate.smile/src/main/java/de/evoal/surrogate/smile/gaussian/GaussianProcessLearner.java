package de.evoal.surrogate.smile.gaussian;

import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.core.api.reproducibility.ReproducibilityProtocol;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.core.api.utils.Requirements;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.training.AbstractModelLearner;
import de.evoal.surrogate.api.training.ModelLearner;
import de.evoal.surrogate.smile.KernelFactory;
import de.evoal.surrogate.smile.utils.Converter;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import smile.math.kernel.MercerKernel;
import smile.regression.GaussianProcessRegression;

import java.util.*;
import java.util.function.Function;

/**
 * class for the gaussian process algorithm
 */
@Dependent
@Named("de.evoal.surrogate.smile.ml.gaussian-process-learner")
@Slf4j
public class GaussianProcessLearner extends AbstractModelLearner {
    @Inject
    private ReproducibilityProtocol reproducibility;

    public static final String MLL_ITERATIONS_PARAMETER = "iterations";
    public static final String MLL_KERNEL_PARAMETER = "kernel";
    public static final String MLL_NOISE_PARAMETER = "noise";
    public static final String MLL_NORMALIZE_PARAMETER = "normalize";
    public static final String MLL_TOLERANCE_PARAMETER = "tolerance";

    protected final Map<String, Object> configuration = new HashMap<>();

    @Inject
    private AttributeHelper helper;

    /**
     * Number of iterations.
     */
    private int iterations = 10;

    /**
     * Noise level.
     */
    private double noise = 0.15;

    /**
     * Whether to normalize the data.
     */
    private boolean normalize = true;

    /**
     * The learned regression model.
     */
    private GaussianProcessRegression<double[]> regression;

    /**
     * Specifies the tolerance value used in the Gaussian Process optimization process.
     * This value controls the precision of the optimization algorithm by determining
     * the acceptable level of error or convergence criteria.
     */
    private double tolerance = 0.15;

    /**
     * The training data to use.
     */
    private final List<TypedEObject> trainingData = new ArrayList<>();


    @Override
    public void add(final TypedEObject features) {
        final TypedEObject copy = features.copy();

        trainingData.add(copy);
    }

    @Override
    public ModelLearner init(final EObject configuration) throws InitializationException {
        super.init(configuration);

        noise = helper.lookup(configuration, MLL_NOISE_PARAMETER);
        tolerance = helper.lookup(configuration, MLL_TOLERANCE_PARAMETER);
        normalize = helper.lookup(configuration, MLL_NORMALIZE_PARAMETER);
        iterations = helper.lookup(configuration, MLL_ITERATIONS_PARAMETER);

        final EObject kernel = helper.lookup(configuration, KernelFactory.MLL_KERNEL_PARAMETER);

        this.configuration.put(MLL_ITERATIONS_PARAMETER, iterations);
        this.configuration.put(KernelFactory.KERNEL_PARAMETER, KernelFactory.toKernelConfiguration(kernel));
        this.configuration.put(MLL_NOISE_PARAMETER, noise);
        this.configuration.put(MLL_NORMALIZE_PARAMETER, normalize);
        this.configuration.put(MLL_TOLERANCE_PARAMETER, tolerance);

        return this;
    }


    @Override
    public void learn() {
        log.info("Fitting a Gaussian process from {} to {}.", inputFeatures, outputFeatures);

        Requirements.requireSizeGreaterThan(inputFeatures, 0);
        Requirements.requireSize(outputFeatures, 1);

        // do sanity checks and log information for the user
        final Function<TypedEObject, double []> sourceConverter = Converter.create(inputFeatures);
        final Function<TypedEObject, double []> targetConverter = Converter.create(outputFeatures);

        final List<double []> sources = new ArrayList<>();
        final List<Double> targets = new ArrayList<>();

        trainingData
                .forEach(p -> {
                    sources.add(sourceConverter.apply(p));
                    targets.add(targetConverter.apply(p)[0]);
                });

        log.info("Using {} points for regression.", sources.size());

        double [][] sourceArray = sources.toArray(new double [][] {});
        double [] targetArray = targets.stream().mapToDouble(Double.class::cast).toArray();


        final Map<String, Object> kernelMap = (Map<String, Object>)configuration.get("kernel");
        if(KernelFactory.usesHellingerKernel(kernelMap)) {
            requireNonNegativeInputs(sourceArray);
        }
        final MercerKernel<double[]> mercerKernel = KernelFactory.toKernel(kernelMap);

        reproducibility.reportNativeLibraries("gaussian-process");
        GaussianProcessRegression.Options options = new GaussianProcessRegression.Options(noise, normalize, tolerance, iterations);

        try {
            regression = GaussianProcessRegression.fit(sourceArray, targetArray, mercerKernel, options);
        } catch(final RuntimeException e) {
            if(iterations == 0) {
                throw e;
            }

            log.warn("Fitting the kernel hyperparameters and the noise failed ({}); using the configured kernel and noise instead.", e.getMessage(), e);
            options = new GaussianProcessRegression.Options(noise, normalize, tolerance, 0);
            regression = GaussianProcessRegression.fit(sourceArray, targetArray, mercerKernel, options);
        }

        log.info("Gaussian process with kernel {}, noise {} and log marginal likelihood {}.", regression.kernel, regression.noise, regression.L);
    }

    /**
     * The Hellinger kernel is only defined on non-negative inputs. The check runs on the
     *   training inputs after the preparation steps, e.g. a {@code 'z-score-normalisation'},
     *   so that a negative input stops the training instead of a later prediction.
     *
     * @param sources The prepared training inputs, one row per training point.
     * @throws IllegalArgumentException if a training input is negative.
     */
    void requireNonNegativeInputs(final double[][] sources) {
        final List<String> names = inputFeatures.stream()
                                                .map(EStructuralFeature::getName)
                                                .toList();

        for(int row = 0; row < sources.length; ++row) {
            for(int feature = 0; feature < sources[row].length; ++feature) {
                if(sources[row][feature] < 0.0) {
                    final String name = names.get(feature);
                    final double value = sources[row][feature];
                    throw new IllegalArgumentException("The Hellinger kernel of the Gaussian process needs "
                            + "non-negative inputs, but the input '" + name + "' of training row " + (row + 1)
                            + " is " + value + " after the preparation steps.");
                }
            }
        }
    }

    @Override
    public @NonNull ModelFunction toFunction() {
        return new GaussianProcessFunction(
                getInputFeatures(),
                getOutputFeatures(),
                regression,
                configuration
        );
    }
}
