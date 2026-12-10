package de.evoal.optimisation.main.statistics.memory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.optimisation.memory.Execution;
import de.evoal.models.v202704.optimisation.memory.FitnessComponentDefinition;
import de.evoal.models.v202704.optimisation.memory.Identity;
import de.evoal.models.v202704.optimisation.memory.IndividualRecord;
import de.evoal.models.v202704.optimisation.memory.Influence;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;
import de.evoal.models.v202704.optimisation.memory.Mutation;
import de.evoal.models.v202704.optimisation.memory.PropertyDefinition;
import de.evoal.models.v202704.optimisation.memory.PropertyScope;
import de.evoal.models.v202704.optimisation.memory.PropertyValueType;
import de.evoal.models.v202704.optimisation.memory.Recombination;
import de.evoal.models.v202704.optimisation.memory.Replacement;
import de.evoal.models.v202704.optimisation.memory.UnorderedIterationStep;
import de.evoal.models.v202704.optimisation.model.Problem;

import de.evoal.optimisation.EnumSpaces;
import de.evoal.optimisation.api.execution.EvaluationPosition;
import de.evoal.optimisation.api.fitness.Goal;
import de.evoal.optimisation.api.fitness.Goals;
import de.evoal.optimisation.main.fitness.RelativeDistance;

/**
 * The JSON documents of the memory model ({@link MemoryModelJson}): the execution information,
 *   the iterations with their individuals, steps, ranks and relationships, and the finished
 *   execution, each valid against its schema.
 */
public class MemoryModelJsonTest {
    /**
     * No violations of a schema.
     */
    private static final List<String> NONE = List.of();

    /**
     * A single run whose seed is larger than 2^53, which JSON readers like JavaScript cannot
     *   represent exactly as a number.
     */
    private static final RunSetup SINGLE_RUN = new RunSetup("2027.4.0", 9_007_199_254_740_993L, 0, null);

    @TempDir
    private Path folder;

    private final MemoryModelJson json = createJson();

    private static MemoryModelJson createJson() {
        final EAnnotationHelper annotations = new EAnnotationHelper();
        final ConfigurationJson configurations = new ConfigurationJson(EObject::eGet);

        return new MemoryModelJson(annotations, configurations);
    }

    /**
     * @return The JSON text of the field of the individual with the index in the document.
     */
    private static String individualField(final ObjectNode document, final int index, final String field) {
        return document.get("individuals")
                       .get(index)
                       .get(field)
                       .toString();
    }

    private static PropertyDefinition propertyDefinition(final String name, final PropertyScope scope,
                                                         final PropertyValueType valueType, final boolean list) {
        final PropertyDefinition definition = MemoryFactory.eINSTANCE.createPropertyDefinition();
        definition.setName(name);
        definition.setScope(scope);
        definition.setValueType(valueType);
        definition.setList(list);
        definition.setDescription("Description of " + name + ".");

        return definition;
    }

    /**
     * @return The execution information of the problem without documentation and citations, for
     *   the algorithm configuration of {@link MemoryModels}.
     */
    private ObjectNode toExecutionInformation(final Problem problem, final Goals goals,
                                              final List<? extends EObject> fitnessSteps,
                                              final Execution execution, final RunSetup setup) {
        final EObject algorithm = MemoryModels.algorithmConfiguration();
        final List<EObject> noDocumentation = List.of();
        final List<String> noCitations = List.of();

        return json.toExecutionInformation(problem, goals, algorithm, noDocumentation, fitnessSteps, execution,
                                           setup, noCitations);
    }

    /**
     * @return The execution information of the sphere problem of {@link MemoryModels} without
     *   fitness steps, for the execution and the setup.
     */
    private ObjectNode toSphereExecutionInformation(final Execution execution, final RunSetup setup) {
        final Problem problem = MemoryModels.problem();
        final Problem goalProblem = MemoryModels.problem();
        final Goals goals = MemoryModels.goals(goalProblem);
        final List<EObject> noFitnessSteps = List.of();

        return toExecutionInformation(problem, goals, noFitnessSteps, execution, setup);
    }

