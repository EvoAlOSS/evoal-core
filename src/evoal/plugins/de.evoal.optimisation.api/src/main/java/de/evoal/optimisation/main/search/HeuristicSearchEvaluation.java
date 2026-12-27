package de.evoal.optimisation.main.search;

import java.io.File;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.inject.Provider;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.cdi.Application;
import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.cdi.BlackboardValue;
import de.evoal.core.api.cdi.MainClass;
import de.evoal.core.api.ecore.EObjectPair;
import de.evoal.core.api.ecore.stream.EObjectPairStreamSupplier;
import de.evoal.core.api.languages.Overrides;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.optimisation.model.OptimisationModule;

import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;
import de.evoal.optimisation.api.cdi.TargetPointLoader;
import de.evoal.optimisation.api.execution.EvaluationPosition;
import de.evoal.optimisation.api.run.RunParameters;
import de.evoal.optimisation.api.run.SearchRunner;
import de.evoal.optimisation.api.statistics.writer.Column;
import de.evoal.optimisation.api.statistics.writer.ColumnType;
import de.evoal.optimisation.api.statistics.writer.WriterContext;

/**
 * Runs the heuristic search of an OL file {@code optimisation:evaluation-iterations} times,
 *   for every target point of the optional {@code optimisation:target-points-file}. The
 *   statistics of the runs get the columns {@code repetition} and, with target points,
 *   {@code target}.
 */
@Slf4j
@Application(
        name = HeuristicSearchEvaluation.NAME,
        documentation = """
Prepares evaluation of a heuristic search by running it multiple times.
Furthermore, it is possible to use a target file to run it for multiple
times for different targets.

Each target is searched for 'optimisation:evaluation-iterations' times to allow a
proper empirical evaluation.
"""
)
@ApplicationScoped
public class HeuristicSearchEvaluation implements MainClass {
    /**
     * The name of the application, the value of {@code -Bcore:main}.
     */
    public static final String NAME = "heuristic-search-evaluation";

    private OptimisationModule algorithmConfiguration;

    @Inject
    private Blackboard board;

    @Inject
    private WriterContext context;

    /**
     * The index of the target point that is currently evaluated.
     */
    private int currentTarget;

    @Inject
    @BlackboardValue(OptimisationBlackboardEntries.EVALUATION_ITERATIONS)
    private int iterations;

    @Inject
    @BlackboardValue(OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION_FILE)
    private String olFile;

    @Inject @Named("optimisation-space")
    private Provider<Space> optimisationSpaceProvider;

    /**
     * The folder the statistics are written to: {@code <output-folder>/<name of the OL file>}.
     */
    private File outputBaseDir;

    private Column repetitionColumn;

    /**
     * Counts the runs over all targets, each run gets its own random numbers.
     */
    private long runCounter = 0;

    @Inject
    private SearchRunner runner;

    @Inject @Named("search-space")
    private Provider<Space> searchSpaceProvider;

    private Column targetColumn;

    private int targetIndex = 0;

    private List<EObjectPair> targets;

    /**
     * Logs the average duration of a run, over all runs of all targets.
     *
     * @param duration The duration of all runs in milliseconds.
     */
    private void logAverageDuration(final long duration) {
        if(runCounter == 0) {
            log.info("No run was executed.");

            return;
        }

        final long average = duration / runCounter;
        log.info("A run of the heuristic search took {} ms on average ({} runs).", average, runCounter);
    }

    private void process() {
        repetitionColumn = HeuristicSearchUtils.addColumn(context, "repetition", ColumnType.INTEGER, 0);

        if(targets != null) {
            targetColumn = HeuristicSearchUtils.addColumn(context, "target", ColumnType.INTEGER, 0);

            targets.forEach(this::processTarget);
        } else {
            processOptimisation(null);
        }
    }

    /**
     * Runs the repetitions of the search.
     *
     * @param targetProperties The values of the target point, {@code null} without a target
     *   file.
     */
    private void processOptimisation(final EObject targetProperties) {
        for(int i = 0; i < iterations; ++i) {
            log.info("Running {}/{}", i, iterations);
            context.bindColumn(repetitionColumn, i);

            final EvaluationPosition position = toEvaluationPosition(i);
            final RunParameters parameters = new RunParameters(runCounter++, outputBaseDir, position, targetProperties);
            runner.run(algorithmConfiguration, parameters);
        }
    }

    private void processTarget(final EObjectPair target) {
        final int targetIndex = this.targetIndex++;
        currentTarget = targetIndex;

        context.bindColumn(targetColumn, targetIndex);

        log.info("Evaluating with target {} -> {}.", targetIndex, target);

        final EObject targetProperties = target.getSecond();
        processOptimisation(targetProperties);
    }

    /**
     * Checks the number of runs per target.
     *
     * @throws IllegalArgumentException if {@code optimisation:evaluation-iterations} is less
     *   than 1.
     */
    private void requireIterations() {
        if(iterations < 1) {
            throw new IllegalArgumentException("The number of runs '"
                                               + OptimisationBlackboardEntries.EVALUATION_ITERATIONS
                                               + "' must be at least 1, but is " + iterations + ".");
        }
    }

    @Override
    public void run() {
        requireIterations();

        final String targetFile = board.getOrNull(OptimisationBlackboardEntries.TARGET_POINTS_FILE);

        log.info("Running heuristic search evaluation with the following configuration:");
        final String targetSource = targetFile == null ? "no target points given" : targetFile;
        log.info("  target points loaded from ({})", targetSource);
        log.info("  heuristic configuration loaded from ({})", olFile);
        log.info("  running {} iterations.", iterations);

        final String outputFolder = board.get(OptimisationBlackboardEntries.EVALUATION_OUTPUT_FOLDER);
        final File outputFolderFile = new File(outputFolder);
        final File configurationFile = new File(olFile);
        outputBaseDir = HeuristicSearchUtils.calculateOutputBaseDir(outputFolderFile, configurationFile);

        final List<String> overrides = Overrides.of(board);
        algorithmConfiguration = runner.setUp(olFile, overrides);

        if(targetFile != null) {
            final TargetPointLoader loader = BeanFactory.create(TargetPointLoader.class);
            final Space searchSpace = searchSpaceProvider.get();
            final Space optimisationSpace = optimisationSpaceProvider.get();
            final EObjectPairStreamSupplier targetStream = loader.getTargetObjectStream(searchSpace, optimisationSpace);
            targets = targetStream.get()
                                  .toList();
            final int numberOfTargets = targets.size();
            log.info("Processing {} targets during evaluation.", numberOfTargets);
        }

        final long startTime = System.currentTimeMillis();
        runner.evaluate(outputBaseDir, this::process);
        final long endTime = System.currentTimeMillis();

        final long duration = endTime - startTime;
        logAverageDuration(duration);
    }

    /**
     * @return The position of the run: the repetition and, if a target file is used, the
     *   current target point.
     */
    private EvaluationPosition toEvaluationPosition(final int repetition) {
        if(targets == null) {
            return EvaluationPosition.withoutTarget(repetition, iterations);
        }

        final int numberOfTargets = targets.size();

        return EvaluationPosition.withTarget(repetition, iterations, currentTarget, numberOfTargets);
    }
}

