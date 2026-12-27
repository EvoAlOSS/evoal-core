package de.evoal.pipeline.impl;

import java.lang.reflect.Field;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.board.CoreBlackboardEntries;
import de.evoal.core.api.utils.EvoAlShutDownException;

import de.evoal.pipeline.api.cdi.GeneratorModuleLoader;

/**
 * The overrides that the pipeline runner applies to its configuration file (#192).
 */
public class PipelineRunnerTest {
    private static void inject(final Object target, final String field, final Object value)
            throws ReflectiveOperationException {
        final Field declared = target.getClass().getDeclaredField(field);
        declared.setAccessible(true);
        declared.set(target, value);
    }

    @Nested
    @DisplayName("given overrides on the command line")
    class Overrides {
        @Test
        void theOverridesArePassedWithTheConfigurationFileToTheLoader() throws Exception {
            // given
            final Blackboard board = Mockito.mock(Blackboard.class);
            final List<String> overrides = List.of("/body/statements[1]/count := 20");
            Mockito.when(board.getOrNull(CoreBlackboardEntries.OVERRIDES)).thenReturn(overrides);
            final GeneratorModuleLoader loader = Mockito.mock(GeneratorModuleLoader.class);
            Mockito.when(loader.load("generator.generator", overrides)).thenThrow(new EvoAlShutDownException(3));
            final PipelineRunner runner = new PipelineRunner();
            inject(runner, "board", board);
            inject(runner, "configurationFilename", "generator.generator");
            inject(runner, "loader", loader);

            // when
            final EvoAlShutDownException e = Assertions.assertThrows(EvoAlShutDownException.class, runner::run);

            // then
            Assertions.assertEquals(3, e.getErrorCode());
            Mockito.verify(loader).load("generator.generator", overrides);
        }
    }
}
