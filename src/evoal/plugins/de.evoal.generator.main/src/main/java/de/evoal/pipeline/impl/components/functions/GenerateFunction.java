package de.evoal.pipeline.impl.components.functions;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.cdi.EvoalBuiltinFunction;
import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.languages.interpreter.numeric.NumericConversions;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.pipeline.ConcreteStep;
import de.evoal.models.v202704.pipeline.PipelineDefinition;

import de.evoal.pipeline.api.executor.PipelineExecutor;
import de.evoal.pipeline.api.executor.PipelineInstantiator;
import de.evoal.pipeline.api.executor.StreamExecutor;
import de.evoal.pipeline.api.model.FiniteComponent;
import de.evoal.pipeline.api.model.PipelineComponent;
import de.evoal.pipeline.api.model.PipelineComposite;
import de.evoal.pipeline.api.model.StructuredData;
import de.evoal.pipeline.api.values.FileNameVariables;
import de.evoal.pipeline.api.values.PipelineValues;
import de.evoal.pipeline.impl.internal.GeneratorDSLConverter;

/**
 * Runs {@code write "f" with n samples from executing [...]} (DL function {@code generate}):
 *   writes n rows, counted after the filters. If a {@link FiniteComponent} (e.g. 'reader')
 *   has no more rows before, the run stops with a message that names it and both counts.
 */
