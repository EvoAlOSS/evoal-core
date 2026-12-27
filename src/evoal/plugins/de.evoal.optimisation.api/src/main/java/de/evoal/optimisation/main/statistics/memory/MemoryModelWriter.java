package de.evoal.optimisation.main.statistics.memory;

import java.lang.module.ModuleDescriptor;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import tools.jackson.databind.node.ObjectNode;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.cdi.ComponentProducer;
import de.evoal.core.api.cdi.ConfigurationValue;
import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.provenance.RecordedOverrides;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.api.utils.EvoalIOException;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.optimisation.memory.Execution;
import de.evoal.models.v202704.optimisation.memory.Individual;
import de.evoal.models.v202704.optimisation.memory.IndividualRecord;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.Rank;
import de.evoal.models.v202704.optimisation.model.Problem;

import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;
import de.evoal.optimisation.api.execution.EvaluationPosition;
import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.fitness.Goals;
import de.evoal.optimisation.api.run.CurrentRun;
import de.evoal.optimisation.api.run.RunLiterature;
import de.evoal.optimisation.api.statistics.memory.MemoryModelFormat;
import de.evoal.optimisation.api.statistics.writer.ModelToText;
import de.evoal.optimisation.api.statistics.writer.StatisticsWriter;

/**
 * Writes the memory model of a run as JSON files (DL type {@code memory-model}) into the
 *   folder {@value MemoryModelFormat#FOLDER_NAME} of the output folder of the run ({@link CurrentRun}), or
 *   into its subfolder of the run in the evaluation setup
 *   ({@link EvaluationPosition#relativeFolder()}).
 * <p>
 * The first run of an evaluation deletes the memory models of an earlier execution, as a single
 *   run does.
 * <p>
 * The EvoAl version is the version of this module, since all EvoAl modules share one version.
 * <p>
 * By default, the final version of the memory model is written: an iteration holds its
 *   ranked members. With {@code 'steps' := true}, the steps version is written: every executed
 *   step additionally holds its outputs, and every individual is related to its direct
 *   predecessor. Both versions have the same individual ids.
 * <p>
 * With {@code texts}, the models of structured search data are also written as readable texts
 *   ({@link ModelToText}, see {@link MemoryModelJson}). The writer creates the transformations
 *   when it is created ({@link #init}) and checks that each one transforms structured search
 *   data and that no data has two of them.
 * <p>
 * Both versions contain the individual that {@code bestSoFar} names. In the final version, the
 *   best individual so far can be one that no iteration has as a member, e.g., a candidate
 *   that was re-evaluated and then left the population, or a candidate that an iteration
 *   evaluated before an exhausted evaluation budget interrupted it ({@code 'cut-off'}). The
 *   first iteration that names it holds it after its members, related to the individuals of
 *   the previous iteration like a member.
 * <p>
 * The writer is created while the metrics are still being defined. Therefore, it prepares
 *   the folder and writes {@code execution-information.json} when the run starts
 *   ({@link #start()}), when the definitions are complete. It writes
 *   {@code execution-finished.json} when the run finishes ({@link #write()}). The
 *   execution metrics have to be final at that point.
 */
@Dependent
@Named("de.evoal.optimisation.core.memory-model")
@Slf4j
public class MemoryModelWriter implements StatisticsWriter {
    /**
     * The version that is written if the module has no version, e.g. in unit tests.
     */
    public static final String UNKNOWN_VERSION = "unknown";

    /**
     * The configuration of the algorithm.
     */
    @Inject
    @ConfigurationValue(entry = OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION, access = "algorithm")
    private EObject algorithm;

    /**
     * The statistics writers of the algorithm block ({@code document := [...]}), {@code null} if
     *   there are none.
     */
    @Inject
    @ConfigurationValue(entry = OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION, access = "documentation")
    private List<EObject> algorithmWriters;

    /**
     * Finds the data descriptions of the features.
     */
    @Inject
    private EAnnotationHelper annotationHelper;

    /**
     * Reads the configuration of the writer and of the fitness steps.
     */
    @Inject
    private AttributeHelper attributes;

    /**
     * The ids of the best individuals (rank 0) of the last written iteration.
     */
    private List<Integer> best = List.of();

    /**
     * The blackboard with the overrides that the run applied, {@code null} in a test.
     */
    @Inject
    private Blackboard board;

