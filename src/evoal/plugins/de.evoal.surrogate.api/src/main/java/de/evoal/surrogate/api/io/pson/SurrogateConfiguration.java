package de.evoal.surrogate.api.io.pson;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import lombok.Data;

import com.fasterxml.jackson.annotation.JsonIgnore;

import org.eclipse.emf.ecore.EStructuralFeature;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.pipeline.PipelineDefinition;

/**
 * Configuration of a {@link de.evoal.surrogate.api.function.ModelFunction}.
 */
@Data
public class SurrogateConfiguration {
    /**
     * Logger
     */
    private final static Logger log = LoggerFactory.getLogger(SurrogateConfiguration.class);

    @JsonIgnore
    private Space inputData;

    /**
     * List of required input features
     */
    private List<String> inputFeatures = new ArrayList<>();

    /**
     * Name of the function to use.
     */
    private String name;

    /**
     * The fully qualified names of the DL types of the training configuration, whose literature
     *   a run that uses the model cites. Model files written before they were recorded have none.
     */
    private List<String> definitions = new ArrayList<>();

    /**
     * List of calculated properties.
     */
    private List<String> outputFeatures = new ArrayList<>();

    @JsonIgnore
    private Space outputData;

    /**
     * The precalculated state of the function.
     */
    private List<Parameter> state = new ArrayList<>();

    /**
     * The prediction pipeline.
     */
    private PipelineDefinition predictionPipeline = null;

    /**
     * Parameters of inputs
     */
    private Map<String, List<Parameter>> inputParameters = new HashMap<>();

    /**
     * Parameters of outputs
     */
    private Map<String, List<Parameter>> outputParameters = new HashMap<>();

    public static SurrogateConfiguration from(final SurrogateConfiguration config) {
        final SurrogateConfiguration configuration = new SurrogateConfiguration();
        configuration.setName(config.getName());

        configuration.setInputData(config.getInputData());
        configuration.setOutputData(config.getOutputData());

        return configuration;
    }

    public void setInputData(final Space spec) {
        inputFeatures.clear();

        inputData = spec;
        spec.stream()
            .map(EStructuralFeature::getName)
            .forEach(inputFeatures::add);
    }

    public void setOutputData(final Space spec) {
        outputFeatures.clear();

        outputData = spec;
        spec.stream()
            .map(EStructuralFeature::getName)
            .forEach(outputFeatures::add);
    }

    @Override
    public String toString() {
        return "SurrogateConfiguration [" + name + "(" + inputData + "): " + outputData + "]";
    }
}
