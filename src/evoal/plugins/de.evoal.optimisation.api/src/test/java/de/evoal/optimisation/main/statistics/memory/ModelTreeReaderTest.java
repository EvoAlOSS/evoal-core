package de.evoal.optimisation.main.statistics.memory;

import java.net.URISyntaxException;
import java.net.URL;
import java.util.List;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.dynamic.DynamicArrays;
import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.ecore.misc.EClassifierHelper;
import de.evoal.core.api.ecore.models.EcoreModels;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;

import de.evoal.optimisation.api.models.ClassModelTypes;
import de.evoal.optimisation.api.statistics.memory.ModelTreeReader;

/**
 * {@link ModelTreeReader} creates the models again that {@link ModelTrees} writes, for DL types and
 *   for the classes of an Ecore metamodel, and rejects every tree that does not fit the types. The
 *   test is in the package of the writer, which is not exported.
 */
public class ModelTreeReaderTest {
    private static final JsonMapper JSON = JsonMapper.builder()
                                                     .build();

    private static void assertIsReadAgain(final ModelTreeReader reader, final EObject model, final EClass type) {
        final String written = ModelTrees.toModel(model)
                                         .toString();
        final JsonNode tree = JSON.readTree(written);

        // when
        final EObject read = reader.read(tree, type, "model");

        // then
        final boolean equalModels = EcoreUtil.equals(model, read);
        final String writtenAgain = ModelTrees.toModel(read)
                                              .toString();
        Assertions.assertTrue(equalModels, written);
        Assertions.assertEquals(written, writtenAgain);
    }

    private static Object get(final EObject object, final String name) {
        final EStructuralFeature feature = object.eClass()
                                                 .getEStructuralFeature(name);

        return object.eGet(feature);
    }

    private static boolean isSet(final EObject object, final String name) {
        final EStructuralFeature feature = object.eClass()
                                                 .getEStructuralFeature(name);

        return object.eIsSet(feature);
    }

    private static void set(final EObject object, final String name, final Object value) {
        final EStructuralFeature feature = object.eClass()
                                                 .getEStructuralFeature(name);
        object.eSet(feature, value);
    }

    @Nested
    @DisplayName("given the DL types of the kinds DL file")
    class DlTypes {
        private static final String TYPES = "de.evoal.optimisation.test.models.kinds.";

        private final DefinitionModule module =
                LanguageHelper.loadFromClasspath("de/evoal/optimisation/test/models/kinds.dl");

        private final DynamicEClassProvider provider = new DynamicEClassProvider();

        private final ModelTreeReader reader = new ModelTreeReader(types(provider, new EcoreModels(List.of())));

        private EObject array(final EObject object, final String name, final List<?> elements) {
            final EReference feature = (EReference) object.eClass()
                                                          .getEStructuralFeature(name);
            final EObject array = EcoreUtil.create(feature.getEReferenceType());
            DynamicArrays.valuesOf(array)
                         .addAll(elements);

            return array;
        }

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

        private EObject leaf(final double amount, final int count, final String label, final String colour) {
            final EObject leaf = create("leaf");
            set(leaf, "amount", amount);
            set(leaf, "count", count);
            set(leaf, "flag", true);
            set(leaf, "label", label);
            set(leaf, "colour", literal(leaf, colour));

            return leaf;
        }

        private Object literal(final EObject object, final String name) {
            final EEnum colours = (EEnum) object.eClass()
                                                .getEStructuralFeature("colour")
                                                .getEType();

            return EClassifierHelper.toNamedLiteral(colours, name)
                                    .getInstance();
        }

        private String problemOf(final String tree) {
            final JsonNode node = JSON.readTree(tree);
            final EClass type = classOf("node");
            final IllegalArgumentException error =
                    Assertions.assertThrows(IllegalArgumentException.class, () -> reader.read(node, type, "f"));

            return error.getMessage();
        }

        private String tree(final String type, final String values) {
            return "{\"type\":\"" + TYPES + type + "\",\"values\":{" + values + "}}";
        }

        @Test
        public void aDeepModelIsReadAgain() {
            // given
            EObject model = leaf(1.0, 1, "bottom", "green");
            for(int i = 0; i < 150; i++) {
                final EObject parent = create("optional-leaf");
                set(parent, "child", model);
                model = parent;
            }

            // when, then
            assertIsReadAgain(reader, model, classOf("node"));
        }

