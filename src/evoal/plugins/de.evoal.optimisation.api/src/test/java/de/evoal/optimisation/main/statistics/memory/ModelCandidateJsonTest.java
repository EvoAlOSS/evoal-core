package de.evoal.optimisation.main.statistics.memory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.optimisation.memory.Execution;
import de.evoal.models.v202704.optimisation.memory.IndividualRecord;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.model.MinimiseGoal;
import de.evoal.models.v202704.optimisation.model.ModelFactory;
import de.evoal.models.v202704.optimisation.model.Problem;

import de.evoal.optimisation.api.fitness.Goals;
import de.evoal.optimisation.api.run.RunTimes;

/**
 * A search space with structured data: the model of a candidate is written as a tree, and the
 *   feature as a model feature with the DL type of its root.
 */
public class ModelCandidateJsonTest {
    private static final RunSetup SINGLE_RUN = new RunSetup("2027.4.0", 1L, 0, null);

    private static final String TYPES = "de.evoal.optimisation.test.models.expressions.";

    @TempDir
    private Path folder;

    private final MemoryModelJson json = createJson();

    private final DynamicEClassProvider provider = new DynamicEClassProvider();

    private static MemoryModelJson createJson() {
        final EAnnotationHelper annotations = new EAnnotationHelper();
        final ConfigurationJson configurations = new ConfigurationJson(EObject::eGet);

        return new MemoryModelJson(annotations, configurations);
    }

    private static void set(final EObject object, final String name, final Object value) {
        final EClass type = object.eClass();
        final EStructuralFeature feature = type.getEStructuralFeature(name);
        object.eSet(feature, value);
    }

    @Nested
    @DisplayName("given a search space with the model feature term of the expressions DL file")
    class ModelSearchSpace {
        private DefinitionModule module;

        private Space searchSpace;

        private EReference term;

        private EClass classOf(final String name) {
            final ClassDefinition type = module.getTypes()
                                               .stream()
                                               .filter(definition -> name.equals(definition.getName()))
                                               .findFirst()
                                               .orElseThrow();

            return provider.toEClass(type);
        }

        private EObject create(final String name) {
            final EClass type = classOf(name);

            return EcoreUtil.create(type);
        }

        private IndividualRecord individual() {
            final EObject sum = sum();
            final TypedEObject input = searchSpace.newEObject();
            input.eSet(term, sum);

            final IndividualRecord individual = MemoryModels.individual(0, new double[0], 1.0);
            individual.setInput(input);

            return individual;
        }

        @BeforeEach
        public void setUp() {
            module = LanguageHelper.loadFromClasspath("de/evoal/optimisation/test/models/expressions.dl");

            final EClass termType = classOf("term");
            term = EcoreFactory.eINSTANCE.createEReference();
            term.setName("term");
            term.setContainment(true);
            term.setEType(termType);

            final EClass space = EcoreFactory.eINSTANCE.createEClass();
            space.setName("Space");
            space.getEStructuralFeatures().add(term);

            final EPackage spacePackage = EcoreFactory.eINSTANCE.createEPackage();
            spacePackage.getEClassifiers().add(space);
            searchSpace = new Space(space);
        }

        /**
         * @return The model {@code plus} with the left operand {@code constant} with the value 0.5 and the
         *   right operand {@code variable} with the index 1.
         */
        private EObject sum() {
            final EObject constant = create("constant");
            set(constant, "value", 0.5);

            final EObject variable = create("variable");
            set(variable, "index", 1);

            final EObject plus = create("plus");
            set(plus, "left", constant);
            set(plus, "right", variable);

            return plus;
        }

        @Test
        public void theFeatureIsAModelFeatureWithTheTypeOfItsRoot() {
            // given
            final EAttribute objective = MemoryModels.OPTIMISATION_SPACE.getEClass()
                                                                        .getEAllAttributes()
                                                                        .getFirst();
            final MinimiseGoal goal = ModelFactory.eINSTANCE.createMinimiseGoal();
            goal.setData(objective);

            final EClass searchSpaceClass = searchSpace.getEClass();
            final EClass optimisationSpaceClass = MemoryModels.OPTIMISATION_SPACE.getEClass();
            final Configuration function = MemoryModels.configuration("regression-function");
            final Problem problem = ModelFactory.eINSTANCE.createProblem();
            problem.setName("regression");
            problem.setSearchSpace(searchSpaceClass);
            problem.setOptimisationSpace(optimisationSpaceClass);
            problem.getGoals().add(goal);
            problem.setOptimisationFunction(function);

            final Goals goals = MemoryModels.goals(problem);
            final EObject algorithm = MemoryModels.algorithmConfiguration();
            final Execution execution = MemoryModels.execution();
            final List<EObject> noDocumentation = List.of();
            final List<EObject> noFitnessSteps = List.of();
            final List<String> noCitations = List.of();

            // when
            final ObjectNode document = json.toExecutionInformation(problem,
                                                                    goals,
                                                                    algorithm,
                                                                    noDocumentation,
                                                                    noFitnessSteps,
                                                                    execution,
                                                                    SINGLE_RUN,
                                                                    noCitations);

            // then
            final String expectedSearchSpace = "[{\"name\":\"term\",\"type\":\"model\",\"modelType\":\"" + TYPES
                    + "term\"}]";
            final String actualSearchSpace = document.get("searchSpace")
                                                     .toString();
            Assertions.assertEquals(expectedSearchSpace, actualSearchSpace);
        }

        @Test
        public void theModelOfACandidateIsWrittenAsATree() throws Exception {
            // given
            final IndividualRecord individual = individual();
            final Iteration iteration = MemoryModels.iteration(0, individual);
            iteration.getMetrics()
                     .put(RunTimes.ITERATION_END, 1_798_452_001_250L);

            // when
            final ObjectNode document = json.toIteration(iteration);

            // then
            final String expectedInput = "{\"term\":{\"type\":\"" + TYPES + "plus\",\"values\":{"
                    + "\"left\":{\"type\":\"" + TYPES + "constant\",\"values\":{\"value\":0.5}},"
                    + "\"right\":{\"type\":\"" + TYPES + "variable\",\"values\":{\"index\":1}}}}}";
            final JsonNode input = document.get("individuals")
                                           .get(0)
                                           .get("input");
            final String actualInput = input.toString();
            Assertions.assertEquals(expectedInput, actualInput);

            final Path file = folder.resolve("iteration-0.json");
            final String content = document.toString();
            Files.writeString(file, content);
            final List<String> violations = MemoryModelSchemas.violationsOf(file);
            final List<String> none = List.of();
            Assertions.assertEquals(none, violations);
        }
    }
}
