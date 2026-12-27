package de.evoal.core.api.provenance;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.board.CoreBlackboardEntries;

/**
 * The applied overrides as the records of a run hold them ({@link RecordedOverrides}, #192).
 */
public class RecordedOverridesTest {
    private final Blackboard board = Mockito.mock(Blackboard.class);

    @Nested
    @DisplayName("given applied overrides")
    class Applied {
        @Test
        void anAbsolutePathOfTheExecutionFolderInAStringLiteralBecomesRelative() {
            // given
            final Path executionFolder = Path.of("").toAbsolutePath();
            final Path data = executionFolder.resolve("data.csv");
            final List<String> applied = List.of("/problem/'file' := \"" + data + "\"", "//'size' := 4");
            Mockito.when(board.getOrNull(CoreBlackboardEntries.APPLIED_OVERRIDES)).thenReturn(applied);

            // when
            final List<String> recorded = RecordedOverrides.of(board);

            // then
            Assertions.assertEquals(List.of("/problem/'file' := \"data.csv\"", "//'size' := 4"), recorded);
        }
    }

    @Nested
    @DisplayName("given no applied overrides")
    class NotApplied {
        @Test
        void overridesOfTheCommandLineThatNoLoadAppliedAreNotRecorded() {
            // given
            final List<String> given = List.of("//'size' := 4");
            Mockito.when(board.getOrNull(CoreBlackboardEntries.OVERRIDES)).thenReturn(given);

            // when
            final List<String> recorded = RecordedOverrides.of(board);
            final List<String> withoutBoard = RecordedOverrides.of(null);

            // then
            Assertions.assertEquals(List.of(), recorded);
            Assertions.assertEquals(List.of(), withoutBoard);
        }
    }
}
