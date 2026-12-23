package de.evoal.surrogate.smile.svr;

import java.util.Map;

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
 * Reads an {@code 'epsilon-svr'} from a PSON model file, whose state {@link SVRPSONWriter} describes.
 */
@Dependent
@Named("de.evoal.surrogate.smile.ml.epsilon-svr-reader-pson")
public class SVRPSONReader extends AbstractSmilePSONReader {
    /**
     * @throws IllegalStateException naming the model file and the entry if an entry is missing or has another type.
     */
    @Override
    @SuppressWarnings("unchecked")
    protected @NonNull KernelBasedSVRFunction read(final int revision) {
        final Entries model = readModel(storage);
        final Entries parameters = model.nested(SVRPSONWriter.PARAMETERS);
        final Entries normalization = model.nested(SVRPSONWriter.NORMALIZATION);

        final KernelMachine<double[]> regression = toRegression(model);
        final Map<String, Object> parameterMap = (Map<String, Object>) parameters.values();
        final double softMargin = parameters.get(SVRLearner.SOFT_MARGIN_PARAMETER, Double.class);

        final double[] sourceMeans = normalization.get(SVRPSONWriter.SOURCE_MEANS, double[].class);
        final double[] sourceSDs = normalization.get(SVRPSONWriter.SOURCE_SDS, double[].class);
        final double[] targetMeans = normalization.get(SVRPSONWriter.TARGET_MEANS, double[].class);
        final double[] targetSDs = normalization.get(SVRPSONWriter.TARGET_SDS, double[].class);

        final Space input = getInput();
        final Space output = getOutput();

        return new KernelBasedSVRFunction(input, output, parameterMap, regression, softMargin, sourceMeans, sourceSDs,
                                          targetMeans, targetSDs);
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
