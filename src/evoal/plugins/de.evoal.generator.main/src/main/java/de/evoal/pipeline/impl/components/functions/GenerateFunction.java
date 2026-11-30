package de.evoal.pipeline.impl.components.functions;

import de.evoal.models.core.ecore.Space;
import de.evoal.core.api.cdi.EvoalBuiltinFunction;
import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.models.v202704.pipeline.ConcreteStep;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.pipeline.api.executor.PipelineExecutor;
import de.evoal.pipeline.api.executor.StreamExecutor;
import de.evoal.pipeline.api.model.FiniteComponent;
import de.evoal.pipeline.api.model.PipelineComponent;
import de.evoal.pipeline.api.model.PipelineComposite;
import de.evoal.pipeline.api.values.PipelineValues;
import de.evoal.pipeline.impl.internal.GeneratorDSLConverter;
import de.evoal.pipeline.impl.internal.PipelineInstantiator;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.emf.ecore.EObject;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;
import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Runs {@code write "f" with n samples from executing [...]} (DL function {@code generate}):
 *   writes n rows, counted after the filters. If a {@link FiniteComponent} (e.g. 'reader')
 *   has no more rows before, the run stops with a message that names it and both counts.
 */
@Slf4j
@ApplicationScoped
@Named("de.evoal.pipeline.base.generate")
public class GenerateFunction implements EvoalBuiltinFunction {
    private final Pattern varPattern = Pattern.compile("\\$\\{[^}]*}");

    /**
     * The result of running the pipelines.
     *
     * @param written The number of rows written.
     * @param exhausted The descriptions of the finite components that had no more rows at the
     *   end, e.g. {@code the file 'data.csv' (12 rows)}.
     */
    protected record Result(long written, List<String> exhausted) {
    }

    /**
     * Executes the pipelines. The last pipeline is the writer pipeline that is created during
     *   the transformation (see {@link GeneratorDSLConverter#WRITER_PIPELINE}). Its file name
     *   may contain variables ({@code ${name}}) that are resolved using the interpreter state.
     *
     * @throws IllegalStateException if fewer rows than requested were written because a
     *   finite component had no more rows.
     */
    @Override
    public Optional<Object> call(final InterpreterState context, final Object[] arguments) {
        final String filename = resolveFilename(context, (String) arguments[0]);
        final Integer count = (Integer) arguments[1];
        final List<PipelineDefinition> pipelines  = (List<PipelineDefinition>) arguments[2];

        log.info("Writing {} data points.", count);
        final Result result = run(context, filename, pipelines);

        if(result.written() < count && !result.exhausted().isEmpty()) {
            throw new IllegalStateException(tooFewRows(filename, count, result));
        }

        return Optional.empty();
    }

    /**
     * @return The message for a write that ended before it had written {@code count} rows.
     */
    static String tooFewRows(final String filename, final long count, final Result result) {
        return "'write \"" + filename + "\" with " + count + " samples' wrote only " + result.written()
               + (result.written() == 1 ? " row" : " rows") + ": " + String.join(" and ", result.exhausted())
               + " has no more rows. The samples are counted after the filters, 'with all samples' writes"
               + " every row.";
    }

    /**
     * Runs the pipelines and writes the rows to the file.
     *
     * @param context The interpreter state.
     * @param filename The resolved file name.
     * @param pipelines The pipelines, the writer pipeline last.
     * @return The number of rows written and the finite components without more rows.
     */
    protected Result run(final InterpreterState context, final String filename, final List<PipelineDefinition> pipelines) {
        final Space space = context.getSpace();

        configureWriter(pipelines, filename);

        log.info("There are {} pipelines.", pipelines.size());

        final PipelineInstantiator converter = new PipelineInstantiator(space);
        final PipelineComposite pipeline = converter.definitionsToComposite(pipelines);
        pipeline.setContext(context);

        PipelineValues.of(context).beginExecution();

        final PipelineExecutor executor = new StreamExecutor();
        executor.setSpace(space);
        final long written = executor.execute(pipeline);
        final List<String> exhausted = exhaustedComponents(pipeline);

        pipeline.close();

        log.info("Wrote {} data points.", written);

        return new Result(written, exhausted);
    }

    /**
     * @return The descriptions of the finite components of the pipeline that have no more rows.
     */
    private static List<String> exhaustedComponents(final PipelineComposite pipeline) {
        final List<String> result = new ArrayList<>();
        collectExhausted(pipeline, result);
        return result;
    }

    private static void collectExhausted(final PipelineComposite composite, final List<String> result) {
        for(final PipelineComponent component : composite.getChildren()) {
            if(component instanceof PipelineComposite child) {
                collectExhausted(child, result);
            } else if(component instanceof FiniteComponent finite && !finite.hasMoreRows()) {
                result.add(finite.describe());
            }
        }
    }

    /**
     * Sets the resolved file name in the configuration of the writer pipeline.
     */
    private void configureWriter(final List<PipelineDefinition> pipelines, final String filename) {
        final PipelineDefinition writer = pipelines.isEmpty() ? null : pipelines.get(pipelines.size() - 1);
        if(writer == null || !GeneratorDSLConverter.WRITER_PIPELINE.equals(writer.getName())) {
            throw new IllegalStateException("The last pipeline passed to generate has to be the writer pipeline.");
        }

        final EObject configuration = ((ConcreteStep) writer.getSteps().get(0)).getConfiguration();
        configuration.eSet(configuration.eClass().getEStructuralFeature("filename"), filename);

        log.info("Writing results to {}.", filename);
        new File(filename)
                .getAbsoluteFile()
                .getParentFile()
                .mkdirs();
    }

    /**
     * @param context The interpreter state.
     * @param filename The file name, possibly with variables ({@code ${name}}).
     * @return The file name with the variables replaced.
     */
    protected String resolveFilename(final InterpreterState context, String filename) {
        final Matcher matcher = varPattern.matcher(filename);

        final Set<String> vars = new HashSet<>();
        while (matcher.find()) {
            vars.add(filename.substring(matcher.start() + 2, matcher.end() - 1));
        }

        for (final String var : vars) {
            final Object value = context.getByName(var);

            if (value == null) {
                log.warn("Unable to replace ${{}}", var);
                continue;
            }

            filename = filename.replace("${" + var + "}", value.toString());
        }

        return filename;
    }
}
