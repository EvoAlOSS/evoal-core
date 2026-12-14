package de.evoal.optimisation.api.execution;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import lombok.NonNull;

/**
 * Finds and deletes the folders that the runs of an evaluation have below a common folder
 *   ({@link EvaluationPosition#relativeFolder()}).
 */
public final class RunFolders {
    /**
     * The names of the folders of repetitions.
     */
    private static final Pattern REPETITION = Pattern.compile("repetition-[0-9]+");

    /**
     * The names of the folders of target points, which hold the folders of their repetitions.
     */
    private static final Pattern TARGET = Pattern.compile("target-[0-9]+");

    private RunFolders() {
    }

    /**
     * Deletes the folder and its content. Does nothing if there is no such folder.
     */
    public static void delete(final @NonNull Path folder) throws IOException {
        if(!Files.exists(folder)) {
            return;
        }

        try(Stream<Path> paths = Files.walk(folder)) {
            final Comparator<Path> reverseOrder = Comparator.reverseOrder();
            final Path[] deepestFirst = paths.sorted(reverseOrder)
                                             .toArray(Path[]::new);

            for(final Path path : deepestFirst) {
                Files.delete(path);
            }
        }
    }

    /**
     * @return The folders {@code repetition-<n>} and {@code target-<m>/repetition-<n>} below the
     *   folder, ordered by their names, empty if there is no such folder.
     */
    public static List<Path> in(final @NonNull Path folder) throws IOException {
        final List<Path> runFolders = new ArrayList<>(repetitionsIn(folder));
        for(final Path target : targetsIn(folder)) {
            final List<Path> runsOfTarget = repetitionsIn(target);
            runFolders.addAll(runsOfTarget);
        }

        return runFolders;
    }

    private static boolean isNamed(final Path folder, final Pattern name) {
        final String folderName = folder.getFileName()
                                        .toString();

        return name.matcher(folderName)
                   .matches();
    }

    /**
     * @return The folders {@code repetition-<n>} directly in the folder, ordered by their names.
     */
    public static List<Path> repetitionsIn(final @NonNull Path folder) throws IOException {
        return subfolders(folder, REPETITION);
    }

    private static List<Path> subfolders(final Path folder, final Pattern name) throws IOException {
        if(!Files.isDirectory(folder)) {
            return List.of();
        }

        try(Stream<Path> children = Files.list(folder)) {
            return children.filter(Files::isDirectory)
                           .filter(child -> isNamed(child, name))
                           .sorted()
                           .toList();
        }
    }

    /**
     * @return The folders {@code target-<m>} directly in the folder, ordered by their names.
     */
    public static List<Path> targetsIn(final @NonNull Path folder) throws IOException {
        return subfolders(folder, TARGET);
    }
}
