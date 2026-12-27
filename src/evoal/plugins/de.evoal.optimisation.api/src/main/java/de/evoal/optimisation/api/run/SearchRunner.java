package de.evoal.optimisation.api.run;

import java.io.File;
import java.nio.file.Path;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.inject.Provider;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.cdi.EvaluationScoped;
import de.evoal.core.api.cdi.RunScoped;
import de.evoal.core.api.cdi.ScopeControl;
import de.evoal.core.api.provenance.RunRecord;
import de.evoal.core.api.random.RandomService;
import de.evoal.languages.v202704.base.definitions.Definition;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.optimisation.model.OptimisationModule;
import de.evoal.models.v202704.optimisation.model.Problem;

import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.fitness.FitnessComponentRequirements;
import de.evoal.optimisation.api.fitness.FitnessLayout;
import de.evoal.optimisation.api.fitness.FitnessPipeline;
import de.evoal.optimisation.api.model.OptimisationAlgorithm;
import de.evoal.optimisation.main.search.OptimisationConfigurationSetup;

/**
 * Sets up an algorithm configuration of an OL file and executes runs of it, for the applications
 *   that search, e.g. {@code heuristic-search} (an evaluation with one run),
 *   {@code heuristic-search-evaluation} (repetitions and target points) or the COCO experiment
 *   of the benchmark suites (one run per problem). A configuration is set up once and can be
 *   run several times.
 * <p>
 * The runs of an application belong to an evaluation ({@link #evaluate}). Every run opens its
 *   own {@link RunScoped} scope ({@link #run}), so the state of a run (e.g., the evaluation
 *   counters, the individual ids and the random streams) starts anew in every run. The
 *   {@link EvaluationScoped} state, e.g., the statistics files, is shared by the runs of the
 *   evaluation and ends with it. The application states what differs between the runs
 *   ({@link RunParameters}) and the columns of the statistics writers.
 */
@ApplicationScoped
@Slf4j
public class SearchRunner {
    @Inject
    private OptimisationConfigurationSetup configurationSetup;

    @Inject
    private CurrentEvaluation currentEvaluation;

    @Inject
    private CurrentRun currentRun;

    @Inject
    private ExecutionRecorder executionRecorder;

    /**
     * Creates the fitness pipeline of a run, whose components are recorded.
     */
    @Inject
    private Provider<FitnessPipeline> fitnessPipelines;

    /**
     * Writes the literature of the configuration ({@value RunLiterature#FILE_NAME}).
     */
    @Inject
    private RunLiterature literature;

    /**
     * Prepares the data of the problem at the start of every run.
     */
    @Inject
    private ProblemDataProviders problemDataProviders;

    @Inject
    private RandomService randomService;

    @Inject
    private ScopeControl scopes;

    /**
     * Runs the body as an evaluation: the runs it executes ({@link #run}) share the
     *   evaluation-scoped state, which is destroyed when the body ends.
     *
     * @param outputFolder The output folder of the evaluation, e.g., for the statistics files.
     * @param body The runs of the evaluation.
     * @throws X the exception of the body.
     */
    public <X extends Throwable> void evaluate(final @NonNull File outputFolder, final ScopeControl.Body<X> body)
            throws X {
        scopes.inEvaluation(() -> {
            currentEvaluation.setOutputFolder(outputFolder);
            body.run();
        });
    }

    private void execute(final OptimisationModule configuration, final File outputFolder) {
        literature.start(configuration, outputFolder);
        final Path recordFolder = outputFolder.toPath()
                                              .resolve(RunRecord.FOLDER);
        RunRecord.current().setFolder(recordFolder);

        final FitnessLayout layout = fitnessPipelines.get().layout();
        final EObject algorithmConfiguration = configuration.getAlgorithm();
        try {
            final List<Definition> definitions = literature.definitionsOf(algorithmConfiguration);
            FitnessComponentRequirements.check(definitions, layout);
        } catch(final InitializationException e) {
            final String reason = e.getMessage();
            throw new IllegalStateException("The configuration does not fit the fitness of the problem: " + reason, e);
        }

        final OptimisationAlgorithm algorithm = BeanFactory.createComponent(OptimisationAlgorithm.class,
                                                                            algorithmConfiguration);

        executionRecorder.defineFitness(layout);
        executionRecorder.beginExecution();
        algorithm.run();
        executionRecorder.finishRun();
    }

    /**
     * Executes a run of the algorithm of the configuration in a new run scope: prepares the data
     *   of the problem with its provider ({@link ProblemDataProviders}), writes the literature of
     *   the configuration into the output folder of the run ({@value RunLiterature#FILE_NAME},
     *   once for all runs of a configuration and folder), creates the algorithm and runs it.
     *
     * @param configuration The runtime model of {@link #setUp}.
     * @param parameters The parameters of the run.
     * @throws IllegalStateException if no evaluation is open ({@link #evaluate}), if more than one
     *   type of the chain of the data of the problem has a provider, if the provider is not
     *   run-scoped or cannot be created or initialised, or if the algorithm does not fit the
     *   fitness of the problem, with the {@link InitializationException} as cause.
     */
    public void run(final OptimisationModule configuration, final @NonNull RunParameters parameters) {
        final long number = parameters.number();
        scopes.inRun(number, () -> startRun(configuration, parameters));
    }

    /**
     * Loads the configuration, sets up the search and optimisation space of its problem and binds
     *   the runtime model to the blackboard ({@code optimisation:optimisation-configuration}).
     *
     * @param configurationFile The OL file.
     * @return The runtime model of the configuration.
     */
    public OptimisationModule setUp(final String configurationFile) {
        return configurationSetup.setUp(configurationFile);
    }

    /**
     * Sets the configuration up as {@link #setUp(String)} does, after the overrides changed values of the OL file in
     *   their order. The applications pass the overrides of the command line for their own configuration file
     *   ({@link de.evoal.core.api.languages.Overrides}), every other configuration, e.g. of an experiment, is set up
     *   without overrides.
     *
     * @param configurationFile The OL file.
     * @param overrides The overrides of values of the file, e.g. {@code /algorithm/'size-of-population' := 40}.
     * @return The runtime model of the configuration, with the overridden values.
     */
    public OptimisationModule setUp(final String configurationFile, final @NonNull List<String> overrides) {
        return configurationSetup.setUp(configurationFile, overrides);
    }

    /**
     * States the parameters of the run in its scope, logs its start, prepares the data of the
     *   problem with its provider, if it has one, and executes the run. The data is prepared
     *   before the fitness pipeline and the algorithm are created, so their components can use
     *   it in their {@code init}.
     */
    private void startRun(final OptimisationModule configuration, final RunParameters parameters) {
        currentRun.setParameters(parameters);

        final long number = parameters.number();
        final long seed = randomService.getSeed();
        log.info("Starting run {} (seed {}).", number, seed);

        final Problem problem = configuration.getProblem();
        problemDataProviders.create(problem);

        final File outputFolder = parameters.outputFolder();
        execute(configuration, outputFolder);
    }
}
