package de.evoal.surrogate.main.cdi;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import de.evoal.core.api.board.Blackboard;
import de.evoal.languages.v202704.mll.MachineLearningModule;

import de.evoal.surrogate.api.SurrogateBlackboardEntries;

/**
 * The MLL file and the overrides that the loader of MLL modules loads (#192).
 */
public class MachineLearningModuleLoaderTest {
    /**
     * Records the file and the overrides of each load instead of calling {@code evoal-lang}.
     */
    private static final class RecordingLoader extends MachineLearningModuleLoader {
        private final List<String> files = new ArrayList<>();

        private final List<List<String>> overrides = new ArrayList<>();

        private RecordingLoader(final Blackboard board) {
            this.board = board;
        }

        @Override
        public MachineLearningModule load(final String filename, final List<String> given) {
            files.add(filename);
            overrides.add(given);

            return null;
        }
    }

    @Nested
    @DisplayName("given the MLL file of the run")
    class ConfigurationFile {
        private final Blackboard board = Mockito.mock(Blackboard.class);

        private final RecordingLoader loader = new RecordingLoader(board);

        @Test
        void theOverridesAreAppliedToTheFileOfTheRun() {
            // given
            Mockito.when(board.get(SurrogateBlackboardEntries.SURROGATE_CONFIGURATION_FILE)).thenReturn("model.mll");
            final List<String> overrides = List.of("/'maximal-depth' := 4");

            // when
            loader.load(overrides);

            // then
            Assertions.assertEquals(List.of("model.mll"), loader.files);
            Assertions.assertEquals(List.of(overrides), loader.overrides);
        }

        @Test
        void aLoadWithoutOverridesAppliesNone() {
            // given
            Mockito.when(board.get(SurrogateBlackboardEntries.SURROGATE_CONFIGURATION_FILE)).thenReturn("model.mll");

            // when
            loader.load();

            // then
            Assertions.assertEquals(List.of("model.mll"), loader.files);
            Assertions.assertEquals(List.of(List.of()), loader.overrides);
        }
    }
}
