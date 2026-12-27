package de.evoal.optimisation.main.search;

import java.io.File;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import lombok.extern.slf4j.Slf4j;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.cdi.Application;
import de.evoal.core.api.cdi.MainClass;
import de.evoal.core.api.languages.Overrides;
import de.evoal.models.v202704.optimisation.model.OptimisationModule;

import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;
import de.evoal.optimisation.api.run.RunParameters;
import de.evoal.optimisation.api.run.SearchRunner;

/**
 * Runs a single heuristic search for the problem and algorithm of an OL file: an
 *   evaluation with one run (run 0). Unlike {@link HeuristicSearchEvaluation}, the
 *   statistics contain no {@code repetition} or {@code target} columns.
 */
@Application(
        name = HeuristicSearchMain.NAME,
        documentation = """
This application starts a heuristic search for an optimal solution based on a
problem specification.
""")
@ApplicationScoped
@Slf4j
public class HeuristicSearchMain implements MainClass {
    /**
     * The name of the application, the value of {@code -Bcore:main}.
     */
    public static final String NAME = "heuristic-search";

    @Inject
    private Blackboard board;

    @Inject
    private SearchRunner runner;

    @Override
    public void run() {
        log.info("Searching for an optimal problem solution.");
        final String outputFolder = board.get(OptimisationBlackboardEntries.EVALUATION_OUTPUT_FOLDER);
        final String heuristicFileName = board.get(OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION_FILE);

        final File outputRoot = new File(outputFolder);
        final File configurationFile = new File(heuristicFileName);
        final File outputBaseDir = HeuristicSearchUtils.calculateOutputBaseDir(outputRoot, configurationFile);

        final List<String> overrides = Overrides.of(board);
        final OptimisationModule configuration = runner.setUp(heuristicFileName, overrides);
        runner.evaluate(outputBaseDir, () -> runSingle(configuration, outputBaseDir));
    }

    /**
     * Runs the search once, as run 0 of the evaluation.
     */
    private void runSingle(final OptimisationModule configuration, final File outputBaseDir) {
        final RunParameters parameters = RunParameters.single(0, outputBaseDir);
        runner.run(configuration, parameters);
    }
}