    /**
     * Provides the number, the output folder and the position of the run.
     */
    @Inject
    private CurrentRun currentRun;

    /**
     * Reads the attribute values of the configurations, with their defaults.
     */
    @Inject
    private AttributeEvaluator evaluator;

    /**
     * Whether writing failed. Then no further files are written, so the memory model has
     *   no {@code execution-finished.json}.
     */
    private boolean failed;

    /**
     * The folder of the run, created when the run starts. {@code null} before.
     */
    private MemoryModelFolder folder;

    /**
     * The goals of the problem, with the targets of the run resolved.
     */
    @Inject
    private Goals goals;

    /**
     * Converts the memory model to JSON, created when the run starts.
     */
    private MemoryModelJson json;

    /**
     * The literature of the configuration ({@code citations.bib}), whose keys the execution
     *   information lists.
     */
    @Inject
    private RunLiterature literature;

    /**
     * The number of written iteration files.
     */
    private int numberOfIterations;

    /**
     * The optimisation problem.
     */
    @Inject
    @ConfigurationValue(entry = OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION, access = "problem")
    private EObject problem;

    /**
     * The statistics writers of the problem, {@code null} if there are none.
     */
    @Inject
    @ConfigurationValue(entry = OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION,
                        access = "problem.documentation")
    private List<EObject> problemWriters;

    /**
     * Creates the model-to-text transformations.
     */
    @Inject
    private ComponentProducer producer;

    /**
     * Provides the seed of the execution.
     */
    @Inject
    private RandomService randomService;

    /**
     * Provides the execution of the run.
     */
    @Inject
    private ExecutionRecorder recorder;

    /**
     * The search space of the problem, whose structured data the transformations write.
     */
    @Inject
    @Named("search-space")
    private Space searchSpace;

    /**
     * Whether the steps version is written instead of the final version.
     */
    private boolean steps;

    /**
     * The model-to-text transformations ({@code texts}) by the name of their data.
     */
    private Map<String, ModelToText> texts = Map.of();

    /**
     * The ids of the individuals that the written iteration files of the final version hold.
     */
    private final Set<Integer> writtenIndividuals = new HashSet<>();

    /**
     * Writes the iteration file.
     *
     * A failure to write is logged and stops the writer, but the run continues.
     *
     * @throws IllegalStateException if the run is not started ({@link #start()}) or the
     *   iterations are not numbered 0, 1, 2, ...
     */
    @Override
    public void add(final Iteration iteration) {
        if(failed) {
            return;
        }

        if(folder == null) {
            throw new IllegalStateException("The memory model writer got iteration " + iteration.getNumber()
                                            + " before the run started.");
        }

        try {
            requireNextNumber(iteration);

            final IndividualRecord unwrittenBest = unwrittenBestSoFar(iteration);
            final ObjectNode document = json.toIteration(iteration, steps, unwrittenBest);
            final int number = iteration.getNumber();
            final String fileName = MemoryModelFormat.iterationFile(number);
            folder.write(fileName, document);

            numberOfIterations += 1;
            best = bestOf(iteration);
        } catch(final EvoalIOException e) {
            stopWriting(e);
        }
    }

    /**
     * @return The folder of the memory models in the output folder, which holds the files of a
     *   single run or the folders of the runs of an evaluation.
     */
    private Path baseFolder() {
        return currentRun.outputFolder()
                         .toPath()
                         .resolve(MemoryModelFormat.FOLDER_NAME);
    }

    /**
     * @return The ids of the members of rank 0.
     */
    private static List<Integer> bestOf(final Iteration iteration) {
        return iteration.getRanks()
                        .stream()
                        .filter(rank -> rank.getNumber() == 0)
                        .map(Rank::getMembers)
                        .flatMap(List::stream)
                        .map(Individual::getId)
                        .toList();
    }