@Slf4j
@ApplicationScoped
@Named("de.evoal.pipeline.base.generate")
public class GenerateFunction implements EvoalBuiltinFunction {
    /**
     * Executes the pipelines. The last pipeline is the writer pipeline that is created during
     *   the transformation (see {@link GeneratorDSLConverter#WRITER_PIPELINE}). Its file name
     *   may contain variables (see {@link FileNameVariables}).
     *   The pipeline before it limits the rows (see {@link GeneratorDSLConverter#LIMIT_PIPELINE}).
     *
     * @throws IllegalArgumentException if the file name uses an unknown variable, the number of
     *   rows is no whole number, negative or too large, or the pipelines use structured data, before
     *   the file is created.
     * @throws IllegalStateException if fewer rows than requested were written because a
     *   finite component had no more rows.
     */
    @Override
    public Optional<Object> call(final InterpreterState context, final Object[] arguments) {
        final String configuredName = (String) arguments[0];
        final String filename = FileNameVariables.resolve(configuredName, context);
        final String statement = "'write \"" + filename + "\"'";
        final int count = countOf(statement, arguments[1]);
        final List<PipelineDefinition> pipelines  = (List<PipelineDefinition>) arguments[2];

        configureLimit(pipelines, count);

        log.info("Writing {} data points.", count);
        final Result result = run(context, configuredName, pipelines);

        if(result.written() < count && !result.exhausted().isEmpty()) {
            final String withCount = "'write \"" + filename + "\" with " + count + " samples'";
            throw new IllegalStateException(tooFewRows(withCount, result, "'with all samples'"));
        }

        return Optional.empty();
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
     * Sets the number of rows in the configuration of the limit pipeline. It is found by its
     *   position, since a pipeline of the module may have the same name.
     */
    protected static void configureLimit(final List<PipelineDefinition> pipelines, final int count) {
        final int position = pipelines.size() - 2;
        final PipelineDefinition limit = position < 0 ? null : pipelines.get(position);
        if(limit == null || !GeneratorDSLConverter.LIMIT_PIPELINE.equals(limit.getName())) {
            throw new IllegalStateException("The last but one pipeline passed to generate has to be the limit "
                                            + "pipeline.");
        }

        final ConcreteStep step = (ConcreteStep) limit.getSteps()
                                                      .getFirst();
        final EObject configuration = step.getConfiguration();
        final EStructuralFeature feature = configuration.eClass()
                                                        .getEStructuralFeature("count");
        configuration.eSet(feature, count);
    }

    /**
     * Sets the file name with its variables in the configuration of the writer pipeline.
     */
    private static void configureWriter(final List<PipelineDefinition> pipelines, final String configuredName) {
        final PipelineDefinition writer = pipelines.isEmpty() ? null : pipelines.get(pipelines.size() - 1);
        if(writer == null || !GeneratorDSLConverter.WRITER_PIPELINE.equals(writer.getName())) {
            throw new IllegalStateException("The last pipeline passed to generate has to be the writer pipeline.");
        }

        final EObject configuration = ((ConcreteStep) writer.getSteps().get(0)).getConfiguration();
        configuration.eSet(configuration.eClass().getEStructuralFeature("filename"), configuredName);
    }

    /**
     * @param statement The statement for the message, e.g. {@code 'write "data.csv"'}.
     * @param value The value of the number of rows.
     * @return The number of rows to write.
     * @throws IllegalArgumentException if the value is no whole number, negative or too large.
     */
    static int countOf(final String statement, final Object value) {
        final String message = "The number of samples of " + statement + " has to be a whole number "
                               + "from 0 to " + Integer.MAX_VALUE + ", but it is '" + value + "'.";

        final int count;
        try {
            count = NumericConversions.toInteger(value);
        } catch(final IllegalArgumentException e) {
            throw new IllegalArgumentException(message, e);
        }

        if(count < 0) {
            throw new IllegalArgumentException(message);
        }

        return count;
    }

    private static void createFolderOf(final String filename) {
        log.info("Writing results to {}.", filename);
        new File(filename)
                .getAbsoluteFile()
                .getParentFile()
                .mkdirs();
    }

    /**
     * Runs the pipelines, whose last one writes the rows, e.g. the writer pipeline, and closes them, also when the
     *   run fails.
     *
     * @param context The interpreter state.
     * @param pipelines The pipelines, configured.
     * @return The number of rows that left the pipelines and the finite components without more rows.
     */
    protected static Result execute(final InterpreterState context, final List<PipelineDefinition> pipelines) {
        final Space space = context.getSpace();

        log.info("There are {} pipelines.", pipelines.size());

        final PipelineInstantiator converter = new PipelineInstantiator(space, context);
        final PipelineComposite pipeline = converter.definitionsToComposite(pipelines);
        final Result result = PipelineRuns.runAndClose(pipeline, () -> {
            pipeline.setContext(context);
            PipelineValues.of(context).beginExecution();

            final PipelineExecutor executor = new StreamExecutor();
            executor.setSpace(space);
            final long written = executor.execute(pipeline);
            final List<String> exhausted = exhaustedComponents(pipeline);

            return new Result(written, exhausted);
        });

        log.info("Wrote {} data points.", result.written());

        return result;
    }

    /**
     * @return The descriptions of the finite components of the pipeline that have no more rows.
     */
    private static List<String> exhaustedComponents(final PipelineComposite pipeline) {
        final List<String> result = new ArrayList<>();
        collectExhausted(pipeline, result);
        return result;
    }

    /**
     * Checks the data of the files before the writing step does, since a user knows only
     *   {@code write}, which writes the whole space.
     *
     * @param statement The statement for the message, e.g. {@code 'write "data.csv"'}.
     */
    protected static void requireNoModels(final String statement, final Space space) {
        final List<String> models = StructuredData.namesIn(space);
        if(models.isEmpty()) {
            return;
        }

        final String action = statement + " writes all data of the module, but cannot write";
        final String message = StructuredData.messageFor(action, models,
                                                         "Use 'execute' with a step 'writer' that reads only the other "
                                                         + "data.");
        throw new IllegalArgumentException(message);
    }

    /**
     * Runs the pipelines and writes the rows to the file.
     *
     * @param context The interpreter state.
     * @param configuredName The file name, possibly with variables. The step {@code writer} of the
     *   writer pipeline replaces them, so they are replaced only once.
     * @param pipelines The pipelines, the writer pipeline last.
     * @return The number of rows written and the finite components without more rows.
     * @throws IllegalArgumentException if the space has structured data, before the file is created.
     */
    protected Result run(final InterpreterState context, final String configuredName,
                         final List<PipelineDefinition> pipelines) {
        configureWriter(pipelines, configuredName);
        final String filename = FileNameVariables.resolve(configuredName, context);
        requireNoModels("'write \"" + filename + "\"'", context.getSpace());
        createFolderOf(filename);

        return execute(context, pipelines);
    }

    /**
     * @param statement The statement with its number of samples, e.g. {@code 'write "data.csv" with 20 samples'}.
     * @param allSamples The form of the statement that writes every row, e.g. {@code 'with all samples'}.
     * @return The message for a write that ended before it had written its rows.
     */
    static String tooFewRows(final String statement, final Result result, final String allSamples) {
        return statement + " wrote only " + result.written() + (result.written() == 1 ? " row" : " rows") + ": "
               + String.join(" and ", result.exhausted()) + " has no more rows. The samples are counted after the "
               + "filters, " + allSamples + " writes every row.";
    }

    /**
     * The result of running the pipelines.
     *
     * @param written The number of rows written.
     * @param exhausted The descriptions of the finite components that had no more rows at the
     *   end, e.g. {@code the file 'data.csv' (12 rows)}.
     */
    protected record Result(long written, List<String> exhausted) {
    }
}
