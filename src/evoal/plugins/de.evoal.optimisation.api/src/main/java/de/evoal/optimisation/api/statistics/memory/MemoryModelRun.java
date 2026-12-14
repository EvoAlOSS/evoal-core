package de.evoal.optimisation.api.statistics.memory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.utils.EvoalIOException;

/**
 * A finished run whose folder was checked.
 *
 * @param folder The folder with the files of the run.
 * @param data The descriptions of the search data and the objectives of the run by name.
 * @param numberOfIterations The number of iteration files.
 * @param repetition The number of the repetition, {@code null} if the run is no part of an evaluation.
 * @param numberOfRepetitions The planned number of repetitions per target, {@code null} if the run is
 *   no part of an evaluation.
 * @param target The number of the target point, {@code null} without target points.
 * @param numberOfTargets The planned number of target points, {@code null} without target points.
 */
record MemoryModelRun(Path folder, Map<String, MemoryModelData> data, int numberOfIterations,
                      Integer repetition, Integer numberOfRepetitions,
                      Integer target, Integer numberOfTargets) {
    /**
     * Adds the descriptions of a space. Search data comes first, so it wins over an objective of the
     *   same name.
     */
    private static void addData(final Map<String, MemoryModelData> data, final MemoryModelDocument information,
                                final String space) throws EvoalIOException {
        for(final MemoryModelDocument description : information.objects(space)) {
            final MemoryModelData dataOfRun = MemoryModelData.read(description, space);
            final String name = dataOfRun.name();
            data.putIfAbsent(name, dataOfRun);
        }
    }

    /**
     * @return The file of the iteration.
     */
    Path iterationFile(final int number) {
        final String fileName = MemoryModelFormat.iterationFile(number);

        return folder.resolve(fileName);
    }

    /**
     * Reads the description of a run and checks that the run is complete.
     *
     * @param folder The folder of the run.
     * @throws EvoalIOException if the run was aborted or is still running, a file is missing or
     *   cannot be read, or the files have another format version.
     */
    static MemoryModelRun open(final Path folder) throws EvoalIOException {
        final Path informationFile = folder.resolve(MemoryModelFormat.EXECUTION_INFORMATION);
        final Path finishedFile = folder.resolve(MemoryModelFormat.EXECUTION_FINISHED);
        if(!Files.isRegularFile(informationFile) || !Files.isRegularFile(finishedFile)) {
            final Path missing = Files.isRegularFile(informationFile) ? finishedFile.getFileName()
                                                                      : informationFile.getFileName();
            throw new EvoalIOException("The run in the folder '" + folder + "' was aborted or is still running, since '"
                                       + missing + "' is missing.");
        }

        final MemoryModelDocument information = MemoryModelDocument.read(informationFile);
        final Map<String, MemoryModelData> data = new LinkedHashMap<>();
        addData(data, information, "searchSpace");
        addData(data, information, "optimisationSpace");

        final MemoryModelDocument finished = MemoryModelDocument.read(finishedFile);
        final int numberOfIterations = finished.integer("numberOfIterations");

        final MemoryModelDocument setup = information.object("setup");
        final Integer repetition = optionalInteger(setup, "repetition");
        final Integer numberOfRepetitions = repetition == null ? null : plannedNumber(setup, "numberOfRepetitions");
        final Integer target = optionalInteger(setup, "target");
        final Integer numberOfTargets = target == null ? null : plannedNumber(setup, "numberOfTargets");

        final MemoryModelRun run = new MemoryModelRun(folder, data, numberOfIterations, repetition,
                                                      numberOfRepetitions, target, numberOfTargets);
        run.requireIterationFiles();

        return run;
    }

    private static Integer optionalInteger(final MemoryModelDocument document, final String name)
            throws EvoalIOException {
        return document.has(name) ? document.integer(name) : null;
    }

    /**
     * @return The planned number of runs of the evaluation that the run belongs to.
     * @throws EvoalIOException if there is no such number, e.g. since an earlier version of EvoAl wrote the
     *   evaluation.
     */
    private static int plannedNumber(final MemoryModelDocument setup, final String name) throws EvoalIOException {
        if(!setup.has(name)) {
            throw setup.problem("has no '" + name + "', so an earlier version of EvoAl wrote the evaluation. Repeat "
                                + "the evaluation with this version");
        }

        return setup.integer(name);
    }

    /**
     * Checks that the run has the data with the same types.
     *
     * @throws IllegalArgumentException with every difference.
     */
    void requireData(final Collection<? extends EStructuralFeature> features) {
        final List<String> problems = new ArrayList<>();
        for(final EStructuralFeature feature : features) {
            final String name = feature.getName();
            final MemoryModelData dataOfRun = data.get(name);
            if(dataOfRun == null) {
                problems.add("the run has no data '" + name + "', its data are " + data.keySet());
                continue;
            }

            final List<String> differences = dataOfRun.differences(feature);
            problems.addAll(differences);
        }

        if(!problems.isEmpty()) {
            throw new IllegalArgumentException("The data do not fit the run in the folder '" + folder + "': "
                                               + String.join(", ", problems) + ".");
        }
    }

    private void requireIterationFiles() throws EvoalIOException {
        for(int number = 0; number < numberOfIterations; number++) {
            final Path file = iterationFile(number);
            if(!Files.isRegularFile(file)) {
                throw new EvoalIOException("The memory model in the folder '" + folder + "' is incomplete: '"
                                           + file.getFileName() + "' is missing, the run has " + numberOfIterations
                                           + " iterations.");
            }
        }
    }
}
