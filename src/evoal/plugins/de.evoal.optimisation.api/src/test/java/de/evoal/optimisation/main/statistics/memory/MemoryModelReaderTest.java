package de.evoal.optimisation.main.statistics.memory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.FutureTask;
import java.util.stream.Stream;

import org.eclipse.emf.common.util.ECollections;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.ecore.models.EcoreModels;
import de.evoal.core.api.provenance.RunRecord;
import de.evoal.core.api.utils.EvoalIOException;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.memory.Execution;
import de.evoal.models.v202704.optimisation.memory.IndividualRecord;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;
import de.evoal.models.v202704.optimisation.memory.Rank;
import de.evoal.models.v202704.optimisation.memory.UnorderedIterationStep;
import de.evoal.models.v202704.optimisation.model.MinimiseGoal;
import de.evoal.models.v202704.optimisation.model.ModelFactory;
import de.evoal.models.v202704.optimisation.model.Problem;

import de.evoal.optimisation.api.execution.EvaluationPosition;
import de.evoal.optimisation.api.models.ClassModelTypes;
import de.evoal.optimisation.api.run.RunTimes;
import de.evoal.optimisation.api.statistics.memory.CandidateSelection;
import de.evoal.optimisation.api.statistics.memory.MemoryModelCandidate;
import de.evoal.optimisation.api.statistics.memory.MemoryModelFormat;
import de.evoal.optimisation.api.statistics.memory.MemoryModelReader;

/**
 * {@link MemoryModelReader} on the files of {@link MemoryModelJson}. The test is in the package of the
 *   writer, which is not exported.
 */
public class MemoryModelReaderTest {
    private static final String NODES = "de.evoal.optimisation.test.models.kinds.";

    /**
     * The number of the next candidate, {@code x} of the individual {@code id} is {@code id + 0.5}.
     */
    private static final double OFFSET = 0.5;

    /**
     * The start of every written run, 2026-12-28T10:00:00Z in milliseconds since 1970-01-01T00:00:00Z.
     */
    private static final long START = 1_798_452_000_000L;

    private EEnum colours;

    private final DefinitionModule definitions =
            LanguageHelper.loadFromClasspath("de/evoal/optimisation/test/models/kinds.dl");

    @TempDir
    private Path folder;

    private EReference model;

    private final EStructuralFeature objective = MemoryModels.OPTIMISATION_SPACE.getEClass()
                                                                                .getEAllAttributes()
                                                                                .getFirst();

    private final DynamicEClassProvider provider = new DynamicEClassProvider();

    private Space searchSpace;

    private final ClassModelTypes types = ClassModelTypes.of(provider, new EcoreModels(List.of()));

    private EAttribute x;

    private static EAttribute attribute(final String name, final EClassifier type) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(type);
        attribute.setUnsettable(true);

