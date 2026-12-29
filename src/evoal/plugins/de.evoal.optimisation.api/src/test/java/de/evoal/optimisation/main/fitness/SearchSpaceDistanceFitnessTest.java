package de.evoal.optimisation.main.fitness;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Spliterator;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.Mockito;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.definitions.EnumDefinition;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.optimisation.EnumSpaces;

/**
 * The configuration of {@code 'search-space-distance'} with the search space {@code x} and the
 *   optimisation space {@code y}.
 */
public class SearchSpaceDistanceFitnessTest {
    /**
     * The source of the values that are no number, for the nested classes.
     */
    private static final String VALUES_THAT_ARE_NO_NUMBER =
            "de.evoal.optimisation.main.fitness.SearchSpaceDistanceFitnessTest#valuesThatAreNoNumber";

    private final EAnnotationHelper annotations = Mockito.mock(EAnnotationHelper.class);

    private final AttributeHelper attributes = Mockito.mock(AttributeHelper.class);

    private final EObject configuration = Mockito.mock(EObject.class);

    private final SearchSpaceDistanceFitness function = new SearchSpaceDistanceFitness();

    private final EObject mapping = Mockito.mock(EObject.class);

    private final Space optimisationSpace = space("Objectives", "y");

    private final Space searchSpace = space("Variables", "x");

    private final EAttribute x = (EAttribute) searchSpace.getEClass().getEStructuralFeature("x");

    private final EAttribute y = (EAttribute) optimisationSpace.getEClass().getEStructuralFeature("y");

    /**
     * Checks that a target value of {@code x} is rejected.
     *
     * @param problem The end of the message, which says what is wrong with the value.
     */
    private void assertTargetIsRejected(final Object target, final String problem) {
        // given
        configureTargets(target);

        // when
        final InitializationException e = Assertions.assertThrows(InitializationException.class,
                () -> function.init(configuration));

        // then
        final String message = e.getMessage();
        Assertions.assertEquals("The 'target' of 'search-space-distance' has an invalid value for the data 'x': "
                                + problem, message);
    }

    /**
     * Configures the targets of the given values of {@code x}.
     */
    private void configureTargets(final Object... values) {
        final List<EObject> targets = new ArrayList<>();

        for(final Object value : values) {
            final EObject target = Mockito.mock(EObject.class);
            Mockito.<Object>when(attributes.lookup(target, "var"))
                   .thenReturn(x);
            Mockito.<Object>when(attributes.lookup(target, "val"))
                   .thenReturn(value);
            targets.add(target);
        }

        Mockito.<Object>when(attributes.lookup(configuration, "target"))
               .thenReturn(targets);
    }

    private void inject(final String name, final Object value) throws ReflectiveOperationException {
        final Field field = SearchSpaceDistanceFitness.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(function, value);
    }

    /**
     * @return The literal with the name, e.g. {@code colour.blue}, as the value of an expression.
     */
    private static Object literalOf(final EnumSpaces enums, final String qualifiedName) {
        final String[] names = qualifiedName.split("\\.");

        final Iterable<EObject> contents = enums.module::eAllContents;
        final Spliterator<EObject> objects = contents.spliterator();

        return StreamSupport.stream(objects, false)
                            .filter(EnumDefinition.class::isInstance)
                            .map(EnumDefinition.class::cast)
                            .filter(definition -> definition.getName().equals(names[0]))
                            .flatMap(definition -> definition.getLiterals().stream())
                            .filter(literal -> literal.getName().equals(names[1]))
                            .findFirst()
                            .orElseThrow();
    }

    @BeforeEach
    public void setUp() throws Exception {
        inject("annotations", annotations);
        inject("attributes", attributes);
        inject("optimisationSpace", optimisationSpace);
        inject("searchSpace", searchSpace);

        final DataDescription dataOfX = Mockito.mock(DataDescription.class);
        final DataDescription dataOfY = Mockito.mock(DataDescription.class);
        final Optional<DataDescription> descriptionOfX = Optional.of(dataOfX);
        final Optional<DataDescription> descriptionOfY = Optional.of(dataOfY);
        final Map<DataDescription, EStructuralFeature> searchFeatures = Map.of(dataOfX, x);
        final Map<DataDescription, EStructuralFeature> optimisationFeatures = Map.of(dataOfY, y);
        Mockito.when(annotations.featuresOf(searchSpace))
               .thenReturn(searchFeatures);
        Mockito.when(annotations.featuresOf(optimisationSpace))
               .thenReturn(optimisationFeatures);
        Mockito.when(annotations.dataDescriptionOf(x))
               .thenReturn(descriptionOfX);
        Mockito.when(annotations.dataDescriptionOf(y))
               .thenReturn(descriptionOfY);

        final List<EObject> mappings = List.of(mapping);
        Mockito.<Object>when(attributes.lookup(mapping, "input"))
               .thenReturn(x);
        Mockito.<Object>when(attributes.lookup(mapping, "output"))
               .thenReturn(y);
        Mockito.<Object>when(attributes.lookup(configuration, "mapping"))
               .thenReturn(mappings);
    }