    /**
     * @return The violations of the document against the schema of the file name.
     */
    private List<String> violationsOf(final ObjectNode document, final String fileName) throws Exception {
        final Path file = folder.resolve(fileName);
        final String content = document.toString();
        Files.writeString(file, content);

        return MemoryModelSchemas.violationsOf(file);
    }

    @Nested
    @DisplayName("given properties of individuals and relationships")
    class Properties {
        @Test
        public void individualPropertiesAreWrittenInOrderAndEmptyOnesAreLeftOut() throws Exception {
            // given
            final IndividualRecord withProperties = MemoryModels.individual(0, new double[] {0.0, 0.0}, 0.0);
            final List<Long> sizes = List.of(1L, 2L);
            withProperties.getProperties().put("reason", "too old");
            withProperties.getProperties().put("sizes", sizes);
            withProperties.getProperties().put("valid", true);
            withProperties.getProperties().put("share", 0.5);
            final IndividualRecord without = MemoryModels.individual(1, new double[] {0.5, 0.0}, 0.25);
            final Iteration iteration = MemoryModels.iteration(0, withProperties, without);

            // when
            final ObjectNode document = json.toIteration(iteration);

            // then
            final String properties = individualField(document, 0, "properties");
            final boolean secondHasProperties = document.get("individuals")
                                                        .get(1)
                                                        .has("properties");
            final List<String> violations = violationsOf(document, "iteration-0.json");
            Assertions.assertEquals("{\"reason\":\"too old\",\"sizes\":[1,2],\"valid\":true,\"share\":0.5}",
                                    properties);
            Assertions.assertFalse(secondHasProperties);
            Assertions.assertEquals(NONE, violations);
        }

        @Test
        public void influencesAreWrittenWithTheirRole() throws Exception {
            // given
            final IndividualRecord personalBest = MemoryModels.individual(0, new double[] {0.0, 0.0}, 0.0);
            final IndividualRecord neighbour = MemoryModels.individual(1, new double[] {0.5, 0.0}, 0.25);
            final IndividualRecord moved = MemoryModels.individual(2, new double[] {0.25, 0.0}, 0.0625);
            final Influence influence = MemoryFactory.eINSTANCE.createInfluence();
            final Influence relationship = MemoryModels.relate(moved, influence, personalBest, neighbour);
            relationship.getProperties().put("role", "neighbour");
            final Iteration iteration = MemoryModels.iteration(2, moved);

            // when
            final ObjectNode document = json.toIteration(iteration);

            // then
            final String relationships = individualField(document, 0, "relationships");
            final List<String> violations = violationsOf(document, "iteration-2.json");
            Assertions.assertEquals("[{\"kind\":\"influence\",\"targets\":[0,1],"
                                    + "\"properties\":{\"role\":\"neighbour\"}}]",
                                    relationships);
            Assertions.assertEquals(NONE, violations);
        }

        @Test
        public void replacementsAreWrittenWithTheirProperties() throws Exception {
            // given
            final IndividualRecord replaced = MemoryModels.individual(0, new double[] {0.0, 0.0}, 0.0);
            final IndividualRecord replacement = MemoryModels.individual(1, new double[] {0.5, 0.0}, 0.25);
            final Replacement replacementRelationship = MemoryFactory.eINSTANCE.createReplacement();
            final Replacement relationship = MemoryModels.relate(replacement, replacementRelationship, replaced);
            relationship.getProperties().put("reason", "maximum-age: age 3 exceeds 2 iterations");
            final Iteration iteration = MemoryModels.iteration(1, replacement);

            // when
            final ObjectNode document = json.toIteration(iteration);

            // then
            final String relationships = individualField(document, 0, "relationships");
            final List<String> violations = violationsOf(document, "iteration-1.json");
            Assertions.assertEquals("[{\"kind\":\"replacement\",\"targets\":[0],"
                                    + "\"properties\":{\"reason\":\"maximum-age: age 3 exceeds 2 iterations\"}}]",
                                    relationships);
            Assertions.assertEquals(NONE, violations);
        }

