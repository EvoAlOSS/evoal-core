package de.evoal.surrogate.smile.svr;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.apache.commons.math3.stat.descriptive.moment.Mean;
import org.apache.commons.math3.stat.descriptive.moment.StandardDeviation;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import smile.base.svm.SVR;
import smile.math.kernel.MercerKernel;
import smile.regression.KernelMachine;

import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.training.ModelLearner;

import de.evoal.surrogate.smile.AbstractSmileLearner;
import de.evoal.surrogate.smile.KernelFactory;
import de.evoal.surrogate.smile.api.KernelBasedSVRFunction;

/**
 * Learns an {@code 'epsilon-svr'}: Smile's ε-SVR on the training rows, whose inputs and output the learner
 *   standardises with the mean and the standard deviation of their training values.
 */
@Dependent
@Named("de.evoal.surrogate.smile.ml.epsilon-svr-learner")
@Slf4j
public class SVRLearner extends AbstractSmileLearner {
    /**
     * The attribute of the width ε of the ε-tube.
     */
    public static final String EPSILON_PARAMETER = "ε";

    /**
     * The attribute of the soft margin C.
     */
    public static final String SOFT_MARGIN_PARAMETER = "soft-margin";

    /**
     * The attribute of the tolerance of the solver.
     */
    public static final String TOLERANCE_PARAMETER = "tolerance";

    /**
     * The parameters of the learner as the model file stores them: ε, C, the tolerance and the kernel configuration.
     */
    private final Map<String, Object> configuration = new HashMap<>();

    /**
     * The width ε of the ε-tube.
     */
    private double epsilon;

    @Inject
    private AttributeHelper helper;

    /**
     * The learned kernel machine.
     */
    private KernelMachine<double[]> regression;

    /**
     * The soft margin C.
     */
    private double softMargin;

    /**
     * The means of the training inputs.
     */
    private double[] sourceMeans;

    /**
     * The standard deviations of the training inputs, 1 for a standard deviation of 0.
     */
    private double[] sourceSD;

    /**
     * The mean of the training output.
     */
    private double[] targetMean;

    /**
     * The standard deviation of the training output, 1 for a standard deviation of 0.
     */
    private double[] targetSD;

    /**
     * The tolerance of the solver.
     */
    private double tolerance;

    /**
     * Creates the learner, which {@link #init(EObject)} configures.
     */
    public SVRLearner() {
        super("the SVR");
    }

    /**
     * Creates a configured learner, e.g. for tests.
     *
     * @param epsilon The width ε of the ε-tube.
     * @param softMargin The soft margin C.
     * @param tolerance The tolerance of the solver.
     * @param kernel The kernel configuration as {@link KernelFactory#toKernelConfiguration} gives it.
     */
    SVRLearner(final double epsilon, final double softMargin, final double tolerance,
               final Map<String, Object> kernel) {
        this();

        this.epsilon = epsilon;
        this.softMargin = softMargin;
        this.tolerance = tolerance;

        this.configuration.put(EPSILON_PARAMETER, epsilon);
        this.configuration.put(SOFT_MARGIN_PARAMETER, softMargin);
        this.configuration.put(TOLERANCE_PARAMETER, tolerance);
        this.configuration.put(KernelFactory.KERNEL_PARAMETER, kernel);
    }

    private void calculateStatisticalInformation(final double[] values, final int index, final double[] means,
                                                 final double[] sds, final String feature) {
        means[index] = new Mean().evaluate(values, 0, values.length);

        final double standardDeviation = new StandardDeviation().evaluate(values);
        constantFeatureWarning(feature, means[index], standardDeviation).ifPresent(log::warn);
        sds[index] = KernelBasedSVRFunction.standardDeviationOrOne(standardDeviation);
    }

    /**
     * A warning for a feature whose training values have a standard deviation of 0, a constant feature or a single
     *   training row: the SVR takes the standard deviation as 1, so it only shifts the feature, as
     *   {@code 'z-score-normalisation'} does.
     *
     * @param feature The name of the feature.
     * @param mean The mean of its training values.
     * @param standardDeviation The standard deviation of its training values.
     * @return A warning if the standard deviation is 0.
     */
    static Optional<String> constantFeatureWarning(final String feature, final double mean,
                                                   final double standardDeviation) {
        if(standardDeviation != 0.0) {
            return Optional.empty();
        }

        return Optional.of(String.format(Locale.ROOT,
                "'%s' is constant (%s) in the training data of the SVR, or there is a single training row. "
                + "Its standard deviation 0 is taken as 1, so the SVR only shifts it.",
                feature, mean));
    }

