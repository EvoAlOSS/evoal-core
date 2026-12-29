package de.evoal.optimisation.api.statistics.memory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.utils.EvoalIOException;

import de.evoal.optimisation.api.builder.ModelTypeSource;
import de.evoal.optimisation.api.execution.RunFolders;

/**
 * Reads the candidates of finished runs from the files of the writer {@code 'memory-model'}.
 *   {@link #open(Path)} takes the folder of one run or the folder with all runs of an evaluation
 *   ({@code repetition-<n>} or {@code target-<m>/repetition-<n>}) and checks every run before the
 *   first candidate is read: the run is finished, its files have the format version that EvoAl
 *   writes, no iteration is missing, and an evaluation has every planned run exactly once.
 * <p>
 * A user of the reader:
 * <pre>
 * final MemoryModelReader reader = MemoryModelReader.open(folder);
 * reader.requireData(features);
 * final Iterator&lt;MemoryModelCandidate&gt; candidates =
 *         reader.candidates(CandidateSelection.BEST_SO_FAR, features, types);
 * </pre>
 * The versions with and without steps ({@code 'steps'} of the writer) give the same candidates. Every
 *   read file is reported as an input of the execution
 *   ({@link de.evoal.core.api.provenance.RunRecord}).
 * <p>
 * The reader does not read the metrics, also not the times of a run: {@code run.start},
 *   {@code iteration.end} and {@code run.end} ({@link de.evoal.optimisation.api.run.RunTimes}), in
 *   milliseconds since 1970-01-01T00:00:00Z (UTC), in the {@code metrics} of the execution files and of
 *   every iteration file.
 */
@Slf4j
public final class MemoryModelReader {
    /**
     * Orders runs by their targets and repetitions.
     */
    private static final Comparator<MemoryModelRun> BY_POSITION =
            Comparator.comparing(MemoryModelRun::target, Comparator.nullsFirst(Comparator.naturalOrder()))
                      .thenComparing(MemoryModelRun::repetition, Comparator.nullsFirst(Comparator.naturalOrder()));

    /**
     * The runs, ordered by target and repetition.
     */
    private final List<MemoryModelRun> runs;

    private MemoryModelReader(final List<MemoryModelRun> runs) {
        this.runs = List.copyOf(runs);
    }

    /**
     * Delivers the selected candidates: ordered by target and repetition of their runs, then by
     *   iteration, rank and position in the rank. A candidate that survives several iterations is
     *   delivered for each of them with {@link CandidateSelection#ALL} and
     *   {@link CandidateSelection#BEST_PER_ITERATION}.
     * <p>
     * The files are read one after the other while the iterator advances. An iterator throws an
     *   {@link IllegalStateException} if a file or a model cannot be read. Its message names the file,
     *   the individual and the path of the value.
     *
     * @param selection Which candidates are delivered.
     * @param data The search data and objectives whose values are read. Other values are ignored.
     * @param types Answers which classes the models can have.
     * @return The candidates.
     * @throws IllegalArgumentException if the data does not fit the runs ({@link #requireData}).
     */
    public Iterator<MemoryModelCandidate> candidates(final @NonNull CandidateSelection selection,
                                                     final @NonNull Collection<? extends EStructuralFeature> data,
                                                     final @NonNull ModelTypeSource types) {
        return candidates(selection, data, types, ReferencedData.NONE);
    }

    /**
     * Delivers the selected candidates like {@link #candidates(CandidateSelection, Collection,
     *   ModelTypeSource)}, also with models that refer to data of the problem.
     *
     * @param selection Which candidates are delivered.
     * @param data The search data and objectives whose values are read. Other values are ignored.
     * @param types Answers which classes the models can have.
     * @param referenced The data that the models can refer to.
     * @return The candidates.
     * @throws IllegalArgumentException if the data does not fit the runs ({@link #requireData}).
     */
    public Iterator<MemoryModelCandidate> candidates(final @NonNull CandidateSelection selection,
                                                     final @NonNull Collection<? extends EStructuralFeature> data,
                                                     final @NonNull ModelTypeSource types,
                                                     final @NonNull ReferencedData referenced) {
        requireData(data);
        final ModelTreeReader models = new ModelTreeReader(types, referenced);

        return new MemoryModelCandidates(runs, selection, data, models);
    }