        @Test
        public void theDefinitionsAreWrittenAndValid() throws Exception {
            // given
            final PropertyDefinition reason = propertyDefinition("reason", PropertyScope.RELATIONSHIP,
                                                                 PropertyValueType.TEXT, false);
            final PropertyDefinition sizes = propertyDefinition("sizes", PropertyScope.INDIVIDUAL,
                                                                PropertyValueType.INTEGER, true);
            final Execution execution = MemoryModels.execution();
            execution.getPropertyDefinitions().add(reason);
            execution.getPropertyDefinitions().add(sizes);

            // when
            final ObjectNode document = toSphereExecutionInformation(execution, SINGLE_RUN);

            // then
            final String definitions = document.get("propertyDefinitions")
                                               .toString();
            final List<String> violations = violationsOf(document, "execution-information.json");
            Assertions.assertEquals("[{\"name\":\"reason\",\"scope\":\"relationship\",\"valueType\":\"text\","
                                    + "\"list\":false,\"description\":\"Description of reason.\"},"
                                    + "{\"name\":\"sizes\",\"scope\":\"individual\",\"valueType\":\"integer\","
                                    + "\"list\":true,\"description\":\"Description of sizes.\"}]",
                                    definitions);
            Assertions.assertEquals(NONE, violations);
        }

        @Test
        public void withoutDefinitionsThereIsNoSuchField() {
            // given
            final Execution execution = MemoryModels.execution();

            // when
            final ObjectNode document = toSphereExecutionInformation(execution, SINGLE_RUN);

            // then
            final boolean hasDefinitions = document.has("propertyDefinitions");
            Assertions.assertFalse(hasDefinitions);
        }
    }

    @Nested
    @DisplayName("given a search space with enums")
    class Enums {
        private final EnumSpaces enums = new EnumSpaces();

        @Test
        public void aFeatureHasTheLiteralsInTheirOrder() throws Exception {
            // given
            final Execution execution = MemoryModels.execution();
            final Problem problem = MemoryModels.problem();
            problem.setSearchSpace(enums.space.getEClass());
            final Goals goals = MemoryModels.goals(problem);

            // when
            final ObjectNode document = toExecutionInformation(problem, goals, List.of(), execution, SINGLE_RUN);

            // then
            final String searchSpace = document.get("searchSpace")
                                               .toString();
            Assertions.assertEquals("[{\"name\":\"c\",\"type\":\"enum\",\"literals\":[\"red\",\"green\",\"blue\"],"
                                    + "\"scale\":\"nominal\"},"
                                    + "{\"name\":\"s\",\"type\":\"enum\",\"literals\":[\"small\",\"medium\",\"large\"],"
                                    + "\"scale\":\"ordinal\"}]", searchSpace);
            Assertions.assertEquals(NONE, violationsOf(document, "execution-information.json"));
        }

        @Test
        public void aMissingValueIsNull() throws Exception {
            // given
            final IndividualRecord individual = MemoryModels.individual(0, new double[] {0.0, 0.0}, 0.0);
            individual.setInput(enums.row("red", null));
            final Iteration iteration = MemoryModels.iteration(0, individual);

            // when
            final ObjectNode document = json.toIteration(iteration);

            // then
            Assertions.assertEquals("{\"c\":\"red\",\"s\":null}", individualField(document, 0, "input"));
            Assertions.assertEquals(NONE, violationsOf(document, "iteration-0.json"));
        }
    }

    @Nested
    @DisplayName("given a problem with declared bounds and scales")
    class ExecutionInformation {
        @Test
        public void featuresHaveTypeAndOnlyTheDeclaredScaleAndBounds() {
            // given
            final Execution execution = MemoryModels.execution();

            // when
            final ObjectNode document = toSphereExecutionInformation(execution, SINGLE_RUN);

            // then
            final String expectedSearchSpace = "[{\"name\":\"x:0\",\"type\":\"real\",\"scale\":\"quotient\","
                    + "\"lowerBound\":{\"value\":-5.0,\"inclusive\":true},"
                    + "\"upperBound\":{\"value\":5.0,\"inclusive\":false}},"
                    + "{\"name\":\"x:1\",\"type\":\"real\"}]";
            final String searchSpace = document.get("searchSpace")
                                               .toString();
            Assertions.assertEquals(expectedSearchSpace, searchSpace);
        }