        @Test
        public void aModelWithArraysIsReadAgain() {
            // given
            final EObject branch = create("branch");
            final EObject first = leaf(0.0, Integer.MAX_VALUE, "NaN", "red");
            final EObject second = leaf(Double.NaN, Integer.MIN_VALUE, "", "blue");
            final EObject third = leaf(Double.POSITIVE_INFINITY, 0, "a \"quoted\" text", "green");
            final EObject fourth = leaf(Double.NEGATIVE_INFINITY, -1, "ä", "green");
            set(branch, "children", List.of(first, second));
            set(branch, "colours", List.of(literal(first, "blue"), literal(first, "red"), literal(first, "blue")));
            set(branch, "labels", List.of("Infinity", "null"));
            set(branch, "numbers", List.of(0.5, 0.5, Double.NaN, -0.0));
            set(branch, "matrix", List.of(array(branch, "matrix", List.of(1.0, 2.0)),
                                          array(branch, "matrix", List.of()),
                                          array(branch, "matrix", List.of(Double.NaN))));
            set(branch, "grid", List.of(array(branch, "grid", List.of(third, fourth)),
                                        array(branch, "grid", List.of())));

            // when, then
            assertIsReadAgain(reader, branch, classOf("node"));
        }

        @Test
        public void aModelWithEmptyArraysIsReadAgain() {
            assertIsReadAgain(reader, create("branch"), classOf("node"));
        }

        @Test
        public void anOptionalEnumWithoutValueIsReadAsItsFirstLiteral() {
            // given
            final EObject optional = create("optional-leaf");

            // when
            final JsonNode tree = ModelTrees.toModel(optional);
            final EObject read = reader.read(tree, classOf("node"), "model");

            // then
            final String colour = tree.get("values")
                                      .get("colour")
                                      .stringValue();
            Assertions.assertEquals("red", colour);
            Assertions.assertEquals(literal(optional, "red"), get(read, "colour"));
        }

        @Test
        public void missingValuesStayMissing() {
            // given
            final EObject optional = create("optional-leaf");
            final JsonNode tree = ModelTrees.toModel(optional);

            // when
            final EObject read = reader.read(tree, classOf("node"), "model");

            // then
            for(final String name : List.of("amount", "count", "flag", "label", "child")) {
                Assertions.assertTrue(tree.get("values").get(name).isNull(), name);
                Assertions.assertFalse(isSet(read, name), name);
                Assertions.assertNull(get(read, name), name);
            }
            assertIsReadAgain(reader, optional, classOf("node"));
        }

        @Test
        public void setZerosAreNoMissingValues() {
            // given
            final EObject optional = create("optional-leaf");
            set(optional, "amount", 0.0);
            set(optional, "count", 0);
            set(optional, "flag", false);
            final JsonNode tree = ModelTrees.toModel(optional);

            // when
            final EObject read = reader.read(tree, classOf("node"), "model");

            // then
            Assertions.assertEquals(0.0, get(read, "amount"));
            Assertions.assertEquals(0, get(read, "count"));
            Assertions.assertEquals(false, get(read, "flag"));
        }

        @Test
        public void anUnknownTypeNamesTheKnownOnesAndTheMissingImport() {
            final String problem = problemOf(tree("unknown", ""));

            Assertions.assertEquals("f: the type '" + TYPES + "unknown' is no known concrete type of '" + TYPES
                                    + "node', the known ones are [" + TYPES + "branch, " + TYPES + "leaf, " + TYPES
                                    + "optional-leaf]. Only the types of loaded modules are known, so usually the "
                                    + "import of the DL module of the type is missing.", problem);
        }

        @Test
        public void aTypeThatDoesNotFitTheAttributeIsAnError() {
            final String other = tree("other", "");
            final String branch = tree("branch", "\"children\":[" + tree("branch", emptyBranch()) + "," + other
                                                 + "],\"colours\":[],\"grid\":[],\"labels\":[],\"matrix\":[],"
                                                 + "\"numbers\":[]");

            final String problem = problemOf(branch);

            Assertions.assertTrue(problem.startsWith("f.children[1]: the type '" + TYPES + "other' is no known "
                                                     + "concrete type of '" + TYPES + "node'"), problem);
        }

        @Test
        public void aMissingAttributeIsAnError() {
            final String problem = problemOf(tree("leaf", "\"amount\":1.0"));

            Assertions.assertEquals("f: the attribute 'count' of '" + TYPES + "leaf' is missing, so the type changed "
                                    + "after the run.", problem);
        }

