package de.evoal.core.api.languages;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.mockito.Mockito;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.board.CoreBlackboardEntries;
import de.evoal.core.api.utils.EvoAlShutDownException;

/**
 * The overrides of the command line and the applications that apply none ({@link Overrides}, #192).
 */
public class OverridesTest {
    private final Blackboard board = Mockito.mock(Blackboard.class);

    @Nested
    @DisplayName("given overrides on the command line")
    class Given {
        private final List<String> overrides = List.of("/data[1]/name := 'z'", "-x := 1");

        @Test
        void anApplicationWithoutAConfigurationFileStopsWithExitCode3() {
            // given
            Mockito.when(board.getOrNull(CoreBlackboardEntries.OVERRIDES)).thenReturn(overrides);

            // when
            final EvoAlShutDownException e = Assertions.assertThrows(EvoAlShutDownException.class,
                                                                     () -> Overrides.rejectIfGiven(board, "app"));

            // then
            Assertions.assertEquals(ModuleLoaderBase.INVALID_CONFIGURATION, e.getErrorCode());
        }

        @Test
        void theOverridesKeepTheirOrder() {
            // given
            Mockito.when(board.getOrNull(CoreBlackboardEntries.OVERRIDES)).thenReturn(overrides);

            // when
            final List<String> read = Overrides.of(board);

            // then
            Assertions.assertEquals(overrides, read);
        }
    }

    @Nested
    @DisplayName("given no overrides")
    class None {
        @Test
        void anApplicationWithoutAConfigurationFileRuns() {
            // when
            final Executable rejecting = () -> Overrides.rejectIfGiven(board, "app");

            // then
            Assertions.assertDoesNotThrow(rejecting);
        }

        @Test
        void anEmptyListOrNoBlackboardGivesNone() {
            // given
            Mockito.when(board.getOrNull(CoreBlackboardEntries.OVERRIDES)).thenReturn(List.of());

            // when
            final List<String> read = Overrides.of(board);
            final List<String> withoutBoard = Overrides.of(null);

            // then
            Assertions.assertEquals(List.of(), read);
            Assertions.assertEquals(List.of(), withoutBoard);
        }
    }
}