        @Test
        public void metricDefinitionsUseLowerCaseLiterals() {
            // given
            final Execution execution = MemoryModels.execution();

            // when
            final ObjectNode document = toSphereExecutionInformation(execution, SINGLE_RUN);

            // then
            final String expectedFirstDefinition = "{\"name\":\"evaluations.real\",\"kind\":\"counter\","
                    + "\"valueType\":\"integer\",\"scope\":\"iteration\","
                    + "\"description\":\"Description of evaluations.real.\"}";
            final String firstDefinition = document.get("metricDefinitions")
                                                   .get(0)
                                                   .toString();
            Assertions.assertEquals(expectedFirstDefinition, firstDefinition);
        }

        @Test
        public void problemAlgorithmAndSetupAreDescribed() {
            // given
            final Execution execution = MemoryModels.execution();

            // when
            final ObjectNode document = toSphereExecutionInformation(execution, SINGLE_RUN);

            // then
            final String formatVersion = document.get("formatVersion")
                                                 .asString();
            final String problem = document.get("problem")
                                           .toString();
            final String algorithm = document.get("algorithm")
                                             .toString();
            final String documentation = document.get("documentation")
                                                 .toString();
            final String setup = document.get("setup")
                                         .toString();
            Assertions.assertEquals("2027.4.0", formatVersion);
            Assertions.assertEquals("{\"name\":\"sphere\",\"goals\":[{\"feature\":\"y:0\",\"direction\":\"minimise\"}],"
                                    + "\"function\":{\"type\":\"de.evoal.test.sphere-function\",\"attributes\":{}}}",
                                    problem);
            Assertions.assertEquals("{\"type\":\"de.evoal.test.algorithm\",\"attributes\":{}}", algorithm);
            Assertions.assertEquals("[]", documentation);
            Assertions.assertEquals("{\"evoalVersion\":\"2027.4.0\",\"seed\":\"9007199254740993\",\"run\":0}",
                                    setup);
        }

        @Test
        public void theDataOfTheProblemIsWrittenAndValid() throws Exception {
            // given
            final Configuration data = MemoryModels.configuration("graph");
            final Problem problem = MemoryModels.problem();
            problem.setProblemData(data);
            final Problem goalProblem = MemoryModels.problem();
            final Goals goals = MemoryModels.goals(goalProblem);
            final List<EObject> noFitnessSteps = List.of();
            final Execution execution = MemoryModels.execution();

            // when
            final ObjectNode document = toExecutionInformation(problem, goals, noFitnessSteps, execution, SINGLE_RUN);

            // then
            final String writtenData = document.get("problem")
                                               .get("problemData")
                                               .toString();
            final List<String> violations = violationsOf(document, "execution-information.json");
            Assertions.assertEquals("{\"type\":\"de.evoal.test.graph\",\"attributes\":{}}", writtenData);
            Assertions.assertEquals(NONE, violations);
        }

        @Test
        public void aProblemWithoutDataHasNoDataAndIsValid() throws Exception {
            // given
            final Execution execution = MemoryModels.execution();

            // when
            final ObjectNode document = toSphereExecutionInformation(execution, SINGLE_RUN);

            // then
            final boolean hasData = document.get("problem")
                                            .has("problemData");
            final List<String> violations = violationsOf(document, "execution-information.json");
            Assertions.assertFalse(hasData);
            Assertions.assertEquals(NONE, violations);
        }

        @Test
        public void dataOfTheProblemThatIsNoConfigurationIsInvalid() throws Exception {
            // given
            final Execution execution = MemoryModels.execution();
            final ObjectNode document = toSphereExecutionInformation(execution, SINGLE_RUN);
            final ObjectNode problem = (ObjectNode) document.get("problem");
            problem.put("problemData", "graph");

            // when
            final List<String> violations = violationsOf(document, "execution-information.json");

            // then
            final boolean valid = violations.isEmpty();
            Assertions.assertFalse(valid);
        }