        @Test
        public void anUnknownAttributeIsAnError() {
            final String problem = problemOf(tree("leaf", leafValues("1.0", "1", "true", "\"x\"", "\"red\"")
                                                          + ",\"size\":1"));

            Assertions.assertEquals("f: the type '" + TYPES + "leaf' has no attribute 'size', so it changed after the "
                                    + "run.", problem);
        }

        @Test
        public void anUnknownLiteralIsAnError() {
            final String problem = problemOf(tree("leaf", leafValues("1.0", "1", "true", "\"x\"", "\"pink\"")));

            Assertions.assertEquals("f.colour: cannot read the value \"pink\": Enum 'colour' has no literal 'pink'.",
                                    problem);
        }

        @Test
        public void valuesOfTheWrongKindAreErrors() {
            Assertions.assertEquals("f.amount: cannot read the value \"1\": a number is expected.",
                                    problemOf(tree("leaf", leafValues("\"1\"", "1", "true", "\"x\"", "\"red\""))));
            Assertions.assertEquals("f.flag: cannot read the value 1: true or false is expected.",
                                    problemOf(tree("leaf", leafValues("1.0", "1", "1", "\"x\"", "\"red\""))));
            Assertions.assertEquals("f.label: cannot read the value 2: a string is expected.",
                                    problemOf(tree("leaf", leafValues("1.0", "1", "true", "2", "\"red\""))));
            Assertions.assertEquals("f.amount: a single value is expected, but the value is of the kind array.",
                                    problemOf(tree("leaf", leafValues("[1]", "1", "true", "\"x\"", "\"red\""))));
            Assertions.assertEquals("f: an object with 'type' and 'values' is expected.", problemOf("3"));
        }

        @Test
        public void numbersThatDoNotFitTheirTypeAreErrors() {
            final String fraction = problemOf(tree("leaf", leafValues("1.0", "1.5", "true", "\"x\"", "\"red\"")));
            final String tooLarge = problemOf(tree("leaf", leafValues("1.0", "2147483648", "true", "\"x\"",
                                                                      "\"red\"")));
            final String infinite = problemOf(tree("leaf", leafValues("1e999", "1", "true", "\"x\"", "\"red\"")));

            Assertions.assertTrue(fraction.startsWith("f.count: cannot read the value 1.5"), fraction);
            Assertions.assertTrue(tooLarge.startsWith("f.count: cannot read the value 2147483648"), tooLarge);
            Assertions.assertTrue(infinite.contains("the number is outside the range of a"), infinite);
        }

        @Test
        public void valuesOfArraysNameTheirPosition() {
            final String matrix = tree("branch", "\"children\":[],\"colours\":[],\"grid\":[],\"labels\":[],"
                                                 + "\"matrix\":[[1.0],[2.0,true]],\"numbers\":[]");
            final String missing = tree("branch", "\"children\":[null],\"colours\":[],\"grid\":[],\"labels\":[],"
                                                  + "\"matrix\":[],\"numbers\":[]");
            final String noArray = tree("branch", "\"children\":3,\"colours\":[],\"grid\":[],\"labels\":[],"
                                                  + "\"matrix\":[],\"numbers\":[]");

            Assertions.assertEquals("f.matrix[1][1]: cannot read the value true: a number is expected.",
                                    problemOf(matrix));
            Assertions.assertEquals("f.children[0]: an object with 'type' and 'values' is expected.",
                                    problemOf(missing));
            Assertions.assertEquals("f.children: an array is expected, but the value is of the kind number.",
                                    problemOf(noArray));
        }

        private String emptyBranch() {
            return "\"children\":[],\"colours\":[],\"grid\":[],\"labels\":[],\"matrix\":[],\"numbers\":[]";
        }

        private String leafValues(final String amount, final String count, final String flag, final String label,
                                  final String colour) {
            return "\"amount\":" + amount + ",\"count\":" + count + ",\"flag\":" + flag + ",\"label\":" + label
                   + ",\"colour\":" + colour;
        }
    }

    @Nested
    @DisplayName("given the classes of the kinds metamodel")
    class EcoreClasses {
        private EPackage kinds;

        private EClass node;

        private ModelTreeReader reader;

        private EObject create(final String name) {
            final EClass type = (EClass) kinds.getEClassifier(name);

            return EcoreUtil.create(type);
        }

