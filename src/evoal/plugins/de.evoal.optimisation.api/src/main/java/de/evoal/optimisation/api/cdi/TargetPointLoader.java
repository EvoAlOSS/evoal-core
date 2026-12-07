package de.evoal.optimisation.api.cdi;

import java.io.File;
import java.util.List;
import java.util.stream.Stream;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;

import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.board.BlackboardEntry;
import de.evoal.core.api.ecore.stream.EObjectPairStreamFactory;
import de.evoal.core.api.ecore.stream.EObjectPairStreamSupplier;
import de.evoal.core.api.ecore.stream.FileBasedEObjectStreamSupplier;
import de.evoal.core.api.ecore.stream.ListBasedEObjectStreamSupplier;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;

/**
 * Loads the target points of {@code optimisation:target-points-file}. It remembers the file
 *   when the blackboard entry is set and reads it when the target points are requested.
 */
@ApplicationScoped
@Slf4j
public class TargetPointLoader {
    @Inject
    private Blackboard board;

    /**
     * Target point file.
     */
    private File inputFile;

    /**
     * @param sourceSpecification The search space, the first part of every target point.
     * @param targetSpecification The optimisation space, the second part of every target point.
     * @return The target points of the file, split into their search and optimisation values.
     */
    public EObjectPairStreamSupplier getTargetObjectStream(final Space sourceSpecification,
                                                           final Space targetSpecification) {
        log.info("Creating target stream using {} and {}.", sourceSpecification, targetSpecification);
        final ListBasedEObjectStreamSupplier properties = loadObjects(sourceSpecification, targetSpecification);

        return EObjectPairStreamFactory.createFromList(sourceSpecification, targetSpecification, properties);
    }

    private ListBasedEObjectStreamSupplier loadObjects(final Space sourceSpecification,
                                                       final Space targetSpecification) {
        final Space spec = sourceSpecification.merge(targetSpecification);
        final FileBasedEObjectStreamSupplier fileSupplier = new FileBasedEObjectStreamSupplier(inputFile, spec);
        final Stream<TypedEObject> fileObjects = fileSupplier.get();
        final List<TypedEObject> objects = fileObjects.toList();
        final ListBasedEObjectStreamSupplier streamSupplier = new ListBasedEObjectStreamSupplier(objects);
        final int numberOfTargets = streamSupplier.size();
        log.info("Loaded {} target points from '{}'", numberOfTargets, inputFile);

        return streamSupplier;
    }

    /**
     * Remembers the file of the target points when {@code optimisation:target-points-file} is
     *   set.
     *
     * @param entry The blackboard entry that was set.
     * @throws IllegalArgumentException if the file cannot be read.
     */
    @SneakyThrows
    public void setInputFile(final @Observes BlackboardEntry entry) {
        final String label = entry.getLabel();
        if(!OptimisationBlackboardEntries.TARGET_POINTS_FILE.equals(label)) {
            return;
        }

        final String inputFileName = board.get(entry);

        log.info("Loading target points from '{}'", inputFileName);
        final File inputFile = new File(inputFileName);

        if(!inputFile.exists() || !inputFile.canRead()) {
            log.error("Unable to read training points file '{}'", inputFile);
            throw new IllegalArgumentException("Unable to read target points file: " + inputFile);
        }

        this.inputFile = inputFile;
    }
}
