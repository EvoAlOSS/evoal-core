package de.evoal.optimisation.main.statistics.memory;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import jakarta.enterprise.inject.Instance;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.impl.MinimalEObjectImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

import org.mockito.Mockito;
import org.mockito.invocation.InvocationOnMock;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.board.CoreBlackboardEntries;
import de.evoal.core.api.cdi.ComponentProducer;
import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.reproducibility.ReproducibilityProtocol;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;
import de.evoal.models.v202704.optimisation.execution.TerminationCriterion;
import de.evoal.models.v202704.optimisation.memory.Execution;
import de.evoal.models.v202704.optimisation.memory.Identity;
import de.evoal.models.v202704.optimisation.memory.IndividualRecord;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;
import de.evoal.models.v202704.optimisation.memory.MetricDefinition;
import de.evoal.models.v202704.optimisation.memory.MetricKind;
import de.evoal.models.v202704.optimisation.memory.MetricScope;
import de.evoal.models.v202704.optimisation.memory.MetricValueType;
import de.evoal.models.v202704.optimisation.memory.Mutation;
import de.evoal.models.v202704.optimisation.memory.UnorderedIterationStep;
import de.evoal.models.v202704.optimisation.model.Problem;

import de.evoal.optimisation.api.evaluation.EvaluationBudgetExhaustedException;
import de.evoal.optimisation.api.evaluation.EvaluationCount;
import de.evoal.optimisation.api.evaluation.EvaluationService;
import de.evoal.optimisation.api.evaluation.EvaluationSource;
import de.evoal.optimisation.api.events.RunEventDispatcher;
import de.evoal.optimisation.api.execution.EvaluationPosition;
import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.execution.MetricContributor;
import de.evoal.optimisation.api.fitness.Evaluation;
import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessComponent;
import de.evoal.optimisation.api.fitness.FitnessLayout;
import de.evoal.optimisation.api.fitness.Goal;
import de.evoal.optimisation.api.fitness.Goals;
import de.evoal.optimisation.api.model.IndividualIDGenerator;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.CurrentRun;
import de.evoal.optimisation.api.run.ExecutedStep;
import de.evoal.optimisation.api.run.IterationBudgetReporting;
import de.evoal.optimisation.api.run.Lineage;
import de.evoal.optimisation.api.run.OptimisationRun;
import de.evoal.optimisation.api.run.Population;
import de.evoal.optimisation.api.run.Progress;
import de.evoal.optimisation.api.run.RunLiterature;
import de.evoal.optimisation.api.run.RunParameters;
import de.evoal.optimisation.api.run.RunTimes;
import de.evoal.optimisation.api.run.RunTimesFixtures;
import de.evoal.optimisation.api.run.SearchProcedure;
import de.evoal.optimisation.api.statistics.writer.ModelToText;
import de.evoal.optimisation.main.evaluation.BestRecord;
import de.evoal.optimisation.main.fitness.RelativeDistance;

/**
 * The memory model writer ({@link MemoryModelWriter}): the files it writes for a run, their
 *   validity against the schemas, the final and the steps version of the iterations, the folder
 *   of a run of the evaluation setup, a folder that cannot be written and the checks and texts
 *   of the model-to-text transformations.
 */
public class MemoryModelWriterTest {
    /**
     * No violations of a schema.
     */
    private static final List<String> NONE = List.of();

    @TempDir
    private Path outputFolder;

    /**
     * The position of the run, stated by {@link #startRun}.
     */
    private EvaluationPosition position;

    private ExecutionRecorder recorder;

    /**
     * Starts the writer and adds iteration 0 with the start individual and iteration 1 with
     *   its mutation.
     */
    private static void addTwoIterations(final MemoryModelWriter writer) {
        writer.start();

        final IndividualRecord start = MemoryModels.individual(0, new double[] {1.0, 1.0}, 2.0);
        final Iteration first = MemoryModels.iteration(0, start);
        writer.add(first);

        final IndividualRecord neighbour = MemoryModels.individual(1, new double[] {0.5, 1.0}, 1.25);
        final Mutation mutation = MemoryFactory.eINSTANCE.createMutation();
        MemoryModels.relate(neighbour, mutation, start);
        final Iteration second = MemoryModels.iteration(1, neighbour);
        writer.add(second);
    }

    /**
     * @return Attributes of an algorithm without fitness steps that writes its steps if
     *   {@code writeSteps} is set.
     */
    private static AttributeHelper attributes(final Boolean writeSteps) {
        final List<EObject> noFitnessSteps = List.of();
        final AttributeHelper attributes = Mockito.mock(AttributeHelper.class);
        Mockito.when(attributes.lookup(Mockito.any(EObject.class), Mockito.eq("steps")))
               .thenReturn(writeSteps);
        Mockito.when(attributes.lookup(Mockito.any(EObject.class), Mockito.eq("fitness-pipeline")))
               .thenReturn(noFitnessSteps);

        return attributes;
    }

    /**
     * @return The names of the files and folders in the folder, sorted.
     */
    private static List<String> contentOf(final Path folder) throws IOException {
        try(final Stream<Path> paths = Files.list(folder)) {
            return paths.map(Path::getFileName)
                        .map(Path::toString)
                        .sorted()
                        .toList();
        }
    }

    @BeforeEach
    public void createRecorder() throws Exception {
        recorder = new ExecutionRecorder();

        @SuppressWarnings("unchecked")
        final Instance<MetricContributor> noContributors = Mockito.mock(Instance.class);
        final ReproducibilityProtocol reproducibility = new ReproducibilityProtocol();
        inject(recorder, "contributors", noContributors);
        inject(recorder, "reproducibility", reproducibility);
    }

    /**
     * @return A candidate with the search space values {@code x}, evaluated to {@code y}.
     */
    private static Candidate evaluated(final double[] x, final double y, final Lineage lineage) {
        final TypedEObject input = MemoryModels.input(x);
        final Evaluation evaluation = evaluation(y);

        return Candidate.evaluated(input, evaluation, lineage);
    }

