package de.evoal.surrogate.api.io.pson;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import lombok.Data;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;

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
     * The format revision of a model file that does not name one: every model file written before the model files
     *   named their format revision.
     */
    public static final int FIRST_FORMAT_REVISION = 1;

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
     * The revision of the format in which the model type {@link #name} stores its {@link #state}, written by
     *   {@link de.evoal.surrogate.api.io.AbstractModelWriter}, {@code null} if the file names none
     *   ({@link #FIRST_FORMAT_REVISION}). Each model type counts its own revisions
     *   ({@link de.evoal.surrogate.api.io.AbstractModelWriter#getFormatRevision()}). The model information of an ONNX
     *   file names it as well: it describes what EvoAl means by the graph and its state, while ONNX versions the graph
     *   itself.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Integer formatRevision;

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

    /**
     * @return The format revision of the state, {@link #FIRST_FORMAT_REVISION} if the file names none.
     */
    public int formatRevisionOrFirst() {
        return formatRevision == null ? FIRST_FORMAT_REVISION : formatRevision;
    }

    /**
     * @param config The configuration to copy.
     * @return A new configuration with the name, the format revision and the spaces of the given one, without its
     *   state, parameters and prediction pipeline.
     */
    public static SurrogateConfiguration from(final SurrogateConfiguration config) {
        final SurrogateConfiguration configuration = new SurrogateConfiguration();
        configuration.setName(config.getName());
        configuration.setFormatRevision(config.getFormatRevision());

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