        return attribute;
    }

    private EClass classOf(final String name) {
        final ClassDefinition type = definitions.getTypes()
                                                .stream()
                                                .filter(definition -> name.equals(definition.getName()))
                                                .findFirst()
                                                .orElseThrow();

        return provider.toEClass(type);
    }

    @BeforeEach
    public void createSearchSpace() {
        colours = enumOf("red", "green");
        x = attribute("x", EcorePackage.Literals.EDOUBLE);
        model = modelFeature("f", "node");
        searchSpace = spaceWith(x, attribute("colour", colours), model);
    }

    private static EEnum enumOf(final String... literals) {
        final EEnum result = EcoreFactory.eINSTANCE.createEEnum();
        result.setName("colour");
        for(int i = 0; i < literals.length; i++) {
            final EEnumLiteral literal = EcoreFactory.eINSTANCE.createEEnumLiteral();
            literal.setName(literals[i]);
            literal.setValue(i);
            result.getELiterals()
                  .add(literal);
        }
        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers()
                .add(result);

        return result;
    }

    private static String failureOf(final Path memoryModel) {
        final EvoalIOException failure = Assertions.assertThrows(EvoalIOException.class,
                                                                 () -> MemoryModelReader.open(memoryModel));

        return failure.getMessage();
    }

    /**
     * @return A candidate with the value {@code id + 0.5} of {@code x}, the literal green, a leaf with
     *   the count {@code id} as model and the objective {@code -id}.
     */
    private IndividualRecord individual(final int id) {
        final EObject leaf = EcoreUtil.create(classOf("optional-leaf"));
        final EStructuralFeature count = leaf.eClass()
                                             .getEStructuralFeature("count");
        leaf.eSet(count, id);

        final TypedEObject input = searchSpace.newEObject();
        input.eSet(x, id + OFFSET);
        input.eSet(searchSpace.find("colour").orElseThrow(), colours.getEEnumLiteral("green"));
        input.eSet(model, leaf);
        final IndividualRecord individual = MemoryModels.individual(id, new double[0], -id);
        individual.setInput(input);

        return individual;
    }

    private static Iteration iteration(final int number, final IndividualRecord best, final Rank... ranks) {
        final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();
        iteration.setNumber(number);
        iteration.getRanks()
                 .addAll(List.of(ranks));
        iteration.setBestSoFar(best);

        return iteration;
    }

    private EReference modelFeature(final String name, final String type) {
        final EReference reference = EcoreFactory.eINSTANCE.createEReference();
        reference.setName(name);
        reference.setContainment(true);
        reference.setUnsettable(true);
        reference.setEType(classOf(type));

        return reference;
    }

    private Problem problem() {
        final MinimiseGoal goal = ModelFactory.eINSTANCE.createMinimiseGoal();
        goal.setData(objective);
        final Problem problem = ModelFactory.eINSTANCE.createProblem();
        problem.setName("test");
        problem.setSearchSpace(searchSpace.getEClass());
        problem.setOptimisationSpace(MemoryModels.OPTIMISATION_SPACE.getEClass());
        problem.getGoals()
               .add(goal);
        problem.setOptimisationFunction(MemoryModels.configuration("function"));

        return problem;
    }

    private List<MemoryModelCandidate> read(final Path memoryModel, final CandidateSelection selection)
            throws Exception {
        final List<EStructuralFeature> data = List.of(x, model, objective);
        final Iterator<MemoryModelCandidate> candidates = MemoryModelReader.open(memoryModel)
                                                                           .candidates(selection, data, types);
        final List<MemoryModelCandidate> result = new ArrayList<>();
        candidates.forEachRemaining(result::add);

        return result;
    }

    /**
     * @return The positions of the selected candidates as {@code <iteration>:<individual>}.
     */
    private List<String> rows(final Path memoryModel, final CandidateSelection selection) throws Exception {
        return read(memoryModel, selection).stream()
                                           .map(candidate -> candidate.iteration() + ":" + candidate.individual())
                                           .toList();
    }

    private static Space spaceWith(final EStructuralFeature... features) {
        final EClass type = EcoreFactory.eINSTANCE.createEClass();
        type.setName("Space");
        type.getEStructuralFeatures()
            .addAll(List.of(features));
        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers()
                .add(type);

        return new Space(type);
    }

    /**
     * @return A rank with records of its own of the individuals, since a rank contains its members
     *   and an individual can be a member of several iterations.
     */
    private static Rank rankOf(final int number, final IndividualRecord... members) {
        final IndividualRecord[] records = Stream.of(members)
                                                 .map(MemoryModelReaderTest::recordOf)
                                                 .toArray(IndividualRecord[]::new);

        return MemoryModels.rank(number, records);
    }

    private static IndividualRecord recordOf(final IndividualRecord individual) {
        final IndividualRecord copy = MemoryModels.individual(individual.getId(), new double[0], 0);
        copy.setInput(individual.getInput());
        copy.setOutput(individual.getOutput());
        ECollections.setEList(copy.getFitness(), individual.getFitness());

        return copy;
    }

    /**
     * Replaces a text in a file of the memory model.
     */
    private static void replaceIn(final Path file, final String text, final String replacement) throws Exception {
        final String content = Files.readString(file);
        Assertions.assertTrue(content.contains(text), content);
        Files.writeString(file, content.replace(text, replacement));
    }

    /**
     * @return The execution of {@link MemoryModels#execution()} with the times of a run, as every run records
     *   them: its start, and its end if the run is {@code finished}.
     */
    private static Execution timedExecution(final boolean finished) {
        final Execution execution = MemoryModels.execution();
        execution.getMetrics()
                 .put(RunTimes.RUN_START, START);
        if(finished) {
            final long end = START + 2500;
            execution.getMetrics()
                     .put(RunTimes.RUN_END, end);
        }

        return execution;
    }

    private void write(final Path runFolder, final EvaluationPosition position, final boolean withSteps,
                       final List<Iteration> iterations, final Map<Integer, IndividualRecord> additional)
            throws Exception {
        final MemoryModelJson json = new MemoryModelJson(new EAnnotationHelper(),
                                                         new ConfigurationJson(EObject::eGet));
        final MemoryModelFolder files = new MemoryModelFolder(runFolder);
        files.prepare();

        final Problem problem = problem();
        files.write(MemoryModelFormat.EXECUTION_INFORMATION,
                    json.toExecutionInformation(problem, MemoryModels.goals(problem),
                                                MemoryModels.algorithmConfiguration(), List.of(), List.of(),
                                                timedExecution(false), new RunSetup("test", 1, 0, position),
                                                List.of()));
        for(final Iteration iteration : iterations) {
            final int number = iteration.getNumber();
            final long end = START + number;
            iteration.getMetrics()
                     .put(RunTimes.ITERATION_END, end);
            final IndividualRecord additionalIndividual = withSteps ? null : additional.get(number);
            files.write(MemoryModelFormat.iterationFile(number),
                        json.toIteration(iteration, withSteps, additionalIndividual));
        }
        files.write(MemoryModelFormat.EXECUTION_FINISHED,
                    json.toExecutionFinished(iterations.size(), List.of(), timedExecution(true)));
        files.complete();
    }

    /**
     * Writes a run with one iteration whose only member is individual 0.
     */
    private void writeSmallRun(final Path runFolder, final EvaluationPosition position) throws Exception {
        final IndividualRecord best = individual(0);
        final Iteration iteration = iteration(0, best, MemoryModels.rank(0, best));

        write(runFolder, position, false, List.of(iteration), Map.of());
    }

    @Nested
    @DisplayName("given a run with ranks, surviving candidates and a best candidate that left the population")
    class GivenARun {
        private Path finalVersion;

        private Path stepsVersion;

        private static UnorderedIterationStep step(final IndividualRecord... outputs) {
            final UnorderedIterationStep step = MemoryFactory.eINSTANCE.createUnorderedIterationStep();
            Stream.of(outputs)
                  .map(MemoryModelReaderTest::recordOf)
                  .forEach(step.getIndividuals()::add);

            return step;
        }

        @BeforeEach
        public void writeBothVersions() throws Exception {
            final IndividualRecord first = individual(0);
            final IndividualRecord second = individual(1);
            final IndividualRecord third = individual(2);
            final IndividualRecord cutOff = individual(3);
            final IndividualRecord fifth = individual(4);

            final Iteration initial = iteration(0, second, rankOf(0, second, first),
                                                rankOf(1, third));
            initial.getSteps()
                   .add(step(first, second, third));
            // the best candidate so far is an output of a step, no member
            final Iteration surviving = iteration(1, cutOff, rankOf(0, second), rankOf(1, third));
            surviving.getSteps()
                     .add(step(third, cutOff));
            final Iteration withoutRanks = iteration(2, null);
            // the best candidate so far is in the file of iteration 0
            final Iteration earlierBest = iteration(3, first, rankOf(0, fifth, second));
            earlierBest.getSteps()
                       .add(step(fifth));
            final Iteration unchangedBest = iteration(4, first, rankOf(0, fifth));
            final List<Iteration> iterations = List.of(initial, surviving, withoutRanks, earlierBest, unchangedBest);
            final Map<Integer, IndividualRecord> additional = Map.of(1, cutOff);

            finalVersion = folder.resolve("final");
            stepsVersion = folder.resolve("steps");
            write(finalVersion, null, false, iterations, additional);
            write(stepsVersion, null, true, iterations, additional);
        }

        @Test
        public void allDeliversTheMembersOfAllRanksOfEveryIteration() throws Exception {
            final List<String> expected = List.of("0:1", "0:0", "0:2", "1:1", "1:2", "3:4", "3:1", "4:4");

            Assertions.assertEquals(expected, rows(finalVersion, CandidateSelection.ALL));
            Assertions.assertEquals(expected, rows(stepsVersion, CandidateSelection.ALL));
        }

        @Test
        public void bestOfLastIterationDeliversTheFirstRankOfTheLastIteration() throws Exception {
            final List<String> expected = List.of("4:4");

            Assertions.assertEquals(expected, rows(finalVersion, CandidateSelection.BEST_OF_LAST_ITERATION));
            Assertions.assertEquals(expected, rows(stepsVersion, CandidateSelection.BEST_OF_LAST_ITERATION));
        }

        @Test
        public void bestPerIterationDeliversTheFirstRankOfEveryIteration() throws Exception {
            final List<String> expected = List.of("0:1", "0:0", "1:1", "3:4", "3:1", "4:4");

            Assertions.assertEquals(expected, rows(finalVersion, CandidateSelection.BEST_PER_ITERATION));
            Assertions.assertEquals(expected, rows(stepsVersion, CandidateSelection.BEST_PER_ITERATION));
        }

        @Test
        public void bestSoFarDeliversTheBestCandidateWhenItChanges() throws Exception {
            final List<String> expected = List.of("0:1", "1:3", "3:0");

            Assertions.assertEquals(expected, rows(finalVersion, CandidateSelection.BEST_SO_FAR));
            Assertions.assertEquals(expected, rows(stepsVersion, CandidateSelection.BEST_SO_FAR));
        }

        @Test
        public void aCandidateHasItsValuesAndNoPositionInAnEvaluation() throws Exception {
            // when
            final MemoryModelCandidate candidate = read(finalVersion, CandidateSelection.BEST_SO_FAR).getLast();

            // then
            final EObject leaf = (EObject) candidate.values()
                                                    .get(model);
            final Object count = leaf.eGet(leaf.eClass().getEStructuralFeature("count"));
            Assertions.assertEquals(0.5, candidate.values().get(x));
            Assertions.assertEquals(0.0, candidate.values().get(objective));
            Assertions.assertEquals(0, count);
            Assertions.assertNull(candidate.repetition());
            Assertions.assertNull(candidate.target());
        }

        @Test
        public void everyReadFileIsAnInputOfTheExecution() throws Exception {
            // when
            read(finalVersion, CandidateSelection.ALL);

            // then
            final Map<Path, RunRecord.Role> files = RunRecord.current()
                                                             .files();
            for(final String name : List.of("execution-information.json", "execution-finished.json",
                                            "iteration-0.json", "iteration-4.json")) {
                final Path file = finalVersion.resolve(name)
                                              .toAbsolutePath()
                                              .normalize();
                Assertions.assertEquals(RunRecord.Role.INPUT, files.get(file), name);
            }
        }

        @Test
        public void aModelThatDoesNotFitNamesTheFileTheIndividualAndThePath() throws Exception {
            // given
            final Path file = finalVersion.resolve("iteration-3.json");
            replaceIn(file, "\"count\" : 4", "\"count\" : \"four\"");
            final Iterator<MemoryModelCandidate> candidates =
                    MemoryModelReader.open(finalVersion)
                                     .candidates(CandidateSelection.BEST_PER_ITERATION, List.of(model), types);
            candidates.next();
            candidates.next();
            candidates.next();

            // when
            final IllegalStateException failure = Assertions.assertThrows(IllegalStateException.class,
                                                                          candidates::next);

            // then
            Assertions.assertEquals("Cannot read a candidate of the memory model: " + file + ", individual 4, f.count: "
                                    + "cannot read the value \"four\": a number is expected.", failure.getMessage());
        }

        @Test
        public void aMemberThatTheFileDoesNotHoldIsAnError() throws Exception {
            // given
            final Path file = finalVersion.resolve("iteration-4.json");
            replaceIn(file, "\"id\" : 4", "\"id\" : 5");

            // when
            final IllegalStateException failure =
                    Assertions.assertThrows(IllegalStateException.class,
                                            () -> rows(finalVersion, CandidateSelection.BEST_OF_LAST_ITERATION));

            // then
            Assertions.assertEquals("The memory model file '" + file + "' names the individual 4, but does not "
                                    + "hold it.", failure.getMessage());
        }
    }

    @Nested
    @DisplayName("given a candidate with a deep model")
    class GivenADeepModel {
        /**
         * The number of objects, each in the list of the one above it. Every object takes three levels
         *   of the JSON file, and Jackson writes only 500 by default.
         */
        private static final int OBJECTS = 1000;

        /**
         * The stack of the thread that writes and reads the model in bytes. Both are recursive, and the
         *   default stack is not large enough for the model on every platform.
         */
        private static final long STACK_SIZE = 16L * 1024 * 1024;

        private EObject nested() {
            final EClass branch = classOf("branch");
            final EStructuralFeature children = branch.getEStructuralFeature("children");
            EObject root = EcoreUtil.create(branch);
            for(int i = 1; i < OBJECTS; i++) {
                final EObject parent = EcoreUtil.create(branch);
                parent.eSet(children, List.of(root));
                root = parent;
            }

            return root;
        }

        /**
         * Writes a run whose only candidate has the model.
         *
         * @return The candidate that is read again.
         */
        private MemoryModelCandidate writeAndRead(final EObject root) throws Exception {
            final IndividualRecord best = individual(0);
            best.getInput()
                .eSet(model, root);
            final Iteration iteration = iteration(0, best, MemoryModels.rank(0, best));
            write(folder, null, false, List.of(iteration), Map.of());

            return read(folder, CandidateSelection.ALL).getFirst();
        }

        @Test
        public void itIsReadAgain() throws Exception {
            // given
            final EObject root = nested();
            final FutureTask<MemoryModelCandidate> task = new FutureTask<>(() -> writeAndRead(root));
            final Thread thread = new Thread(null, task, "deep-model", STACK_SIZE);

            // when
            thread.start();
            final MemoryModelCandidate candidate = task.get();

            // then
            final EObject read = (EObject) candidate.values()
                                                    .get(model);
            final boolean equalModels = EcoreUtil.equals(root, read);
            final List<EObject> objects = de.evoal.optimisation.api.builder.ModelTrees.objects(read);
            Assertions.assertTrue(equalModels);
            Assertions.assertEquals(OBJECTS, objects.size());
        }
    }

    @Nested
    @DisplayName("given candidates with missing values")
    class GivenMissingValues {
        /**
         * Writes a run whose only candidate has another value for the property.
         *
         * @param property The property, input or output.
         * @param value The JSON text of the value, {@code null} to leave the property out.
         * @return The file with the candidate.
         */
        private Path writeRunWith(final String property, final String value) throws Exception {
            writeSmallRun(folder, null);
            final Path file = folder.resolve("iteration-0.json");
            final String other = "\"other\" : {";
            final String replacement = value == null ? other : "\"" + property + "\" : " + value + ", " + other;
            replaceIn(file, "\"" + property + "\" : {", replacement);

            return file;
        }

        @ParameterizedTest(name = "\"output\" : {0}")
        @NullSource
        @ValueSource(strings = {"null", "{}"})
        public void aCandidateThatWasNotEvaluatedHasNoObjective(final String output) throws Exception {
            // given
            writeRunWith("output", output);

            // when
            final List<MemoryModelCandidate> candidates = read(folder, CandidateSelection.ALL);

            // then
            final Map<EStructuralFeature, Object> values = candidates.getFirst()
                                                                     .values();
            Assertions.assertTrue(values.containsKey(x));
            Assertions.assertFalse(values.containsKey(objective));
        }

        @ParameterizedTest(name = "\"{0}\" : {1}")
        @CsvSource({"input, 1", "input, []", "input, null", "output, 1", "output, []", "output, true"})
        public void valuesThatAreNoObjectAreAnErrorThatNamesTheFileAndTheIndividual(final String property,
                                                                                   final String value)
                throws Exception {
            // given
            final Path file = writeRunWith(property, value);

            // when
            final IllegalStateException failure =
                    Assertions.assertThrows(IllegalStateException.class, () -> read(folder, CandidateSelection.ALL));

            // then
            Assertions.assertEquals("Cannot read a candidate of the memory model: " + file + ", individual 0, '"
                                    + property + "' is no object.", failure.getMessage());
        }

        @Test
        public void theyStayMissing() throws Exception {
            // given
            final IndividualRecord notEvaluated = individual(0);
            notEvaluated.setOutput(null);
            notEvaluated.getFitness()
                        .clear();
            final IndividualRecord withoutValues = individual(1);
            withoutValues.setInput(searchSpace.newEObject());
            withoutValues.setOutput(MemoryModels.OPTIMISATION_SPACE.newEObject());
            final Rank rank = MemoryModels.rank(0, notEvaluated, withoutValues);
            write(folder, null, false, List.of(iteration(0, null, rank)), Map.of());

            // when
            final List<MemoryModelCandidate> candidates = read(folder, CandidateSelection.ALL);

            // then
            Assertions.assertEquals(0.5, candidates.getFirst().values().get(x));
            Assertions.assertFalse(candidates.getFirst().values().containsKey(objective));
            Assertions.assertEquals(Map.of(), candidates.getLast().values());
        }
    }

    @Nested
    @DisplayName("given a folder that cannot be read")
    class GivenAWrongFolder {
        @Test
        public void aMissingFolderIsAnError() {
            final Path missing = folder.resolve("missing");

            Assertions.assertEquals("The memory model folder '" + missing + "' does not exist.", failureOf(missing));
        }

        @Test
        public void aFolderWithoutARunIsAnError() {
            final String failure = failureOf(folder);

            Assertions.assertTrue(failure.startsWith("The folder '" + folder + "' holds neither the memory model of a "
                                                     + "finished run"), failure);
        }

        @Test
        public void aFolderWithARunAndRepetitionsIsAnError() throws Exception {
            // given
            writeSmallRun(folder, null);
            writeSmallRun(folder.resolve("repetition-0"), EvaluationPosition.withoutTarget(0, 1));

            // when, then
            final String failure = failureOf(folder);
            Assertions.assertTrue(failure.startsWith("The folder '" + folder + "' holds both"), failure);
        }

        @Test
        public void aRunThatIsNotFinishedIsAnError() throws Exception {
            // given
            writeSmallRun(folder, null);
            Files.delete(folder.resolve("execution-finished.json"));

            // when, then
            Assertions.assertEquals("The run in the folder '" + folder + "' was aborted or is still running, since "
                                    + "'execution-finished.json' is missing.", failureOf(folder));
        }

        @Test
        public void anotherFormatVersionIsAnError() throws Exception {
            // given
            writeSmallRun(folder, null);
            final Path information = folder.resolve("execution-information.json");
            replaceIn(information, "\"formatVersion\" : \"2027.4.0\"", "\"formatVersion\" : \"2026.2.0\"");

            // when, then
            Assertions.assertEquals("The memory model file '" + information + "' has the format version '2026.2.0', "
                                    + "but this EvoAl reads only '2027.4.0'.", failureOf(folder));
        }

        @Test
        public void aMissingIterationFileIsAnError() throws Exception {
            // given
            writeSmallRun(folder, null);
            Files.delete(folder.resolve("iteration-0.json"));

            // when, then
            Assertions.assertEquals("The memory model in the folder '" + folder + "' is incomplete: 'iteration-0.json' "
                                    + "is missing, the run has 1 iterations.", failureOf(folder));
        }

        @Test
        public void aFileThatIsNoJsonIsAnError() throws Exception {
            // given
            writeSmallRun(folder, null);
            final Path finished = folder.resolve("execution-finished.json");
            Files.writeString(finished, "{ \"formatVersion\"");

            // when, then
            final String failure = failureOf(folder);
            final String expected = "Cannot read the memory model file '" + finished + "': ";
            Assertions.assertTrue(failure.startsWith(expected), failure);
        }

        @ParameterizedTest(name = "{0} -> {1}")
        @CsvSource(delimiter = '|', quoteCharacter = '"', value = {
                "'name' : 'x' | 'name' : {} | has no text 'name' for an element of 'searchSpace'",
                "'name' : 'x' | 'no-name' : 'x' | has no text 'name' for an element of 'searchSpace'",
                "'name' : 'y:0' | 'name' : [] | has no text 'name' for an element of 'optimisationSpace'",
                "'type' : 'real' | 'type' : {} | has no text 'type' for the data 'x'",
                "'modelType' | 'other' | has no text 'modelType' for the data 'f'",
                "'literals' : [ 'red' | 'literals' : [ {} "
                        + "| has an element in 'literals' of the data 'colour' that is no text",
                "'literals' | 'other' | has no array 'literals'",
                "'searchSpace' : [ | 'searchSpace' : [ 1, | has an element in 'searchSpace' that is no object"})
        public void anInformationFileOfAnotherShapeIsAnErrorThatNamesTheFile(final String text,
                                                                            final String replacement,
                                                                            final String reason) throws Exception {
            // given
            writeSmallRun(folder, null);
            final Path information = folder.resolve("execution-information.json");
            replaceIn(information, text.replace('\'', '"'), replacement.replace('\'', '"'));

            // when, then
            Assertions.assertEquals("The memory model file '" + information + "' " + reason + ".", failureOf(folder));
        }

        @Test
        public void aFormatVersionThatIsNoTextIsAnError() throws Exception {
            // given
            writeSmallRun(folder, null);
            final Path finished = folder.resolve("execution-finished.json");
            replaceIn(finished, "\"formatVersion\" : \"2027.4.0\"", "\"formatVersion\" : {}");

            // when, then
            Assertions.assertEquals("The memory model file '" + finished + "' has the format version '{}', but this "
                                    + "EvoAl reads only '2027.4.0'.", failureOf(folder));
        }

        @Test
        public void aMemberThatIsNoNumberIsAnErrorThatNamesTheFile() throws Exception {
            // given
            writeSmallRun(folder, null);
            final Path file = folder.resolve("iteration-0.json");
            replaceIn(file, "\"members\" : [ 0 ]", "\"members\" : [ {} ]");

            // when
            final IllegalStateException failure =
                    Assertions.assertThrows(IllegalStateException.class, () -> read(folder, CandidateSelection.ALL));

            // then
            Assertions.assertEquals("The memory model file '" + file + "' has an element in 'members' that is no whole "
                                    + "number.", failure.getMessage());
        }
    }

    @Nested
    @DisplayName("given data that does not fit the run")
    class GivenWrongData {
        private String problemOf(final EStructuralFeature feature) throws Exception {
            writeSmallRun(folder, null);
            final MemoryModelReader reader = MemoryModelReader.open(folder);
            final IllegalArgumentException failure =
                    Assertions.assertThrows(IllegalArgumentException.class,
                                            () -> reader.candidates(CandidateSelection.ALL, List.of(feature), types));
            final String prefix = "The data do not fit the run in the folder '" + folder + "': ";
            Assertions.assertTrue(failure.getMessage().startsWith(prefix), failure.getMessage());

            return failure.getMessage()
                          .substring(prefix.length());
        }

        @Test
        public void unknownDataIsAnError() throws Exception {
            Assertions.assertEquals("the run has no data 'z', its data are [x, colour, f, y:0].",
                                    problemOf(attribute("z", EcorePackage.Literals.EDOUBLE)));
        }

        @Test
        public void anotherRepresentationIsAnErrorAlsoIfTheValuesWouldFit() throws Exception {
            Assertions.assertEquals("'x' is of the type integer, but the run has values of the type real.",
                                    problemOf(attribute("x", EcorePackage.Literals.EINT)));
        }

        @Test
        public void anotherTypeOfTheModelIsAnError() throws Exception {
            Assertions.assertEquals("'f' holds models of '" + NODES + "other', but the run has models of '" + NODES
                                    + "node'.", problemOf(modelFeature("f", "other")));
        }

        @Test
        public void anEnumWithoutALiteralOfTheRunIsAnError() throws Exception {
            Assertions.assertEquals("the enum of 'colour' lacks the literals [green] of the run.",
                                    problemOf(attribute("colour", enumOf("red", "blue"))));
        }

        @Test
        public void anEnumWithMoreLiteralsFits() throws Exception {
            // given
            writeSmallRun(folder, null);
            final EEnum larger = enumOf("blue", "green", "red");
            final EAttribute colour = attribute("colour", larger);

            // when
            final MemoryModelCandidate candidate =
                    MemoryModelReader.open(folder)
                                     .candidates(CandidateSelection.ALL, List.of(colour), types)
                                     .next();

            // then
            Assertions.assertSame(larger.getEEnumLiteral("green"), candidate.values().get(colour));
        }
    }

    @Nested
    @DisplayName("given the runs of an evaluation")
    class GivenAnEvaluation {
        private List<String> positions() throws Exception {
            return read(folder, CandidateSelection.ALL).stream()
                                                       .map(row -> row.target() + "/" + row.repetition() + ":"
                                                                   + row.individual())
                                                       .toList();
        }

        private void writeRepetitions(final int numberOfRepetitions) throws Exception {
            for(int i = 0; i < numberOfRepetitions; i++) {
                final EvaluationPosition position = EvaluationPosition.withoutTarget(i, numberOfRepetitions);
                writeSmallRun(folder.resolve(position.relativeFolder()), position);
            }
        }

        private void writeTargets(final int numberOfTargets, final int numberOfRepetitions) throws Exception {
            for(int target = 0; target < numberOfTargets; target++) {
                for(int i = 0; i < numberOfRepetitions; i++) {
                    final EvaluationPosition position = EvaluationPosition.withTarget(i, numberOfRepetitions, target,
                                                                                      numberOfTargets);
                    writeSmallRun(folder.resolve(position.relativeFolder()), position);
                }
            }
        }

        @Test
        public void theRunsAreReadInTheOrderOfTheirRepetitions() throws Exception {
            // given
            writeRepetitions(11);

            // when
            final List<String> positions = positions();

            // then
            Assertions.assertEquals(List.of("null/0:0", "null/1:0", "null/2:0", "null/3:0", "null/4:0", "null/5:0",
                                            "null/6:0", "null/7:0", "null/8:0", "null/9:0", "null/10:0"), positions);
        }

        @Test
        public void theRunsAreReadInTheOrderOfTheirTargetsAndRepetitions() throws Exception {
            // given
            writeTargets(2, 2);

            // when
            final MemoryModelReader reader = MemoryModelReader.open(folder);
            final List<String> positions = positions();

            // then
            Assertions.assertEquals(List.of("0/0:0", "0/1:0", "1/0:0", "1/1:0"), positions);
            Assertions.assertEquals(4, reader.numberOfRuns());
            Assertions.assertEquals(2, reader.numberOfRepetitions());
            Assertions.assertEquals(2, reader.numberOfTargets());
        }

        @Test
        public void theBestSoFarStartsAnewWithEveryRun() throws Exception {
            // given
            writeRepetitions(3);

            // when
            final List<MemoryModelCandidate> candidates = read(folder, CandidateSelection.BEST_SO_FAR);

            // then
            Assertions.assertEquals(3, candidates.size());
        }

        @Test
        public void oneRepetitionCanBeReadAlone() throws Exception {
            // given
            writeRepetitions(3);

            // when
            final MemoryModelReader reader = MemoryModelReader.open(folder.resolve("repetition-1"));

            // then
            Assertions.assertTrue(reader.hasRepetitions());
            Assertions.assertFalse(reader.hasTargets());
            Assertions.assertEquals(1, reader.numberOfRepetitions());
        }

        @Test
        public void theFolderOfATargetIsAnErrorThatNamesTheEvaluation() throws Exception {
            // given
            writeTargets(2, 2);
            final Path target = folder.resolve("target-1");

            // when, then
            Assertions.assertEquals("The folder '" + target + "' holds only the runs of the target 1. Use the folder "
                                    + "of one run or the folder of the whole evaluation, '" + folder + "'.",
                                    failureOf(target));
        }

        @Test
        public void twoRunsWithTheSameNumbersAreAnError() throws Exception {
            // given
            writeRepetitions(2);
            final Path copy = folder.resolve("repetition-01");
            writeSmallRun(copy, EvaluationPosition.withoutTarget(1, 2));

            // when, then
            final String failure = failureOf(folder);
            Assertions.assertTrue(failure.startsWith("Two runs in the folder '" + folder + "' are repetition 1 of the "
                                                     + "evaluation: "), failure);
        }

        @Test
        public void missingRunsAreAnErrorThatNamesThem() throws Exception {
            // given
            writeTargets(2, 2);
            new MemoryModelFolder(folder.resolve("target-1")).delete();

            // when, then
            Assertions.assertEquals("The evaluation in the folder '" + folder + "' is incomplete, 2 of its runs are "
                                    + "missing: repetition 0 of target 1, repetition 1 of target 1. The finished runs "
                                    + "can be read one by one with their own folders.", failureOf(folder));
        }

        @Test
        public void anAbortedRepetitionIsAnError() throws Exception {
            // given
            writeRepetitions(3);
            final Path aborted = folder.resolve("repetition-2");
            Files.delete(aborted.resolve("execution-finished.json"));

            // when, then
            Assertions.assertEquals("The run in the folder '" + aborted + "' was aborted or is still running, since "
                                    + "'execution-finished.json' is missing.", failureOf(folder));
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"numberOfRepetitions", "numberOfTargets"})
        public void anEvaluationOfAnEarlierVersionHasToBeRepeated(final String name) throws Exception {
            // given
            writeTargets(1, 1);
            final Path information = folder.resolve("target-0")
                                           .resolve("repetition-0")
                                           .resolve("execution-information.json");
            replaceIn(information, "\"" + name + "\"", "\"other\"");

            // when, then
            Assertions.assertEquals("The memory model file '" + information + "' has no '" + name + "', so an earlier "
                                    + "version of EvoAl wrote the evaluation. Repeat the evaluation with this version.",
                                    failureOf(folder));
        }

        @Test
        public void runsOfDifferentEvaluationsAreAnError() throws Exception {
            // given
            writeRepetitions(2);
            writeSmallRun(folder.resolve("repetition-2"), EvaluationPosition.withoutTarget(2, 5));

            // when, then
            final String failure = failureOf(folder);
            Assertions.assertTrue(failure.startsWith("The folder '" + folder + "' holds runs of different evaluations"),
                                  failure);
        }
    }
}