    /**
     * @return An evaluation of the objective {@code y}, which is also the fitness and the
     *   minimised optimisation value.
     */
    private static Evaluation evaluation(final double y) {
        final FitnessComponent component = FitnessComponent.named("y:0");
        final List<FitnessComponent> components = List.of(component);
        final FitnessLayout layout = new FitnessLayout(components);
        final Fitness fitness = new Fitness(layout, new double[] {y});
        final TypedEObject output = MemoryModels.output(y);
        final MinimisedValue value = new MinimisedValue(y);

        return new Evaluation(output, fitness, value);
    }

    /**
     * @return The id of the individual of an iteration file.
     */
    private static int idOf(final JsonNode individual) {
        return individual.get("id")
                         .intValue();
    }

    /**
     * @return The ids of the individuals of an iteration file, in their order.
     */
    private static List<Integer> idsOf(final JsonNode individuals) {
        return individuals.valueStream()
                          .map(MemoryModelWriterTest::idOf)
                          .toList();
    }

    private static void inject(final Object target, final String name, final Object value) throws Exception {
        final Field field = target.getClass()
                                  .getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    /**
     * @return The numbers of the JSON array.
     */
    private static List<Integer> integersOf(final JsonNode array) {
        return array.valueStream()
                    .map(JsonNode::intValue)
                    .toList();
    }

    /**
     * @return The literature of a configuration with the keys.
     */
    static RunLiterature literature(final List<String> keys) {
        final RunLiterature literature = Mockito.mock(RunLiterature.class);
        Mockito.when(literature.keys())
               .thenReturn(keys);

        return literature;
    }

    /**
     * @return The content of the JSON file.
     */
    private static JsonNode readJson(final Path path) {
        final File file = path.toFile();

        return JsonMapper.builder()
                         .build()
                         .readTree(file);
    }

    /**
     * Starts a run whose execution has the metrics and fitness components of
     *   {@link MemoryModels#execution()}.
     */
    private void startRun(final EvaluationPosition position) {
        this.position = position;

        final Execution metrics = MemoryModels.execution();
        final List<MetricDefinition> definitions = metrics.getMetricDefinitions();
        final List<MetricDefinition> copiedDefinitions = List.copyOf(definitions);
        copiedDefinitions.forEach(recorder::define);
        recorder.recordExecutionMetric("evaluations.real.budget", 20);

        final Problem problem = MemoryModels.problem();
        final Goals goals = MemoryModels.goals(problem);
        final FitnessLayout layout = FitnessLayout.of(goals);
        recorder.defineFitness(layout);
        recorder.beginExecution();
    }

    /**
     * @return The value of the attribute that the invocation of
     *   {@link AttributeEvaluator#attributeToJava} names, read directly from the configuration.
     */
    private static Object valueOfAttribute(final InvocationOnMock invocation) {
        final EObject configuration = invocation.getArgument(0);
        final String name = invocation.getArgument(1);
        final EClass type = configuration.eClass();
        final EStructuralFeature feature = type.getEStructuralFeature(name);

        return configuration.eGet(feature);
    }

    private MemoryModelWriter writer(final File output) throws Exception {
        final EObject algorithm = MemoryModels.algorithmConfiguration();
        final EAnnotationHelper annotationHelper = new EAnnotationHelper();
        final AttributeHelper attributes = attributes(null);
        final AttributeEvaluator evaluator = Mockito.mock(AttributeEvaluator.class);
        final Problem goalProblem = MemoryModels.problem();
        final Goals goals = MemoryModels.goals(goalProblem);
        final List<String> keys = List.of("berger2024evoal", "harik1997learning");
        final RunLiterature literature = literature(keys);
        final RunParameters parameters = new RunParameters(0, output, position, null);
        final CurrentRun currentRun = CurrentRun.of(parameters);
        final Problem problem = MemoryModels.problem();
        final Configuration problemWriter = MemoryModels.configuration("memory-model");
        final List<Configuration> problemWriters = List.of(problemWriter);
        final RandomService randomService = RandomService.withSeed(42);

        final MemoryModelWriter writer = new MemoryModelWriter();
        inject(writer, "algorithm", algorithm);
        inject(writer, "annotationHelper", annotationHelper);
        inject(writer, "attributes", attributes);
        inject(writer, "evaluator", evaluator);
        inject(writer, "goals", goals);
        inject(writer, "literature", literature);
        inject(writer, "currentRun", currentRun);
        inject(writer, "problem", problem);
        inject(writer, "problemWriters", problemWriters);
        inject(writer, "randomService", randomService);
        inject(writer, "recorder", recorder);

        return writer;
    }

    /**
     * @return A writer for the output folder whose algorithm writes its steps if
     *   {@code writeSteps} is set, initialised with the algorithm configuration.
     */
    private MemoryModelWriter writerWithSteps(final boolean writeSteps) throws Exception {
        final File output = outputFolder.toFile();
        final MemoryModelWriter writer = writer(output);
        final AttributeHelper attributes = attributes(writeSteps);
        inject(writer, "attributes", attributes);

        final EObject configuration = MemoryModels.algorithmConfiguration();
        writer.init(configuration);

        return writer;
    }

    @Nested
    @DisplayName("given a single run")
    class SingleRun {
        private Path memoryModel;

        private MemoryModelWriter writer;

        @Test
        public void allFilesAreWrittenAndValid() throws Exception {
            // when
            addTwoIterations(writer);
            writer.write();

            // then
            final List<String> expectedFiles = List.of("execution-finished.json",
                                                       "execution-information.json",
                                                       "iteration-0.json",
                                                       "iteration-1.json");
            final List<String> files = contentOf(memoryModel);
            Assertions.assertEquals(expectedFiles, files);

            for(final String file : expectedFiles) {
                final Path path = memoryModel.resolve(file);
                final List<String> violations = MemoryModelSchemas.violationsOf(path);
                Assertions.assertEquals(NONE, violations);
            }
        }

        @Test
        public void anIterationBeforeTheStartIsRejected() {
            // given
            final IndividualRecord individual = MemoryModels.individual(0, new double[] {1.0, 1.0}, 2.0);
            final Iteration first = MemoryModels.iteration(0, individual);

            // when
            final Executable adding = () -> writer.add(first);

            // then
            Assertions.assertThrows(IllegalStateException.class, adding);
        }

        @Test
        public void aTargetGoalWithItsDistanceIsValid() throws Exception {
            // given
            final Configuration distance = MemoryModels.distance(2.0);
            final Problem problem = MemoryModels.targetProblem(1.0, distance);
            final EStructuralFeature objective = problem.getGoals()
                                                        .getFirst()
                                                        .getData();
            final Goal.Target goal = new Goal.Target(objective, 1.0, new RelativeDistance());
            final List<Goal> goalList = List.of(goal);
            final Goals goals = new Goals(goalList);
            inject(writer, "problem", problem);
            inject(writer, "goals", goals);

            final AttributeEvaluator evaluator = Mockito.mock(AttributeEvaluator.class);
            Mockito.when(evaluator.readAttribute(Mockito.any(), Mockito.any()))
                   .thenCallRealMethod();
            Mockito.when(evaluator.attributeToJava(Mockito.any(), Mockito.anyString(), Mockito.any()))
                   .thenAnswer(MemoryModelWriterTest::valueOfAttribute);
            inject(writer, "evaluator", evaluator);

            // when
            writer.start();

            // then
            final Path information = memoryModel.resolve("execution-information.json");
            final List<String> violations = MemoryModelSchemas.violationsOf(information);
            final String content = Files.readString(information);
            final boolean writesScale = content.contains("\"scale\" : 2.0");
            Assertions.assertEquals(NONE, violations);
            Assertions.assertTrue(writesScale);
        }

        @BeforeEach
        public void createWriter() throws Exception {
            startRun(null);
            final File output = outputFolder.toFile();
            writer = writer(output);
            memoryModel = outputFolder.resolve("memory-model");
        }

        @Test
        public void executionFinishedNamesTheBestOfTheLastIteration() throws Exception {
            // when
            addTwoIterations(writer);
            writer.write();

            // then
            final Path file = memoryModel.resolve("execution-finished.json");
            final String finished = Files.readString(file);
            final String expected = """
                    {
                      "formatVersion" : "2027.4.0",
                      "numberOfIterations" : 2,
                      "best" : [ 1 ],
                      "metrics" : {
                        "evaluations.real.budget" : 20
                      }
                    }
                    """;
            Assertions.assertEquals(expected, finished);
        }

        @Test
        public void filesOfAnEarlierExecutionAreDeleted() throws Exception {
            // given
            final Path incomplete = memoryModel.resolve(".incomplete");
            final Path earlierIteration = memoryModel.resolve("iteration-7.json");
            Files.createDirectories(incomplete);
            Files.writeString(earlierIteration, "{}");

            // when
            addTwoIterations(writer);
            writer.write();

            // then
            final boolean exists = Files.exists(earlierIteration);
            Assertions.assertFalse(exists);
        }

        @Test
        public void iterationsOutOfOrderAreRejected() {
            // given
            final IndividualRecord individual = MemoryModels.individual(0, new double[] {1.0, 1.0}, 2.0);
            final Iteration first = MemoryModels.iteration(0, individual);
            final IndividualRecord skippedIndividual = MemoryModels.individual(1, new double[] {0.0, 0.0}, 0.0);
            final Iteration skipped = MemoryModels.iteration(2, skippedIndividual);
            writer.start();
            writer.add(first);

            // when
            final Executable adding = () -> writer.add(skipped);

            // then
            Assertions.assertThrows(IllegalStateException.class, adding);
        }

        @Test
        public void overridesThatNoLoadAppliedAreNotDescribed() throws Exception {
            // given
            final Blackboard board = Mockito.mock(Blackboard.class);
            final List<String> given = List.of("/algorithm/'size-of-population' := 40");
            Mockito.when(board.getOrNull(CoreBlackboardEntries.OVERRIDES)).thenReturn(given);
            inject(writer, "board", board);

            // when
            writer.start();

            // then
            final Path information = memoryModel.resolve("execution-information.json");
            final JsonNode setup = readJson(information).get("setup");
            Assertions.assertFalse(setup.has("overrides"), setup.toString());
        }

        @Test
        public void theAppliedOverridesAreDescribedWithThePathsOfTheRunRecord() throws Exception {
            // given: an absolute path of the execution folder in a string literal
            final Path executionFolder = Path.of("").toAbsolutePath();
            final Path data = executionFolder.resolve("data.csv");
            final List<String> applied = List.of("/algorithm/'size-of-population' := 40",
                                                 "/problem/'file' := \"" + data + "\"");
            final Blackboard board = Mockito.mock(Blackboard.class);
            Mockito.when(board.getOrNull(CoreBlackboardEntries.APPLIED_OVERRIDES)).thenReturn(applied);
            inject(writer, "board", board);

            // when
            writer.start();

            // then
            final Path information = memoryModel.resolve("execution-information.json");
            final List<String> violations = MemoryModelSchemas.violationsOf(information);
            final JsonNode overrides = readJson(information).get("setup").get("overrides");
            final List<String> recorded = overrides.valueStream()
                                                   .map(JsonNode::asString)
                                                   .toList();
            Assertions.assertEquals(NONE, violations);
            Assertions.assertEquals(List.of("/algorithm/'size-of-population' := 40", "/problem/'file' := \"data.csv\""),
                                    recorded);
        }

        @Test
        public void theExecutionInformationListsTheLiteratureOfTheConfiguration() throws Exception {
            // when
            addTwoIterations(writer);
            writer.write();

            // then
            final Path file = memoryModel.resolve("execution-information.json");
            final JsonNode information = readJson(file);
            final String citations = information.get("citations")
                                                .toString();
            Assertions.assertEquals("[\"berger2024evoal\",\"harik1997learning\"]", citations);
        }

        @Test
        public void theRunIsDescribedWhenItStarts() throws Exception {
            // when
            writer.start();

            // then
            final List<String> expected = List.of(".incomplete", "execution-information.json");
            final List<String> files = contentOf(memoryModel);
            Assertions.assertEquals(expected, files);
        }

        @Test
        public void theWritersOfTheProblemAndTheAlgorithmAreDescribedInTheirOrder() throws Exception {
            // given
            final Configuration algorithmWriter = MemoryModels.configuration("metrics-per-iteration");
            final List<Configuration> algorithmWriters = List.of(algorithmWriter);
            inject(writer, "algorithmWriters", algorithmWriters);

            // when
            writer.start();

            // then
            final Path information = memoryModel.resolve("execution-information.json");
            final List<String> violations = MemoryModelSchemas.violationsOf(information);
            final String content = Files.readString(information);
            final String expected = """
                      "documentation" : [ {
                        "type" : "de.evoal.test.memory-model",
                        "attributes" : { }
                      }, {
                        "type" : "de.evoal.test.metrics-per-iteration",
                        "attributes" : { }
                      } ],
                    """;
            final boolean describesWriters = content.contains(expected);
            Assertions.assertEquals(NONE, violations);
            Assertions.assertTrue(describesWriters, content);
        }
    }

    @Nested
    @DisplayName("given an iteration with executed steps")
    class ExecutedSteps {
        private Path iterationFile;

        @Test
        public void theStepsAreNotWrittenByDefault() throws Exception {
            // when
            final String document = writeIteration(false);

            // then
            final boolean writesStep = document.contains("Initialization: sample");
            final boolean writesNoSteps = document.contains("\"steps\" : [ ]");
            Assertions.assertFalse(writesStep);
            Assertions.assertTrue(writesNoSteps);
        }

        @Test
        public void theStepsAreWrittenIfConfigured() throws Exception {
            // when
            final String document = writeIteration(true);

            // then
            final boolean writesStep = document.contains("\"description\" : \"Initialization: sample\"");
            final List<String> violations = MemoryModelSchemas.violationsOf(iterationFile);
            Assertions.assertTrue(writesStep);
            Assertions.assertEquals(NONE, violations);
        }

        /**
         * Writes iteration 0 with the step "Initialization: sample", with or without steps.
         */
        private String writeIteration(final boolean writeSteps) throws Exception {
            startRun(null);
            final MemoryModelWriter writer = writerWithSteps(writeSteps);

            final IndividualRecord individual = MemoryModels.individual(0, new double[] {1.0, 1.0}, 2.0);
            final Iteration iteration = MemoryModels.iteration(0, individual);
            final UnorderedIterationStep step = MemoryFactory.eINSTANCE.createUnorderedIterationStep();
            step.setDescription("Initialization: sample");
            iteration.getSteps().add(step);

            writer.start();
            writer.add(iteration);

            iterationFile = outputFolder.resolve("memory-model/iteration-0.json");

            return Files.readString(iterationFile);
        }
    }

    @Nested
    @DisplayName("given a best individual so far that is no member, e.g., a re-evaluated candidate that left the "
            + "population")
    class RetiredBestSoFar {
        private Path memoryModel;

        /**
         * The re-evaluation of {@link #start} in iteration 1, after which it left the population.
         */
        private final IndividualRecord reEvaluated = MemoryModels.individual(1, new double[] {1.0, 1.0}, 0.5);

        private final IndividualRecord start = MemoryModels.individual(0, new double[] {1.0, 1.0}, 2.0);

        /**
         * @return The ids of the individuals of the iteration file, in their order.
         */
        private List<Integer> idsOfIndividuals(final int number) {
            final JsonNode file = iterationFile(number);
            final JsonNode individuals = file.get("individuals");

            return idsOf(individuals);
        }

        private JsonNode iterationFile(final int number) {
            final Path file = memoryModel.resolve("iteration-" + number + ".json");

            return readJson(file);
        }

        @Test
        public void theFinalVersionWritesItOnceAfterTheMembersOfTheFirstIterationThatNamesIt() throws Exception {
            // when
            writeIterations(false);

            // then
            final List<Integer> idsOfFirst = idsOfIndividuals(0);
            final List<Integer> idsOfSecond = idsOfIndividuals(1);
            final List<Integer> idsOfThird = idsOfIndividuals(2);
            final int bestSoFar = iterationFile(2).get("bestSoFar")
                                                  .intValue();
            final List<Integer> membersOfFirst = List.of(0);
            final List<Integer> memberThenBestOfSecond = List.of(2, 1);
            final List<Integer> membersOfThird = List.of(3);
            Assertions.assertEquals(membersOfFirst, idsOfFirst);
            Assertions.assertEquals(memberThenBestOfSecond, idsOfSecond);
            Assertions.assertEquals(membersOfThird, idsOfThird);
            Assertions.assertEquals(1, bestSoFar);

            final JsonNode second = iterationFile(1);
            final int target = second.get("individuals")
                                     .get(1)
                                     .get("relationships")
                                     .get(0)
                                     .get("targets")
                                     .get(0)
                                     .intValue();
            final JsonNode members = second.get("ranks")
                                           .get(0)
                                           .get("members");
            final List<Integer> memberIds = integersOf(members);
            final List<Integer> expectedMembers = List.of(2);
            Assertions.assertEquals(0, target);
            Assertions.assertEquals(expectedMembers, memberIds);

            for(int number = 0; number < 3; ++number) {
                final Path file = memoryModel.resolve("iteration-" + number + ".json");
                final List<String> violations = MemoryModelSchemas.violationsOf(file);
                Assertions.assertEquals(NONE, violations);
            }
        }

        @Test
        public void theStepsVersionLeavesItToTheSteps() throws Exception {
            // when
            writeIterations(true);

            // then
            final List<Integer> idsOfSecond = idsOfIndividuals(1);
            final List<Integer> membersOfSecond = List.of(2);
            Assertions.assertEquals(membersOfSecond, idsOfSecond);
        }

        /**
         * Writes iteration 0 with the member {@link #start}, and iterations 1 and 2 with other
         *   members and {@link #reEvaluated} as the best so far.
         */
        private void writeIterations(final boolean writeSteps) throws Exception {
            startRun(null);
            final MemoryModelWriter writer = writerWithSteps(writeSteps);
            memoryModel = outputFolder.resolve("memory-model");

            final Identity identity = MemoryFactory.eINSTANCE.createIdentity();
            MemoryModels.relate(reEvaluated, identity, start);

            writer.start();
            final Iteration first = MemoryModels.iteration(0, start);
            first.setBestSoFar(start);
            writer.add(first);

            final IndividualRecord secondMember = MemoryModels.individual(2, new double[] {0.5, 1.0}, 1.25);
            final Iteration second = MemoryModels.iteration(1, secondMember);
            second.setBestSoFar(reEvaluated);
            writer.add(second);

            final IndividualRecord thirdMember = MemoryModels.individual(3, new double[] {0.5, 0.5}, 1.0);
            final Iteration third = MemoryModels.iteration(2, thirdMember);
            third.setBestSoFar(reEvaluated);
            writer.add(third);
        }
    }

    @Nested
    @DisplayName("given an EA-like iteration that an exhausted budget interrupts while the offspring are evaluated")
    class InterruptedIteration {
        /**
         * 2026-12-28T10:00:00Z in milliseconds since 1970-01-01T00:00:00Z.
         */
        private static final long START = 1_798_452_000_000L;

        private Path memoryModel;

        /**
         * The nanoseconds of the monotonic source, one millisecond more at every read.
         */
        private long nanoseconds;

        /**
         * @return The ids of the individuals of the iteration file, in their order.
         */
        private List<Integer> idsOfIndividuals(final int number) {
            final JsonNode file = iterationFile(number);
            final JsonNode individuals = file.get("individuals");

            return idsOf(individuals);
        }

        /**
         * @return The definition of the iteration metric that marks an interrupted iteration, as the evaluation
         *   service defines it with a budget of the policy {@code cut-off}.
         */
        private static MetricDefinition interruptedDefinition() {
            final MetricDefinition definition = MemoryFactory.eINSTANCE.createMetricDefinition();
            definition.setName(EvaluationService.INTERRUPTED_METRIC);
            definition.setKind(MetricKind.MEASURE);
            definition.setValueType(MetricValueType.INTEGER);
            definition.setScope(MetricScope.ITERATION);
            definition.setDescription("The iteration an exhausted budget interrupted.");

            return definition;
        }

        /**
         * @return The content of the iteration file.
         */
        private JsonNode iterationFile(final int number) {
            final Path file = memoryModel.resolve("iteration-" + number + ".json");

            return readJson(file);
        }

        /**
         * @return The next nanoseconds of the monotonic source.
         */
        private long nextNanoseconds() {
            nanoseconds += 1_000_000L;

            return nanoseconds;
        }

        /**
         * Runs iteration 0 with the members a = 2 and b = 1.25 (ids 0, 1) and iteration 1, which
         *   selects the survivors of a and b (ids 2, 3), recombines them into r (id 4) and
         *   mutates r into m = 0.5 (id 5), the best so far, before the budget runs out. The
         *   ranks of iteration 1 hold the survivors. The recorder of the run is real, its only
         *   contributor is the times of the run, whose clock starts at {@link #START} and moves one
         *   millisecond at every read.
         */
        private void run(final boolean writeSteps) throws Exception {
            final RunTimes times = RunTimesFixtures.times(START, this::nextNanoseconds);
            RunTimesFixtures.defineContributions(recorder, times);
            final MetricDefinition interrupted = interruptedDefinition();
            recorder.define(interrupted);

            startRun(null);
            final MemoryModelWriter writer = writerWithSteps(writeSteps);
            memoryModel = outputFolder.resolve("memory-model");

            final RunEventDispatcher events = new RunEventDispatcher(recorder, times);
            final IndividualIDGenerator ids = new IndividualIDGenerator();
            final OptimisationRun kernel = new OptimisationRun(events, ids, recorder, writer, BestRecord.INSTANCE);

            final TerminationCriterion criterion = Mockito.mock(TerminationCriterion.class);
            Mockito.when(criterion.shouldContinue(Mockito.any()))
                   .thenReturn(true);

            final InterruptedProcedure procedure = new InterruptedProcedure();
            kernel.execute(criterion, procedure);
        }

        @Test
        public void theFinalVersionHoldsTheCutOffBestSoFarRelatedToThePreviousIteration() throws Exception {
            // when
            run(false);

            // then
            final List<Integer> ids = idsOfIndividuals(1);
            final List<Integer> membersInRankOrderThenBest = List.of(3, 2, 5);
            final int bestSoFar = iterationFile(1).get("bestSoFar")
                                                  .intValue();
            final List<Integer> unwritten = unwrittenTargets();
            final boolean allTargetsWritten = unwritten.isEmpty();
            final JsonNode targetNodes = iterationFile(1).get("individuals")
                                                         .get(2)
                                                         .get("relationships")
                                                         .get(0)
                                                         .get("targets");
            final List<Integer> targets = integersOf(targetNodes);
            final List<Integer> individualsOfAAndB = List.of(0, 1);
            Assertions.assertEquals(membersInRankOrderThenBest, ids);
            Assertions.assertEquals(5, bestSoFar);
            Assertions.assertTrue(allTargetsWritten);
            Assertions.assertEquals(individualsOfAAndB, targets);
        }

        @Test
        public void theInterruptedIterationIsMarkedAndBothFilesAreValid() throws Exception {
            // when
            run(false);

            // then
            final JsonNode firstMark = iterationFile(0).get("metrics")
                                                       .get("interrupted");
            final int secondMark = iterationFile(1).get("metrics")
                                                   .get("interrupted")
                                                   .intValue();
            Assertions.assertNull(firstMark);
            Assertions.assertEquals(1, secondMark);

            for(int number = 0; number < 2; ++number) {
                final Path file = memoryModel.resolve("iteration-" + number + ".json");
                final List<String> violations = MemoryModelSchemas.violationsOf(file);
                final boolean valid = violations.isEmpty();
                Assertions.assertTrue(valid);
            }
        }

        @Test
        public void theFilesHoldTheTimesAsIntegersAndAreValid() throws Exception {
            // when
            run(false);

            // then
            final Path information = memoryModel.resolve("execution-information.json");
            final Path finished = memoryModel.resolve("execution-finished.json");
            final JsonNode startAtTheStart = readJson(information).get("metrics")
                                                                  .get(RunTimes.RUN_START);
            final JsonNode finishedMetrics = readJson(finished).get("metrics");
            final JsonNode startAtTheEnd = finishedMetrics.get(RunTimes.RUN_START);
            final JsonNode endOfTheRun = finishedMetrics.get(RunTimes.RUN_END);
            final JsonNode endOfIterationZero = iterationFile(0).get("metrics")
                                                                .get(RunTimes.ITERATION_END);
            final JsonNode endOfTheInterruptedIteration = iterationFile(1).get("metrics")
                                                                          .get(RunTimes.ITERATION_END);
            final List<JsonNode> times = List.of(startAtTheStart, endOfIterationZero, endOfTheInterruptedIteration,
                                                 startAtTheEnd, endOfTheRun);
            final boolean allIntegers = times.stream()
                                             .allMatch(JsonNode::isIntegralNumber);
            final List<Long> values = times.stream()
                                           .map(JsonNode::longValue)
                                           .toList();
            final List<Long> expectedValues = List.of(START, START + 1, START + 2, START, START + 3);
            Assertions.assertTrue(allIntegers, times::toString);
            Assertions.assertEquals(expectedValues, values);

            final List<Path> files = List.of(information, memoryModel.resolve("iteration-0.json"),
                                             memoryModel.resolve("iteration-1.json"), finished);
            for(final Path file : files) {
                final List<String> violations = MemoryModelSchemas.violationsOf(file);
                Assertions.assertEquals(NONE, violations, file::toString);
            }
        }

        @Test
        public void theStepsVersionHoldsEveryCandidateOfTheSteps() throws Exception {
            // when
            run(true);

            // then
            final List<Integer> ids = idsOfIndividuals(1);
            final List<Integer> outputsOfTheSteps = List.of(2, 3, 4, 5);
            final int bestSoFar = iterationFile(1).get("bestSoFar")
                                                  .intValue();
            final List<Integer> unwritten = unwrittenTargets();
            final boolean allTargetsWritten = unwritten.isEmpty();
            Assertions.assertEquals(outputsOfTheSteps, ids);
            Assertions.assertEquals(5, bestSoFar);
            Assertions.assertTrue(allTargetsWritten);
        }

        /**
         * @return The ids of the relationship targets in the iteration files that no file up to
         *   the target's one contains, in file order.
         */
        private List<Integer> unwrittenTargets() {
            final Set<Integer> written = new HashSet<>();
            final List<Integer> unwritten = new ArrayList<>();

            for(int number = 0; number < 2; ++number) {
                final JsonNode individuals = iterationFile(number).get("individuals");
                final List<Integer> ids = idsOf(individuals);
                written.addAll(ids);

                individuals.valueStream()
                           .flatMap(individual -> individual.get("relationships").valueStream())
                           .flatMap(relationship -> relationship.get("targets").valueStream())
                           .map(JsonNode::intValue)
                           .filter(target -> !written.contains(target))
                           .forEach(unwritten::add);
            }

            return unwritten;
        }
    }

    @Nested
    @DisplayName("given a run that states its plan in the execution metrics")
    class RunWithPlan {
        private Path memoryModel;

        private MemoryModelWriter writer;

        @Test
        public void aRunWithoutAMaximumWritesEmptyMetricsAndIsValid() throws Exception {
            // given
            startRunWithPlan(false);

            // when
            writer.start();

            // then
            final Path information = memoryModel.resolve("execution-information.json");
            final String content = Files.readString(information);
            final boolean writesEmptyMetrics = content.contains("\"metrics\" : { }");
            final List<String> violations = MemoryModelSchemas.violationsOf(information);
            Assertions.assertTrue(writesEmptyMetrics, content);
            Assertions.assertEquals(NONE, violations);
        }

        @BeforeEach
        public void createWriter() throws Exception {
            final File output = outputFolder.toFile();
            writer = writer(output);
            memoryModel = outputFolder.resolve("memory-model");
        }

        /**
         * Starts a run with the four plan metrics, as the termination criterion of the run defines them, and
         *   with {@code withValues} the iteration maximum 10 and the budget of 20 real evaluations.
         */
        private void startRunWithPlan(final boolean withValues) {
            final MetricDefinition iterationBudget = IterationBudgetReporting.budgetDefinition();
            recorder.define(iterationBudget);
            for(final EvaluationCount counted : EvaluationCount.values()) {
                final MetricDefinition budget = counted.toBudgetDefinition();
                recorder.define(budget);
            }

            if(withValues) {
                recorder.recordExecutionMetric("evaluations.real.budget", 20L);
                recorder.recordExecutionMetric(IterationBudgetReporting.METRIC_NAME, 10L);
            }

            final Problem problem = MemoryModels.problem();
            final Goals goals = MemoryModels.goals(problem);
            final FitnessLayout layout = FitnessLayout.of(goals);
            recorder.defineFitness(layout);
            recorder.beginExecution();
        }

        @Test
        public void theExecutionInformationHasThePlanValuesRightAfterTheDefinitionsAndIsValid() throws Exception {
            // given
            startRunWithPlan(true);

            // when
            writer.start();

            // then
            final Path information = memoryModel.resolve("execution-information.json");
            final String content = Files.readString(information);
            final String metrics = readJson(information).get("metrics")
                                                        .toString();
            final boolean metricsFollowTheDefinitions = content.contains("} ],\n  \"metrics\" : {");
            final List<String> violations = MemoryModelSchemas.violationsOf(information);
            Assertions.assertEquals("{\"evaluations.real.budget\":20,\"iterations.budget\":10}", metrics);
            Assertions.assertTrue(metricsFollowTheDefinitions, content);
            Assertions.assertEquals(NONE, violations);
        }

        @Test
        public void theFinishedExecutionHasThePlanValues() throws Exception {
            // given
            startRunWithPlan(true);

            // when
            addTwoIterations(writer);
            writer.write();

            // then
            final Path finished = memoryModel.resolve("execution-finished.json");
            final String metrics = readJson(finished).get("metrics")
                                                     .toString();
            final List<String> violations = MemoryModelSchemas.violationsOf(finished);
            Assertions.assertEquals("{\"evaluations.real.budget\":20,\"iterations.budget\":10}", metrics);
            Assertions.assertEquals(NONE, violations);
        }
    }

    @Nested
    @DisplayName("given a run of the evaluation setup with target points")
    class EvaluationSetup {
        private void run(final EvaluationPosition runPosition) throws Exception {
            createRecorder();
            startRun(runPosition);
            final File output = outputFolder.toFile();
            final MemoryModelWriter writer = writer(output);
            addTwoIterations(writer);
            writer.write();
        }

        @Test
        public void aSmallerEvaluationLeavesNoFoldersOfALargerOneBeforeIt() throws Exception {
            // given
            for(int target = 0; target < 2; target++) {
                for(int repetition = 0; repetition < 3; repetition++) {
                    run(EvaluationPosition.withTarget(repetition, 3, target, 2));
                }
            }

            // when
            run(EvaluationPosition.withoutTarget(0, 2));
            run(EvaluationPosition.withoutTarget(1, 2));

            // then
            final Path memoryModel = outputFolder.resolve("memory-model");
            final List<String> folders = contentOf(memoryModel);
            Assertions.assertEquals(List.of("repetition-0", "repetition-1"), folders);
        }

        @Test
        public void theRunHasItsOwnFolder() throws Exception {
            // given
            final EvaluationPosition runPosition = EvaluationPosition.withTarget(3, 10, 1, 2);
            startRun(runPosition);
            final File output = outputFolder.toFile();
            final MemoryModelWriter writer = writer(output);

            // when
            addTwoIterations(writer);
            writer.write();

            // then
            final Path runFolder = outputFolder.resolve("memory-model/target-1/repetition-3");
            final Path finished = runFolder.resolve("execution-finished.json");
            final boolean exists = Files.exists(finished);
            Assertions.assertTrue(exists);
        }
    }

    @Nested
    @DisplayName("given an output folder that cannot be written")
    class UnwritableOutput {
        @Test
        public void theRunContinuesWithoutMemoryModel() throws Exception {
            // given
            startRun(null);
            final Path blocked = outputFolder.resolve("blocked");
            Files.writeString(blocked, "a file, not a folder");
            final File output = blocked.toFile();
            final MemoryModelWriter writer = writer(output);

            // when
            final Executable writing = () -> {
                addTwoIterations(writer);
                writer.write();
            };

            // then
            Assertions.assertDoesNotThrow(writing);

            final List<String> files = contentOf(outputFolder);
            final List<String> onlyTheBlockingFile = List.of("blocked");
            Assertions.assertEquals(onlyTheBlockingFile, files);
        }
    }

    @Nested
    @DisplayName("given model-to-text transformations of the data of a search space with a model")
    class Texts {
        private final ComponentProducer producer = Mockito.mock(ComponentProducer.class);

        private Space searchSpace;

        private EReference tree;

        private EClass nodeClass;

        private MemoryModelWriter writer;

        /**
         * @return The writer configuration whose {@code texts} are transformations of the data.
         */
        private EObject configurationWithTexts(final AttributeHelper attributes, final String... data) {
            final List<Configuration> configurations = new ArrayList<>();
            for(final String name : data) {
                final Configuration transformation = MemoryModels.configuration("text-template");
                final EStructuralFeature feature = searchSpace.find(name)
                                                              .orElseGet(() -> unknownData(name));
                Mockito.when(attributes.lookup(transformation, "model"))
                       .thenReturn(feature);
                configurations.add(transformation);
            }

            final EObject configuration = MemoryModels.configuration("memory-model");
            Mockito.when(attributes.lookup(configuration, "texts"))
                   .thenReturn(configurations);

            return configuration;
        }

        @BeforeEach
        public void createWriter() throws Exception {
            startRun(null);
            final File output = outputFolder.toFile();
            writer = writer(output);

            final EPackage modelPackage = EcoreFactory.eINSTANCE.createEPackage();
            modelPackage.setName("texts");
            modelPackage.setNsURI("http://evoal.de/test/texts");
            nodeClass = EcoreFactory.eINSTANCE.createEClass();
            nodeClass.setName("Node");
            final EAttribute label = EcoreFactory.eINSTANCE.createEAttribute();
            label.setName("label");
            label.setEType(EcorePackage.Literals.ESTRING);
            nodeClass.getEStructuralFeatures().add(label);
            modelPackage.getEClassifiers().add(nodeClass);

            tree = EcoreFactory.eINSTANCE.createEReference();
            tree.setName("tree");
            tree.setContainment(true);
            tree.setEType(nodeClass);
            final EAttribute number = EcoreFactory.eINSTANCE.createEAttribute();
            number.setName("x");
            number.setEType(EcorePackage.Literals.EDOUBLE);

            final EClass space = EcoreFactory.eINSTANCE.createEClass();
            space.setName("Space");
            space.getEStructuralFeatures().add(tree);
            space.getEStructuralFeatures().add(number);
            final EPackage spacePackage = EcoreFactory.eINSTANCE.createEPackage();
            spacePackage.getEClassifiers().add(space);
            searchSpace = new Space(space);

            inject(writer, "producer", producer);
            inject(writer, "searchSpace", searchSpace);
        }

        /**
         * @return An individual whose tree has the label.
         */
        private IndividualRecord individual(final int id, final String label) {
            final EObject node = EcoreUtil.create(nodeClass);
            final EStructuralFeature labelFeature = nodeClass.getEStructuralFeature("label");
            node.eSet(labelFeature, label);
            final TypedEObject input = searchSpace.newEObject();
            input.eSet(tree, node);

            final IndividualRecord individual = MemoryModels.individual(id, new double[0], 1.0);
            individual.setInput(input);

            return individual;
        }

        /**
         * @return The message of the exception that {@code init} throws for the configuration.
         */
        private String initFailure(final String... data) throws Exception {
            final AttributeHelper attributes = attributes(null);
            final EObject configuration = configurationWithTexts(attributes, data);
            inject(writer, "attributes", attributes);

            final Executable initialising = () -> writer.init(configuration);
            final IllegalArgumentException error = Assertions.assertThrows(IllegalArgumentException.class,
                                                                           initialising);

            return error.getMessage();
        }

        @Test
        public void aDataWithTwoTransformationsIsRejected() throws Exception {
            // when
            final String message = initFailure("tree", "tree");

            // then
            final boolean namesTheWriter = message.contains("'memory-model'");
            final boolean namesTheData = message.contains("'tree'");
            final boolean namesTheType = message.contains("text-template");
            Assertions.assertTrue(namesTheWriter, message);
            Assertions.assertTrue(namesTheData, message);
            Assertions.assertTrue(namesTheType, message);
        }

        @Test
        public void anUnknownDataIsRejected() throws Exception {
            // when
            final String message = initFailure("unknown");

            // then
            final boolean namesTheWriter = message.contains("'memory-model'");
            final boolean namesTheData = message.contains("'unknown'");
            final boolean namesTheType = message.contains("text-template");
            Assertions.assertTrue(namesTheWriter, message);
            Assertions.assertTrue(namesTheData, message);
            Assertions.assertTrue(namesTheType, message);
        }

        @Test
        public void anUnstructuredDataIsRejected() throws Exception {
            // when
            final String message = initFailure("x");

            // then
            final boolean namesTheWriter = message.contains("'memory-model'");
            final boolean namesTheData = message.contains("'x'");
            final boolean namesTheType = message.contains("text-template");
            Assertions.assertTrue(namesTheWriter, message);
            Assertions.assertTrue(namesTheData, message);
            Assertions.assertTrue(namesTheType, message);
        }

        @Test
        public void theTextsOfTheTransformationAreWrittenAndValid() throws Exception {
            // given
            final EStructuralFeature labelFeature = nodeClass.getEStructuralFeature("label");
            final ModelToText labels = model -> "node " + model.eGet(labelFeature);
            Mockito.when(producer.create(Mockito.eq(ModelToText.class), Mockito.any()))
                   .thenReturn(labels);
            final AttributeHelper attributes = attributes(null);
            final EObject configuration = configurationWithTexts(attributes, "tree");
            inject(writer, "attributes", attributes);
            writer.init(configuration);

            // when
            writer.start();
            final IndividualRecord individual = individual(0, "a");
            final Iteration iteration = MemoryModels.iteration(0, individual);
            writer.add(iteration);

            // then
            final Path file = outputFolder.resolve("memory-model/iteration-0.json");
            final JsonNode document = readJson(file);
            final String texts = document.get("individuals")
                                         .get(0)
                                         .get("texts")
                                         .toString();
            Assertions.assertEquals("{\"tree\":\"node a\"}", texts);

            final List<String> violations = MemoryModelSchemas.violationsOf(file);
            Assertions.assertEquals(NONE, violations);
        }

        @Test
        public void withoutTransformationsNoneIsCreatedAndNoTextIsWritten() throws Exception {
            // given
            final AttributeHelper attributes = attributes(null);
            final EObject configuration = configurationWithTexts(attributes);
            inject(writer, "attributes", attributes);
            writer.init(configuration);

            // when
            writer.start();
            final IndividualRecord individual = individual(0, "a");
            final Iteration iteration = MemoryModels.iteration(0, individual);
            writer.add(iteration);

            // then
            Mockito.verifyNoInteractions(producer);
            final Path file = outputFolder.resolve("memory-model/iteration-0.json");
            final JsonNode document = readJson(file);
            final boolean hasTexts = document.get("individuals")
                                             .get(0)
                                             .has("texts");
            Assertions.assertFalse(hasTexts);
        }

        /**
         * @return A data that is not in the search space.
         */
        private EStructuralFeature unknownData(final String name) {
            final EAttribute unknown = EcoreFactory.eINSTANCE.createEAttribute();
            unknown.setName(name);
            unknown.setEType(EcorePackage.Literals.EDOUBLE);

            return unknown;
        }
    }

    /**
     * The procedure of {@link InterruptedIteration}: an EA-like iteration 1 that the budget
     *   interrupts after the first child is evaluated.
     */
    private static final class InterruptedProcedure implements SearchProcedure {
        private List<Candidate> members = List.of();

        private List<ExecutedStep> steps = List.of();

        @Override
        public void initialise(final RunEventDispatcher events) {
            final Candidate a = evaluated(new double[] {1.0, 1.0}, 2.0, Lineage.NONE);
            final Candidate b = evaluated(new double[] {0.5, 1.0}, 1.25, Lineage.NONE);
            members = List.of(a, b);

            final ExecutedStep sample = new ExecutedStep("Initialization", "sample", members);
            steps = List.of(sample);
        }

        @Override
        public Progress iterate(final int iteration) {
            final Candidate parentA = members.get(0)
                                             .survivor();
            final Candidate parentB = members.get(1)
                                             .survivor();
            final List<Candidate> parents = List.of(parentA, parentB);

            final TypedEObject recombinedInput = MemoryModels.input(new double[] {0.75, 1.0});
            final Lineage recombination = Lineage.recombination(parents);
            final Candidate recombined = new Candidate(recombinedInput, recombination);

            final TypedEObject mutatedInput = MemoryModels.input(new double[] {0.5, 0.5});
            final Lineage recombinationOfMutated = Lineage.recombination(parents);
            final Lineage mutation = Lineage.mutation(recombined);
            final Candidate mutated = new Candidate(mutatedInput, recombinationOfMutated, mutation);
            final Evaluation evaluation = evaluation(0.5);
            mutated.evaluate(evaluation);

            final List<Candidate> recombinedChildren = List.of(recombined);
            final List<Candidate> mutatedChildren = List.of(mutated);
            final ExecutedStep selection = new ExecutedStep("Selection", "select", parents);
            final ExecutedStep recombining = new ExecutedStep("Adaption", "recombine", recombinedChildren);
            final ExecutedStep mutating = new ExecutedStep("Adaption", "mutate", mutatedChildren);
            final ExecutedStep evaluating = new ExecutedStep("FitnessCalculation", "evaluate", mutatedChildren);

            members = parents;
            steps = List.of(selection, recombining, mutating, evaluating);

            throw new EvaluationBudgetExhaustedException(EvaluationSource.REAL, 5);
        }

        @Override
        public Population population() {
            final List<Integer> firstRank = List.of(1);
            final List<Integer> secondRank = List.of(0);
            final List<List<Integer>> ranks = List.of(firstRank, secondRank);

            return new Population(members, ranks, steps);
        }
    }

    /**
     * A minimised optimisation value with a single number: smaller values are better.
     */
    private static final class MinimisedValue extends MinimalEObjectImpl.Container implements OptimisationValue {
        private final double value;

        private MinimisedValue(final double value) {
            this.value = value;
        }

        @Override
        public int compareTo(final OptimisationValue other) {
            return Double.compare(((MinimisedValue) other).value, value);
        }

        @Override
        public boolean isBetter(final OptimisationValue other) {
            return compareTo(other) > 0;
        }

        @Override
        public boolean isEqual(final OptimisationValue other) {
            return compareTo(other) == 0;
        }

        @Override
        public boolean isWorse(final OptimisationValue other) {
            return compareTo(other) < 0;
        }

        @Override
        public TypedEObject toOptimisationSpace() {
            return null;
        }

        @Override
        public List<Object> toStatistics() {
            return List.of(value);
        }
    }
}
