package de.evoal.surrogate.main;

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

import de.evoal.surrogate.main.cdi.MachineLearningModuleLoader;

/**
 * The overrides that the training of surrogates applies to its configuration file (#192).
 */
public class SurrogateMainTest {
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
        void theOverridesArePassedToTheLoaderOfTheMllFile() throws Exception {
            // given
            final Blackboard board = Mockito.mock(Blackboard.class);
            final List<String> overrides = List.of("/'maximal-depth' := 4");
            Mockito.when(board.getOrNull(CoreBlackboardEntries.OVERRIDES)).thenReturn(overrides);
            final MachineLearningModuleLoader loader = Mockito.mock(MachineLearningModuleLoader.class);
            Mockito.when(loader.load(overrides)).thenThrow(new EvoAlShutDownException(3));
            final SurrogateMain application = new SurrogateMain();
            inject(application, "board", board);
            inject(application, "mlLoader", loader);

            // when
            final EvoAlShutDownException e = Assertions.assertThrows(EvoAlShutDownException.class, application::run);

            // then
            Assertions.assertEquals(3, e.getErrorCode());
            Mockito.verify(loader).load(overrides);
        }
    }
}
