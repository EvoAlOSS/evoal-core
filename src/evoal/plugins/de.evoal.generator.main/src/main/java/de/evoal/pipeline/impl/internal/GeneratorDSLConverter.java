package de.evoal.pipeline.impl.internal;

import de.evoal.core.api.dynamic.ModelTransformer;
import de.evoal.models.core.ecore.Space;
import de.evoal.languages.v202704.base.Import;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.Definition;
import de.evoal.languages.v202704.base.definitions.FunctionDefinition;
import de.evoal.languages.v202704.base.expressions.*;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.languages.v202704.execution.*;
import de.evoal.languages.v202704.generator.*;
import de.evoal.languages.v202704.generator.util.GeneratorSwitch;
import de.evoal.models.v202704.pipeline.PipelineFactory;
import de.evoal.models.v202704.pipeline.PipelineModule;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.*;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.util.EcoreUtil;

import java.util.HashMap;
import java.util.Map;

@Slf4j
public class GeneratorDSLConverter extends GeneratorSwitch<Object> {
    /* Factories for creating model instances. */
    private final ExecutionFactory execFactory = ExecutionFactory.eINSTANCE;
    private final ExpressionsFactory exprFactory = ExpressionsFactory.eINSTANCE;
    private final PipelineFactory pipeFactory = PipelineFactory.eINSTANCE;

    /**
     * Name of the pipeline that writes the generated data. It is the last pipeline passed
     *   to the {@code generate} function, which sets the (resolved) file name at runtime.
     */
    public static final String WRITER_PIPELINE = "write-to-file";

    /**
     * Name of the pipeline with the source 'empty' that every write statement starts with.
     */
    public static final String EMPTY_PIPELINE = "generate-empty";

    /**
     * Name of the pipeline with the 'limit' of {@code write ... with n samples}. It is passed to
     *   the {@code generate} function before the writer, and the function sets its count at runtime.
     */
    public static final String LIMIT_PIPELINE = "limit-count";

    private final Map<String, EStructuralFeature> features = new HashMap<>();

    /**
     * The variables of the program by those of the module: pipelines and loop variables.
     */
    private final Map<NamedVariable, NamedVariable> variables = new HashMap<>();

    /**
     * The data space of the generator.
     */
    private final Space space;

    /**
     * Creates the runtime objects for configurations.
     */
    private final ModelTransformer transformer;

    private final ExecutionDSLConverter converter = new ExecutionDSLConverter(this, variables);
    private PipelineModule module;

    /**
     * The resource set of the generator module. Additional DL files are loaded into it,
     *   so they share the definitions (e.g., {@code configuration}) with the generator module.
     */
    private ResourceSet resourceSet;

    public GeneratorDSLConverter(final @NonNull Space space, final @NonNull ModelTransformer transformer) {
        this.space = space;
        this.transformer = transformer;
        for(final EStructuralFeature feature : space.getEClass().getEStructuralFeatures()) {
            features.put(feature.getName(), feature);
        }
    }

    public PipelineModule convert(final GeneratorModule module) {
        log.info("Converting 'GeneratorModule {}' into a PipelineModule.", module.getName());
        this.resourceSet = module.eResource().getResourceSet();
        return caseGeneratorModule(module);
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

    public Import caseImport(final Import imp) {
        return EcoreUtil.copy(imp);
    }

    @Override
    public de.evoal.models.v202704.pipeline.PipelineDefinition casePipelineDefinition(final PipelineDefinition obj) {
        log.info("Converting 'PipelineDefinition {}'.", obj.getName());

        final de.evoal.models.v202704.pipeline.PipelineDefinition result = pipeFactory.createPipelineDefinition();;
        result.setName(obj.getName());

        for(final Step step : obj.getSteps()) {
            result.getSteps().add((de.evoal.models.v202704.pipeline.Step) doSwitch(step));
        }

        variables.put(obj, result);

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
                .forEach(ef -> result.getReads().add((EAttribute)ef));

        obj.getWrites()
                .stream()
                .map(TypeDefinitionReference::getDefinition)
                .map(Definition::getName)
                .map(features::get)
                .forEach(ef -> result.getWrites().add((EAttribute)ef));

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
     * Converts {@code write "f" with n samples from executing [...]} into a call of
     *   {@code generate} with n and the pipelines 'empty', the listed ones, 'limit' and the writer,
     *   and {@code write "f" with all samples ...} into a call of {@code 'generate-all'} without
     *   the limit.
     */
    @Override
    public Object caseApplyStatement(final ApplyStatement obj) {
        log.info("Converting apply statement.");
        final String functionName = obj.isAll() ? "generate-all" : "generate";
        final FunctionDefinition generateFunction = loadDefinitions("base.dl")
                .getFunctions()
                .stream()
                .filter(t -> functionName.equals(t.getName()))
                .findFirst()
                .get();

        final Call call = exprFactory.createCall();
        call.setFunction(generateFunction);

        // the file name may contain ${variables}, it is resolved by the generate function
        final StringLiteral filename = exprFactory.createStringLiteral();
        filename.setLiteral(obj.getFile());

        call.getParameters().add(filename);

        if(!obj.isAll()) {
            final Expression count = converter.copy(obj.getCount());
            call.getParameters().add(count);
        }

        final ArrayExpression pipelines = exprFactory.createArrayExpression();
        pipelines.getValues().add(referenceTo(createPipeline(EMPTY_PIPELINE, type("io.dl", "empty"), Map.of())));
        obj.getPipelines()
                .stream()
                .map(variables::get)
                .map(this::referenceTo)
                .forEach(pipelines.getValues()::add);

        if(!obj.isAll()) {
            // the generate function sets the count, whose value may differ in every run of a loop
            final ClassDefinition limitType = type("misc.dl", "limit");
            final NamedVariable limit = createPipeline(LIMIT_PIPELINE, limitType, Map.of());
            final ValueDefinitionReference limitReference = referenceTo(limit);
            pipelines.getValues().add(limitReference);
        }

        final de.evoal.models.v202704.pipeline.PipelineDefinition writer = createPipeline(WRITER_PIPELINE, type("io.dl", "writer"), Map.of("filename", obj.getFile()));
        ((de.evoal.models.v202704.pipeline.ConcreteStep) writer.getSteps().get(0)).getReads().addAll(space);
        pipelines.getValues().add(referenceTo(writer));

        call.getParameters().add(pipelines);

        final CallStatement result = execFactory.createCallStatement();
        result.setCall(call);

        return result;
    }

    /**
     * Creates a pipeline with a single step that is configured by an instance of the given
     *   type and registers it as a variable of the program.
     */
    private de.evoal.models.v202704.pipeline.PipelineDefinition createPipeline(final String name, final ClassDefinition type, final Map<String, ?> values) {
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
                        .filter(e -> e.getKey() instanceof PipelineDefinition definition && name.equals(definition.getName()))
                        .map(Map.Entry::getValue)
                        .findFirst()
                        .map(this::referenceTo)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "The module defines no pipeline '" + name + "'; its pipelines are "
                                + variables.keySet()
                                           .stream()
                                           .filter(PipelineDefinition.class::isInstance)
                                           .map(p -> "'" + ((PipelineDefinition) p).getName() + "'")
                                           .sorted()
                                           .toList()
                                + "."));
    }

    /**
     * Loads a DL file of the pipeline plugin into the resource set of the generator module.
     */
    private DefinitionModule loadDefinitions(final String file) {
        final Resource resource = resourceSet.getResource(URI.createURI("classpath:/de/evoal/pipeline/" + file), true);
        return (DefinitionModule) resource.getContents().get(0);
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
