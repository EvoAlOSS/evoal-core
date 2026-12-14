package de.evoal.pipeline.impl.components.io;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.pipeline.GeneratorProgram;

/**
 * Data files cannot hold structured data, so {@code write} and the steps {@code writer} and
 *   {@code reader} reject it before a file is opened or created.
 */
public class StructuredDataFilesTest {
    private static final String MODULE = """
            import "definitions" from 'de.evoal.pipeline.base';
            import "definitions" from 'de.evoal.pipeline.io';
            import "data" from 'de.evoal.pipeline.test.tree-data';

            module test {
                %s

                begin
                    %s
                end
            }
            """;

    @TempDir
    private Path folder;

    private void assertNoFiles() throws IOException {
        try(final Stream<Path> files = Files.list(folder)) {
            final List<Path> created = files.toList();
            Assertions.assertEquals(List.of(), created);
        }
    }

    private String failureOf(final String pipelines, final String statements) {
        final RuntimeException e = Assertions.assertThrows(RuntimeException.class, () -> run(pipelines, statements));

        return e.getMessage();
    }

    private void run(final String pipelines, final String statements) {
        final String text = MODULE.formatted(pipelines, statements)
                                  .replace("FOLDER", folder.toString());
        GeneratorProgram.run(text);
    }

    @Nested
    @DisplayName("given a step that names a model")
    class GivenAStep {
        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"out.csv", "out.json"})
        public void theWriterCreatesNoFile(final String file) throws IOException {
            // given
            final String statement = """
                    execute([
                        step { component 'empty' {} writes [data 'f', data 'error']; },
                        step { component 'writer' { filename := "FOLDER/%s"; } reads [data 'error', data 'f']; }
                    ]);
                    """.formatted(file);

            // when
            final String failure = failureOf("", statement);

            // then
            Assertions.assertEquals("'writer' cannot write the structured data [f], since a data file cannot hold "
                                    + "models. Remove it from the 'reads' of the step.", failure);
            assertNoFiles();
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"in.csv", "in.json"})
        public void theReaderOpensNoFile(final String file) {
            // given
            final String statement = """
                    execute([step { component 'reader' { filename := "FOLDER/%s"; } writes [data 'f']; }]);
                    """.formatted(file);

            // when
            final String failure = failureOf("", statement);

            // then: the missing file is no reason
            Assertions.assertEquals("'reader' cannot read the structured data [f], since a data file cannot hold "
                                    + "models. Remove it from the 'writes' of the step. The step "
                                    + "'memory-model-reader' reads the models of a finished run.", failure);
        }
    }

    @Nested
    @DisplayName("given a 'write' in a module in which a step names a model")
    class GivenAWrite {
        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"1", "all"})
        public void neitherTheFileNorItsFolderIsCreated(final String count) throws IOException {
            // given
            final String pipelines = """
                    pipeline 'numbers' [
                        step { component 'reader' { filename := "FOLDER/in.csv"; } writes [data 'error']; }
                    ]
                    pipeline 'models' [
                        step { component 'empty' {} writes [data 'f']; }
                    ]
                    """;
            final String statement = "write \"FOLDER/new/out.csv\" with " + count + " samples from executing "
                                     + "['numbers'];";

            // when
            final String failure = failureOf(pipelines, statement);

            // then
            Assertions.assertEquals("'write \"" + folder + "/new/out.csv\"' writes all data of the module, but cannot "
                                    + "write the structured data [f], since a data file cannot hold models. Use "
                                    + "'execute' with a step 'writer' that reads only the other data.", failure);
            assertNoFiles();
        }
    }

    @Nested
    @DisplayName("given a step 'writer' that reads only the other data")
    class GivenTheOtherData {
        @Test
        public void theFileIsWritten() throws IOException {
            // given
            Files.writeString(folder.resolve("in.csv"), "2.5\n");
            final String pipelines = "pipeline 'models' [ step { component 'empty' {} writes [data 'f']; } ]";
            final String statement = """
                    execute([
                        step { component 'reader' { filename := "FOLDER/in.csv"; } writes [data 'error']; },
                        step { component 'writer' { filename := "FOLDER/out.csv"; } reads [data 'error']; }
                    ]);
                    """;

            // when
            run(pipelines, statement);

            // then
            final List<String> lines = Files.readAllLines(folder.resolve("out.csv"));
            Assertions.assertEquals(List.of("2.5"), lines);
        }
    }
}
