package de.evoal.pipeline.impl.components.functions;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.models.v202704.pipeline.PipelineDefinition;

import de.evoal.pipeline.impl.internal.GeneratorConversions;

/**
 * The checks of {@code generate} and {@code 'generate-all'}: the message of a write that ends
 *   before n rows, and the finite step that {@code with all samples} needs.
 */
public class GenerateFunctionTest {
    private static final String ALL_SAMPLES = "'write \"all.csv\" with all samples'";

    @Nested
    @DisplayName("given a write that ended before its rows")
    class WriteWithTooFewRows {
        @Test
        public void theMessageNamesTheFileTheExhaustedComponentAndBothCounts() {
            // given
            final List<String> exhausted = List.of("the file 'data.csv' (12 rows)");
            final GenerateFunction.Result result = new GenerateFunction.Result(9, exhausted);

            // when
            final String message = GenerateFunction.tooFewRows("'write \"out.csv\" with 20 samples'", result,
                                                               "'with all samples'");

            // then
            Assertions.assertEquals("'write \"out.csv\" with 20 samples' wrote only 9 rows: the file 'data.csv' "
                                    + "(12 rows) has no more rows. The samples are counted after the filters, "
                                    + "'with all samples' writes every row.", message);
        }
    }

    @Nested
    @DisplayName("given a write with all samples")
    class WriteWithAllSamples {
        @Test
        public void aPipelineWithAReaderIsAccepted() {
            // given
            final List<PipelineDefinition> pipelines = GeneratorConversions.pipelinesOfWrite("write-all.generator");

            // when, then
            Assertions.assertDoesNotThrow(() -> GenerateAllFunction.requireFiniteStep(ALL_SAMPLES, pipelines));
        }

        @Test
        public void pipelinesWithoutAFiniteStepAreRejected() {
            // given
            final List<PipelineDefinition> pipelines =
                    GeneratorConversions.pipelinesOfWrite("write-all-without-finite.generator");

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> GenerateAllFunction.requireFiniteStep(ALL_SAMPLES, pipelines));

            // then
            Assertions.assertEquals("'write \"all.csv\" with all samples' needs a pipeline with a finite component (a "
                                    + "type with @Finite, e.g. 'reader'), but ['main'] has none.", e.getMessage());
        }
    }
}
