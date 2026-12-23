package de.evoal.surrogate.smile.svr;

import java.util.Map;
import java.util.Optional;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.NonNull;

import smile.math.kernel.MercerKernel;
import smile.regression.KernelMachine;

import de.evoal.models.core.ecore.Space;

import de.evoal.surrogate.smile.AbstractSmilePSONReader;
import de.evoal.surrogate.smile.KernelFactory;
import de.evoal.surrogate.smile.api.KernelBasedSVRFunction;

/**
 * Reads an {@code 'epsilon-svr'} from a PSON model file of the format revision {@value #FORMAT_REVISION}, whose state
 *   {@link SVRPSONWriter} describes. A file of the revision {@value #STANDARDISING_REVISION}, whose SVR standardised
 *   its inputs and its output itself, stops with the error of another revision and the advice to train the model
 *   again with {@code 'z-score-normalisation'}.
 */
@Dependent
@Named("de.evoal.surrogate.smile.ml.epsilon-svr-reader-pson")
public class SVRPSONReader extends AbstractSmilePSONReader {
    /**
     * The format revision of the SVR model files: 1 stored the standardisation of the SVR's inputs and output in the
     *   entry {@code normalization}, 2 stores the kernel machine of the prepared data only.
     */
    public static final int FORMAT_REVISION = 2;

    /**
     * The format revision whose SVR standardised its inputs and its output itself.
     */
    static final int STANDARDISING_REVISION = 1;

    /**
     * @return For the revision {@value #STANDARDISING_REVISION}, the advice to add a {@code 'z-score-normalisation'} of
     *   the inputs and the output to the training, otherwise none.
     */
    @Override
    public Optional<String> adviceForRevision(final int revision) {
        if(revision != STANDARDISING_REVISION) {
            return Optional.empty();
        }

        return Optional.of("The SVR of the revision " + STANDARDISING_REVISION + " standardised its inputs and its "
                           + "output itself, but the SVR of EvoAl learns on the data as the preparation steps leave "
                           + "them, so add a 'z-score-normalisation' of the inputs and the output to the training.");
    }

    /**
     * {@inheritDoc}
     *
     * @return {@value #FORMAT_REVISION}.
     */
    @Override
    public int getFormatRevision() {
        return FORMAT_REVISION;
    }

    /**
     * @throws IllegalStateException naming the model file and the entry if an entry is missing or has another type.
     */
    @Override
    @SuppressWarnings("unchecked")
    protected @NonNull KernelBasedSVRFunction read(final int revision) {
        final Entries model = readModel(storage);
        final Entries parameters = model.nested(SVRPSONWriter.PARAMETERS);

        final KernelMachine<double[]> regression = toRegression(model);
        final Map<String, Object> parameterMap = (Map<String, Object>) parameters.values();
        final double softMargin = parameters.get(SVRLearner.SOFT_MARGIN_PARAMETER, Double.class);
        final Space input = getInput();
        final Space output = getOutput();

        return new KernelBasedSVRFunction(input, output, parameterMap, regression, softMargin);
    }

    /**
     * @param model The entries of the model.
     * @return The kernel machine with the stored kernel, support vectors, weights and intercept.
     */
    @SuppressWarnings("unchecked")
    private static KernelMachine<double[]> toRegression(final Entries model) {
        final Entries parameters = model.nested(SVRPSONWriter.PARAMETERS);
        final Entries regression = model.nested(SVRPSONWriter.REGRESSION);

        final Map<String, Object> kernelConfiguration = parameters.get(KernelFactory.KERNEL_PARAMETER, Map.class);
        final MercerKernel<double[]> kernel = KernelFactory.toKernel(kernelConfiguration);
        final double[][] instances = regression.get(SVRPSONWriter.INSTANCES, double[][].class);
        final double[] weights = regression.get(SVRPSONWriter.WEIGHTS, double[].class);
        final double intercept = regression.get(SVRPSONWriter.INTERCEPT, Double.class);

        return new KernelMachine<>(kernel, instances, weights, intercept);
    }
}
