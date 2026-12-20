package de.evoal.surrogate.main.internal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.dynamic.ModelTransformer;
import de.evoal.languages.v202704.base.BaseFactory;
import de.evoal.languages.v202704.base.Import;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.expressions.TypeDefinitionReference;
import de.evoal.languages.v202704.execution.Block;
import de.evoal.languages.v202704.execution.CallModelFunction;
import de.evoal.languages.v202704.execution.ExecutionFactory;
import de.evoal.languages.v202704.execution.ModelFunction;
import de.evoal.languages.v202704.execution.NamedVariable;
import de.evoal.languages.v202704.execution.Program;
import de.evoal.languages.v202704.generator.ConcreteStep;
import de.evoal.languages.v202704.generator.PipelineDefinition;
import de.evoal.languages.v202704.generator.PipelineStep;
import de.evoal.languages.v202704.generator.util.GeneratorSwitch;
import de.evoal.languages.v202704.mll.MachineLearningModule;
import de.evoal.languages.v202704.mll.TaskDescription;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.pipeline.PipelineFactory;
import de.evoal.models.v202704.pipeline.PipelineModule;
import de.evoal.models.v202704.pipeline.Step;

/**
 * Converts an MLL module into the corresponding pipeline module.
 */
@Slf4j
public class MLLModelConverter extends GeneratorSwitch<Object> {
    /* Factories for creating model instances. */
    private final static BaseFactory baseFactory = BaseFactory.eINSTANCE;
    private final static ExecutionFactory execFactory = ExecutionFactory.eINSTANCE;
    private final static PipelineFactory pipeFactory = PipelineFactory.eINSTANCE;

    /**
     * For converting the execution part.
     */
    private final ExecutionModelConverter execConverter;

    /**
     * For converting the expression part.
     */
    private final ExpressionConverter exprConverter;

    /**
     * Helper for mapping between old and new space definitions.
     */
    private final EAnnotationHelper helper;

    /**
     * Resolves the references to pipeline definitions after all of them are converted.
     */
    private final List<Runnable> referenceResolution = new LinkedList<>();

    /**
     * The use case attributes to convert, in the order in which they run.
     */
    private final List<EStructuralFeature> useCases;

    /**
     * The variable mapping from the input model to the output model.
     */
    private final Map<NamedVariable, NamedVariable> variableMapping = new HashMap<>();

    /**
     * The space definition of the pipeline.
     */
    private final Space space;

    /**
     * For creating the runtime configurations of the pipeline steps.
     */
    private final ModelTransformer transformer;

    public MLLModelConverter(final EAnnotationHelper helper, final Space space,
                             final List<EStructuralFeature> useCaseAttributes, final ModelTransformer transformer) {
        this.helper = helper;
        this.space = space;
        this.useCases = useCaseAttributes;
        this.transformer = transformer;
        this.exprConverter = new ExpressionConverter(this, variableMapping);
        this.execConverter = new ExecutionModelConverter(variableMapping, exprConverter);
    }

    /**
     * Converts the configured use cases: each use case that the module contains becomes a
     *   function named after it (e.g. {@code learning}), and the main function calls them in
     *   the configured order.
     *
     * @param inputModule A valid machine-learning module.
     * @return An equivalent pipeline module.
     */
    public PipelineModule convert(final MachineLearningModule inputModule) {
        log.info("Converting machine-learning module '{}'.", inputModule.getName());
        final PipelineModule outputModule = pipeFactory.createPipelineModule();
        // copy module name
        outputModule.setName(inputModule.getName());
        // copy imports
        inputModule.getImports()
                .stream()
                .map(this::caseImport)
                .forEachOrdered(outputModule.getImports()::add);

        final List<NamedVariable> variables = new ArrayList<>();

        // convert pre-defined pipelines
        Stream.of(
                inputModule.getValidation(),
                inputModule.getPreparation(),
                inputModule.getPredictionUseCase()
               )
              .map(this::casePipelineDefinition)
              .forEach(variables::add);

        // create the final program
        final Program program = execFactory.createProgram();
        outputModule.setProgram(program);

        final TaskDescription descr = inputModule.getTask();
        final TaskDescription copy = EcoreUtil.copy(descr);
        variables.add(copy);

        final Block gofStatements = inputModule.getGof();
        final Block gofBlock = execConverter.caseBlock(gofStatements);
        final ModelFunction gofFunction = createFunction(program, "goodness-of-fit", gofBlock);
        execConverter.setGofFunction(gofFunction);

        // convert the use cases and call them from main
        final Block mainBlock = execFactory.createBlock();
        for(final EStructuralFeature useCase : useCases) {
            final Block useCaseStatements = (Block)inputModule.eGet(useCase);
            if(useCaseStatements == null) {
                continue;
            }

            final String name = useCase.getName().replace("UseCase", "");
            log.info("Converting use case '{}'.", name);
            final Block useCaseBlock = execConverter.caseBlock(useCaseStatements);
            final ModelFunction useCaseFunction = createFunction(program, name, useCaseBlock);

            final CallModelFunction call = execFactory.createCallModelFunction();
            call.setFunction(useCaseFunction);
            mainBlock.getStatements().add(call);
        }

        final ModelFunction mainFunction = createFunction(program, "main", mainBlock);

        // create the program
        program.setMain(mainFunction);
        program.getVariables()
               .addAll(variables);

        // resolve references
        referenceResolution.forEach(Runnable::run);

        return outputModule;
    }

