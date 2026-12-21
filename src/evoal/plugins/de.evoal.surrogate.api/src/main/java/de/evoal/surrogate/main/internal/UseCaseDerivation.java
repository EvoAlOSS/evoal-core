package de.evoal.surrogate.main.internal;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.util.EcoreUtil;

import de.evoal.languages.interpreter.Constants;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.definitions.FunctionDefinition;
import de.evoal.languages.v202704.base.expressions.ArrayExpression;
import de.evoal.languages.v202704.base.expressions.Attribute;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.base.expressions.StringLiteral;
import de.evoal.languages.v202704.base.expressions.TypeDefinitionReference;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.languages.v202704.execution.Block;
import de.evoal.languages.v202704.execution.CallStatement;
import de.evoal.languages.v202704.execution.ExecutionFactory;
import de.evoal.languages.v202704.generator.ConcreteStep;
import de.evoal.languages.v202704.generator.GeneratorFactory;
import de.evoal.languages.v202704.generator.PipelineDefinition;
import de.evoal.languages.v202704.generator.PipelineStep;
import de.evoal.languages.v202704.mll.MachineLearningModule;
import de.evoal.languages.v202704.mll.TaskDescription;
import de.evoal.pipeline.api.cdi.DefinitionModuleLoader;

import de.evoal.surrogate.api.training.GoodnessOfFit;

/**
 * Derives the use cases of an MLL module and the settings of their standard steps from the
 *   learning task, unless the module states them:
 *
 * <ul>
 *   <li>A use case that the module does not write out gets its default: learning, predicting,
 *     testing if the learning task has test data ({@code testing with [...]}), and resampling
 *     if it states resampling schemes ({@code assessing with [...]}).</li>
 *   <li>A standard step of {@value #SURROGATE_PIPELINE} without {@code reads} or {@code writes}
 *     gets the features of the learning task, a preparation step the features it names, and
 *     left-out attributes are derived from the module.</li>
 * </ul>
 *
 * The module is valid: {@code evoal-lang} checks the use cases and their steps before a run
 *   ({@code use-case-checks.ts} of the language packages, and the checks of the DL types). These
 *   checks also need the steps that this class gives a missing use case. The function
 *   {@code useCasesOf} in {@code use-cases.ts} knows them, so a change of a default use case needs
 *   the same change there.
 * <p>
 * The effective use cases are logged.
 */
@Slf4j
public class UseCaseDerivation {
    /**
     * For creating expression elements.
     */
    private final static ExpressionsFactory exprFactory = ExpressionsFactory.eINSTANCE;

    /**
     * The DL module of the {@code 'execute'} function.
     */
    private final static String PIPELINE_BASE = "de.evoal.pipeline.base";

    /**
     * The DL module of the standard steps and the surrogate functions.
     */
    private final static String SURROGATE_PIPELINE = "de.evoal.surrogate.pipeline";

    private final static String TRAINING_DATA_LOADER = "training-data-loader";
    private final static String TEST_DATA_LOADER = "test-data-loader";
    private final static String MODEL_LEARNER = "model-learner";
    private final static String MODEL_PREDICTION = "model-prediction";
    private final static String ASSESSMENT_DATA = "assessment-data";
    private final static String GOF_CALCULATOR = "gof-calculator";
    private final static String DATA_SET = "data-set";

    private final static String PREPARATION_STEP = "preparation-step";
    private final static String FEATURES = "features";

    private final static String INPUT_FEATURES = "input-features";
    private final static String OUTPUT_FEATURES = "output-features";

    /**
     * Looks up the DL modules of the default use cases.
     */
    private final DefinitionModuleLoader loader;

    public UseCaseDerivation(final @NonNull DefinitionModuleLoader loader) {
        this.loader = loader;
    }

    /**
     * Adds the missing use cases, fills the missing settings of the standard steps and logs the
     *   effective use cases.
     *
     * @param module The module to complete.
     */
    public void derive(final @NonNull MachineLearningModule module) {
        log.info("Deriving the use cases of machine learning module '{}' from its learning task.", module.getName());

        if(module.getLearningUseCase() == null) {
            module.setLearningUseCase(defaultLearning(module));
        }

        if(module.getPredictionUseCase() == null) {
            module.setPredictionUseCase(defaultPredicting(module));
        }

        if(module.getTestingUseCase() == null && !module.getTask().getTestingData().isEmpty()) {
            module.setTestingUseCase(defaultTesting(module));
        }

        if(module.getResamplingUseCase() == null && !module.getTask().getResampling().isEmpty()) {
            module.setResamplingUseCase(defaultResampling(module));
        }

        standardSteps(module).forEach(step -> derive(module, step));

        log.info("Effective use cases of machine learning module '{}':\n{}", module.getName(),
                 new UseCasePrinter().print(module));
    }

