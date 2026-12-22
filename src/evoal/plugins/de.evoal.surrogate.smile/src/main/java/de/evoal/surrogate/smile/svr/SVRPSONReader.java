package de.evoal.surrogate.smile.svr;

import de.evoal.surrogate.smile.KernelFactory;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;
import lombok.NonNull;

import java.util.Map;

import lombok.extern.slf4j.Slf4j;
import smile.regression.KernelMachine;

import de.evoal.models.core.ecore.Space;
import de.evoal.surrogate.api.io.pson.AbstractPSONReader;
import de.evoal.surrogate.api.io.pson.Parameter;
import de.evoal.surrogate.api.io.pson.SurrogateConfiguration;
import de.evoal.surrogate.smile.api.KernelBasedSVRFunction;

@Dependent
@Named("de.evoal.surrogate.smile.ml.epsilon-svr-reader-pson")
@Slf4j
public class SVRPSONReader extends AbstractPSONReader {
    @Override
    protected @NonNull KernelBasedSVRFunction read(final int revision) {
        final SurrogateConfiguration configuration = storage
                .getConfiguration()
                .get();

        final KernelMachine<double[]> regression = KernelFactory.fromParameters(configuration.getState());

        final Parameter modelParameter = configuration
                .getState()
                .stream()
                .filter(p -> "model".equals(p.getName()))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("The model parameter is missing."));

        final Map<String, Object> modelMap = (Map<String, Object>)modelParameter.getValue();
        final Map<String, Object> parameterMap = (Map<String, Object>)modelMap.get("parameters");
        final Map<String, Object> normalizationMap = (Map<String, Object>)modelMap.get("normalization");

        final double softMargin = (Double)parameterMap.get(KernelFactory.MLL_SOFT_MARGIN_PARAMETER);

        final double[] sourceMeans = (double[]) normalizationMap.get("kernel-source-means");
        final double[] sourceSDs = (double[]) normalizationMap.get("kernel-source-sds");
        final double[] targetMeans = (double[]) normalizationMap.get("kernel-target-means");
        final double[] targetSDs = (double[]) normalizationMap.get("kernel-target-sds");

        final Space input = getInput();
        final Space output = getOutput();
        return toFunction(regression, input, output, parameterMap, softMargin, sourceMeans, sourceSDs, targetMeans,
                          targetSDs);
    }

    /**
     * Creates the model with the parameters read from the model file, so that a loaded model
     *   that is written again keeps its kernel and its parameters.
     *
     * @param parameters The parameters of the learner as the model file stores them.
     * @param softMargin The soft margin C.
     */
    protected @NonNull KernelBasedSVRFunction toFunction(final @NonNull KernelMachine<double[]> regression,
                                                         final @NonNull Space input,
                                                         final @NonNull Space output,
                                                         final @NonNull Map<String, Object> parameters,
                                                         final double softMargin,
                                                         final double @NonNull [] sourceMeans,
                                                         final double @NonNull [] sourceSDs,
                                                         final double @NonNull [] targetMeans,
                                                         final double @NonNull [] targetSDs) {
        return new KernelBasedSVRFunction(input, output, parameters, regression, softMargin, sourceMeans, sourceSDs,
                                          targetMeans, targetSDs);
    }
}