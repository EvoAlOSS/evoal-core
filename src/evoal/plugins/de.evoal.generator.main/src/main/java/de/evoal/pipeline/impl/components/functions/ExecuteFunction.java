package de.evoal.pipeline.impl.components.functions;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import de.evoal.core.api.cdi.EvoalBuiltinFunction;
import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.core.api.utils.EvoAlEvaluationException;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.models.v202704.pipeline.Step;

import de.evoal.pipeline.api.cdi.DefinitionModuleLoader;
import de.evoal.pipeline.api.executor.PipelineExecutor;
import de.evoal.pipeline.api.executor.StreamExecutor;
import de.evoal.pipeline.api.model.PipelineComposite;
import de.evoal.pipeline.api.values.PipelineValues;
import de.evoal.pipeline.impl.internal.PipelineInstantiator;

/**
 * The function {@code execute}: it executes a pipeline or an array of steps once.
 */
@Slf4j
@ApplicationScoped
@Named("de.evoal.pipeline.base.execute")
public class ExecuteFunction implements EvoalBuiltinFunction {
    /**
     * For generating expressions
     */
    private final static ExpressionsFactory exprFactory = ExpressionsFactory.eINSTANCE;

    @Inject
    private DefinitionModuleLoader loader;

    @Override
    public Optional<Object> call(final InterpreterState context, final Object[] arguments)
            throws EvoAlEvaluationException {
        log.atInfo()
           .setMessage("Calling execute function with parameters: {}")
           .addArgument(() -> Arrays.toString(arguments))
           .log();
        if(!isExecutable(arguments)) {
            final String description = describe(arguments);

            throw new EvoAlEvaluationException("execute needs one pipeline or an array of steps, e.g. execute('main'); "
                                               + "or execute([pipeline 'main']);, but got " + description + ".");
        }

        final Space space = context.getSpace();
        final PipelineInstantiator converter = new PipelineInstantiator(space, context);

        final PipelineComposite composite;
        if(arguments[0] instanceof PipelineDefinition pipe) {
            log.info("Executing pipeline '{}'.", pipe.getName());
            final List<PipelineDefinition> pipes = Collections.singletonList(pipe);
            composite = converter.definitionsToComposite(pipes);
        } else {
            final List<?> elements = (List<?>) arguments[0];
            final List<Step> steps = elements.stream()
                                             .map(Step.class::cast)
                                             .toList();

            composite = converter.stepsToComposite(steps);
        }

        composite.setContext(context);
        PipelineValues.of(context).beginExecution();

        final PipelineExecutor executor = new StreamExecutor();

        executor.setSpace(space);
        executor.execute(composite);

        composite.close();

        return Optional.empty();
    }

    /**
     * @return The arguments for a message, with the pipelines by their names.
     */
    private static String describe(final Object[] arguments) {
        return Arrays.stream(arguments)
                     .map(ExecuteFunction::describe)
                     .toList()
                     .toString();
    }

    private static String describe(final Object argument) {
        return switch(argument) {
            case PipelineDefinition pipeline -> "pipeline '" + pipeline.getName() + "'";
            case List<?> elements -> elements.stream()
                                             .map(ExecuteFunction::describe)
                                             .toList()
                                             .toString();
            case null, default -> String.valueOf(argument);
        };
    }

    /**
     * @return Whether the only argument is a pipeline or an array of steps.
     */
    private static boolean isExecutable(final Object[] arguments) {
        if(arguments.length != 1) {
            return false;
        }

        final Object argument = arguments[0];
        final boolean isPipeline = argument instanceof PipelineDefinition;
        final boolean isArrayOfSteps = argument instanceof List<?> elements
                                       && elements.stream()
                                                  .allMatch(Step.class::isInstance);

        return isPipeline || isArrayOfSteps;
    }
}