    private ModelFunction createFunction(final @NonNull Program program, final @NonNull String name,
                                         final Block block) {
        // create the main function that calls the use case
        final ModelFunction function = execFactory.createModelFunction();
        function.setName(name);
        function.setBody(block);

        program.getFunctions()
               .add(function);

        return function;
    }

    private Import caseImport(final Import _import) {
        final Import result = baseFactory.createImport();
        result.setImportedNamespace(_import.getImportedNamespace());
        result.setLanguage(_import.getLanguage());

        return result;
    }

    @Override
    public de.evoal.models.v202704.pipeline.PipelineDefinition casePipelineDefinition(
            final PipelineDefinition definition) {
        final de.evoal.models.v202704.pipeline.PipelineDefinition result = pipeFactory.createPipelineDefinition();
        result.setName(definition.getName());

        definition.getSteps()
                .stream()
                .map(this::doSwitch)
                .map(Step.class::cast)
                .forEach(result.getSteps()::add);

        // register for later lookup
        variableMapping.put(definition, result);

        return result;
    }

    @Override
    public de.evoal.models.v202704.pipeline.PipelineStep casePipelineStep(final PipelineStep step) {
        log.info("Converting pipeline step ...");
        final de.evoal.models.v202704.pipeline.PipelineStep result = pipeFactory.createPipelineStep();

        referenceResolution.add(() -> result.setDefinition(convertedDefinitionOf(step)));

        return result;
    }

    @Override
    public de.evoal.models.v202704.pipeline.ConcreteStep caseConcreteStep(final ConcreteStep step) {
        log.info("Converting concrete step '{}' ...", step.getInstance().getDefinition().getName());

        final de.evoal.models.v202704.pipeline.ConcreteStep result = pipeFactory.createConcreteStep();
        result.setConfiguration(transformer.createDynamic(step.getInstance()));

        final Map<DataDescription, EStructuralFeature> featureMap = helper.featuresOf(space.getEClass());

        final String name = step.getInstance().getDefinition().getName();

        step.getReads()
                .stream()
                .map(reference -> featureOf(featureMap, reference, "The step '" + name + "' reads"))
                .forEach(result.getReads()::add);

        step.getWrites()
                .stream()
                .map(reference -> featureOf(featureMap, reference, "The step '" + name + "' writes"))
                .forEach(result.getWrites()::add);

        return result;
    }

    /**
     * @return The converted pipeline definition that the step refers to, {@code null} if the
     *   module has none of this name.
     */
    private de.evoal.models.v202704.pipeline.PipelineDefinition convertedDefinitionOf(final PipelineStep step) {
        return (de.evoal.models.v202704.pipeline.PipelineDefinition) variableMapping.get(step.getDefinition());
    }

    /**
     * @param features The features of the space by their data.
     * @param reference The data that a step reads or writes.
     * @param use The start of the message for unknown data, e.g. {@code The step 'condition-filter' reads}.
     * @return The feature of the data.
     * @throws IllegalArgumentException if the space has no feature for the data.
     */
    private static EStructuralFeature featureOf(final Map<DataDescription, EStructuralFeature> features,
                                                final TypeDefinitionReference reference, final String use) {
        final DataDescription data = (DataDescription) reference.getDefinition();
        final EStructuralFeature feature = features.get(data);
        if(feature == null) {
            throw new IllegalArgumentException(use + " '" + data.getName()
                                               + "', which is no feature of the learning task.");
        }

        return feature;
    }

    @Override
    public Object defaultCase(EObject object) {
        final String type = object.eClass().getName();
        throw new UnsupportedOperationException("An MLL module cannot contain a pipeline step of the type '" + type
                                                + "'.");
    }
}