    /**
     * @return The names of the search data and the objectives of the runs.
     */
    public Collection<String> dataNames() {
        return runs.stream()
                   .map(MemoryModelRun::data)
                   .map(Map::keySet)
                   .flatMap(Collection::stream)
                   .distinct()
                   .toList();
    }

    /**
     * @return Whether the runs belong to an evaluation, so every candidate has a repetition.
     */
    public boolean hasRepetitions() {
        return runs.getFirst().repetition() != null;
    }

    /**
     * @return Whether the runs belong to an evaluation with target points, so every candidate has a
     *   target.
     */
    public boolean hasTargets() {
        return runs.getFirst().target() != null;
    }

    private static boolean isRun(final Path folder) {
        final Path information = folder.resolve(MemoryModelFormat.EXECUTION_INFORMATION);
        final Path finished = folder.resolve(MemoryModelFormat.EXECUTION_FINISHED);

        return Files.exists(information) || Files.exists(finished);
    }

    /**
     * @return The number of different repetitions of the runs, 1 for a single run.
     */
    public int numberOfRepetitions() {
        return (int) runs.stream()
                         .map(MemoryModelRun::repetition)
                         .distinct()
                         .count();
    }

    /**
     * @return The number of runs.
     */
    public int numberOfRuns() {
        return runs.size();
    }

    /**
     * @return The number of different target points of the runs, 1 without target points.
     */
    public int numberOfTargets() {
        return (int) runs.stream()
                         .map(MemoryModelRun::target)
                         .distinct()
                         .count();
    }

    /**
     * Opens the folder of a run or of an evaluation and checks all of its runs.
     *
     * @param folder The folder of one run, or the folder with the folders of all runs of an evaluation.
     * @return The reader of the runs.
     * @throws EvoalIOException with the folder and the reason if the folder is none of them, a run is
     *   not complete or a run of the evaluation is missing.
     */
    public static MemoryModelReader open(final @NonNull Path folder) throws EvoalIOException {
        if(!Files.isDirectory(folder)) {
            throw new EvoalIOException("The memory model folder '" + folder + "' does not exist.");
        }

        final List<Path> runFolders = runFoldersIn(folder);
        final boolean isRun = isRun(folder);
        final boolean isEvaluation = !runFolders.isEmpty();
        if(isRun && isEvaluation) {
            throw new EvoalIOException("The folder '" + folder + "' holds both the memory model of a run and the "
                                       + "folders of the runs of an evaluation. Run the search again into an empty "
                                       + "folder.");
        }
        if(!isRun && !isEvaluation) {
            throw new EvoalIOException("The folder '" + folder + "' holds neither the memory model of a finished run ('"
                                       + MemoryModelFormat.EXECUTION_INFORMATION + "') nor the folders of the runs of "
                                       + "an evaluation ('repetition-<n>').");
        }

        if(isRun) {
            final MemoryModelRun run = MemoryModelRun.open(folder);

            return new MemoryModelReader(List.of(run));
        }

        final List<MemoryModelRun> runs = new ArrayList<>();
        for(final Path runFolder : runFolders) {
            final MemoryModelRun run = MemoryModelRun.open(runFolder);
            runs.add(run);
        }
        requireCompleteEvaluation(folder, runs);
        runs.sort(BY_POSITION);
        log.info("Reading {} runs from the memory model folder '{}'.", runs.size(), folder);

        return new MemoryModelReader(runs);
    }

    private static String positionOf(final Integer target, final int repetition) {
        final String repetitionText = "repetition " + repetition;

        return target == null ? repetitionText : repetitionText + " of target " + target;
    }

