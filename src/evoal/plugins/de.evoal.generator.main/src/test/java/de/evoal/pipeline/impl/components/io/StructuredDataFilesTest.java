package de.evoal.pipeline.impl.components.io;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import de.evoal.pipeline.GeneratorProgram;

/**
 * Data files cannot hold structured data: a step {@code writer} that reads only the other data of a
 *   module with models writes its file. {@code evoal-lang} rejects {@code write} and the steps
 *   {@code writer} and {@code reader} with structured data before the run.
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

    private void run(final String pipelines, final String statements) {
        final String text = MODULE.formatted(pipelines, statements)
                                  .replace("FOLDER", folder.toString());
        GeneratorProgram.run(text);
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
