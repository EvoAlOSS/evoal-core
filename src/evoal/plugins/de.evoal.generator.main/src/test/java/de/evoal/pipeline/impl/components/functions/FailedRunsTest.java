package de.evoal.pipeline.impl.components.functions;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import de.evoal.pipeline.GeneratorProgram;
import de.evoal.pipeline.api.model.PipelineComposite;
import de.evoal.pipeline.impl.components.misc.Limit;
import lombok.SneakyThrows;

/**
 * A run of {@code execute} or {@code write} that fails closes the files of its writers, and so does a pipeline
 *   whose step cannot be initialised. The writer of the tests writes its rows when it is closed.
 */
public class FailedRunsTest {
    private static final String MODULE = """
            import "definitions" from 'de.evoal.pipeline.base';
            import "definitions" from 'de.evoal.pipeline.io';
            import "definitions" from 'de.evoal.pipeline.misc';
            import "data" from 'de.evoal.pipeline.test.data';

            module test {
                pipeline 'filtered' [
                    step { component 'reader' { filename := "FOLDER/in.csv"; } writes [data 'x']; }
                    step {
                        component 'condition-filter' {
                            'maximum-consecutive-rejections' := 1;
                            'condition' := data 'x' < 2.5;
                        }

                        reads [data 'x'];
                    }
                ]

                PIPELINES

                begin
                    STATEMENTS
                end
            }
            """;

    /**
     * The message of the filter that stops the run at the third row.
     */
    private static final String STOP = "'condition-filter' dropped 1 rows in a row";

    @TempDir
    private Path folder;

    private List<String> lines(final String file) throws IOException {
        return Files.readAllLines(folder.resolve(file));
    }

    private void run(final String pipelines, final String statements) {
        final String text = MODULE.replace("PIPELINES", pipelines)
                                  .replace("STATEMENTS", statements)
                                  .replace("FOLDER", folder.toString());
        GeneratorProgram.run(text);
    }

    @BeforeEach
    void writeInput() throws IOException {
        Files.writeString(folder.resolve("in.csv"), "1.0\n2.0\n3.0\n");
    }

    @Nested
    @DisplayName("given a pipeline whose filter stops the run at the third row")
    class GivenARunThatFails {
        private static final String COPY = """
                pipeline 'copy' [
                    pipeline 'filtered'
                    step { component 'writer' { filename := "FOLDER/OUTPUT"; } reads [data 'x']; }
                ]
                """;

        @Test
        public void aFailingCloseDoesNotHideTheFailureOfTheRun() {
            // given
            final String pipelines = COPY.replace("OUTPUT", "missing/out.csv");

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> run(pipelines, "execute('copy');"));

            // then
            Assertions.assertTrue(e.getMessage().contains(STOP), e.getMessage());
            Assertions.assertEquals(1, e.getSuppressed().length);
            Assertions.assertEquals("Failed to close '" + folder.resolve("missing/out.csv") + "'.",
                                    e.getSuppressed()[0].getMessage());
        }

        @Test
        public void executeClosesTheFileWithTheRowsBefore() throws IOException {
            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> run(COPY.replace("OUTPUT", "out.csv"),
                                                                              "execute('copy');"));

            // then
            Assertions.assertTrue(e.getMessage().contains(STOP), e.getMessage());
            Assertions.assertEquals(List.of("1.0", "2.0"), lines("out.csv"));
        }

        @Test
        public void writeClosesTheFileWithTheRowsBefore() throws IOException {
            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> run("", "write \"" + folder.resolve("out.csv")
                                                                                  + "\" with 5 samples from "
                                                                                  + "executing ['filtered'];"));

            // then
            Assertions.assertTrue(e.getMessage().contains(STOP), e.getMessage());
            Assertions.assertEquals(List.of("1.0", "2.0"), lines("out.csv"));
        }
    }

    @Nested
    @DisplayName("given a pipeline whose step after a writer cannot be initialised")
    class GivenAStepThatCannotBeInitialised {
        private static final String PIPELINE = """
                pipeline 'broken' [
                    step { component 'reader' { filename := "FOLDER/in.csv"; } writes [data 'x']; }
                    step { component 'writer' { filename := "FOLDER/first.csv"; } reads [data 'x']; }
                    step { component 'reader' { filename := "FOLDER/missing.csv"; } writes [data 'y']; }
                ]
                """;

        @Test
        public void theFileOfTheWriterIsClosed() throws IOException {
            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> run(PIPELINE, "execute('broken');"));

            // then
            Assertions.assertTrue(e.getMessage().contains("missing.csv"), e.getMessage());
            Assertions.assertEquals(List.of(), lines("first.csv"));
        }
    }

    @Nested
    @DisplayName("given a step that throws a checked exception through @SneakyThrows")
    class GivenACheckedException {
        private final List<String> closed = new ArrayList<>();

        @Test
        public void theRunFailsWithItAndThePipelineIsClosed() {
            // given
            final PipelineComposite pipeline = PipelineComposite.of(List.of(new Closing()));

            // when
            final IOException e = Assertions.assertThrows(IOException.class,
                                                          () -> PipelineRuns.runAndClose(pipeline, this::failingStep));

            // then
            Assertions.assertEquals("checked", e.getMessage());
            Assertions.assertEquals(List.of("closed"), closed);
        }

        @SneakyThrows
        private Object failingStep() {
            throw new IOException("checked");
        }

        /**
         * A component that notes its close.
         */
        private final class Closing extends Limit {
            private Closing() {
                super(1);
            }

            @Override
            public void close() {
                closed.add("closed");
            }
        }
    }
}