    /**
     * Creates the model-to-text transformations of {@code texts}, a missing list counts as
     *   empty.
     *
     * @return The transformations by the name of their data, in the order of the list.
     * @throws IllegalArgumentException if the data of a transformation is no structured search
     *   data, or a data has two transformations.
     */
    private Map<String, ModelToText> createTexts(final List<? extends EObject> configurations) {
        final Map<String, ModelToText> transformations = new LinkedHashMap<>();
        final Map<String, String> typesByData = new LinkedHashMap<>();
        if(configurations == null) {
            return transformations;
        }

        for(final EObject configuration : configurations) {
            final String type = DynamicEClassProvider.dlTypeOf(configuration);
            final EStructuralFeature data = attributes.lookup(configuration, "model");
            final String dataName = data.getName();
            requireStructuredSearchData(dataName, type);

            final String otherType = typesByData.putIfAbsent(dataName, type);
            if(otherType != null) {
                throw new IllegalArgumentException("The 'texts' of 'memory-model' have two model-to-text "
                                                   + "transformations of the data '" + dataName + "': '"
                                                   + otherType + "' and '" + type + "'. A data has at most "
                                                   + "one.");
            }

            final ModelToText transformation = producer.create(ModelToText.class, configuration);
            transformations.put(dataName, transformation);
        }

        return transformations;
    }

    /**
     * Deletes the memory models of an earlier execution before a single run and before the first run
     *   of an evaluation. An earlier evaluation can have had more runs than the current one.
     *
     * @throws EvoalIOException if the folder cannot be deleted.
     */
    private void deleteEarlierExecution() throws EvoalIOException {
        final boolean isFirstRun = currentRun.position()
                                             .map(EvaluationPosition::isFirst)
                                             .orElse(true);
        if(!isFirstRun) {
            return;
        }

        final Path baseFolder = baseFolder();
        final MemoryModelFolder earlierExecution = new MemoryModelFolder(baseFolder);
        earlierExecution.delete();
    }

    /**
     * Reads whether the executed steps are written ({@code 'steps'}) and creates the
     *   model-to-text transformations ({@code texts}).
     *
     * @throws IllegalArgumentException if the data of a transformation is no structured search
     *   data, or a data has two transformations.
     */
    @Override
    public StatisticsWriter init(final EObject configuration) {
        final Boolean writeSteps = attributes.lookup(configuration, "steps");
        steps = Boolean.TRUE.equals(writeSteps);

        final List<EObject> textConfigurations = attributes.lookup(configuration, "texts");
        texts = createTexts(textConfigurations);

        return this;
    }

    /**
     * Prepares the folder of the run and writes the execution information.
     *
     * @throws IllegalStateException if the problem is not an optimisation problem.
     * @throws EvoalIOException if the folder cannot be prepared or the file cannot be written.
     */
    private void prepareRun() throws EvoalIOException {
        if(!(problem instanceof Problem optimisationProblem)) {
            throw new IllegalStateException("The memory model writer needs the optimisation problem, but got "
                                            + problem + ".");
        }

        final ConfigurationJson configurations = ConfigurationJson.of(evaluator);
        json = new MemoryModelJson(annotationHelper, configurations, texts);

        deleteEarlierExecution();

        final Path runFolder = runFolder();
        folder = new MemoryModelFolder(runFolder);
        folder.prepare();

        final List<EObject> documentation = writersInUse();
        final List<Configuration> fitnessSteps = attributes.lookup(algorithm, "fitness-pipeline");
        final Execution execution = recorder.getExecution();
        final RunSetup setup = toSetup();
        final List<String> citations = literature.keys();

        final ObjectNode document = json.toExecutionInformation(optimisationProblem,
                                                                goals,
                                                                algorithm,
                                                                documentation,
                                                                fitnessSteps,
                                                                execution,
                                                                setup,
                                                                citations);
        folder.write(MemoryModelFormat.EXECUTION_INFORMATION, document);

        final Path folderPath = folder.getFolder();
        log.info("Writing the memory model to '{}'.", folderPath);
    }

    /**
     * @return Whether the steps version is written ({@code 'steps'}).
     */
    @Override
    public boolean readsSteps() {
        return steps;
    }

    /**
     * @throws IllegalStateException if the iteration does not have the next number.
     */
    private void requireNextNumber(final Iteration iteration) {
        if(iteration.getNumber() == numberOfIterations) {
            return;
        }

        throw new IllegalStateException("The memory model expects iteration " + numberOfIterations
                                        + ", but got iteration " + iteration.getNumber() + ".");
    }

    /**
     * @throws IllegalArgumentException if the data is no structured search data, i.e. no
     *   containment of the search space.
     */
    private void requireStructuredSearchData(final String dataName, final String type) {
        final EStructuralFeature found = searchSpace.find(dataName)
                                                    .orElse(null);
        if(found instanceof EReference reference && reference.isContainment()) {
            return;
        }

        throw new IllegalArgumentException("The 'model' of the model-to-text transformation '" + type + "' in the "
                                           + "'texts' of 'memory-model' has to be structured search data, but '"
                                           + dataName + "' is not.");
    }