    /**
     * <pre>
     *   specify learning begin
     *     'execute'([
     *       step { component 'training-data-loader' {} },
     *       pipeline 'validation',
     *       step { component 'assessment-data' { 'data-set' := "training"; } },
     *       pipeline 'preparation',
     *       step { component 'model-learner' {} }
     *     ]);
     *     'gof-calculator'();
     *     'store-model'();
     *   end;
     * </pre>
     * The training rows are recorded before {@code preparation}: the goodness of fit predicts
     *   through the prediction pipeline, which prepares the rows itself.
     */
    private Block defaultLearning(final MachineLearningModule module) {
        log.info("Adding the default learning use case.");
        final DefinitionModule surrogatePipeline = findDefinitionModule(SURROGATE_PIPELINE);

        return useCase(concreteStep(findType(surrogatePipeline, TRAINING_DATA_LOADER)),
                       pipelineStep(module.getValidation()),
                       assessmentStep(surrogatePipeline, GoodnessOfFit.TRAINING),
                       pipelineStep(module.getPreparation()),
                       concreteStep(findType(surrogatePipeline, MODEL_LEARNER)));
    }

    /**
     * @return {@code step { component 'assessment-data' { 'data-set' := "<dataSet>"; } }}.
     */
    private static ConcreteStep assessmentStep(final DefinitionModule surrogatePipeline, final String dataSet) {
        final ConcreteStep step = concreteStep(findType(surrogatePipeline, ASSESSMENT_DATA));
        setAttribute(step.getInstance(), DATA_SET, stringLiteral(dataSet));

        return step;
    }

    /**
     * <pre>
     *   specify predicting begin
     *     pipeline 'preparation'
     *     step { component 'model-prediction' {} }
     *   end;
     * </pre>
     */
    private PipelineDefinition defaultPredicting(final MachineLearningModule module) {
        log.info("Adding the default predicting use case.");
        final DefinitionModule surrogatePipeline = findDefinitionModule(SURROGATE_PIPELINE);

        final PipelineDefinition predicting = GeneratorFactory.eINSTANCE.createPipelineDefinition();
        predicting.setName("predicting");
        predicting.getSteps().add(pipelineStep(module.getPreparation()));
        predicting.getSteps().add(concreteStep(findType(surrogatePipeline, MODEL_PREDICTION)));

        return predicting;
    }

    /**
     * <pre>
     *   specify testing begin
     *     'execute'([
     *       step { component 'test-data-loader' {} },
     *       pipeline 'validation',
     *       step { component 'assessment-data' { 'data-set' := "test"; } }
     *     ]);
     *     'gof-calculator'();
     *     'store-model'();
     *   end;
     * </pre>
     */
    private Block defaultTesting(final MachineLearningModule module) {
        log.info("Adding the default testing use case for the test data {}.", module.getTask().getTestingData());
        final DefinitionModule surrogatePipeline = findDefinitionModule(SURROGATE_PIPELINE);

        return useCase(concreteStep(findType(surrogatePipeline, TEST_DATA_LOADER)),
                       pipelineStep(module.getValidation()),
                       assessmentStep(surrogatePipeline, GoodnessOfFit.TEST));
    }

    /**
     * <pre>
     *   specify resampling begin
     *     'resample'(&lt;scheme&gt;,
     *                [pipeline 'validation', pipeline 'preparation', step { component 'model-learner' {} }],
     *                [pipeline 'validation']);     // per scheme of assessing with [...]
     *     'store-model'();
     *   end;
     * </pre>
     */
    private Block defaultResampling(final MachineLearningModule module) {
        log.info("Adding the default resampling use case for the schemes {}.",
                 module.getTask().getResampling().stream().map(scheme -> scheme.getDefinition().getName()).toList());
        final DefinitionModule surrogatePipeline = findDefinitionModule(SURROGATE_PIPELINE);

        final Block block = ExecutionFactory.eINSTANCE.createBlock();
        for(final Instance scheme : module.getTask().getResampling()) {
            final ArrayExpression learning = exprFactory.createArrayExpression();
            learning.getValues().addAll(List.of(pipelineStep(module.getValidation()),
                                                pipelineStep(module.getPreparation()),
                                                concreteStep(findType(surrogatePipeline, MODEL_LEARNER))));

            final ArrayExpression assessment = exprFactory.createArrayExpression();
            assessment.getValues().add(pipelineStep(module.getValidation()));

            block.getStatements().add(call(findFunction(surrogatePipeline, "resample"), EcoreUtil.copy(scheme),
                                           learning, assessment));
        }
        block.getStatements().add(call(findFunction(surrogatePipeline, "store-model")));

        return block;
    }

