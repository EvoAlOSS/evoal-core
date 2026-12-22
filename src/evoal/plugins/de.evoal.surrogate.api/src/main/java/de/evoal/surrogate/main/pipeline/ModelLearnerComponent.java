package de.evoal.surrogate.main.pipeline;

import java.io.File;
import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.languages.v202704.execution.ExecutionFactory;
import de.evoal.languages.v202704.execution.NamedVariable;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.pipeline.api.model.PipelineComponentImpl;

import de.evoal.surrogate.api.function.FittedParameters;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.ModelFunctionData;
import de.evoal.surrogate.api.function.ModelFunctionFactory;
import de.evoal.surrogate.api.function.PredictionPipeline;
import de.evoal.surrogate.api.io.ModelStorageFactory;
import de.evoal.surrogate.api.training.ModelLearner;
import de.evoal.surrogate.main.training.ModelLearnerFactory;

/**
 * The step {@code 'model-learner'}: collects the rows that pass it and learns the model from them when the rows end.
 *   It puts the model with its prediction pipeline and the means of the outputs it learned from into the outermost
 *   state as {@code model-function}, which {@code 'store-model'} writes to the {@code 'model-file'} and the testing use
 *   case predicts with. Before the first row, it checks that the model type can be stored in the format of the
 *   {@code 'model-file'}.
 */
@Dependent
@Slf4j
@Named("de.evoal.surrogate.pipeline.model-learner")
public class ModelLearnerComponent extends PipelineComponentImpl {
    @Inject
    private ModelLearnerFactory factory;

    @Inject
    private ModelFunctionFactory functionFactory;

    @Inject
    private AttributeHelper helper;

    /**
     * The input features of the model.
     */
    private Space inputSpace;

    private ModelLearner learner;

    /**
     * The model type, its qualified DL type, for the messages.
     */
    private String modelType;

    /**
     * The {@code 'model-file'} of the step.
     */
    private URI modelURI;

    /**
     * Output feature → the values of the rows the model learns from, after the preparation steps.
     */
    private final Map<EStructuralFeature, List<Double>> outputs = new LinkedHashMap<>();

    private Space outputSpace;

    /**
     * {@inheritDoc}
     * <p>
     * The row has passed the preparation steps.
     *
     * @throws IllegalArgumentException naming the model, the feature and the value if an input or an output of the
     *   row is not a finite number.
     */
    @Override
    public @NonNull TypedEObject apply(final @NonNull TypedEObject object) {
        FiniteValues.requireFiniteTrainingValues(modelType, "input", inputSpace, object);
        FiniteValues.requireFiniteTrainingValues(modelType, "output", outputSpace, object);

        learner.add(object);
        outputs.forEach((feature, values) -> values.add(object.eGetAsDouble(feature)));

        return object;
    }

    @Override
    public PipelineComponentImpl init(final EObject configuration) throws InitializationException {
        super.init(configuration);

        log.info("Looking up component configuration.");
        // optional in the DL, since an MLL file derives them, but the learner needs both
        final EObject modelConfiguration = helper.lookupRequired(configuration, "model");
        final String filename = helper.lookupRequired(configuration, "model-file");

        final List<EStructuralFeature> inputFeatures = helper.lookup(configuration, "input-features");
        final List<EStructuralFeature> outputFeatures = helper.lookup(configuration, "output-features");

        inputSpace = getPipelineSpace().subSpace(inputFeatures);
        outputSpace = getPipelineSpace().subSpace(outputFeatures);
        outputSpace.forEach(feature -> outputs.put(feature, new ArrayList<>()));

        log.info("Creating model learner.");
        modelURI = new File(filename).toURI();

        // before the training: the model type must have a writer for the format of the file
        modelType = DynamicEClassProvider.dlTypeOf(modelConfiguration);
        try {
            final String format = ModelStorageFactory.extensionOf(modelURI);
            functionFactory.requireWriter(modelType, format);
        } catch(final IllegalArgumentException | IllegalStateException e) {
            throw new InitializationException(e.getMessage(), e);
        }

        learner = factory.create(modelConfiguration, inputSpace, outputSpace);

        return this;
    }

    /**
     * Learns the model from the collected rows and gives it its prediction pipeline and the means of
     *   the outputs it learned from.
     *
     * @throws IllegalStateException before the model is learned, if predicting runs a preparation step
     *   that learning did not run (see {@link PredictionPipeline#executable}).
     */
    @Override
    public void close() {
        // all rows passed the preparation steps, so they have fitted their parameters
        final PipelineDefinition predicting = (PipelineDefinition) getContext().getByName("predicting");
        final FittedParameters fitted = FittedParameters.of(getContext());
        final PipelineDefinition executable = PredictionPipeline.executable(predicting, fitted, outputSpace);

        learner.learn();
        final ModelFunction function = learner.toFunction();
        final PredictionPipeline pipeline = PredictionPipeline.of(executable, getPipelineSpace(), function);
        final Map<EStructuralFeature, Double> means = trainingMeans(pipeline);
        final ModelFunctionData data = functionFactory.create(modelURI, function)
                                                     .withPipeline(pipeline)
                                                     .withTrainingMeans(means);

        final NamedVariable variable = ExecutionFactory.eINSTANCE.createNamedVariable();
        variable.setName("model-function");

        // the outermost state, so that the testing use case sees the model as well. It predicts
        // through the executable prediction pipeline, which 'store-model' writes
        getContext().root().put(variable, data);
    }

    /**
     * Calculates the mean of every output of the rows the model learned from, for
     *   {@code rrse('reference-mean.training')}. Each value is restored to the original unit of the
     *   output before the mean is taken, because a preparation step of a plugin can be non-linear.
     *
     * @param pipeline The prediction pipeline of the model, whose steps after the prediction
     *   restore the values.
     * @return Output feature → mean, without the features of a model that learned from no row.
     */
    private Map<EStructuralFeature, Double> trainingMeans(final PredictionPipeline pipeline) {
        final Map<EStructuralFeature, Double> result = new LinkedHashMap<>();
        outputs.forEach((feature, values) -> values.stream()
                                                   .mapToDouble(value -> pipeline.restore(feature, value))
                                                   .average()
                                                   .ifPresent(mean -> result.put(feature, mean)));

        return result;
    }
}
