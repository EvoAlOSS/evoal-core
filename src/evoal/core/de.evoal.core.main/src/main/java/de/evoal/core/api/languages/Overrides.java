package de.evoal.core.api.languages;

import java.util.List;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.board.CoreBlackboardEntries;
import de.evoal.core.api.utils.EvoAlShutDownException;

/**
 * The overrides of the command line ({@value CoreBlackboardEntries#OVERRIDES}), which change values of the
 *   configuration file of an application before {@code evoal-lang} checks it, e.g.
 *   {@code /algorithm/'size-of-population' := 40}. The entry point of an application reads them and passes them
 *   with its own configuration file to {@link ModuleLoaderBase#load(String, List)}. Every other file that a run
 *   loads gets none, e.g. the files that the configuration imports or a configuration of an experiment. An
 *   application without a configuration file rejects them at its start ({@link #rejectIfGiven}).
 */
@Slf4j
public final class Overrides {
    private Overrides() {
    }

    /**
     * @param board The blackboard with the command line arguments, {@code null} for none, e.g. in a test.
     * @return The overrides in the order of the command line, empty if none is given.
     */
    public static List<String> of(final Blackboard board) {
        if(board == null) {
            return List.of();
        }

        final List<String> overrides = board.getOrNull(CoreBlackboardEntries.OVERRIDES);

        return overrides == null ? List.of() : List.copyOf(overrides);
    }

    /**
     * Stops an application that applies no overrides, since it has no configuration file, if the command line gives
     *   overrides, so that none is left out without a word. Such an application calls it at its start.
     *
     * @param board The blackboard with the command line arguments, {@code null} for none, e.g. in a test.
     * @param application The name of the application ({@value CoreBlackboardEntries#MAIN}), for the message.
     * @throws EvoAlShutDownException With the exit code {@value ModuleLoaderBase#INVALID_CONFIGURATION} if overrides
     *   are given, after the error {@code <application> applies no overrides, but core:override is given.}
     */
    public static void rejectIfGiven(final Blackboard board, final @NonNull String application) {
        final List<String> overrides = of(board);
        if(overrides.isEmpty()) {
            return;
        }

        log.error("{} applies no overrides, but {} is given.", application, CoreBlackboardEntries.OVERRIDES);
        throw new EvoAlShutDownException(ModuleLoaderBase.INVALID_CONFIGURATION);
    }
}