        @Test
        public void targetGoalsWriteTheirTargetAndDistance() {
            // given
            final Configuration distance = MemoryModels.distance(0.5);
            final Problem problem = MemoryModels.targetProblem(1.0, distance);
            final EStructuralFeature objective = problem.getGoals()
                                                        .getFirst()
                                                        .getData();
            final Goal target = new Goal.Target(objective, 1.5, new RelativeDistance());
            final List<Goal> goalList = List.of(target);
            final Goals goals = new Goals(goalList);
            final List<EObject> noFitnessSteps = List.of();
            final Execution execution = MemoryModels.execution();

            // when
            final ObjectNode document = toExecutionInformation(problem, goals, noFitnessSteps, execution, SINGLE_RUN);

            // then
            final String writtenGoals = document.get("problem")
                                                .get("goals")
                                                .toString();
            Assertions.assertEquals("[{\"feature\":\"y:0\",\"direction\":\"target\",\"target\":1.5,"
                                    + "\"distance\":{\"type\":\"de.evoal.test.relative-distance\","
                                    + "\"attributes\":{\"scale\":0.5}}}]",
                                    writtenGoals);
        }

        @Test
        public void theEvaluationSetupWritesRepetitionAndTarget() {
            // given
            final EvaluationPosition position = EvaluationPosition.withTarget(3, 10, 1, 2);
            final RunSetup setup = new RunSetup("2027.4.0", -7, 13, position);
            final Execution execution = MemoryModels.execution();

            // when
            final ObjectNode document = toSphereExecutionInformation(execution, setup);

            // then
            final String expectedSetup = "{\"evoalVersion\":\"2027.4.0\",\"seed\":\"-7\",\"run\":13,"
                    + "\"repetition\":3,\"target\":1}";
            final String writtenSetup = document.get("setup")
                                                .toString();
            Assertions.assertEquals(expectedSetup, writtenSetup);
        }

        @Test
        public void theFitnessComponentsAndConfiguredStepsAreDescribed() {
            // given
            final Execution execution = MemoryModels.execution();
            final FitnessComponentDefinition violation = MemoryFactory.eINSTANCE.createFitnessComponentDefinition();
            violation.setName("violation");
            execution.getFitnessComponents().add(violation);

            final Configuration step = MemoryModels.distance(2.0);
            final List<Configuration> steps = List.of(step);
            final Problem problem = MemoryModels.problem();
            final Problem goalProblem = MemoryModels.problem();
            final Goals goals = MemoryModels.goals(goalProblem);

            // when
            final ObjectNode document = toExecutionInformation(problem, goals, steps, execution, SINGLE_RUN);

            // then
            final String fitness = document.get("fitness")
                                           .toString();
            Assertions.assertEquals("{\"components\":[{\"name\":\"y:0\",\"goal\":\"y:0\"},{\"name\":\"violation\"}],"
                                    + "\"steps\":[{\"type\":\"de.evoal.test.relative-distance\","
                                    + "\"attributes\":{\"scale\":2.0}}]}",
                                    fitness);
        }
    }

    @Nested
    @DisplayName("given an iteration whose step and ranks share individuals")
    class SharedIndividuals {
        private Iteration iteration;

        @Test
        public void anIdWithAnotherFitnessIsRejected() {
            // given
            final IndividualRecord different = MemoryModels.individual(4, new double[] {1.5, 2.0}, 1.0);
            different.getFitness().set(0, -1.0);
            iteration.getRanks().getFirst().getMembers().add(different);

            // when
            final Executable conversion = () -> json.toIteration(iteration);

            // then
            Assertions.assertThrows(IllegalStateException.class, conversion);
        }

        @Test
        public void anIdWithOtherValuesIsRejected() {
            // given
            final IndividualRecord different = MemoryModels.individual(4, new double[] {9.0, 9.0}, 9.0);
            iteration.getRanks().getFirst().getMembers().add(different);

            // when
            final Executable conversion = () -> json.toIteration(iteration);

            // then
            Assertions.assertThrows(IllegalStateException.class, conversion);
        }