    /**
     * Checks ε against the standardised training output: if ε is at least half its range, the flat function
     *   f = (min + max) / 2 keeps every training point in the ε-tube, so both terms of
     *   ½‖w‖² + C Σ max(0, |y − f(x)| − ε) are 0 and the model is constant.
     *
     * @param epsilon The width of the ε-tube.
     * @param standardised The standardised training output (mean 0, standard deviation 1).
     * @param output The name of the output feature.
     * @return A warning if the model is constant.
     */
    static Optional<String> constantModelWarning(final double epsilon, final double[] standardised,
                                                 final String output) {
        if(standardised.length == 0) {
            return Optional.empty();
        }

        final double min = Arrays.stream(standardised).min().getAsDouble();
        final double max = Arrays.stream(standardised).max().getAsDouble();
        final double halfRange = (max - min) / 2.0;

        if(!(epsilon >= halfRange)) {
            return Optional.empty();
        }

        return Optional.of(String.format(Locale.ROOT,
                "ε = %s is at least half the range of the standardised training output '%s' (%.4g, values in "
                + "[%.4g, %.4g] standard deviations); every training point lies in the ε-tube, so the SVR model is "
                + "constant.",
                epsilon, output, halfRange, min, max));
    }

    @Override
    public ModelLearner init(final EObject configuration) throws InitializationException {
        super.init(configuration);

        epsilon = helper.lookup(configuration, EPSILON_PARAMETER);
        softMargin = helper.lookup(configuration, SOFT_MARGIN_PARAMETER);
        tolerance = helper.lookup(configuration, TOLERANCE_PARAMETER);

        this.configuration.put(EPSILON_PARAMETER, epsilon);
        this.configuration.put(SOFT_MARGIN_PARAMETER, softMargin);
        this.configuration.put(TOLERANCE_PARAMETER, tolerance);

        final EObject kernel = helper.lookup(configuration, KernelFactory.KERNEL_PARAMETER);
        final Map<String, Object> kernelConfiguration = KernelFactory.toKernelConfiguration(kernel);
        this.configuration.put(KernelFactory.KERNEL_PARAMETER, kernelConfiguration);

        return this;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void learn() {
        log.info("Calculate SVR surrogate from {} to {}.", inputFeatures, outputFeatures);
        requireFeatures();

        final double[][] sourceArray = toInputMatrix();
        final double[] targetArray = toOutputVector();
        log.info("Using {} points for regression.", sourceArray.length);

        sourceMeans = new double[inputFeatures.size()];
        sourceSD = new double[inputFeatures.size()];
        targetMean = new double[1];
        targetSD = new double[1];

        final Iterator<EStructuralFeature> inputNames = inputFeatures.iterator();
        for(int featureIndex = 0; featureIndex < inputFeatures.size(); ++featureIndex) {
            final double[] values = new double[sourceArray.length];
            for(int individualIndex = 0; individualIndex < sourceArray.length; ++individualIndex) {
                values[individualIndex] = sourceArray[individualIndex][featureIndex];
            }

            final String inputName = inputNames.next().getName();
            calculateStatisticalInformation(values, featureIndex, sourceMeans, sourceSD, inputName);
        }
        final String outputName = outputFeatures.iterator().next().getName();
        calculateStatisticalInformation(targetArray, 0, targetMean, targetSD, outputName);

        for(int individualIndex = 0; individualIndex < sourceArray.length; ++individualIndex) {
            for(int propertyIndex = 0; propertyIndex < inputFeatures.size(); ++propertyIndex) {
                final double value = sourceArray[individualIndex][propertyIndex];
                sourceArray[individualIndex][propertyIndex] = (value - sourceMeans[propertyIndex])
                                                              / sourceSD[propertyIndex];
            }
            targetArray[individualIndex] = (targetArray[individualIndex] - targetMean[0]) / targetSD[0];
        }

        constantModelWarning(epsilon, targetArray, outputName).ifPresent(log::warn);

        final Map<String, Object> kernelConfiguration =
                (Map<String, Object>) configuration.get(KernelFactory.KERNEL_PARAMETER);
        final MercerKernel<double[]> kernel = KernelFactory.toKernel(kernelConfiguration);
        final SVR<double[]> svr = new SVR<>(kernel, epsilon, softMargin, tolerance);
        regression = svr.fit(sourceArray, targetArray);
    }

    @Override
    public @NonNull ModelFunction toFunction() {
        return new KernelBasedSVRFunction(inputFeatures, outputFeatures, configuration, regression, softMargin,
                                          sourceMeans, sourceSD, targetMean, targetSD);
    }
}