    /**
     * Builds {@code 'execute'([steps]); 'gof-calculator'(); 'store-model'();}.
     */
    private Block useCase(final Expression... steps) {
        final DefinitionModule pipelineBase = findDefinitionModule(PIPELINE_BASE);
        final DefinitionModule surrogatePipeline = findDefinitionModule(SURROGATE_PIPELINE);

        final ArrayExpression array = exprFactory.createArrayExpression();
        array.getValues().addAll(List.of(steps));

        final Block block = ExecutionFactory.eINSTANCE.createBlock();
        block.getStatements().add(call(findFunction(pipelineBase, "execute"), array));
        block.getStatements().add(call(findFunction(surrogatePipeline, GOF_CALCULATOR)));
        block.getStatements().add(call(findFunction(surrogatePipeline, "store-model")));

        return block;
    }

    /**
     * Fills the missing {@code reads}, {@code writes} and attributes of a standard step.
     */
    private void derive(final MachineLearningModule module, final ConcreteStep step) {
        final TaskDescription task = module.getTask();
        final Instance instance = step.getInstance();

        switch(instance.getDefinition().getName()) {
            case TRAINING_DATA_LOADER -> {
                deriveFeatures(step.getWrites(), task.getInputs(), task.getOutputs());
                deriveAttribute(instance, "training-files", () -> stringArray(task.getLearningData()));
                deriveFeatureAttributes(instance, task);
            }
            case TEST_DATA_LOADER -> {
                deriveFeatures(step.getWrites(), task.getInputs(), task.getOutputs());
                deriveAttribute(instance, "testing-files", () -> stringArray(task.getTestingData()));
                deriveFeatureAttributes(instance, task);
            }
            case MODEL_LEARNER -> {
                deriveFeatures(step.getReads(), task.getInputs(), task.getOutputs());
                deriveAttribute(instance, "model", () -> EcoreUtil.copy(module.getModel()));
                deriveAttribute(instance, "model-file", () -> stringLiteral(task.getModelFile()));
                deriveFeatureAttributes(instance, task);
            }
            case MODEL_PREDICTION -> {
                deriveFeatures(step.getReads(), task.getInputs());
                deriveFeatures(step.getWrites(), task.getOutputs());
            }
            case ASSESSMENT_DATA -> deriveFeatures(step.getReads(), task.getInputs(), task.getOutputs());
            default -> {
                if(isPreparationStep(instance.getDefinition())) {
                    // a preparation step reads and writes the features it names
                    final List<DataDescription> features = featuresOf(instance);
                    deriveFeatures(step.getReads(), features);
                    deriveFeatures(step.getWrites(), features);
                }
            }
        }
    }

    /**
     * @return Whether the type is a preparation step, i.e. extends {@value #PREPARATION_STEP} of
     *   {@value #SURROGATE_PIPELINE}.
     */
    private static boolean isPreparationStep(final ClassDefinition type) {
        for(ClassDefinition current = type; current != null; current = current.getSuperType()) {
            if(PREPARATION_STEP.equals(current.getName())
                    && current.eContainer() instanceof DefinitionModule module
                    && SURROGATE_PIPELINE.equals(module.getName())) {
                return true;
            }
        }

        return false;
    }

    @SafeVarargs
    private static void deriveFeatures(final EList<TypeDefinitionReference> features,
                                       final List<DataDescription>... descriptions) {
        if(features.isEmpty()) {
            features.addAll(references(Stream.of(descriptions).flatMap(List::stream).toList()));
        }
    }

    private static void deriveFeatureAttributes(final Instance instance, final TaskDescription task) {
        deriveAttribute(instance, INPUT_FEATURES, () -> dataArray(task.getInputs()));
        deriveAttribute(instance, OUTPUT_FEATURES, () -> dataArray(task.getOutputs()));
    }

    private static void deriveAttribute(final Instance instance, final String name, final Supplier<Expression> value) {
        if(instance.findAttribute(name) == null) {
            setAttribute(instance, name, value.get());
        }
    }

