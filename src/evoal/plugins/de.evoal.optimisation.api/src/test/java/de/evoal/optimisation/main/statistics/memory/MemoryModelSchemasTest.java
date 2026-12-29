package de.evoal.optimisation.main.statistics.memory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import de.evoal.optimisation.api.statistics.memory.MemoryModelFormat;

/**
 * The JSON schemas of the memory model files ({@link MemoryModelSchemas}): what they accept and
 *   what they report as a violation.
 */
public class MemoryModelSchemasTest {
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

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
    @DisplayName("given an execution information with the plan of the run")
    class ExecutionInformation {
        @Test
        public void aFileWithoutMetricsIsInvalid() throws Exception {
            // given
            final Path file = informationWith("");

            // when
            final List<String> violations = MemoryModelSchemas.violationsOf(file);

            // then
            final boolean valid = violations.isEmpty();
            Assertions.assertFalse(valid);
        }

        @Test
        public void anIterationBudgetOfZeroIsValid() throws Exception {
            // given
            final Path file = informationWith(",\"metrics\":{\"iterations.budget\":0}");

            // when
            final List<String> violations = MemoryModelSchemas.violationsOf(file);

            // then
            final List<String> none = List.of();
            Assertions.assertEquals(none, violations);
        }

        @Test
        public void emptyMetricsAreValid() throws Exception {
            // given
            final Path file = informationWith(",\"metrics\":{}");

            // when
            final List<String> violations = MemoryModelSchemas.violationsOf(file);

            // then
            final List<String> none = List.of();
            Assertions.assertEquals(none, violations);
        }

        /**
         * Writes a minimal execution information with the definition of {@code iterations.budget} and the
         *   given text after {@code metricDefinitions}.
         */
        private Path informationWith(final String afterDefinitions) throws Exception {
            final Path file = folder.resolve("execution-information.json");
            final String content = """
                    {"formatVersion":"2027.4.0",
                     "problem":{"name":"sphere","goals":[{"feature":"y","direction":"minimise"}],
                                "function":{"type":"de.evoal.test.function","attributes":{}}},
                     "algorithm":{"type":"de.evoal.test.algorithm","attributes":{}},
                     "documentation":[],"citations":[],
                     "searchSpace":[{"name":"x","type":"real"}],"optimisationSpace":[{"name":"y","type":"real"}],
                     "fitness":{"components":[{"name":"y:0","goal":"y"}],"steps":[]},
                     "metricDefinitions":[{"name":"iterations.budget","kind":"measure","valueType":"integer",
                                           "scope":"execution","description":"The last iteration."}]%s,
                     "setup":{"evoalVersion":"2027.4.0","seed":"42","run":0}}
                    """.formatted(afterDefinitions);
            Files.writeString(file, content);

            return file;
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

    @Nested
    @DisplayName("given the schema of the shared definitions")
    class SharedDefinitions {
        @Test
        public void theSchemaVersionIsTheFormatVersion() throws Exception {
            // given
            final JsonNode schema = schemaNamed("common.schema.json");

            // when
            final String schemaVersion = schema.at("/$defs/formatVersion/const")
                                               .asString();

            // then
            Assertions.assertEquals(MemoryModelFormat.VERSION, schemaVersion);
        }

        /**
         * @return The schema of the file in {@code de/evoal/optimisation/schemas/memory-model} on the class path.
         */
        private JsonNode schemaNamed(final String fileName) throws IOException {
            final String resource = "/de/evoal/optimisation/schemas/memory-model/" + fileName;
            try(InputStream input = MemoryModelSchemasTest.class.getResourceAsStream(resource)) {
                return MAPPER.readTree(input);
            }
        }
    }
}
