package de.evoal.surrogate.main.pipeline;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.execution.ExecutionFactory;
import de.evoal.languages.v202704.execution.NamedVariable;
import de.evoal.pipeline.api.model.PipelineComponentImpl;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.surrogate.api.function.FittedParameters;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.ModelFunctionData;
import de.evoal.surrogate.api.function.ModelFunctionFactory;
import de.evoal.surrogate.api.function.PredictionPipeline;
import de.evoal.surrogate.api.io.ModelStorageFactory;
import de.evoal.surrogate.api.training.ModelLearner;
import de.evoal.surrogate.main.training.ModelLearnerFactory;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Optional;

@Dependent
@Slf4j
@Named("de.evoal.surrogate.pipeline.model-learner")
public class ModelLearnerComponent extends PipelineComponentImpl {
    @Inject
    private AttributeHelper helper;

    @Inject
    private ModelFunctionFactory functionFactory;

    @Inject
    private ModelLearnerFactory factory;

    private ModelLearner learner;

    private URI modelURI;

    private Space outputSpace;

    @Inject
    private EAnnotationHelper annotationsHelper;

    @Override
    public @NonNull TypedEObject apply(@NonNull TypedEObject object) {
        learner.add(object);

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

        final Space inputSpace = getPipelineSpace().subSpace(inputFeatures);
        outputSpace = getPipelineSpace().subSpace(outputFeatures);

        log.info("Creating model learner.");
        try {
            modelURI = new URI(filename);
        } catch (final URISyntaxException e) {
            throw new InitializationException("Failed to create model URI.", e);
        }

        // before the training: the model type must have a writer for the format of the file
        try {
            functionFactory.requireWriter(DynamicEClassProvider.dlTypeOf(modelConfiguration), ModelStorageFactory.extensionOf(modelURI));
        } catch (final IllegalStateException e) {
            throw new InitializationException(e.getMessage(), e);
        }

        learner = factory.create(modelConfiguration, inputSpace, outputSpace);

        return this;
    }

    /**
     * Learns the model from the collected rows and gives it its prediction pipeline.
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
        final ModelFunctionData data = functionFactory.create(modelURI, function)
                                                     .withPipeline(PredictionPipeline.of(executable, getPipelineSpace(), function));

        final NamedVariable variable = ExecutionFactory.eINSTANCE.createNamedVariable();
        variable.setName("model-function");

        // the outermost state, so that the testing use case sees the model as well; it predicts
        // through the executable prediction pipeline, which 'store-model' writes
        getContext().root().put(variable, data);
    }
}