    /**
     * @param step The component of a preparation step.
     * @return The features that the step names, also through constants, without those that only the run knows.
     */
    private static List<DataDescription> featuresOf(final Instance step) {
        final Attribute attribute = step.findAttribute(FEATURES);
        final Expression value = attribute == null ? null : attribute.getValue();
        final Expression writtenValue = Constants.writtenValueOf(value);
        if(!(writtenValue instanceof ArrayExpression features)) {
            return List.of();
        }

        return features.getValues()
                       .stream()
                       .map(Constants::writtenValueOf)
                       .filter(TypeDefinitionReference.class::isInstance)
                       .map(TypeDefinitionReference.class::cast)
                       .map(TypeDefinitionReference::getDefinition)
                       .map(DataDescription.class::cast)
                       .toList();
    }

    /**
     * @return All steps of the module whose type belongs to {@value #SURROGATE_PIPELINE} or is a
     *   preparation step.
     */
    private static List<ConcreteStep> standardSteps(final MachineLearningModule module) {
        final List<ConcreteStep> steps = new ArrayList<>();
        module.eAllContents().forEachRemaining(element -> {
            if(element instanceof ConcreteStep step
                    && step.getInstance() != null
                    && (step.getInstance().getDefinition().eContainer() instanceof DefinitionModule definitions
                        && SURROGATE_PIPELINE.equals(definitions.getName())
                        || isPreparationStep(step.getInstance().getDefinition()))) {
                steps.add(step);
            }
        });

        return steps;
    }

    private static void setAttribute(final Instance instance, final String name, final Expression value) {
        final Attribute attribute = exprFactory.createAttribute();
        attribute.setDefinition(instance.getDefinition().findAttribute(name));
        attribute.setValue(value);

        instance.getAttributes().add(attribute);
    }

    private static StringLiteral stringLiteral(final String value) {
        final StringLiteral literal = exprFactory.createStringLiteral();
        literal.setLiteral(value);

        return literal;
    }

    private static ArrayExpression stringArray(final List<String> values) {
        final ArrayExpression array = exprFactory.createArrayExpression();
        values.stream()
              .map(UseCaseDerivation::stringLiteral)
              .forEach(array.getValues()::add);

        return array;
    }

    private static ArrayExpression dataArray(final List<DataDescription> features) {
        final ArrayExpression array = exprFactory.createArrayExpression();
        array.getValues().addAll(references(features));

        return array;
    }

    private static Collection<TypeDefinitionReference> references(final List<DataDescription> features) {
        return features.stream()
                       .map(feature -> {
                           final TypeDefinitionReference reference = exprFactory.createTypeDefinitionReference();
                           reference.setDefinition(feature);
                           return reference;
                       })
                       .toList();
    }

    private static ConcreteStep concreteStep(final ClassDefinition type) {
        final Instance instance = exprFactory.createInstance();
        instance.setDefinition(type);

        final ConcreteStep step = GeneratorFactory.eINSTANCE.createConcreteStep();
        step.setInstance(instance);

        return step;
    }

    private static PipelineStep pipelineStep(final PipelineDefinition definition) {
        final PipelineStep step = GeneratorFactory.eINSTANCE.createPipelineStep();
        step.setDefinition(definition);

        return step;
    }

    private static CallStatement call(final FunctionDefinition function, final Expression... parameters) {
        final Call call = exprFactory.createCall();
        call.setFunction(function);
        call.getParameters().addAll(List.of(parameters));

        final CallStatement statement = ExecutionFactory.eINSTANCE.createCallStatement();
        statement.setCall(call);

        return statement;
    }

    /**
     * @param name The qualified name of a DL module.
     * @return The module of the file that the name stands for. If the MLL file imports this file, the module
     *   is the imported one, so that the derived use cases refer to the same objects as the written ones. A
     *   module of another file that declares the name is not taken.
     */
    private DefinitionModule findDefinitionModule(final String name) {
        final String path = name.replace('.', '/');
        final URI uri = URI.createURI("classpath:/" + path + ".dl");

        return loader.load(uri);
    }

    private static ClassDefinition findType(final DefinitionModule module, final String name) {
        return module.getTypes()
                     .stream()
                     .filter(t -> name.equals(t.getName()))
                     .findFirst()
                     .orElseThrow(() -> new IllegalStateException("DL module '" + module.getName() + "' has no type '"
                                                                  + name + "'."));
    }

    private static FunctionDefinition findFunction(final DefinitionModule module, final String name) {
        return module.getFunctions()
                     .stream()
                     .filter(f -> name.equals(f.getName()))
                     .findFirst()
                     .orElseThrow(() -> new IllegalStateException("DL module '" + module.getName()
                                                                  + "' has no function '" + name + "'."));
    }
}
