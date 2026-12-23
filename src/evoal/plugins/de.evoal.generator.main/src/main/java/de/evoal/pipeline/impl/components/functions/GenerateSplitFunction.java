package de.evoal.pipeline.impl.components.functions;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.languages.interpreter.numeric.NumericConversions;
import de.evoal.models.v202704.pipeline.ConcreteStep;
import de.evoal.models.v202704.pipeline.PipelineDefinition;

import de.evoal.pipeline.api.values.FileNameVariables;
import de.evoal.pipeline.impl.internal.GeneratorDSLConverter;

/**
 * Runs {@code write n samples from executing [...] split with <scheme> into "a.csv" with 0.8, "b.csv" with 0.2;}
 *   (DL function {@code 'generate-split'}): divides n rows, counted after the filters, among the files. The last
 *   pipeline is the split writer pipeline of the transformation ({@link GeneratorDSLConverter#SPLIT_WRITER_PIPELINE}),
 *   which has the files and the scheme. The function writes the shares into its configuration, as it writes the
 *   number of rows into the limit pipeline before it, and the split writer checks them when it is created.
 */
@Slf4j
@ApplicationScoped
@Named("de.evoal.pipeline.base.generate-split")
public class GenerateSplitFunction extends GenerateFunction {
    /**
     * @throws IllegalArgumentException if a file name uses an unknown variable, the number of rows is no whole
     *   number, negative or too large, a share is no number, or the pipelines use structured data, before a file
     *   is created. The step {@code 'split-writer'} stops the run for shares outside (0, 1] or with a sum other
     *   than 1.
     * @throws IllegalStateException if fewer rows than requested were written because a finite component had no
     *   more rows.
     */
    @Override
    public Optional<Object> call(final InterpreterState context, final Object[] arguments) {
        final List<String> files = filesOf(context, arguments[0]);
        final String statement = statementOf("...", files);
        final int count = countOf(statement, arguments[2]);
        final List<Double> shares = sharesOf(files, arguments[1]);
        final List<PipelineDefinition> pipelines = (List<PipelineDefinition>) arguments[3];

        configureLimit(pipelines, count);
        configureShares(pipelines, shares);

        log.info("Dividing {} data points among {} files.", count, files.size());
        final Result result = runSplit(context, statement, pipelines);

        if(result.written() < count && !result.exhausted().isEmpty()) {
            final String withCount = statementOf(count + " samples ...", files);
            throw new IllegalStateException(tooFewRows(withCount, result, "'write all samples'"));
        }

        return Optional.empty();
    }

    /**
     * Sets the shares in the targets of the split writer pipeline, the last pipeline.
     */
    protected static void configureShares(final List<PipelineDefinition> pipelines, final List<Double> shares) {
        final PipelineDefinition writer = pipelines.isEmpty() ? null : pipelines.getLast();
        if(writer == null || !GeneratorDSLConverter.SPLIT_WRITER_PIPELINE.equals(writer.getName())) {
            throw new IllegalStateException("The last pipeline passed to 'generate-split' has to be the split writer "
                                            + "pipeline.");
        }

        final ConcreteStep step = (ConcreteStep) writer.getSteps()
                                                       .getFirst();
        final EObject configuration = step.getConfiguration();
        final EStructuralFeature targetsFeature = configuration.eClass()
                                                               .getEStructuralFeature("targets");
        final List<?> targets = (List<?>) configuration.eGet(targetsFeature);
        for(int index = 0; index < targets.size(); ++index) {
            final EObject target = (EObject) targets.get(index);
            final EStructuralFeature share = target.eClass()
                                                   .getEStructuralFeature("share");
            final Double value = shares.get(index);
            target.eSet(share, value);
        }
    }

    /**
     * @return The names of the files with the values of their variables.
     * @throws IllegalArgumentException if a file name uses an unknown variable.
     */
    protected static List<String> filesOf(final InterpreterState context, final Object value) {
        final List<?> configured = (List<?>) value;

        return configured.stream()
                         .map(String.class::cast)
                         .map(name -> FileNameVariables.resolve(name, context))
                         .toList();
    }

    /**
     * Runs the pipelines, the split writer pipeline last.
     *
     * @param statement The statement for messages, e.g. {@code 'write ... into "a.csv", "b.csv"'}.
     * @throws IllegalArgumentException if the space has structured data, before a file is created.
     */
    protected Result runSplit(final InterpreterState context, final String statement,
                              final List<PipelineDefinition> pipelines) {
        requireNoModels(statement, context.getSpace());

        return execute(context, pipelines);
    }

    /**
     * @param files The names of the files, for messages.
     * @param value The value of the shares, a list with a share for every file.
     * @return The shares as numbers. The step {@code 'split-writer'} checks their range and their sum.
     * @throws IllegalArgumentException if a share is no number.
     */
    static List<Double> sharesOf(final List<String> files, final Object value) {
        final List<?> values = (List<?>) value;
        final List<Double> result = new ArrayList<>();
        for(int index = 0; index < values.size(); ++index) {
            final Object share = values.get(index);
            final String file = files.get(index);
            try {
                final double number = NumericConversions.toDouble(share);
                result.add(number);
            } catch(final IllegalArgumentException e) {
                throw new IllegalArgumentException("The share of the file '" + file + "' has to be a number in (0, "
                                                   + "1], but it is '" + share + "'.", e);
            }
        }

        return result;
    }

    /**
     * @param samples What the statement writes, e.g. {@code ...} or {@code all samples ...}.
     * @return The statement for messages, e.g. {@code 'write ... into "a.csv", "b.csv"'}.
     */
    static String statementOf(final String samples, final List<String> files) {
        final List<String> quoted = files.stream()
                                         .map(file -> "\"" + file + "\"")
                                         .toList();
        final String targets = String.join(", ", quoted);

        return "'write " + samples + " into " + targets + "'";
    }
}
