package de.evoal.core.api.provenance;

import java.util.List;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.board.CoreBlackboardEntries;
import de.evoal.core.main.provenance.RecordedPaths;

/**
 * The overrides of the configuration file as the records of a run hold them: the run record ({@code environment.json})
 *   and the memory model of a search ({@code setup.overrides}).
 */
public final class RecordedOverrides {
    private RecordedOverrides() {
    }

    /**
     * @param board The blackboard of the run, {@code null} for none, e.g. in a test.
     * @return The overrides that the entry point of the application applied to its configuration file
     *   ({@value CoreBlackboardEntries#APPLIED_OVERRIDES}) in their order, with the absolute paths of their string
     *   literals rewritten as the run record writes paths, e.g. {@code /problem/'file' := "~/data.csv"}. The path of
     *   the path language stays as it is. Empty if the application applied none, also if the command line gave
     *   overrides that no load applied.
     * @throws IllegalStateException If the jar of core.main cannot be found for the rewriting of the paths.
     */
    public static List<String> of(final Blackboard board) {
        if(board == null) {
            return List.of();
        }

        final List<String> applied = board.getOrNull(CoreBlackboardEntries.APPLIED_OVERRIDES);
        if(applied == null || applied.isEmpty()) {
            return List.of();
        }

        final RecordedPaths paths = RecordedPaths.ofThisExecution();

        return applied.stream()
                      .map(paths::rewriteOverride)
                      .toList();
    }
}
