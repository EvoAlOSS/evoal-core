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

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.impl.MinimalEObjectImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.mockito.Mockito;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import de.evoal.core.api.reproducibility.ReproducibilityProtocol;
import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.api.random.RandomService;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;
import de.evoal.models.v202704.optimisation.execution.TerminationCriterion;
import de.evoal.models.v202704.optimisation.memory.Execution;
import de.evoal.models.v202704.optimisation.memory.Identity;
import de.evoal.models.v202704.optimisation.memory.IndividualRecord;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.Mutation;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;
import de.evoal.models.v202704.optimisation.memory.UnorderedIterationStep;
import de.evoal.models.v202704.optimisation.model.Problem;

import de.evoal.optimisation.api.evaluation.EvaluationBudgetExhaustedException;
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
import de.evoal.optimisation.api.run.Lineage;
import de.evoal.optimisation.api.run.OptimisationRun;
import de.evoal.optimisation.api.run.Population;
import de.evoal.optimisation.api.run.Progress;
import de.evoal.optimisation.api.run.RunLiterature;
import de.evoal.optimisation.api.run.RunParameters;
import de.evoal.optimisation.api.run.SearchProcedure;
import de.evoal.optimisation.main.evaluation.BestRecord;
import de.evoal.optimisation.main.fitness.RelativeDistance;

public class MemoryModelWriterTest {
    @TempDir
    private Path outputFolder;

    private ExecutionRecorder recorder;

    /**
     * @return The names of the files and folders in the folder, sorted.
     */
    private static List<String> contentOf(final Path folder) throws IOException {
        try(Stream<Path> paths = Files.list(folder)) {
            return paths.map(Path::getFileName)
                        .map(Path::toString)
                        .sorted()
                        .toList();
        }
    }

    /**
     * The position of the run, stated by {@link #startRun}.
     */
    private EvaluationPosition position;

