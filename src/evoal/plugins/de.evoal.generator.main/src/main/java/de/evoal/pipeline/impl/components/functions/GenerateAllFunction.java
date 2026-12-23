package de.evoal.pipeline.impl.components.functions;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.pipeline.api.values.FileNameVariables;
import de.evoal.pipeline.impl.internal.FiniteSteps;
import de.evoal.pipeline.impl.internal.GeneratorDSLConverter;

/**
 * Runs {@code write "f" with all samples from executing [...]} (DL function
 *   {@code 'generate-all'}): writes until a component with {@code @Finite} (e.g. 'reader')
 *   has no more rows.
 */
@Slf4j
@ApplicationScoped
@Named("de.evoal.pipeline.base.generate-all")
public class GenerateAllFunction extends GenerateFunction {
    /**
     * @throws IllegalArgumentException if the file name uses an unknown variable, the pipelines use
     *   structured data, or no step of the pipelines has a DL type with {@code @Finite}, before the
     *   file is created, so the write cannot run forever.
     */
    @Override
    public Optional<Object> call(final InterpreterState context, final Object[] arguments) {
        final String configuredName = (String) arguments[0];
        final String filename = FileNameVariables.resolve(configuredName, context);
        final List<PipelineDefinition> pipelines = (List<PipelineDefinition>) arguments[1];

        requireFiniteStep("'write \"" + filename + "\" with all samples'", pipelines);

        log.info("Writing all data points.");
        run(context, configuredName, pipelines);

        return Optional.empty();
    }

    /**
     * @param statement The statement for the message, e.g. {@code 'write "data.csv" with all samples'}.
     * @throws IllegalArgumentException if no step of the pipelines has a DL type with
     *   {@code @Finite}.
     */
    static void requireFiniteStep(final String statement, final List<PipelineDefinition> pipelines) {
        if(!FiniteSteps.of(pipelines).isEmpty()) {
            return;
        }

        final Set<String> generated = Set.of(GeneratorDSLConverter.EMPTY_PIPELINE,
                                             GeneratorDSLConverter.WRITER_PIPELINE,
                                             GeneratorDSLConverter.SPLIT_WRITER_PIPELINE);
        final List<String> names = pipelines.stream()
                                            .map(PipelineDefinition::getName)
                                            .filter(name -> !generated.contains(name))
                                            .map(name -> "'" + name + "'")
                                            .toList();

        throw new IllegalArgumentException(statement + " needs a pipeline with a finite component (a type with "
                                           + "@Finite, e.g. 'reader'), but " + names + " has none.");
    }
}
