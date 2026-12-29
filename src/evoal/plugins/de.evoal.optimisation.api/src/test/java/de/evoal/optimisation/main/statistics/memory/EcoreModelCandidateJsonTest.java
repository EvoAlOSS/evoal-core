package de.evoal.optimisation.main.statistics.memory;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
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

import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.ecore.models.EcoreModels;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.memory.IndividualRecord;
import de.evoal.models.v202704.optimisation.memory.Iteration;

import de.evoal.optimisation.api.run.RunTimes;

/**
 * A search space with a model of an Ecore metamodel (the 2048 policy types of the tests): the
 *   types are written as {@code <nsURI>#//<class>}, the reference to the container and derived
 *   features are left out.
 */
public class EcoreModelCandidateJsonTest {
    private static final String CONDITIONS = "http://evoal.de/test/conditions#//";

    private static final String POLICY = "http://evoal.de/test/policy#//";

    @TempDir
    private Path folder;

    private final MemoryModelJson json = createJson();

    @SuppressWarnings("unchecked")
    private static void add(final EObject object, final String name, final EObject value) {
        final EClass type = object.eClass();
        final EStructuralFeature feature = type.getEStructuralFeature(name);
        final List<EObject> values = (List<EObject>) object.eGet(feature);
        values.add(value);
    }

    private static EObject create(final EPackage ePackage, final String name) {
        final EClass type = (EClass) ePackage.getEClassifier(name);

        return EcoreUtil.create(type);
    }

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
    @DisplayName("given a search space whose candidate is a policy of an Ecore metamodel")
    class PolicyCandidate {
        private EPackage conditions;

        private EReference feature;

        private EClass policy;

        private Space searchSpace;

        /**
         * @return A policy with one entry whose condition compares the score gains of two directions.
         */
        private EObject model() {
            final EObject left = create(conditions, "ScoreGain");
            set(left, "direction", 2);
            final EObject right = create(conditions, "ScoreGain");
            set(right, "direction", 0);

            final EEnum operators = (EEnum) conditions.getEClassifier("IntegerOperator");
            final EEnumLiteral greater = operators.getEEnumLiteral("greater");
            final Object operator = greater.getInstance();
            final EObject comparison = create(conditions, "IntegerComparison");
            set(comparison, "operator", operator);
            set(comparison, "leftOperand", left);
            set(comparison, "rightOperand", right);

            final EObject and = create(conditions, "AndExpression");
            add(and, "comparisons", comparison);
            final EObject or = create(conditions, "OrExpression");
            add(or, "subexpressions", and);

            final EPackage policyPackage = policy.getEPackage();
            final EObject entry = create(policyPackage, "Entry");
            set(entry, "action", 1);
            set(entry, "condition", or);

            final EObject root = EcoreUtil.create(policy);
            add(root, "entries", entry);
            set(root, "action", 3);

            return root;
        }

        @BeforeEach
        public void setUp() throws Exception {
            final URL resource = getClass().getResource("/de/evoal/optimisation/test/models/ecore/policy.ecore");
            final String location = resource.toURI()
                                            .toString();
            final URI base = URI.createURI(location);
            final List<String> files = List.of("policy.ecore", "conditions.ecore");
            final List<EPackage> noPackages = List.of();
            final EcoreModels models = new EcoreModels(noPackages);
            policy = models.classOf(files, "policy.ecore#//Policy", base, "the test");

            final EPackage policyPackage = policy.getEPackage();
            final EClass entry = (EClass) policyPackage.getEClassifier("Entry");
            final EClassifier conditionType = entry.getEStructuralFeature("condition")
                                                   .getEType();
            conditions = conditionType.getEPackage();

            feature = EcoreFactory.eINSTANCE.createEReference();
            feature.setName("policy");
            feature.setContainment(true);
            feature.setEType(policy);

            final EClass space = EcoreFactory.eINSTANCE.createEClass();
            space.setName("Space");
            space.getEStructuralFeatures().add(feature);

            final EPackage spacePackage = EcoreFactory.eINSTANCE.createEPackage();
            spacePackage.getEClassifiers().add(space);
            searchSpace = new Space(space);
        }

        @Test
        public void theModelIsWrittenWithTheTypeNamesOfTheMetamodel() throws Exception {
            // given
            final EObject model = model();
            final TypedEObject input = searchSpace.newEObject();
            input.eSet(feature, model);
            final IndividualRecord individual = MemoryModels.individual(0, new double[0], 1.0);
            individual.setInput(input);
            final Iteration iteration = MemoryModels.iteration(0, individual);
            iteration.getMetrics()
                     .put(RunTimes.ITERATION_END, 1_798_452_001_250L);

            // when
            final ObjectNode document = json.toIteration(iteration);

            // then
            final JsonNode written = document.get("individuals")
                                             .get(0)
                                             .get("input");
            final String expected = "{\"policy\":{\"type\":\"" + POLICY + "Policy\",\"values\":{"
                    + "\"entries\":[{\"type\":\"" + POLICY + "Entry\",\"values\":{\"action\":1,\"condition\":"
                    + "{\"type\":\"" + CONDITIONS + "OrExpression\",\"values\":{\"subexpressions\":["
                    + "{\"type\":\"" + CONDITIONS + "AndExpression\",\"values\":{\"comparisons\":["
                    + "{\"type\":\"" + CONDITIONS + "IntegerComparison\",\"values\":{\"operator\":\"greater\","
                    + "\"leftOperand\":{\"type\":\"" + CONDITIONS + "ScoreGain\",\"values\":{\"direction\":2}},"
                    + "\"rightOperand\":{\"type\":\"" + CONDITIONS
                    + "ScoreGain\",\"values\":{\"direction\":0}}}}]}}]}}}}],"
                    + "\"action\":3}}}";
            final String actual = written.toString();
            Assertions.assertEquals(expected, actual);

            final Path file = folder.resolve("iteration-0.json");
            final String content = document.toString();
            Files.writeString(file, content);
            final List<String> violations = MemoryModelSchemas.violationsOf(file);
            final List<String> none = List.of();
            Assertions.assertEquals(none, violations);
        }
    }
}
