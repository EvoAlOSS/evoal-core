package de.evoal.surrogate.smile.svr;

import java.util.HashMap;
import java.util.Map;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.NonNull;

import smile.regression.KernelMachine;

import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.io.pson.AbstractPSONWriter;
import de.evoal.surrogate.api.io.pson.Parameter;
import de.evoal.surrogate.api.io.pson.SurrogateConfiguration;

import de.evoal.surrogate.smile.AbstractSmilePSONReader;
import de.evoal.surrogate.smile.api.KernelBasedSVRFunction;

/**
 * Writes an {@code 'epsilon-svr'} to a PSON model file of the format revision {@value SVRPSONReader#FORMAT_REVISION}.
 *   The state entry {@value AbstractSmilePSONReader#MODEL} holds the parameters of the learner ({@value #PARAMETERS})
 *   and the kernel machine ({@value #REGRESSION}): the support vectors ({@value #INSTANCES}), which are prepared
 *   training inputs, their weights ({@value #WEIGHTS}) and the intercept ({@value #INTERCEPT}).
 */
@Dependent
@Named("de.evoal.surrogate.smile.ml.epsilon-svr-writer-pson")
public class SVRPSONWriter extends AbstractPSONWriter {
    /**
     * The key of the support vectors in {@value #REGRESSION}.
     */
    public static final String INSTANCES = "instances";

    /**
     * The key of the intercept in {@value #REGRESSION}.
     */
    public static final String INTERCEPT = "intercept";

    /**
     * The key of the parameters of the learner in the model.
     */
    public static final String PARAMETERS = "parameters";

    /**
     * The key of the kernel machine in the model.
     */
    public static final String REGRESSION = "regression";

    /**
     * The key of the weights of the support vectors in {@value #REGRESSION}.
     */
    public static final String WEIGHTS = "weights";

    /**
     * @return {@value SVRPSONReader#FORMAT_REVISION}.
     */
    @Override
    public int getFormatRevision() {
        return SVRPSONReader.FORMAT_REVISION;
    }

    @Override
    protected void toConfiguration(final @NonNull ModelFunction function,
                                   final @NonNull SurrogateConfiguration configuration) {
        final KernelBasedSVRFunction svrFunction = (KernelBasedSVRFunction) function;
        final Map<String, Object> parameters = svrFunction.getParameters();
        final KernelMachine<double[]> machine = svrFunction.getRegression();
        final Map<String, Object> regression = toConfiguration(machine);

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
     * @param machine The kernel machine of the SVR.
     * @return Its state in the model file: the weights, the intercept and the support vectors.
     */
    static Map<String, Object> toConfiguration(final KernelMachine<double[]> machine) {
        final Map<String, Object> result = new HashMap<>();
        result.put(WEIGHTS, machine.weights());
        result.put(INTERCEPT, machine.intercept());
        result.put(INSTANCES, machine.vectors());

        return result;
    }
}
