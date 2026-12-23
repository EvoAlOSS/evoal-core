package de.evoal.pipeline.impl.components.functions;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.pipeline.impl.internal.WriteConversionTest;

/**
 * The checks of {@code generate} and {@code 'generate-all'}: the message of a write that ends
 *   before n rows, and the finite step that {@code with all samples} needs.
 */
public class GenerateFunctionTest {
    private static final String ALL_SAMPLES = "'write \"all.csv\" with all samples'";

    @Test
    public void tooFewRowsNameTheFileTheExhaustedComponentAndBothCounts() {
        final GenerateFunction.Result result = new GenerateFunction.Result(9, List.of("the file 'data.csv' (12 rows)"));

        final String message = GenerateFunction.tooFewRows("'write \"out.csv\" with 20 samples'", result,
                                                           "'with all samples'");

        Assertions.assertEquals("'write \"out.csv\" with 20 samples' wrote only 9 rows: the file 'data.csv' (12 rows)"
                                + " has no more rows. The samples are counted after the filters, 'with all samples'"
                                + " writes every row.", message);
    }

    @Test
    public void allSamplesWithAReaderIsAccepted() {
        final List<PipelineDefinition> pipelines = WriteConversionTest.pipelinesOfWrite("write-all.generator");

        Assertions.assertDoesNotThrow(() -> GenerateAllFunction.requireFiniteStep(ALL_SAMPLES, pipelines));
    }

    @Test
    public void allSamplesWithoutAFiniteStepIsRejected() {
        final List<PipelineDefinition> pipelines = WriteConversionTest.pipelinesOfWrite("write-all-without-finite.generator");

        final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                () -> GenerateAllFunction.requireFiniteStep(ALL_SAMPLES, pipelines));

        Assertions.assertEquals("'write \"all.csv\" with all samples' needs a pipeline with a finite component (a type with"
                                + " @Finite, e.g. 'reader'), but ['main'] has none.", e.getMessage());
    }
}
