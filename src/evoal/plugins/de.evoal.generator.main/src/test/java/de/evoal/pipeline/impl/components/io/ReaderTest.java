package de.evoal.pipeline.impl.components.io;

import java.nio.file.Path;
import java.util.List;

import org.eclipse.emf.ecore.EStructuralFeature;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.pipeline.EnumSpace;
import de.evoal.pipeline.GeneratorProgram;

/**
 * The step {@code reader}: the rows of its file, data without a value, and a file that does not exist.
 */
public class ReaderTest {
    @Nested
    @DisplayName("given a file with a row without values of the enum 'c' and the real 'x'")
    class GivenARowWithoutValues {
        private final EnumSpace data = new EnumSpace();

        private final EStructuralFeature c = data.feature("c");

        private final EStructuralFeature s = data.feature("s");

        private final EStructuralFeature x = data.feature("x");

        private final Reader reader = new Reader("data.csv", List.of(data.row(null, null, "large")));

        GivenARowWithoutValues() {
            final Space reads = data.space.subSpace(List.of());
            final Space writes = data.space.subSpace(List.of(c, s, x));
            reader.setFeatures(data.space, reads, writes);
        }

        @Test
        public void theSourceLeavesThemUnset() {
            // when
            final TypedEObject row = reader.toStream().findFirst().orElseThrow();

            // then
            Assertions.assertFalse(row.eIsSet(c));
            Assertions.assertFalse(row.eIsSet(x));
            Assertions.assertEquals(data.literal("s", "large"), row.eGet(s));
        }

        @Test
        public void aLaterStepUnsetsTheValuesOfEarlierSteps() {
            // given
            final TypedEObject row = data.row("blue", "red", "small");
            row.eSet(x, 1.0);

            // when
            reader.apply(row);

            // then
            Assertions.assertFalse(row.eIsSet(c));
            Assertions.assertFalse(row.eIsSet(x));
            Assertions.assertEquals(data.literal("s", "large"), row.eGet(s));
        }

        @Test
        public void dataThatIsNotWrittenKeepsItsValue() {
            // given
            final TypedEObject row = data.row("blue", "red", "small");

            // when
            reader.apply(row);

            // then
            final EStructuralFeature d = data.feature("d");
            Assertions.assertEquals(data.literal("d", "red"), row.eGet(d));
        }
    }

    @Nested
    @DisplayName("given a file that does not exist")
    class GivenAMissingFile {
        private static final String MODULE = """
                import "definitions" from 'de.evoal.pipeline.base';
                import "definitions" from 'de.evoal.pipeline.io';
                import "data" from 'de.evoal.pipeline.test.data';

                module test {
                    pipeline 'read' [
                        step { component 'reader' { filename := "FILE"; } writes [data 'x']; }
                    ]

                    begin
                        execute('read');
                    end
                }
                """;

        @TempDir
        private Path folder;

        @Test
        public void theRunStopsWithTheAbsolutePathOfTheFile() {
            // given
            final Path file = folder.resolve("missing.csv");
            final String text = MODULE.replace("FILE", file.toString());

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> GeneratorProgram.run(text));

            // then
            Assertions.assertEquals("The data file '" + file.toAbsolutePath() + "' does not exist.", e.getMessage());
        }
    }
}