        @BeforeEach
        public void createIteration() {
            final IndividualRecord first = MemoryModels.individual(3, new double[] {0.5, 1.0}, 2.0);
            final IndividualRecord second = MemoryModels.individual(4, new double[] {1.5, 2.0}, 1.0);
            final IndividualRecord firstAgain = MemoryModels.individual(3, new double[] {0.5, 1.0}, 2.0);
            final List<IndividualRecord> stepIndividuals = List.of(first, second);

            final UnorderedIterationStep step = MemoryFactory.eINSTANCE.createUnorderedIterationStep();
            step.setDescription("neighbours");
            step.getIndividuals().addAll(stepIndividuals);

            iteration = MemoryModels.iteration(1, firstAgain);
            iteration.getSteps().add(step);
        }

        @Test
        public void everyIndividualIsListedOnceInOrderOfFirstOccurrence() {
            // when
            final ObjectNode document = json.toIteration(iteration);

            // then
            final String expectedIndividuals = "[{\"id\":3,\"input\":{\"x:0\":0.5,\"x:1\":1.0},"
                    + "\"output\":{\"y:0\":2.0},\"fitness\":[2.0],\"relationships\":[]},"
                    + "{\"id\":4,\"input\":{\"x:0\":1.5,\"x:1\":2.0},\"output\":{\"y:0\":1.0},"
                    + "\"fitness\":[1.0],\"relationships\":[]}]";
            final String individuals = document.get("individuals")
                                               .toString();
            Assertions.assertEquals(expectedIndividuals, individuals);
        }

        private IndividualRecord firstOfStep() {
            final UnorderedIterationStep step = (UnorderedIterationStep) iteration.getSteps().getFirst();

            return step.getIndividuals().get(0);
        }

        /**
         * Relates the first individual of the step to the second as mutation, and the member of
         *   the ranks to the individual 1 of the previous iteration as identity.
         */
        private void relateToPredecessors() {
            final IndividualRecord previous = MemoryModels.individual(1, new double[] {0.5, 1.0}, 2.0);
            final IndividualRecord mutated = firstOfStep();
            final IndividualRecord parent = secondOfStep();
            final Mutation mutation = MemoryFactory.eINSTANCE.createMutation();
            MemoryModels.relate(mutated, mutation, parent);

            final IndividualRecord member = iteration.getRanks()
                                                     .getFirst()
                                                     .getMembers()
                                                     .getFirst();
            final Identity identity = MemoryFactory.eINSTANCE.createIdentity();
            MemoryModels.relate(member, identity, previous);
        }

        private IndividualRecord secondOfStep() {
            final UnorderedIterationStep step = (UnorderedIterationStep) iteration.getSteps().getFirst();

            return step.getIndividuals().get(1);
        }

        @Test
        public void stepsAndRanksReferToTheIds() {
            // when
            final ObjectNode document = json.toIteration(iteration);

            // then
            final String steps = document.get("steps")
                                         .toString();
            final String ranks = document.get("ranks")
                                         .toString();
            final String metrics = document.get("metrics")
                                           .toString();
            Assertions.assertEquals("[{\"kind\":\"unordered\",\"description\":\"neighbours\",\"individuals\":[3,4]}]",
                                    steps);
            Assertions.assertEquals("[{\"number\":0,\"members\":[3]}]", ranks);
            Assertions.assertEquals("{\"evaluations.real\":2}", metrics);
        }

        @Test
        public void theFinalVersionHoldsOnlyTheMembersWithTheirRelationshipsToThePreviousIteration() {
            // given: in the step 3 mutates 4, in the ranks 3 is a copy of 1 of the previous iteration
            relateToPredecessors();

            // when
            final ObjectNode document = json.toIteration(iteration, false);

            // then
            final String expectedIndividuals = "[{\"id\":3,\"input\":{\"x:0\":0.5,\"x:1\":1.0},"
                    + "\"output\":{\"y:0\":2.0},"
                    + "\"fitness\":[2.0],\"relationships\":[{\"kind\":\"identity\",\"targets\":[1]}]}]";
            final String individuals = document.get("individuals")
                                               .toString();
            final String steps = document.get("steps")
                                         .toString();
            Assertions.assertEquals(expectedIndividuals, individuals);
            Assertions.assertEquals("[]", steps);
        }

