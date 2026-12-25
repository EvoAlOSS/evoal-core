package de.evoal.pipeline.impl.internal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import de.evoal.core.api.dynamic.ModelTransformer;
import de.evoal.languages.v202704.base.Import;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.Definition;
import de.evoal.languages.v202704.base.definitions.FunctionDefinition;
import de.evoal.languages.v202704.base.expressions.ArrayExpression;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.StringLiteral;
import de.evoal.languages.v202704.base.expressions.TypeDefinitionReference;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.languages.v202704.execution.CallStatement;
import de.evoal.languages.v202704.execution.ExecutionFactory;
import de.evoal.languages.v202704.execution.ModelFunction;
import de.evoal.languages.v202704.execution.NamedVariable;
import de.evoal.languages.v202704.execution.Program;
import de.evoal.languages.v202704.generator.ApplyStatement;
import de.evoal.languages.v202704.generator.ConcreteStep;
import de.evoal.languages.v202704.generator.GeneratorModule;
import de.evoal.languages.v202704.generator.PipelineDefinition;
import de.evoal.languages.v202704.generator.PipelineStep;
import de.evoal.languages.v202704.generator.SplitTarget;
import de.evoal.languages.v202704.generator.SplitWriteStatement;
import de.evoal.languages.v202704.generator.Step;
import de.evoal.languages.v202704.generator.WriteStatement;
import de.evoal.languages.v202704.generator.util.GeneratorSwitch;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.pipeline.PipelineFactory;
import de.evoal.models.v202704.pipeline.PipelineModule;

/**
 * Converts a generator module of the parsed model into a pipeline module of the runtime model: the pipelines,
 *   the main program and the pipelines that the write statements create.
 */
@Slf4j
public class GeneratorDSLConverter extends GeneratorSwitch<Object> {
    /**
     * Name of the pipeline with the source 'empty' that every write statement starts with.
     */
    public static final String EMPTY_PIPELINE = "generate-empty";

    /**
     * Name of the pipeline with the 'limit' of {@code write ... with n samples}. It is passed to
     *   the {@code generate} function before the writer, and the function sets its count at runtime.
     */
    public static final String LIMIT_PIPELINE = "limit-count";

    /**
     * The DL modules of the pipeline plugin that the conversion uses, in this order.
     */
    private static final List<String> PIPELINE_MODULES = List.of("de.evoal.pipeline.base", "de.evoal.pipeline.io",
                                                                 "de.evoal.pipeline.misc");

    /**
     * Name of the pipeline with the 'split-writer' of {@code write ... split with ... into ...}. It is the last
     *   pipeline passed to {@code 'generate-split'} and {@code 'generate-all-split'}, which set the shares at runtime.
     */
    public static final String SPLIT_WRITER_PIPELINE = "split-to-files";

    /**
     * Name of the pipeline that writes the generated data. It is the last pipeline passed
     *   to the {@code generate} function, which sets the file name at runtime.
     */
    public static final String WRITER_PIPELINE = "write-to-file";

    /**
     * Looks up DL modules by their names, all in one call (see {@code DefinitionModules#modules}), so that
     *   they share the definitions (e.g., {@code configuration}) with each other and the generator module.
     */
    private final Function<List<String>, List<DefinitionModule>> definitions;

    /* Factories for creating model instances. */
    private final ExecutionFactory execFactory = ExecutionFactory.eINSTANCE;

    private final ExpressionsFactory exprFactory = ExpressionsFactory.eINSTANCE;

    private final Map<String, EStructuralFeature> features = new HashMap<>();

    private PipelineModule module;

    private final PipelineFactory pipeFactory = PipelineFactory.eINSTANCE;

    /**
     * The DL modules of {@link #PIPELINE_MODULES} by their file names, e.g. {@code base.dl}, looked up when the
     *   first is needed.
     */
    private Map<String, DefinitionModule> pipelineDefinitions;

    /**
     * The data space of the generator.
     */
    private final Space space;

    /**
     * Creates the runtime objects for configurations.
     */
    private final ModelTransformer transformer;

    /**
     * The variables of the program by those of the module: pipelines and loop variables.
     */
    private final Map<NamedVariable, NamedVariable> variables = new HashMap<>();

