package de.evoal.optimisation.main.statistics.memory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

import org.slf4j.LoggerFactory;

import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.optimisation.memory.Execution;
import de.evoal.models.v202704.optimisation.memory.FitnessComponentDefinition;
import de.evoal.models.v202704.optimisation.memory.Identity;
import de.evoal.models.v202704.optimisation.memory.IndividualRecord;
import de.evoal.models.v202704.optimisation.memory.Influence;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;
import de.evoal.models.v202704.optimisation.memory.MetricDefinition;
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
import de.evoal.optimisation.api.run.IterationBudgetReporting;
import de.evoal.optimisation.api.statistics.writer.ModelToText;
import de.evoal.optimisation.api.statistics.writer.ModelToTextException;
import de.evoal.optimisation.main.fitness.RelativeDistance;

/**
 * The JSON documents of the memory model ({@link MemoryModelJson}): the execution information,
 *   the iterations with their individuals, steps, ranks and relationships, the texts of their
 *   models, and the finished execution, each valid against its schema.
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
                    + "\"repetition\":3,\"numberOfRepetitions\":10,\"target\":1,\"numberOfTargets\":2}";
            final String writtenSetup = document.get("setup")
                                                .toString();
            Assertions.assertEquals(expectedSetup, writtenSetup);
        }

        @Test
        public void theOverridesAreWrittenInTheSetupInTheirOrderAndTheDocumentIsValid() throws Exception {
            // given
            final List<String> overrides = List.of("/algorithm/'size-of-population' := 40",
                                                   "/algorithm/'stopping-criteria' -= [1]");
            final RunSetup setup = new RunSetup("2027.4.0", 1, 0, null, overrides);
            final Execution execution = MemoryModels.execution();

            // when
            final ObjectNode document = toSphereExecutionInformation(execution, setup);

            // then
            Assertions.assertEquals("[\"/algorithm/'size-of-population' := 40\","
                                    + "\"/algorithm/'stopping-criteria' -= [1]\"]",
                                    document.get("setup").get("overrides").toString());
            Assertions.assertEquals(NONE, violationsOf(document, "execution-information.json"));
        }

        @Test
        public void withoutOverridesTheSetupHasNoOverrides() {
            // when
            final ObjectNode document = toSphereExecutionInformation(MemoryModels.execution(), SINGLE_RUN);

            // then
            Assertions.assertFalse(document.get("setup").has("overrides"));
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
        private static EAttribute attribute(final String name, final EDataType type) {
            final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
            attribute.setName(name);
            attribute.setEType(type);
            attribute.setUnsettable(true);

            return attribute;
        }

        private static Space spaceWith(final EAttribute... attributes) {
            final EClass type = EcoreFactory.eINSTANCE.createEClass();
            type.setName("Space");
            type.getEStructuralFeatures().addAll(List.of(attributes));
            final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
            ePackage.getEClassifiers().add(type);

            return new Space(type);
        }

        @Test
        public void missingValuesAreWrittenAsNullAndSetDefaultsAsValues() {
            // given
            final Space space = spaceWith(attribute("real", EcorePackage.Literals.EDOUBLE),
                                          attribute("integer", EcorePackage.Literals.EINT),
                                          attribute("truth", EcorePackage.Literals.EBOOLEAN));
            final IndividualRecord unset = MemoryModels.individual(0, new double[0], 0.0);
            final TypedEObject missing = space.newEObject();
            unset.setInput(missing);

            final IndividualRecord zero = MemoryModels.individual(1, new double[0], 0.0);
            final TypedEObject defaults = space.newEObject();
            for(final EStructuralFeature feature : space) {
                final Object defaultValue = feature.getDefaultValue();
                defaults.eSet(feature, defaultValue);
            }
            zero.setInput(defaults);
            final TypedEObject missingObjective = MemoryModels.OPTIMISATION_SPACE.newEObject();
            zero.setOutput(missingObjective);
            final Iteration iteration = MemoryModels.iteration(0, unset, zero);

            // when
            final ObjectNode document = json.toIteration(iteration);

            // then
            Assertions.assertEquals("{\"real\":null,\"integer\":null,\"truth\":null}",
                                    individualField(document, 0, "input"));
            Assertions.assertEquals("{\"real\":0.0,\"integer\":0,\"truth\":false}",
                                    individualField(document, 1, "input"));
            Assertions.assertEquals("{\"y:0\":null}", individualField(document, 1, "output"));
        }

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
    @DisplayName("given execution metrics recorded before the run, e.g. the plan of the run")
    class ExecutionMetricsBeforeTheRun {
        @Test
        public void theValuesAreWrittenRightAfterTheDefinitionsAndAreValid() throws Exception {
            // given: the budget of 20 real evaluations of MemoryModels and the iteration maximum 100
            final MetricDefinition iterationBudget = IterationBudgetReporting.budgetDefinition();
            final Execution execution = MemoryModels.execution();
            execution.getMetricDefinitions().add(iterationBudget);
            execution.getMetrics().put("iterations.budget", 100L);

            // when
            final ObjectNode document = toSphereExecutionInformation(execution, SINGLE_RUN);

            // then
            final String written = document.toString();
            final String metricsAfterDefinitions = "sets an iteration maximum.\"}],\"metrics\":{"
                                                   + "\"evaluations.real.budget\":20,\"iterations.budget\":100},"
                                                   + "\"setup\":";
            final boolean writesTheValuesAfterTheDefinitions = written.contains(metricsAfterDefinitions);
            final List<String> violations = violationsOf(document, "execution-information.json");
            Assertions.assertTrue(writesTheValuesAfterTheDefinitions, written);
            Assertions.assertEquals(NONE, violations);
        }

        @Test
        public void withoutValuesTheMetricsAreEmptyAndValid() throws Exception {
            // given: a run whose criteria set no maximum, or whose plan was not stated
            final Execution execution = MemoryModels.execution();
            execution.getMetrics().clear();

            // when
            final ObjectNode document = toSphereExecutionInformation(execution, SINGLE_RUN);

            // then
            final String metrics = document.get("metrics")
                                           .toString();
            final List<String> violations = violationsOf(document, "execution-information.json");
            Assertions.assertEquals("{}", metrics);
            Assertions.assertEquals(NONE, violations);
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

    @Nested
    @DisplayName("given model-to-text transformations of a search space with two models")
    class Texts {
        private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

        private Level levelBefore;

        private final Logger logger = (Logger) LoggerFactory.getLogger(MemoryModelJson.class);

        private EClass nodeClass;

        private EReference other;

        private Space searchSpace;

        /**
         * The labels of the models that the transformation of {@code tree} transformed, in order.
         */
        private final List<String> transformed = new ArrayList<>();

        private EReference tree;

        @Test
        public void aFailingTransformationGivesNoTextAndIsLoggedOnce() throws Exception {
            // given
            final ModelToText failing = model -> {
                final String label = labelOf(model);
                return switch(label) {
                    case "checked" -> throw new ModelToTextException("The template fails on " + label + ".");
                    case "unchecked" -> throw new IllegalStateException("A plugin fails on " + label + ".");
                    default -> "node " + label;
                };
            };
            final MemoryModelJson converter = converter(failing);
            final IndividualRecord checked = individual(0, "checked", null);
            final IndividualRecord unchecked = individual(1, "unchecked", null);
            final IndividualRecord fine = individual(2, "fine", null);
            final IndividualRecord checkedAgain = individual(3, "checked", null);
            final Iteration iteration = MemoryModels.iteration(0, checked, unchecked, fine, checkedAgain);

            // when
            final ObjectNode document = converter.toIteration(iteration, false);

            // then
            final String texts0 = textsOf(document, 0);
            Assertions.assertNull(texts0);
            final String texts1 = textsOf(document, 1);
            Assertions.assertNull(texts1);
            final String texts2 = textsOf(document, 2);
            Assertions.assertEquals("{\"tree\":\"node fine\"}", texts2);
            final String texts3 = textsOf(document, 3);
            Assertions.assertNull(texts3);
            final long errors = appender.list
                                        .stream()
                                        .filter(event -> event.getLevel() == Level.ERROR)
                                        .count();
            Assertions.assertEquals(1, errors);
            final List<String> violations = violationsOf(document);
            Assertions.assertEquals(NONE, violations);
        }

        @Test
        public void aStackOverflowGivesNoTextAndIsLoggedOnce() throws Exception {
            // given
            final ModelToText overflowing = model -> {
                throw new StackOverflowError();
            };
            final MemoryModelJson converter = converter(overflowing);
            final IndividualRecord first = individual(0, "deep", null);
            final IndividualRecord second = individual(1, "deeper", null);
            final Iteration iteration = MemoryModels.iteration(0, first, second);

            // when
            final ObjectNode document = converter.toIteration(iteration, false);

            // then
            final String texts0 = textsOf(document, 0);
            final String texts1 = textsOf(document, 1);
            Assertions.assertNull(texts0);
            Assertions.assertNull(texts1);
            final long errors = appender.list
                                        .stream()
                                        .filter(event -> event.getLevel() == Level.ERROR)
                                        .count();
            Assertions.assertEquals(1, errors);
        }

        @Test
        public void anUnsetModelHasNoText() throws Exception {
            // given
            final ModelToText labels = labels();
            final MemoryModelJson converter = converter(labels);
            final IndividualRecord individual = individual(0, null, "b");
            final Iteration iteration = MemoryModels.iteration(0, individual);

            // when
            final ObjectNode document = converter.toIteration(iteration, false);

            // then
            final String texts0 = textsOf(document, 0);
            Assertions.assertNull(texts0);
            final List<String> nothing = List.of();
            Assertions.assertEquals(nothing, transformed);
            final List<String> violations = violationsOf(document);
            Assertions.assertEquals(NONE, violations);
        }

        /**
         * @return The converter with the transformation for {@code tree} only.
         */
        private MemoryModelJson converter(final ModelToText transformation) {
            final EAnnotationHelper annotations = new EAnnotationHelper();
            final ConfigurationJson configurations = new ConfigurationJson(EObject::eGet);
            final Map<String, ModelToText> texts = new LinkedHashMap<>();
            texts.put("tree", transformation);

            return new MemoryModelJson(annotations, configurations, texts);
        }

        @BeforeEach
        public void createSearchSpace() {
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

            tree = reference("tree");
            other = reference("other");
            final EClass space = EcoreFactory.eINSTANCE.createEClass();
            space.setName("Space");
            space.getEStructuralFeatures().add(tree);
            space.getEStructuralFeatures().add(other);
            final EPackage spacePackage = EcoreFactory.eINSTANCE.createEPackage();
            spacePackage.getEClassifiers().add(space);
            searchSpace = new Space(space);
        }

        @Test
        public void eachIndividualIsTransformedOnceWhileItIsInTheIterations() {
            // given
            final ModelToText labels = labels();
            final MemoryModelJson converter = converter(labels);
            final IndividualRecord survivor = individual(0, "a", null);
            final IndividualRecord child = individual(1, "b", null);

            // when (an iteration contains its members, so each one is created right before it is written)
            final Iteration first = MemoryModels.iteration(0, survivor);
            converter.toIteration(first, false);
            final Iteration second = MemoryModels.iteration(1, survivor, child);
            converter.toIteration(second, false);
            final Iteration third = MemoryModels.iteration(2, survivor, child);
            final ObjectNode thirdDocument = converter.toIteration(third, false);
            final Iteration fourth = MemoryModels.iteration(3, child);
            converter.toIteration(fourth, false);
            final Iteration fifth = MemoryModels.iteration(4, survivor);
            converter.toIteration(fifth, false);

            // then
            final String texts0 = textsOf(thirdDocument, 0);
            Assertions.assertEquals("{\"tree\":\"node a\"}", texts0);
            final String texts1 = textsOf(thirdDocument, 1);
            Assertions.assertEquals("{\"tree\":\"node b\"}", texts1);
            // the texts are kept for the last iteration only, so 'a' is transformed again in iteration 4
            final List<String> expectedLabels = List.of("a", "b", "a");
            Assertions.assertEquals(expectedLabels, transformed);
        }

        @Test
        public void failuresOfTwoDataAreLoggedOnceEach() {
            // given
            final ModelToText failing = model -> {
                throw new IllegalStateException("A plugin fails.");
            };
            final EAnnotationHelper annotations = new EAnnotationHelper();
            final ConfigurationJson configurations = new ConfigurationJson(EObject::eGet);
            final Map<String, ModelToText> texts = Map.of("tree", failing, "other", failing);
            final MemoryModelJson converter = new MemoryModelJson(annotations, configurations, texts);
            final IndividualRecord first = individual(0, "a", "b");
            final IndividualRecord second = individual(1, "c", "d");

            // when (an iteration contains its members, so each one is created right before it is written)
            final Iteration firstIteration = MemoryModels.iteration(0, first, second);
            converter.toIteration(firstIteration, false);
            final Iteration secondIteration = MemoryModels.iteration(1, second, first);
            converter.toIteration(secondIteration, false);

            // then
            final long errors = appender.list
                                        .stream()
                                        .filter(event -> event.getLevel() == Level.ERROR)
                                        .count();
            Assertions.assertEquals(2, errors);
        }

        /**
         * @return An individual whose models have the labels, {@code null} for an unset model.
         */
        private IndividualRecord individual(final int id, final String treeLabel, final String otherLabel) {
            final TypedEObject input = searchSpace.newEObject();
            if(treeLabel != null) {
                final EObject treeNode = node(treeLabel);
                input.eSet(tree, treeNode);
            }
            if(otherLabel != null) {
                final EObject otherNode = node(otherLabel);
                input.eSet(other, otherNode);
            }

            final IndividualRecord individual = MemoryModels.individual(id, new double[0], 1.0);
            individual.setInput(input);

            return individual;
        }

        /**
         * @return The label of the node.
         */
        private String labelOf(final EObject node) {
            final EStructuralFeature label = nodeClass.getEStructuralFeature("label");

            return (String) node.eGet(label);
        }

        /**
         * @return The transformation that records the label of every model and writes
         *   {@code node <label>}.
         */
        private ModelToText labels() {
            return model -> {
                final String label = labelOf(model);
                transformed.add(label);

                return "node " + label;
            };
        }

        @BeforeEach
        public void listenToTheLog() {
            levelBefore = logger.getLevel();
            logger.setLevel(Level.INFO);
            appender.start();
            logger.addAppender(appender);
        }

        @Test
        public void membersOutputsOfStepsAndTheBestSoFarHaveTexts() throws Exception {
            // given
            final ModelToText labels = labels();
            final MemoryModelJson converter = converter(labels);
            final IndividualRecord member = individual(0, "member", null);
            final IndividualRecord output = individual(1, "output", null);
            final IndividualRecord best = individual(2, "best", null);
            final UnorderedIterationStep step = MemoryFactory.eINSTANCE.createUnorderedIterationStep();
            step.setDescription("offspring");
            step.getIndividuals().add(output);
            final Iteration iteration = MemoryModels.iteration(0, member);
            iteration.getSteps().add(step);

            // when
            final ObjectNode document = converter.toIteration(iteration, true, best);

            // then
            final String texts0 = textsOf(document, 0);
            Assertions.assertEquals("{\"tree\":\"node output\"}", texts0);
            final String texts1 = textsOf(document, 1);
            Assertions.assertEquals("{\"tree\":\"node member\"}", texts1);
            final String texts2 = textsOf(document, 2);
            Assertions.assertEquals("{\"tree\":\"node best\"}", texts2);
            final List<String> violations = violationsOf(document);
            Assertions.assertEquals(NONE, violations);
        }

        private EObject node(final String label) {
            final EObject node = EcoreUtil.create(nodeClass);
            final EStructuralFeature labelFeature = nodeClass.getEStructuralFeature("label");
            node.eSet(labelFeature, label);

            return node;
        }

        @Test
        public void onlyTheDataWithATransformationHasATextAndOnlyInItsInput() throws Exception {
            // given
            final ModelToText labels = labels();
            final MemoryModelJson converter = converter(labels);
            final IndividualRecord individual = individual(0, "a", "b");
            final TypedEObject output = searchSpace.newEObject();
            final EObject outputNode = node("in the output");
            output.eSet(tree, outputNode);
            individual.setOutput(output);
            final Iteration iteration = MemoryModels.iteration(0, individual);

            // when
            final ObjectNode document = converter.toIteration(iteration, false);

            // then
            final String texts0 = textsOf(document, 0);
            Assertions.assertEquals("{\"tree\":\"node a\"}", texts0);
            final List<String> onlyTheTree = List.of("a");
            Assertions.assertEquals(onlyTheTree, transformed);
            final List<String> violations = violationsOf(document);
            Assertions.assertEquals(NONE, violations);
        }

        private EReference reference(final String name) {
            final EReference reference = EcoreFactory.eINSTANCE.createEReference();
            reference.setName(name);
            reference.setContainment(true);
            reference.setEType(nodeClass);

            return reference;
        }

        @AfterEach
        public void stopListening() {
            logger.detachAppender(appender);
            logger.setLevel(levelBefore);
        }

        /**
         * @return The text of the individual with the index in the document, {@code null} if it
         *   has no texts.
         */
        private static String textsOf(final ObjectNode document, final int index) {
            final JsonNode texts = document.get("individuals")
                                           .get(index)
                                           .get("texts");

            return texts == null ? null : texts.toString();
        }

        @Test
        public void textsThatAreNoStringsOrOutsideOfAnIndividualAreInvalid() throws Exception {
            // given
            final ModelToText labels = labels();
            final MemoryModelJson converter = converter(labels);
            final IndividualRecord individual = individual(0, "a", null);
            final Iteration iteration = MemoryModels.iteration(0, individual);
            final ObjectNode document = converter.toIteration(iteration, false);
            final ObjectNode numberText = document.deepCopy();
            final ObjectNode written = (ObjectNode) numberText.get("individuals").get(0);
            final ObjectNode numberTexts = written.putObject("texts");
            numberTexts.put("tree", 1);
            final ObjectNode rankText = document.deepCopy();
            final ObjectNode rank = (ObjectNode) rankText.get("ranks").get(0);
            final ObjectNode rankTexts = rank.putObject("texts");
            rankTexts.put("tree", "node a");

            // when
            final List<String> numberViolations = violationsOf(numberText);
            final List<String> rankViolations = violationsOf(rankText);

            // then
            final boolean numberTextIsValid = numberViolations.isEmpty();
            final boolean rankTextIsValid = rankViolations.isEmpty();
            Assertions.assertFalse(numberTextIsValid);
            Assertions.assertFalse(rankTextIsValid);
        }

        /**
         * @return The violations of the document as iteration file.
         */
        private List<String> violationsOf(final ObjectNode document) throws Exception {
            final Path file = folder.resolve("iteration-0.json");
            final String content = document.toString();
            Files.writeString(file, content);

            return MemoryModelSchemas.violationsOf(file);
        }

        @Test
        public void withoutTransformationTheIndividualHasNoTexts() throws Exception {
            // given
            final IndividualRecord individual = individual(0, "a", "b");
            final Iteration iteration = MemoryModels.iteration(0, individual);

            // when
            final ObjectNode document = json.toIteration(iteration, false);

            // then
            final String texts0 = textsOf(document, 0);
            Assertions.assertNull(texts0);
            final List<String> violations = violationsOf(document);
            Assertions.assertEquals(NONE, violations);
        }
    }
}