    @BeforeEach
    public void createRecorder() throws Exception {
        recorder = new ExecutionRecorder();

        @SuppressWarnings("unchecked")
        final Instance<MetricContributor> noContributors = Mockito.mock(Instance.class);
        inject(recorder, "contributors", noContributors);
        inject(recorder, "reproducibility", new ReproducibilityProtocol());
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

    private static void inject(final Object target, final String name, final Object value) throws Exception {
        final Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    /**
     * Starts a run whose execution has the metrics and fitness components of
     *   {@link MemoryModels#execution()}.
     */
    private void startRun(final EvaluationPosition position) {
        this.position = position;

        final Execution metrics = MemoryModels.execution();
        List.copyOf(metrics.getMetricDefinitions())
            .forEach(recorder::define);
        recorder.recordExecutionMetric("evaluations.real.budget", 20);
        recorder.defineFitness(FitnessLayout.of(MemoryModels.goals(MemoryModels.problem())));
        recorder.beginExecution();
    }

    /**
     * @return Attributes of an algorithm without fitness steps that writes its steps if
     *   {@code writeSteps} is set.
     */
    private static AttributeHelper attributes(final Boolean writeSteps) {
        final AttributeHelper attributes = Mockito.mock(AttributeHelper.class);
        Mockito.when(attributes.lookup(Mockito.any(EObject.class), Mockito.eq("steps"))).thenReturn(writeSteps);
        Mockito.when(attributes.lookup(Mockito.any(EObject.class), Mockito.eq("fitness-pipeline"))).thenReturn(List.of());

        return attributes;
    }

    /**
     * @return The literature of a configuration with the keys.
     */
    static RunLiterature literature(final List<String> keys) {
        final RunLiterature literature = Mockito.mock(RunLiterature.class);
        Mockito.when(literature.keys()).thenReturn(keys);

        return literature;
    }

    private MemoryModelWriter writer(final File output) throws Exception {
        final MemoryModelWriter writer = new MemoryModelWriter();
        inject(writer, "algorithm", MemoryModels.algorithmConfiguration());
        inject(writer, "annotationHelper", new EAnnotationHelper());
        inject(writer, "attributes", attributes(null));
        inject(writer, "evaluator", Mockito.mock(AttributeEvaluator.class));
        inject(writer, "goals", MemoryModels.goals(MemoryModels.problem()));
        inject(writer, "literature", literature(List.of("berger2024evoal", "harik1996learning")));
        inject(writer, "currentRun", CurrentRun.of(new RunParameters(0, output, position, null)));
        inject(writer, "problem", MemoryModels.problem());
        inject(writer, "problemWriters", List.of(MemoryModels.configuration("memory-model")));
        inject(writer, "randomService", RandomService.withSeed(42));
        inject(writer, "recorder", recorder);

        return writer;
    }

    /**
     * Starts the writer and adds iteration 0 with the start individual and iteration 1 with
     *   its mutation.
     */
    private static void addTwoIterations(final MemoryModelWriter writer) {
        writer.start();

        final IndividualRecord start = MemoryModels.individual(0, new double[] {1.0, 1.0}, 2.0);
        writer.add(MemoryModels.iteration(0, start));

        final IndividualRecord neighbour = MemoryModels.individual(1, new double[] {0.5, 1.0}, 1.25);
        final Mutation mutation = MemoryFactory.eINSTANCE.createMutation();
        MemoryModels.relate(neighbour, mutation, start);
        writer.add(MemoryModels.iteration(1, neighbour));
    }

    @Nested
    @DisplayName("given a single run")
    class SingleRun {
        private Path memoryModel;

        private MemoryModelWriter writer;

        @BeforeEach
        public void createWriter() throws Exception {
            startRun(null);
            writer = writer(outputFolder.toFile());
            memoryModel = outputFolder.resolve("memory-model");
        }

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
            Assertions.assertEquals(expectedFiles, contentOf(memoryModel));

            for(final String file : expectedFiles) {
                final Path path = memoryModel.resolve(file);
                Assertions.assertEquals(List.of(), MemoryModelSchemas.violationsOf(path));
            }
        }

        @Test
        public void theExecutionInformationListsTheLiteratureOfTheConfiguration() throws Exception {
            // when
            addTwoIterations(writer);
            writer.write();

            // then
            final JsonNode information = JsonMapper.builder().build()
                                                   .readTree(memoryModel.resolve("execution-information.json").toFile());
            Assertions.assertEquals("[\"berger2024evoal\",\"harik1996learning\"]", information.get("citations").toString());
        }

        @Test
        public void aTargetGoalWithItsDistanceIsValid() throws Exception {
            // given
            final Problem problem = MemoryModels.targetProblem(1.0, MemoryModels.distance(2.0));
            final Goal.Target goal = new Goal.Target(problem.getGoals().getFirst().getData(), 1.0, new RelativeDistance());
            inject(writer, "problem", problem);
            inject(writer, "goals", new Goals(List.of(goal)));

            final AttributeEvaluator evaluator = Mockito.mock(AttributeEvaluator.class);
            Mockito.when(evaluator.readAttribute(Mockito.any(), Mockito.any())).thenCallRealMethod();
            Mockito.when(evaluator.attributeToJava(Mockito.any(), Mockito.anyString(), Mockito.any()))
                   .thenAnswer(invocation -> {
                       final EObject configuration = invocation.getArgument(0);
                       final String name = invocation.getArgument(1);
                       return configuration.eGet(configuration.eClass().getEStructuralFeature(name));
                   });
            inject(writer, "evaluator", evaluator);

            // when
            writer.start();

            // then
            final Path information = memoryModel.resolve("execution-information.json");
            Assertions.assertEquals(List.of(), MemoryModelSchemas.violationsOf(information));
            Assertions.assertTrue(Files.readString(information).contains("\"scale\" : 2.0"));
        }

        @Test
        public void theWritersOfTheProblemAndTheAlgorithmAreDescribedInTheirOrder() throws Exception {
            // given
            inject(writer, "algorithmWriters", List.of(MemoryModels.configuration("metrics-per-iteration")));

            // when
            writer.start();

            // then
            final Path information = memoryModel.resolve("execution-information.json");
            Assertions.assertEquals(List.of(), MemoryModelSchemas.violationsOf(information));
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
            Assertions.assertTrue(content.contains(expected), content);
        }

        @Test
        public void executionFinishedNamesTheBestOfTheLastIteration() throws Exception {
            // when
            addTwoIterations(writer);
            writer.write();

            // then
            final String finished = Files.readString(memoryModel.resolve("execution-finished.json"));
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
            Files.createDirectories(memoryModel.resolve(".incomplete"));
            Files.writeString(memoryModel.resolve("iteration-7.json"), "{}");

            // when
            addTwoIterations(writer);
            writer.write();

            // then
            Assertions.assertFalse(Files.exists(memoryModel.resolve("iteration-7.json")));
        }

        @Test
        public void theRunIsDescribedWhenItStarts() throws Exception {
            // when
            writer.start();

            // then
            Assertions.assertEquals(List.of(".incomplete", "execution-information.json"), contentOf(memoryModel));
        }

        @Test
        public void anIterationBeforeTheStartIsRejected() {
            // given
            final Iteration first = MemoryModels.iteration(0, MemoryModels.individual(0, new double[] {1.0, 1.0}, 2.0));

            // when / then
            Assertions.assertThrows(IllegalStateException.class, () -> writer.add(first));
        }

        @Test
        public void iterationsOutOfOrderAreRejected() {
            // given
            writer.start();
            writer.add(MemoryModels.iteration(0, MemoryModels.individual(0, new double[] {1.0, 1.0}, 2.0)));
            final Iteration skipped = MemoryModels.iteration(2, MemoryModels.individual(1, new double[] {0.0, 0.0}, 0.0));

            // when / then
            Assertions.assertThrows(IllegalStateException.class, () -> writer.add(skipped));
        }
    }

    @Nested
    @DisplayName("given an iteration with executed steps")
    class ExecutedSteps {
        private Path iterationFile;

        /**
         * Writes iteration 0 with the step "Initialization: sample", with or without steps.
         */
        private String writeIteration(final boolean writeSteps) throws Exception {
            startRun(null);
            final MemoryModelWriter writer = writer(outputFolder.toFile());
            inject(writer, "attributes", attributes(writeSteps));
            writer.init(MemoryModels.algorithmConfiguration());

            final Iteration iteration = MemoryModels.iteration(0, MemoryModels.individual(0, new double[] {1.0, 1.0}, 2.0));
            final UnorderedIterationStep step = MemoryFactory.eINSTANCE.createUnorderedIterationStep();
            step.setDescription("Initialization: sample");
            iteration.getSteps().add(step);

            writer.start();
            writer.add(iteration);

            iterationFile = outputFolder.resolve("memory-model/iteration-0.json");
            return Files.readString(iterationFile);
        }

        @Test
        public void theStepsAreWrittenIfConfigured() throws Exception {
            // when
            final String document = writeIteration(true);

            // then
            Assertions.assertTrue(document.contains("\"description\" : \"Initialization: sample\""));
            Assertions.assertEquals(List.of(), MemoryModelSchemas.violationsOf(iterationFile));
        }

        @Test
        public void theStepsAreNotWrittenByDefault() throws Exception {
            // when
            final String document = writeIteration(false);

            // then
            Assertions.assertFalse(document.contains("Initialization: sample"));
            Assertions.assertTrue(document.contains("\"steps\" : [ ]"));
        }
    }

    @Nested
    @DisplayName("given a best individual so far that is no member, e.g., a re-evaluated candidate that left the population")
    class RetiredBestSoFar {
        private Path memoryModel;

        private final IndividualRecord start = MemoryModels.individual(0, new double[] {1.0, 1.0}, 2.0);

        /**
         * The re-evaluation of {@link #start} in iteration 1, after which it left the population.
         */
        private final IndividualRecord reEvaluated = MemoryModels.individual(1, new double[] {1.0, 1.0}, 0.5);

        /**
         * Writes iteration 0 with the member {@link #start}, and iterations 1 and 2 with other
         *   members and {@link #reEvaluated} as the best so far.
         */
        private void writeIterations(final boolean writeSteps) throws Exception {
            startRun(null);
            final MemoryModelWriter writer = writer(outputFolder.toFile());
            inject(writer, "attributes", attributes(writeSteps));
            writer.init(MemoryModels.algorithmConfiguration());
            memoryModel = outputFolder.resolve("memory-model");

            final Identity identity = MemoryFactory.eINSTANCE.createIdentity();
            MemoryModels.relate(reEvaluated, identity, start);

            writer.start();
            final Iteration first = MemoryModels.iteration(0, start);
            first.setBestSoFar(start);
            writer.add(first);

            final Iteration second = MemoryModels.iteration(1, MemoryModels.individual(2, new double[] {0.5, 1.0}, 1.25));
            second.setBestSoFar(reEvaluated);
            writer.add(second);

            final Iteration third = MemoryModels.iteration(2, MemoryModels.individual(3, new double[] {0.5, 0.5}, 1.0));
            third.setBestSoFar(reEvaluated);
            writer.add(third);
        }

        private JsonNode iterationFile(final int number) {
            return JsonMapper.builder().build().readTree(memoryModel.resolve("iteration-" + number + ".json").toFile());
        }

        private static List<Integer> idsOf(final JsonNode individuals) {
            return individuals.valueStream()
                              .map(individual -> individual.get("id").intValue())
                              .toList();
        }

        @Test
        public void theFinalVersionWritesItOnceAfterTheMembersOfTheFirstIterationThatNamesIt() throws Exception {
            // when
            writeIterations(false);

            // then
            Assertions.assertEquals(List.of(0), idsOf(iterationFile(0).get("individuals")));
            Assertions.assertEquals(List.of(2, 1), idsOf(iterationFile(1).get("individuals")));
            Assertions.assertEquals(List.of(3), idsOf(iterationFile(2).get("individuals")));
            Assertions.assertEquals(1, iterationFile(2).get("bestSoFar").intValue());

            final JsonNode written = iterationFile(1).get("individuals").get(1);
            Assertions.assertEquals(0, written.get("relationships").get(0).get("targets").get(0).intValue());
            Assertions.assertEquals(List.of(2), iterationFile(1).get("ranks").get(0).get("members").valueStream()
                                                                   .map(JsonNode::intValue)
                                                                   .toList());

            for(int number = 0; number < 3; ++number) {
                final Path file = memoryModel.resolve("iteration-" + number + ".json");
                Assertions.assertEquals(List.of(), MemoryModelSchemas.violationsOf(file));
            }
        }

        @Test
        public void theStepsVersionLeavesItToTheSteps() throws Exception {
            // when
            writeIterations(true);

            // then
            Assertions.assertEquals(List.of(2), idsOf(iterationFile(1).get("individuals")));
        }
    }

    @Nested
    @DisplayName("given an EA-like iteration that an exhausted budget interrupts while the offspring are evaluated")
    class InterruptedIteration {
        private Path memoryModel;

        /**
         * @return The ids of the individuals of the iteration file, in their order.
         */
        private List<Integer> idsOfIndividuals(final int number) {
            final JsonNode file = iterationFile(number);

            return file.get("individuals")
                       .valueStream()
                       .map(individual -> individual.get("id").intValue())
                       .toList();
        }

        /**
         * @return The content of the iteration file.
         */
        private JsonNode iterationFile(final int number) {
            final File file = memoryModel.resolve("iteration-" + number + ".json")
                                         .toFile();

            return JsonMapper.builder()
                             .build()
                             .readTree(file);
        }

        /**
         * Runs iteration 0 with the members a = 2 and b = 1.25 (ids 0, 1) and iteration 1, which
         *   selects the survivors of a and b (ids 2, 3), recombines them into r (id 4) and
         *   mutates r into m = 0.5 (id 5), the best so far, before the budget runs out. The
         *   ranks of iteration 1 hold the survivors.
         */
        private void run(final boolean writeSteps) throws Exception {
            startRun(null);
            final File output = outputFolder.toFile();
            final MemoryModelWriter writer = writer(output);
            final AttributeHelper attributes = attributes(writeSteps);
            inject(writer, "attributes", attributes);
            final EObject configuration = MemoryModels.algorithmConfiguration();
            writer.init(configuration);
            memoryModel = outputFolder.resolve("memory-model");

            final ExecutionRecorder recorderWithoutChecks = Mockito.mock(ExecutionRecorder.class);
            final RunEventDispatcher events = new RunEventDispatcher(recorderWithoutChecks);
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
            final List<Integer> targets = iterationFile(1).get("individuals")
                                                          .get(2)
                                                          .get("relationships")
                                                          .get(0)
                                                          .get("targets")
                                                          .valueStream()
                                                          .map(JsonNode::intValue)
                                                          .toList();
            final List<Integer> individualsOfAAndB = List.of(0, 1);
            Assertions.assertEquals(membersInRankOrderThenBest, ids);
            Assertions.assertEquals(5, bestSoFar);
            Assertions.assertTrue(unwritten.isEmpty());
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
                Assertions.assertTrue(violations.isEmpty());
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
            Assertions.assertEquals(outputsOfTheSteps, ids);
            Assertions.assertEquals(5, bestSoFar);
            Assertions.assertTrue(unwritten.isEmpty());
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
                individuals.valueStream()
                           .map(individual -> individual.get("id").intValue())
                           .forEach(written::add);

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
    @DisplayName("given a run of the evaluation setup with target points")
    class EvaluationSetup {
        @Test
        public void theRunHasItsOwnFolder() throws Exception {
            // given
            startRun(EvaluationPosition.withTarget(3, 10, 1, 2));
            final MemoryModelWriter writer = writer(outputFolder.toFile());

            // when
            addTwoIterations(writer);
            writer.write();

            // then
            final Path runFolder = outputFolder.resolve("memory-model/target-1/repetition-3");
            Assertions.assertTrue(Files.exists(runFolder.resolve("execution-finished.json")));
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
            final MemoryModelWriter writer = writer(blocked.toFile());

            // when
            Assertions.assertDoesNotThrow(() -> {
                addTwoIterations(writer);
                writer.write();
            });

            // then
            Assertions.assertEquals(List.of("blocked"), contentOf(outputFolder));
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
        public TypedEObject toOptmisationSpace() {
            return null;
        }

        @Override
        public List<Object> toStatistics() {
            return List.of(value);
        }
    }
}