        @Test
        public void theStepsVersionRelatesTheIndividualsOfTheStepsToTheirDirectPredecessors() {
            // given
            relateToPredecessors();

            // when
            final ObjectNode document = json.toIteration(iteration, true);

            // then
            final String relationships = individualField(document, 0, "relationships");
            Assertions.assertEquals("[{\"kind\":\"mutation\",\"targets\":[4]}]", relationships);
        }
    }

    @Nested
    @DisplayName("given individuals with relationships to earlier individuals")
    class Lineage {
        @Test
        public void anIterationWithoutBestSoFarHasNoSuchField() {
            // given
            final IndividualRecord individual = MemoryModels.individual(0, new double[] {0.0, 0.0}, 0.0);
            final Iteration iteration = MemoryModels.iteration(0, individual);

            // when
            final ObjectNode document = json.toIteration(iteration);

            // then
            final boolean hasBestSoFar = document.has("bestSoFar");
            Assertions.assertFalse(hasBestSoFar);
        }

        @Test
        public void aRecombinationWithoutRecordedSiblingHasNoPartner() throws Exception {
            // given
            final IndividualRecord father = MemoryModels.individual(0, new double[] {0.0, 0.0}, 0.0);
            final IndividualRecord mother = MemoryModels.individual(1, new double[] {1.0, 1.0}, 2.0);
            final IndividualRecord son = MemoryModels.individual(2, new double[] {0.0, 1.0}, 1.0);
            final Recombination recombination = MemoryFactory.eINSTANCE.createRecombination();
            MemoryModels.relate(son, recombination, father, mother);
            final Iteration iteration = MemoryModels.iteration(1, son);

            // when
            final ObjectNode document = json.toIteration(iteration);

            // then
            final String relationships = individualField(document, 0, "relationships");
            final List<String> violations = violationsOf(document, "iteration-1.json");
            Assertions.assertEquals("[{\"kind\":\"recombination\",\"targets\":[0,1]}]", relationships);
            Assertions.assertEquals(NONE, violations);
        }

        @Test
        public void mutationsReferToTheirTargetsById() {
            // given
            final IndividualRecord parent = MemoryModels.individual(0, new double[] {0.0, 0.0}, 0.0);
            final IndividualRecord child = MemoryModels.individual(1, new double[] {0.5, 0.0}, 0.25);
            final Mutation mutation = MemoryFactory.eINSTANCE.createMutation();
            MemoryModels.relate(child, mutation, parent);
            final Iteration iteration = MemoryModels.iteration(1, child);

            // when
            final ObjectNode document = json.toIteration(iteration);

            // then
            final String relationships = individualField(document, 0, "relationships");
            Assertions.assertEquals("[{\"kind\":\"mutation\",\"targets\":[0]}]", relationships);
        }

        @Test
        public void recombinationsWriteTheirPartner() {
            // given
            final IndividualRecord father = MemoryModels.individual(0, new double[] {0.0, 0.0}, 0.0);
            final IndividualRecord mother = MemoryModels.individual(1, new double[] {1.0, 1.0}, 2.0);
            final IndividualRecord son = MemoryModels.individual(2, new double[] {0.0, 1.0}, 1.0);
            final IndividualRecord daughter = MemoryModels.individual(3, new double[] {1.0, 0.0}, 1.0);

            final Recombination sonsRecombination = MemoryFactory.eINSTANCE.createRecombination();
            final Recombination daughtersRecombination = MemoryFactory.eINSTANCE.createRecombination();
            final Recombination sonsOrigin = MemoryModels.relate(son, sonsRecombination, father, mother);
            final Recombination daughtersOrigin = MemoryModels.relate(daughter, daughtersRecombination, father,
                                                                      mother);
            sonsOrigin.setOther(daughtersOrigin);
            daughtersOrigin.setOther(sonsOrigin);
            final Iteration iteration = MemoryModels.iteration(1, son, daughter);

            // when
            final ObjectNode document = json.toIteration(iteration);

            // then
            final String relationships = individualField(document, 0, "relationships");
            Assertions.assertEquals("[{\"kind\":\"recombination\",\"targets\":[0,1],\"partner\":3}]", relationships);
        }

