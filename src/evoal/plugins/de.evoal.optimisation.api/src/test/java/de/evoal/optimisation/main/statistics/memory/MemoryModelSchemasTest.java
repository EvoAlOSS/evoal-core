package de.evoal.optimisation.main.statistics.memory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The JSON schemas of the memory model files ({@link MemoryModelSchemas}): what they accept and
 *   what they report as a violation.
 */
public class MemoryModelSchemasTest {
    @TempDir
    private Path folder;

    @Nested
    @DisplayName("given an iteration file that violates the schema")
    class InvalidFile {
        @Test
        public void theViolationsAreReported() throws Exception {
            // given
            final Path file = folder.resolve("iteration-0.json");
            Files.writeString(file, "{\"formatVersion\":\"2027.4.0\",\"number\":-1}");

            // when
            final List<String> violations = MemoryModelSchemas.violationsOf(file);

            // then
            final boolean valid = violations.isEmpty();
            Assertions.assertFalse(valid);
        }
    }

    @Nested
    @DisplayName("given an individual with a non-finite fitness")
    class NonFiniteFitness {
        @Test
        public void aMissingFitnessIsInvalid() throws Exception {
            // given
            final Path file = folder.resolve("iteration-0.json");
            Files.writeString(file, """
                    {"formatVersion":"2027.4.0","number":0,
                     "individuals":[{"id":0,"input":{},"output":{},"relationships":[]}],
                     "steps":[],"ranks":[],"metrics":{}}
                    """);

            // when
            final List<String> violations = MemoryModelSchemas.violationsOf(file);

            // then
            final boolean valid = violations.isEmpty();
            Assertions.assertFalse(valid);
        }

        /**
         * Writes iteration 0 with one individual of the given fitness.
         */
        private Path iterationWithFitness(final String fitness) throws Exception {
            final Path file = folder.resolve("iteration-0.json");
            final String content = """
                    {"formatVersion":"2027.4.0","number":0,
                     "individuals":[{"id":0,"input":{"x":1.0},"output":{"y":"Infinity"},
                                     "fitness":%s,"relationships":[]}],
                     "steps":[],"ranks":[{"number":0,"members":[0]}],"metrics":{}}
                    """.formatted(fitness);
            Files.writeString(file, content);

            return file;
        }

        @Test
        public void otherStringsAreInvalid() throws Exception {
            // given
            final Path file = iterationWithFitness("[\"many\"]");

            // when
            final List<String> violations = MemoryModelSchemas.violationsOf(file);

            // then
            final boolean valid = violations.isEmpty();
            Assertions.assertFalse(valid);
        }

        @Test
        public void theStringsAreValid() throws Exception {
            // given
            final Path file = iterationWithFitness("[\"Infinity\",\"NaN\",-1.5]");

            // when
            final List<String> violations = MemoryModelSchemas.violationsOf(file);

            // then
            final List<String> none = List.of();
            Assertions.assertEquals(none, violations);
        }
    }

    @Nested
    @DisplayName("given metrics with non-finite values")
    class NonFiniteMetrics {
        @Test
        public void otherStringsAreInvalid() throws Exception {
            // given
            final Path file = folder.resolve("execution-finished.json");
            Files.writeString(file, """
                    {"formatVersion":"2027.4.0","numberOfIterations":1,"best":[0],"metrics":{"a":"many"}}
                    """);

            // when
            final List<String> violations = MemoryModelSchemas.violationsOf(file);

            // then
            final boolean valid = violations.isEmpty();
            Assertions.assertFalse(valid);
        }

        @Test
        public void theStringsAreValid() throws Exception {
            // given
            final Path file = folder.resolve("execution-finished.json");
            Files.writeString(file, """
                    {"formatVersion":"2027.4.0","numberOfIterations":1,"best":[0],
                     "metrics":{"a":"NaN","b":"Infinity","c":"-Infinity","d":1.5}}
                    """);

            // when
            final List<String> violations = MemoryModelSchemas.violationsOf(file);

            // then
            final List<String> none = List.of();
            Assertions.assertEquals(none, violations);
        }
    }
}