    private final ExecutionDSLConverter converter = new ExecutionDSLConverter(this, variables);

    /**
     * @param space The data space of the generator.
     * @param transformer Creates the runtime objects for configurations.
     * @param definitions Looks up DL modules by their names, e.g. {@code DefinitionModules#modules}.
     */
    public GeneratorDSLConverter(final @NonNull Space space, final @NonNull ModelTransformer transformer,
                                 final @NonNull Function<List<String>, List<DefinitionModule>> definitions) {
        this.space = space;
        this.transformer = transformer;
        this.definitions = definitions;
        for(final EStructuralFeature feature : space.getEClass().getEStructuralFeatures()) {
            features.put(feature.getName(), feature);
        }
    }

    /**
     * @return A call of the function of {@code base.dl}.
     */
    private Call callOf(final String functionName) {
        final FunctionDefinition function = loadDefinitions("base.dl")
                .getFunctions()
                .stream()
                .filter(t -> functionName.equals(t.getName()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Function '" + functionName + "' not found in base.dl."));

        final Call call = exprFactory.createCall();
        call.setFunction(function);

        return call;
    }

    /**
     * Converts {@code write "f" with n samples from executing [...]} into a call of
     *   {@code generate} with n and the pipelines 'empty', the listed ones, 'limit' and the writer,
     *   and {@code write "f" with all samples ...} into a call of {@code 'generate-all'} without
     *   the limit.
     */
    @Override
    public Object caseApplyStatement(final ApplyStatement obj) {
        log.info("Converting apply statement.");
        final String functionName = obj.isAll() ? "generate-all" : "generate";
        final Call call = callOf(functionName);

        // the file name may contain ${variables}, the generate function and the writer resolve it
        final StringLiteral filename = exprFactory.createStringLiteral();
        filename.setLiteral(obj.getFile());

        call.getParameters().add(filename);

        if(!obj.isAll()) {
            final Expression count = converter.copy(obj.getCount());
            call.getParameters().add(count);
        }

        final ArrayExpression pipelines = pipelinesOf(obj);

        final ClassDefinition writerType = type("io.dl", "writer");
        final Map<String, ?> writerValues = Map.of("filename", obj.getFile());
        final de.evoal.models.v202704.pipeline.PipelineDefinition writer = createPipeline(WRITER_PIPELINE, writerType,
                                                                                          writerValues);
        ((de.evoal.models.v202704.pipeline.ConcreteStep) writer.getSteps().get(0)).getReads().addAll(space);
        pipelines.getValues().add(referenceTo(writer));

        call.getParameters().add(pipelines);

        final CallStatement result = execFactory.createCallStatement();
        result.setCall(call);

        return result;
    }

    @Override
    public de.evoal.models.v202704.pipeline.ConcreteStep caseConcreteStep(final ConcreteStep obj) {
        log.info("  Converting 'ConcreteStep {}'", obj.getInstance().getDefinition().getName());
        final de.evoal.models.v202704.pipeline.ConcreteStep result = pipeFactory.createConcreteStep();

        result.setConfiguration(transformer.createDynamic(obj.getInstance()));

        obj.getReads()
                .stream()
                .map(TypeDefinitionReference::getDefinition)
                .map(Definition::getName)
                .map(features::get)
                .forEach(result.getReads()::add);

        obj.getWrites()
                .stream()
                .map(TypeDefinitionReference::getDefinition)
                .map(Definition::getName)
                .map(features::get)
                .forEach(result.getWrites()::add);

        return result;
    }

    @Override
    public PipelineModule caseGeneratorModule(final GeneratorModule obj) {
        // generate target module
        final PipelineModule module = pipeFactory.createPipelineModule();
        module.setName(obj.getName());
        this.module = module;

        // convert all imports
        obj.getImports()
           .stream()
           .map(this::caseImport)
           .forEachOrdered(module.getImports()::add);

        // create program and main function
        final ModelFunction main = execFactory.createModelFunction();
        main.setName("main");

        final Program program = execFactory.createProgram();
        program.getFunctions().add(main);
        program.setMain(main);
        module.setProgram(program);

        // convert pipeline definitions (otherwise, we cannot convert the statements)
        obj.getPipelines()
                .stream()
                .map(this::casePipelineDefinition)
                .forEachOrdered(main.getVariables()::add);

        // convert body
        main.setBody(converter.caseBlock(obj.getBody()));

        return module;
    }

    /**
     * @return A copy of the import.
     */
    public Import caseImport(final Import imp) {
        return EcoreUtil.copy(imp);
    }

    @Override
    public de.evoal.models.v202704.pipeline.PipelineDefinition casePipelineDefinition(final PipelineDefinition obj) {
        log.info("Converting 'PipelineDefinition {}'.", obj.getName());

        final de.evoal.models.v202704.pipeline.PipelineDefinition result = pipeFactory.createPipelineDefinition();
        result.setName(obj.getName());

        for(final Step step : obj.getSteps()) {
            result.getSteps().add((de.evoal.models.v202704.pipeline.Step) doSwitch(step));
        }

        variables.put(obj, result);

        return result;
    }

    @Override
    public de.evoal.models.v202704.pipeline.PipelineStep casePipelineStep(final PipelineStep obj) {
        log.info("  Converting 'PipelineStep {}'", obj.getDefinition().getName());
        final de.evoal.models.v202704.pipeline.PipelineStep result = pipeFactory.createPipelineStep();

        final de.evoal.models.v202704.pipeline.PipelineDefinition definition =
                (de.evoal.models.v202704.pipeline.PipelineDefinition) variables.get(obj.getDefinition());

        result.setDefinition(definition);

        return result;
    }

    /**
     * Converts {@code write n samples from executing [...] split with <scheme> into "a.csv" with 0.8, ...} into a
     *   call of {@code 'generate-split'} with the files, the shares, n and the pipelines 'empty', the listed ones,
     *   'limit' and the split writer, and {@code write all samples ...} into a call of {@code 'generate-all-split'}
     *   without n and the limit. The split writer has the files, without their shares, which the function sets, and
     *   the scheme.
     */
    @Override
    public Object caseSplitWriteStatement(final SplitWriteStatement obj) {
        log.info("Converting split write statement.");
        final String functionName = obj.isAll() ? "generate-all-split" : "generate-split";
        final Call call = callOf(functionName);

        final ArrayExpression files = exprFactory.createArrayExpression();
        final ArrayExpression shares = exprFactory.createArrayExpression();
        final ClassDefinition targetType = type("io.dl", "split-target");
        final List<Object> targets = new ArrayList<>();
        for(final SplitTarget target : obj.getTargets()) {
            final StringLiteral file = exprFactory.createStringLiteral();
            file.setLiteral(target.getFile());
            files.getValues().add(file);

            final Expression share = converter.copy(target.getShare());
            shares.getValues().add(share);

            final Map<String, ?> targetValues = Map.of("filename", target.getFile());
            final Object configuration = transformer.createDynamic(targetType, targetValues);
            targets.add(configuration);
        }

        call.getParameters().add(files);
        call.getParameters().add(shares);

        if(!obj.isAll()) {
            final Expression count = converter.copy(obj.getCount());
            call.getParameters().add(count);
        }

        final ArrayExpression pipelines = pipelinesOf(obj);

        final ClassDefinition writerType = type("io.dl", "split-writer");
        final Object schemeConfiguration = transformer.createDynamic(obj.getScheme());
        final Map<String, ?> writerValues = Map.of("targets", targets, "scheme", schemeConfiguration);
        final de.evoal.models.v202704.pipeline.PipelineDefinition writer = createPipeline(SPLIT_WRITER_PIPELINE,
                                                                                          writerType, writerValues);
        final de.evoal.models.v202704.pipeline.ConcreteStep step =
                (de.evoal.models.v202704.pipeline.ConcreteStep) writer.getSteps()
                                                                      .getFirst();
        step.getReads().addAll(space);
        final ValueDefinitionReference writerReference = referenceTo(writer);
        pipelines.getValues().add(writerReference);

        call.getParameters().add(pipelines);

        final CallStatement result = execFactory.createCallStatement();
        result.setCall(call);

        return result;
    }

    /**
     * Converts a generator module into a pipeline module: its pipelines become variables of the program, and
     *   each {@code write} statement becomes a call of {@code generate} with the pipelines that it runs. The
     *   DL modules of the pipeline plugin are looked up when the conversion first needs them.
     *
     * @param module The generator module of the configuration.
     * @return The pipeline module with the program of the generator.
     */
    public PipelineModule convert(final GeneratorModule module) {
        log.info("Converting 'GeneratorModule {}' into a PipelineModule.", module.getName());
        return caseGeneratorModule(module);
    }

    /**
     * Creates a pipeline with a single step that is configured by an instance of the given
     *   type and registers it as a variable of the program.
     */
    private de.evoal.models.v202704.pipeline.PipelineDefinition createPipeline(final String name,
                                                                               final ClassDefinition type,
                                                                               final Map<String, ?> values) {
        log.info("Adding pipeline '{}'.", name);

        final de.evoal.models.v202704.pipeline.ConcreteStep step = pipeFactory.createConcreteStep();
        step.setConfiguration(transformer.createDynamic(type, values));

        final de.evoal.models.v202704.pipeline.PipelineDefinition definition = pipeFactory.createPipelineDefinition();
        definition.setName(name);
        definition.getSteps().add(step);

        this.module
            .getProgram()
            .getVariables()
            .add(definition);

        return definition;
    }

    /**
     * @param file The name of a DL file of the pipeline plugin, e.g. {@code base.dl}.
     * @return Its module. The modules of {@link #PIPELINE_MODULES} are looked up together the first time.
     */
    private DefinitionModule loadDefinitions(final String file) {
        if(pipelineDefinitions == null) {
            final List<DefinitionModule> modules = definitions.apply(PIPELINE_MODULES);
            pipelineDefinitions = Map.of("base.dl", modules.get(0), "io.dl", modules.get(1), "misc.dl", modules.get(2));
        }

        return pipelineDefinitions.get(file);
    }

    /**
     * @return The pipelines of the statement before its writer: 'empty', the listed ones and, for n samples,
     *   'limit', whose count the function sets, since it may differ in every run of a loop.
     */
    private ArrayExpression pipelinesOf(final WriteStatement obj) {
        final ArrayExpression pipelines = exprFactory.createArrayExpression();
        pipelines.getValues().add(referenceTo(createPipeline(EMPTY_PIPELINE, type("io.dl", "empty"), Map.of())));
        obj.getPipelines()
                .stream()
                .map(variables::get)
                .map(this::referenceTo)
                .forEach(pipelines.getValues()::add);

        if(!obj.isAll()) {
            final ClassDefinition limitType = type("misc.dl", "limit");
            final NamedVariable limit = createPipeline(LIMIT_PIPELINE, limitType, Map.of());
            final ValueDefinitionReference limitReference = referenceTo(limit);
            pipelines.getValues().add(limitReference);
        }

        return pipelines;
    }

    private ValueDefinitionReference referenceTo(final NamedVariable variable) {
        final ValueDefinitionReference reference = exprFactory.createValueDefinitionReference();
        reference.setDefinition(variable);
        return reference;
    }

    /**
     * @param name The name of a pipeline of the generator module.
     * @return A reference to the converted pipeline.
     * @throws IllegalArgumentException if the module defines no pipeline of this name.
     */
    ValueDefinitionReference referenceToPipeline(final String name) {
        return variables.entrySet()
                        .stream()
                        .filter(e -> e.getKey() instanceof PipelineDefinition definition
                                     && name.equals(definition.getName()))
                        .map(Map.Entry::getValue)
                        .findFirst()
                        .map(this::referenceTo)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "The module defines no pipeline '" + name + "'. Its pipelines are "
                                + variables.keySet()
                                           .stream()
                                           .filter(PipelineDefinition.class::isInstance)
                                           .map(p -> "'" + ((PipelineDefinition) p).getName() + "'")
                                           .sorted()
                                           .toList()
                                + "."));
    }

    private ClassDefinition type(final String file, final String name) {
        return loadDefinitions(file)
                .getTypes()
                .stream()
                .filter(t -> name.equals(t.getName()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Type '" + name + "' not found in " + file + "."));
    }
}