    /**
     * Checks that the folder holds every planned run of one evaluation once.
     */
    private static void requireCompleteEvaluation(final Path folder, final List<MemoryModelRun> runs)
            throws EvoalIOException {
        requireSameEvaluation(folder, runs);

        final Map<String, MemoryModelRun> runsByPosition = new TreeMap<>();
        for(final MemoryModelRun run : runs) {
            final String position = positionOf(run.target(), run.repetition());
            final MemoryModelRun other = runsByPosition.putIfAbsent(position, run);
            if(other != null) {
                throw new EvoalIOException("Two runs in the folder '" + folder + "' are " + position + " of the "
                                           + "evaluation: '" + other.folder() + "' and '" + run.folder() + "'.");
            }
        }

        final MemoryModelRun first = runs.getFirst();
        final boolean hasTargets = first.target() != null;
        final int numberOfTargets = hasTargets ? first.numberOfTargets() : 1;
        final List<String> missing = new ArrayList<>();
        for(int target = 0; target < numberOfTargets; target++) {
            for(int repetition = 0; repetition < first.numberOfRepetitions(); repetition++) {
                final String position = positionOf(hasTargets ? target : null, repetition);
                if(!runsByPosition.containsKey(position)) {
                    missing.add(position);
                }
            }
        }

        if(!missing.isEmpty()) {
            throw new EvoalIOException("The evaluation in the folder '" + folder + "' is incomplete, " + missing.size()
                                       + " of its runs are missing: " + String.join(", ", missing) + ". The finished "
                                       + "runs can be read one by one with their own folders.");
        }
    }

    /**
     * Checks that every run has the data with the same types.
     *
     * @param data Search data and objectives, found by their names.
     * @throws IllegalArgumentException with the folder of the run and every difference: a run does not
     *   have the data, or has it with another representation, another type of the model or literals
     *   that the enum of the data does not have.
     */
    public void requireData(final @NonNull Collection<? extends EStructuralFeature> data) {
        runs.forEach(run -> run.requireData(data));
    }

    /**
     * Checks that the runs belong to evaluations with the same planned numbers, and that the folder is
     *   not the one of a single target point.
     */
    private static void requireSameEvaluation(final Path folder, final List<MemoryModelRun> runs)
            throws EvoalIOException {
        final List<Path> repetitions = runFoldersDirectlyIn(folder);
        final MemoryModelRun first = runs.getFirst();
        for(final MemoryModelRun run : runs) {
            if(run.repetition() == null) {
                throw new EvoalIOException("The run in the folder '" + run.folder() + "' is no part of an evaluation.");
            }
            if(run.target() != null && repetitions.contains(run.folder())) {
                final Path evaluationFolder = folder.toAbsolutePath()
                                                    .normalize()
                                                    .getParent();
                throw new EvoalIOException("The folder '" + folder + "' holds only the runs of the target "
                                           + run.target() + ". Use the folder of one run or the folder of the whole "
                                           + "evaluation, '" + evaluationFolder + "'.");
            }

            final boolean isSameEvaluation =
                    Objects.equals(run.numberOfRepetitions(), first.numberOfRepetitions())
                    && Objects.equals(run.numberOfTargets(), first.numberOfTargets());
            if(!isSameEvaluation) {
                throw new EvoalIOException("The folder '" + folder + "' holds runs of different evaluations, since the "
                                           + "planned numbers of repetitions and targets differ in '" + first.folder()
                                           + "' and '" + run.folder() + "'.");
            }
        }
    }

    private static List<Path> runFoldersDirectlyIn(final Path folder) throws EvoalIOException {
        try {
            return RunFolders.repetitionsIn(folder);
        } catch(final IOException e) {
            throw new EvoalIOException("Cannot list the memory model folder '" + folder + "'.", e);
        }
    }

    private static List<Path> runFoldersIn(final Path folder) throws EvoalIOException {
        try {
            return RunFolders.in(folder);
        } catch(final IOException e) {
            throw new EvoalIOException("Cannot list the memory model folder '" + folder + "'.", e);
        }
    }
}