    /**
     * @return A space of real data with the names.
     */
    private static Space space(final String name, final String... names) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.setName(name);

        for(final String dataName : names) {
            final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
            attribute.setName(dataName);
            attribute.setEType(EcorePackage.Literals.EDOUBLE);
            eClass.getEStructuralFeatures().add(attribute);
        }

        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    /**
     * @return Values that are no number, each with its description in a message.
     */
    private static Stream<Arguments> valuesThatAreNoNumber() {
        final EnumSpaces enums = new EnumSpaces();
        final Object literal = literalOf(enums, "colour.blue");

        final Arguments ofBoolean = Arguments.of(true, "'true' (Boolean).");
        final Arguments ofString = Arguments.of("1", "'1' (String).");
        final Arguments ofLiteral = Arguments.of(literal, "'colour.blue' (enum literal).");

        return Stream.of(ofBoolean, ofString, ofLiteral);
    }

    @Nested
    @DisplayName("given a mapped input without a target value")
    class MissingTarget {
        @BeforeEach
        public void setUp() {
            configureTargets();
        }

        @Test
        public void theConfigurationIsRejectedWithTheInput() {
            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                    () -> function.init(configuration));

            // then
            final String message = e.getMessage();
            final boolean namesTheInput = message.contains("'x'");
            Assertions.assertTrue(namesTheInput, message);
        }
    }

    @Nested
    @DisplayName("given a target that names a data twice")
    class TwoTargetsOfOneData {
        @BeforeEach
        public void setUp() {
            configureTargets(1.0, 2.0);
        }

        @Test
        public void theConfigurationIsRejectedWithTheData() {
            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                    () -> function.init(configuration));

            // then
            final String message = e.getMessage();
            final boolean namesTheData = message.contains("'x'");
            final boolean namesTheList = message.contains("'target'");
            Assertions.assertTrue(namesTheData, message);
            Assertions.assertTrue(namesTheList, message);
        }
    }

    @Nested
    @DisplayName("given a boolean as input")
    class BooleanInput {
        @BeforeEach
        public void setUp() {
            x.setEType(EcorePackage.Literals.EBOOLEAN);
        }

        @ParameterizedTest
        @CsvSource({"true, true, 0", "true, false, 1", "false, false, 0", "false, true, 1"})
        public void theDistanceIsZeroOnlyForTheTarget(final boolean target, final boolean actual,
                                                      final double expected) throws Exception {
            // given
            configureTargets(target);
            function.init(configuration);
            final TypedEObject candidate = searchSpace.newEObject();
            candidate.eSet(x, actual);

            // when
            final TypedEObject objectives = function.evaluate(candidate);

            // then
            final Object distance = objectives.eGet(y);
            Assertions.assertEquals(expected, distance);
        }

        @Test
        public void aNumberAsTargetIsRejected() {
            // given
            configureTargets(1);

            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                    () -> function.init(configuration));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The 'target' of 'search-space-distance' has an invalid value for the data 'x': "
                                    + "Expected a boolean but got '1' (Integer).", message);
        }

        @Test
        public void aStringAsTargetIsRejected() {
            // given
            configureTargets("true");

            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                    () -> function.init(configuration));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The 'target' of 'search-space-distance' has an invalid value for the data 'x': "
                                    + "Expected a boolean but got 'true' (String).", message);
        }
    }

    @Nested
    @DisplayName("given an integer as input")
    class IntegerInput {
        private static final String EXPECTED = "Expected a whole number in the range of a Java int but got ";

        @BeforeEach
        public void setUp() {
            x.setEType(EcorePackage.Literals.EINT);
        }

        @ParameterizedTest
        @MethodSource(VALUES_THAT_ARE_NO_NUMBER)
        public void aTargetThatIsNoNumberIsRejected(final Object target, final String description) {
            assertTargetIsRejected(target, EXPECTED + description);
        }

        @ParameterizedTest
        @ValueSource(doubles = {1.5, 3.0E9, -2147483649.0, Double.NaN})
        public void aTargetThatIsNoIntIsRejected(final double target) {
            assertTargetIsRejected(target, EXPECTED + "'" + target + "' (Double).");
        }

        @Test
        public void aWholeRealIsATarget() throws Exception {
            // given
            configureTargets(1.0);
            function.init(configuration);
            final TypedEObject candidate = searchSpace.newEObject();
            candidate.eSet(x, 4);

            // when
            final TypedEObject objectives = function.evaluate(candidate);

            // then
            final Object distance = objectives.eGet(y);
            Assertions.assertEquals(3.0, distance);
        }
    }

    @Nested
    @DisplayName("given a real as input")
    class RealInput {
        @ParameterizedTest
        @MethodSource(VALUES_THAT_ARE_NO_NUMBER)
        public void aTargetThatIsNoNumberIsRejected(final Object target, final String description) {
            assertTargetIsRejected(target, "Expected a number but got " + description);
        }

        @Test
        public void anIntegerIsATarget() throws Exception {
            // given
            configureTargets(1);
            function.init(configuration);
            final TypedEObject candidate = searchSpace.newEObject();
            candidate.eSet(x, 1.5);

            // when
            final TypedEObject objectives = function.evaluate(candidate);

            // then
            final Object distance = objectives.eGet(y);
            Assertions.assertEquals(0.5, distance);
        }
    }

    @Nested
    @DisplayName("given enums as inputs")
    class Enums {
        private final EnumSpaces enums = new EnumSpaces();

        private final List<EObject> mappings = new ArrayList<>();

        private final List<EObject> targets = new ArrayList<>();

        private final Space outputs = space("Distances", "y:c", "y:s");

        private void map(final EStructuralFeature input, final String output, final Object target) {
            final EObject variable = Mockito.mock(EObject.class);
            Mockito.<Object>when(attributes.lookup(variable, "var")).thenReturn(input);
            Mockito.<Object>when(attributes.lookup(variable, "val")).thenReturn(target);
            targets.add(variable);

            final EObject entry = Mockito.mock(EObject.class);
            final EStructuralFeature outputFeature = outputs.find(output).orElseThrow();
            Mockito.<Object>when(attributes.lookup(entry, "input")).thenReturn(input);
            Mockito.<Object>when(attributes.lookup(entry, "output")).thenReturn(outputFeature);
            mappings.add(entry);
        }

        @BeforeEach
        public void setUp() throws Exception {
            inject("annotations", new EAnnotationHelper() {
                @Override
                public Optional<DataDescription> dataDescriptionOf(final EStructuralFeature feature) {
                    return descriptions.entrySet()
                                       .stream()
                                       .filter(entry -> entry.getValue() == feature)
                                       .map(Map.Entry::getKey)
                                       .findFirst();
                }

                @Override
                public Map<DataDescription, EStructuralFeature> featuresOf(final Space space) {
                    return descriptions;
                }
            });
            inject("optimisationSpace", outputs);
            inject("searchSpace", enums.space);

            Mockito.<Object>when(attributes.lookup(configuration, "target")).thenReturn(targets);
            Mockito.<Object>when(attributes.lookup(configuration, "mapping")).thenReturn(mappings);
        }

        private final Map<DataDescription, EStructuralFeature> descriptions = descriptions();

        private Map<DataDescription, EStructuralFeature> descriptions() {
            final Map<DataDescription, EStructuralFeature> result = new HashMap<>();
            result.putAll(new EAnnotationHelper().featuresOf(enums.space));
            outputs.forEach(output -> result.put(Mockito.mock(DataDescription.class), output));

            return result;
        }

        @ParameterizedTest
        @CsvSource({"blue, small, 0, 2", "red, large, 1, 0", "green, medium, 1, 1"})
        public void theDistanceFollowsTheScale(final String colour, final String size, final int expectedC,
                                               final int expectedS) throws Exception {
            // given
            final Object blue = literalOf(enums, "colour.blue");
            final Object large = literalOf(enums, "size.large");
            map(enums.c, "y:c", blue);
            map(enums.s, "y:s", large);
            function.init(configuration);
            final TypedEObject candidate = enums.row(colour, size);

            // when
            final TypedEObject objectives = function.evaluate(candidate);

            // then
            Assertions.assertEquals(expectedC, objectives.eGetAsDouble(outputs.find("y:c").orElseThrow()));
            Assertions.assertEquals(expectedS, objectives.eGetAsDouble(outputs.find("y:s").orElseThrow()));
        }

        @Test
        public void aTargetOfAnotherEnumIsRejected() {
            // given
            final Object red = literalOf(enums, "paint.red");
            map(enums.c, "y:c", red);

            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                    () -> function.init(configuration));

            // then
            Assertions.assertEquals("The 'target' of 'search-space-distance' has an invalid value for the data 'c': "
                                    + "Expected a literal of enum 'colour' but got 'paint.red'.", e.getMessage());
        }
    }

    @Nested
    @DisplayName("given a target value for every mapped input")
    class ValidConfiguration {
        @BeforeEach
        public void setUp() throws Exception {
            configureTargets(2.0);
            function.init(configuration);
        }

        @Test
        public void theOutputIsTheDistanceToTheTarget() {
            // given
            final TypedEObject candidate = searchSpace.newEObject();
            candidate.eSet(x, 5.0);

            // when
            final TypedEObject objectives = function.evaluate(candidate);

            // then
            final Object distance = objectives.eGet(y);
            Assertions.assertEquals(3.0, distance);
        }
    }
}