        @Test
        public void theBestSoFarIsWrittenAsIdEvenFromAnEarlierIteration() {
            // given
            final IndividualRecord best = MemoryModels.individual(0, new double[] {0.0, 0.0}, 0.0);
            final IndividualRecord worse = MemoryModels.individual(1, new double[] {0.5, 0.0}, 0.25);
            final Iteration iteration = MemoryModels.iteration(1, worse);
            iteration.setBestSoFar(best);

            // when
            final ObjectNode document = json.toIteration(iteration);

            // then
            final int bestSoFar = document.get("bestSoFar")
                                          .intValue();
            Assertions.assertEquals(0, bestSoFar);
        }
    }

    @Nested
    @DisplayName("given values that are zero or not finite")
    class SpecialValues {
        @Test
        public void nonFiniteNumbersAreWrittenAsStrings() {
            // given
            final IndividualRecord individual = MemoryModels.individual(0,
                                                                        new double[] {Double.NaN,
                                                                                      Double.NEGATIVE_INFINITY},
                                                                        Double.POSITIVE_INFINITY);
            final Iteration iteration = MemoryModels.iteration(0, individual);

            // when
            final ObjectNode document = json.toIteration(iteration);

            // then
            final JsonNode written = document.get("individuals")
                                             .get(0);
            final String input = written.get("input")
                                        .toString();
            final String output = written.get("output")
                                         .toString();
            final String fitness = written.get("fitness")
                                          .toString();
            Assertions.assertEquals("{\"x:0\":\"NaN\",\"x:1\":\"-Infinity\"}", input);
            Assertions.assertEquals("{\"y:0\":\"Infinity\"}", output);
            Assertions.assertEquals("[\"Infinity\"]", fitness);
        }

        @Test
        public void unevaluatedIndividualsHaveNoOutputValuesAndNoFitness() {
            // given
            final IndividualRecord individual = MemoryModels.individual(0, new double[] {1.0, 1.0}, 0.0);
            individual.setOutput(null);
            individual.getFitness().clear();
            final Iteration iteration = MemoryModels.iteration(0, individual);

            // when
            final ObjectNode document = json.toIteration(iteration);

            // then
            final String output = individualField(document, 0, "output");
            final String fitness = individualField(document, 0, "fitness");
            Assertions.assertEquals("{}", output);
            Assertions.assertEquals("[]", fitness);
        }

        @Test
        public void zeroIsWrittenAsANumber() {
            // given
            final IndividualRecord individual = MemoryModels.individual(0, new double[] {0.0, -0.0}, 0.0);
            final Iteration iteration = MemoryModels.iteration(0, individual);

            // when
            final ObjectNode document = json.toIteration(iteration);

            // then
            final String input = individualField(document, 0, "input");
            Assertions.assertEquals("{\"x:0\":0.0,\"x:1\":-0.0}", input);
        }
    }

    @Nested
    @DisplayName("given a finished execution")
    class ExecutionFinished {
        @Test
        public void numberOfIterationsBestAndExecutionMetricsAreWritten() {
            // given
            final List<Integer> best = List.of(4);
            final Execution execution = MemoryModels.execution();

            // when
            final ObjectNode document = json.toExecutionFinished(5, best, execution);

            // then
            final String written = document.toString();
            Assertions.assertEquals("{\"formatVersion\":\"2027.4.0\",\"numberOfIterations\":5,\"best\":[4],"
                                    + "\"metrics\":{\"evaluations.real.budget\":20}}",
                                    written);
        }
    }
}