    /**
     * @return The folder of the current run.
     */
    private Path runFolder() {
        final Path baseFolder = baseFolder();
        final Optional<EvaluationPosition> position = currentRun.position();

        return position.map(EvaluationPosition::relativeFolder)
                       .map(baseFolder::resolve)
                       .orElse(baseFolder);
    }

    /**
     * Prepares the folder of the run and writes the execution information.
     *
     * A failure to write is logged and stops the writer, but the run continues.
     *
     * @throws IllegalStateException if the problem is not an optimisation problem.
     */
    @Override
    public void start() {
        try {
            prepareRun();
        } catch(final EvoalIOException e) {
            stopWriting(e);
        }
    }

    /**
     * Logs the failure and stops writing.
     */
    private void stopWriting(final EvoalIOException failure) {
        failed = true;

        log.error("Failed to write the memory model, no further files are written.", failure);
    }

    /**
     * @return The setup of the current run.
     */
    private RunSetup toSetup() {
        final String version = versionOfModule();
        final long seed = randomService.getSeed();
        final long run = currentRun.number();
        final EvaluationPosition position = currentRun.position()
                                                      .orElse(null);
        final List<String> overrides = RecordedOverrides.of(board);

        return new RunSetup(version, seed, run, position, overrides);
    }

    /**
     * Remembers the members of the iteration in the final version.
     *
     * @return The best individual so far if it is written with this iteration: in the final
     *   version, if no written file and no member of the iteration holds it. {@code null}
     *   otherwise. The steps version holds it in the steps of its iteration.
     * @throws IllegalStateException if the best individual so far is unwritten but only a
     *   reference to an individual of an earlier iteration.
     */
    private IndividualRecord unwrittenBestSoFar(final Iteration iteration) {
        if(steps) {
            return null;
        }

        iteration.getRanks()
                 .stream()
                 .map(Rank::getMembers)
                 .flatMap(List::stream)
                 .map(Individual::getId)
                 .forEach(writtenIndividuals::add);

        final Individual bestSoFar = iteration.getBestSoFar();
        if(bestSoFar == null) {
            return null;
        }

        final int bestId = bestSoFar.getId();
        final boolean isUnwritten = writtenIndividuals.add(bestId);
        if(!isUnwritten) {
            return null;
        }

        if(!(bestSoFar instanceof IndividualRecord record)) {
            throw new IllegalStateException("The best individual so far " + bestSoFar.getId() + " of iteration "
                                            + iteration.getNumber() + " is in no file of the memory model.");
        }

        return record;
    }

    /**
     * @return The version of this module, {@value #UNKNOWN_VERSION} if it has none (e.g. an
     *   unnamed module in unit tests).
     */
    private static String versionOfModule() {
        final ModuleDescriptor descriptor = MemoryModelWriter.class.getModule()
                                                                   .getDescriptor();
        if(descriptor == null) {
            return UNKNOWN_VERSION;
        }

        return descriptor.rawVersion()
                         .orElse(UNKNOWN_VERSION);
    }

    /**
     * Writes {@code execution-finished.json} and removes the folder for incomplete files.
     *   Does nothing if the run was not started or writing failed.
     */
    @Override
    public void write() {
        final boolean nothingToFinish = folder == null || failed;
        if(nothingToFinish) {
            return;
        }

        final Execution execution = recorder.getExecution();
        final ObjectNode document = json.toExecutionFinished(numberOfIterations, best, execution);

        try {
            folder.write(MemoryModelFormat.EXECUTION_FINISHED, document);
            folder.complete();
        } catch(final EvoalIOException e) {
            stopWriting(e);
        }
    }

    /**
     * @return The statistics writers in the order they are used: those of the problem, then
     *   those of the algorithm block (see {@code StatisticsFactory}).
     */
    private List<EObject> writersInUse() {
        final List<EObject> writers = new ArrayList<>();
        if(problemWriters != null) {
            writers.addAll(problemWriters);
        }
        if(algorithmWriters != null) {
            writers.addAll(algorithmWriters);
        }

        return writers;
    }
}