        private EObject leaf(final long big, final int count, final byte small, final short medium,
                             final float single, final double real, final String colour) {
            final EObject leaf = create("Leaf");
            set(leaf, "big", big);
            set(leaf, "count", count);
            set(leaf, "byte", small);
            set(leaf, "short", medium);
            set(leaf, "single", single);
            set(leaf, "real", real);
            set(leaf, "colour", literal(colour));
            set(leaf, "label", "text");
            set(leaf, "flag", true);

            return leaf;
        }

        private Object literal(final String name) {
            final EEnum colours = (EEnum) kinds.getEClassifier("Colour");

            return EClassifierHelper.toNamedLiteral(colours, name)
                                    .getInstance();
        }

        @BeforeEach
        public void setUp() throws URISyntaxException {
            final URL resource = getClass().getResource("/de/evoal/optimisation/test/models/ecore/kinds.ecore");
            final String location = resource.toURI()
                                            .toString();
            final URI base = URI.createURI(location);
            final EcoreModels models = new EcoreModels(List.of());
            node = models.classOf(List.of("kinds.ecore"), "kinds.ecore#//Node", base, "the test");
            kinds = node.getEPackage();
            reader = new ModelTreeReader(types(new DynamicEClassProvider(), models));
        }

        @Test
        public void everyKindOfValueIsReadAgain() {
            // given
            final EObject largest = leaf(Long.MAX_VALUE, Integer.MAX_VALUE, Byte.MAX_VALUE, Short.MAX_VALUE,
                                         Float.MAX_VALUE, Double.MAX_VALUE, "blue");
            final EObject smallest = leaf(Long.MIN_VALUE, Integer.MIN_VALUE, Byte.MIN_VALUE, Short.MIN_VALUE,
                                          Float.MIN_VALUE, Double.MIN_VALUE, "red");
            final EObject special = leaf(0, 0, (byte) 0, (short) 0, Float.NaN, Double.NEGATIVE_INFINITY, "green");
            final EObject defaults = create("Leaf");
            final EObject branch = create("Branch");
            set(branch, "children", List.of(largest, smallest, special, defaults, create("Branch")));
            set(branch, "numbers", List.of(0.1, 0.1, Double.POSITIVE_INFINITY));

            // when, then
            assertIsReadAgain(reader, branch, node);
        }

        @Test
        public void aNumberOutsideTheRangeOfALongIsAnError() {
            // given
            final String written = ModelTrees.toModel(create("Leaf"))
                                             .toString();
            final JsonNode tree = JSON.readTree(written.replace("\"big\":0", "\"big\":-9223372036854775809"));

            // when
            final IllegalArgumentException error =
                    Assertions.assertThrows(IllegalArgumentException.class, () -> reader.read(tree, node, "f"));

            // then
            Assertions.assertEquals("f.big: cannot read the value -9223372036854775809: the number is outside the "
                                    + "range of a long.", error.getMessage());
        }

        @Test
        public void anUnsetAttributeIsWrittenAsNullAndStaysUnset() {
            // given
            final EObject optional = create("OptionalLeaf");

            // when
            final JsonNode tree = ModelTrees.toModel(optional);
            final EObject read = reader.read(tree, node, "model");

            // then
            final String values = tree.get("values")
                                      .toString();
            Assertions.assertEquals("{\"colour\":null,\"count\":null,\"flag\":null,\"real\":null}", values);
            for(final String name : List.of("colour", "count", "flag", "real")) {
                Assertions.assertFalse(isSet(read, name), name);
            }
        }

        @Test
        public void anAttributeSetToItsDefaultStaysSet() {
            // given
            final EObject optional = create("OptionalLeaf");
            set(optional, "colour", literal("red"));
            set(optional, "count", 7);
            set(optional, "flag", false);
            set(optional, "real", 0.0);

            // when
            final JsonNode tree = ModelTrees.toModel(optional);
            final EObject read = reader.read(tree, node, "model");

            // then
            final String values = tree.get("values")
                                      .toString();
            Assertions.assertEquals("{\"colour\":\"red\",\"count\":7,\"flag\":false,\"real\":0.0}", values);
            for(final String name : List.of("colour", "count", "flag", "real")) {
                Assertions.assertTrue(isSet(read, name), name);
            }
            assertIsReadAgain(reader, optional, node);
        }
    }

    private static ClassModelTypes types(final DynamicEClassProvider provider, final EcoreModels models) {
        return ClassModelTypes.of(provider, models);
    }
}
