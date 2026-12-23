package de.evoal.surrogate.smile.svr;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;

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
 * Learns an {@code 'epsilon-svr'}: Smile's ε-SVR on the training rows as the preparation steps leave them, without a
 *   standardisation of its own. So ε is in the unit of the prepared output and the kernel parameters such as σ in
 *   the unit of the prepared inputs.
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

    /**
     * Checks ε against the prepared training output: if ε is at least half its range, the flat function
     *   f = (min + max) / 2 keeps every training point in the ε-tube, so both terms of
     *   ½‖w‖² + C Σ max(0, |y − f(x)| − ε) are 0 and the model is constant.
     *
     * @param epsilon The width of the ε-tube.
     * @param prepared The training output after the preparation steps.
     * @param output The name of the output feature.
     * @return A warning if the model is constant.
     */
    static Optional<String> constantModelWarning(final double epsilon, final double[] prepared,
                                                 final String output) {
        if(prepared.length == 0) {
            return Optional.empty();
        }

        final double min = Arrays.stream(prepared).min().getAsDouble();
        final double max = Arrays.stream(prepared).max().getAsDouble();
        final double halfRange = (max - min) / 2.0;

        if(!(epsilon >= halfRange)) {
            return Optional.empty();
        }

        return Optional.of(String.format(Locale.ROOT,
                "ε = %s is at least half the range of the prepared training output '%s' (%.4g, values in "
                + "[%.4g, %.4g]). Every training point lies in the ε-tube, so the SVR model is constant.",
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

    /**
     * {@inheritDoc}
     *
     * @throws IllegalArgumentException naming the input and the row if the kernel is or contains a Hellinger kernel
     *   and a prepared training input is negative.
     */
    @Override
    @SuppressWarnings("unchecked")
    public void learn() {
        log.info("Calculate SVR surrogate from {} to {}.", inputFeatures, outputFeatures);
        requireFeatures();

        final double[][] inputs = toInputMatrix();
        final double[] output = toOutputVector();
        log.info("Using {} points for regression.", inputs.length);

        final Map<String, Object> kernelConfiguration =
                (Map<String, Object>) configuration.get(KernelFactory.KERNEL_PARAMETER);
        if(KernelFactory.usesHellingerKernel(kernelConfiguration)) {
            requireNonNegativeInputs(inputs);
        }

        final String outputName = outputFeatures.iterator().next().getName();
        constantModelWarning(epsilon, output, outputName).ifPresent(log::warn);

        final MercerKernel<double[]> kernel = KernelFactory.toKernel(kernelConfiguration);
        final SVR<double[]> svr = new SVR<>(kernel, epsilon, softMargin, tolerance);
        regression = svr.fit(inputs, output);
    }

    @Override
    public @NonNull ModelFunction toFunction() {
        return new KernelBasedSVRFunction(inputFeatures, outputFeatures, configuration, regression, softMargin);
    }
}
