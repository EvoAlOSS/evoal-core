package de.evoal.pipeline.impl.components.functions;

import java.util.List;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.models.v202704.pipeline.PipelineDefinition;

/**
 * Runs {@code write all samples from executing [...] split with <scheme> into ...;} (DL function
 *   {@code 'generate-all-split'}): divides every row until a component with {@code @Finite} (e.g. 'reader') has no
 *   more rows, as {@link GenerateSplitFunction} divides n rows.
 */
@Slf4j
@ApplicationScoped
@Named("de.evoal.pipeline.base.generate-all-split")
public class GenerateAllSplitFunction extends GenerateSplitFunction {
    /**
     * @throws IllegalArgumentException if a file name uses an unknown variable, a share is no number, the pipelines
     *   use structured data, or no step of the pipelines has a DL type with {@code @Finite}, before a file is
     *   created. The step {@code 'split-writer'} stops the run for shares outside (0, 1] or with a sum other than 1.
     */
    @Override
    public Optional<Object> call(final InterpreterState context, final Object[] arguments) {
        final List<String> files = filesOf(context, arguments[0]);
        final String statement = statementOf("all samples ...", files);
        final List<Double> shares = sharesOf(files, arguments[1]);
        final List<PipelineDefinition> pipelines = (List<PipelineDefinition>) arguments[2];

        GenerateAllFunction.requireFiniteStep(statement, pipelines);
        configureShares(pipelines, shares);

        log.info("Dividing all data points among {} files.", files.size());
        runSplit(context, statement, pipelines);

        return Optional.empty();
    }
}
