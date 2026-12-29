package de.evoal.optimisation.main.search;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;

import org.apache.commons.math3.util.Pair;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.dynamic.ModelTransformer;
import de.evoal.core.api.dynamic.ValueConverter;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.ol.AlgorithmInstance;
import de.evoal.languages.v202704.ol.ProblemInstance;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.optimisation.model.MaximiseGoal;
import de.evoal.models.v202704.optimisation.model.MinimiseGoal;
import de.evoal.models.v202704.optimisation.model.OptimisationGoal;
import de.evoal.models.v202704.optimisation.model.OptimisationModule;
import de.evoal.models.v202704.optimisation.model.Problem;
import de.evoal.models.v202704.optimisation.model.TargetGoal;

/**
 * The runtime model of an OL file ({@link OptimisationModelTransformer}) for the problem
 *   {@code 'sphere'}, which searches for {@code x} and has one goal on {@code y} (the data of
 *   {@code de/evoal/optimisation/test/imported/data.ddl}), and the algorithm
 *   {@code 'test-algorithm'}. The types of the data of the problem ({@code given}) are those of
 *   {@code de/evoal/optimisation/test/imported/types.dl} and {@code de/evoal/optimisation/test/constants/types.dl}.
 */
public class OptimisationModelTransformerTest {
    /**
     * The OL file. The placeholders are the goal (with the data of the problem, if any), the
     *   documentation of the problem and the one of the algorithm.
     */
    private static final String OL = """
            import "definitions" from 'de.evoal.optimisation.core';
            import "definitions" from 'de.evoal.optimisation.test.constants.types';
            import "definitions" from 'de.evoal.optimisation.test.imported.algorithm';
            import "definitions" from 'de.evoal.optimisation.test.imported.types';

            import "data" from 'de.evoal.optimisation.test.constants.names';
            import "data" from 'de.evoal.optimisation.test.imported.data';

            module 'search' {
                const data 'column' := data 'z';
                const array data 'columns' := [data 'x', 'column'];
                const instance 'test-table' 'table' := 'test-table' { column := 'column'; };

                specify problem 'sphere' {
                    search for data 'x'

                    map with 'unknown-function' {}

                    and %s
                    %s
                }

                configure 'test-algorithm' for 'sphere' {
                    'initialisation' := 'random-population' {};
                    'optimisation-function' := 'problem-function' {};
                    'comparator' := 'numeric-comparator' {};
                    'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 10; } ];
                    %s
                }
            }
            """;

    private final EAnnotationHelper annotations = new EAnnotationHelper();

    private final DynamicEClassProvider dynamicClasses = new DynamicEClassProvider();

    private final EClassProvider eClassProvider = new EClassProvider(dynamicClasses);

    /**
     * Gives the data that the configuration names outside both spaces its class.
     */
    private final OptimisationConfigurationSetup setup = new OptimisationConfigurationSetup();

    private final OptimisationModelTransformer transformer = new OptimisationModelTransformer();

    /**
     * Adds the names of the data that the attributes of the object refer to.
     */
    private static void addNamesOfData(final EObject object, final List<String> names) {
        for(final EStructuralFeature attribute : object.eClass().getEAllStructuralFeatures()) {
            final Object value = object.eGet(attribute);
            final Collection<?> values = value instanceof Collection<?> list ? list : Collections.singleton(value);
            values.stream()
                  .filter(EStructuralFeature.class::isInstance)
                  .map(EStructuralFeature.class::cast)
                  .map(EStructuralFeature::getName)
                  .forEach(names::add);
        }
    }

    private static void inject(final Class<?> owner, final Object target, final String name, final Object value)
            throws ReflectiveOperationException {
        final Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    /**
     * @return The names of the data that the configuration and its parts refer to, in their order.
     */
    private static List<String> namesOfDataIn(final Configuration configuration) {
        final List<String> names = new ArrayList<>();
        addNamesOfData(configuration, names);
        configuration.eAllContents()
                     .forEachRemaining(part -> addNamesOfData(part, names));

        return names;
    }

    @BeforeEach
    public void setUp() throws ReflectiveOperationException {
        final ValueConverter converter = new ValueConverter();
        inject(ValueConverter.class, converter, "helper", annotations);
        inject(ValueConverter.class, converter, "provider", dynamicClasses);

        inject(ModelTransformer.class, transformer, "converter", converter);
        inject(ModelTransformer.class, transformer, "provider", dynamicClasses);
        inject(OptimisationModelTransformer.class, transformer, "eAnnotationHelper", annotations);
        inject(OptimisationModelTransformer.class, transformer, "eClassProvider", eClassProvider);
        inject(OptimisationConfigurationSetup.class, setup, "eClassProvider", eClassProvider);

        final Collection<EPackage> packages = transformer.mappedPackages();
        packages.forEach(dynamicClasses::registerPackage);
    }

    /**
     * Parses the OL file with the goal and the documentation and transforms it. Data that the
     *   configuration names outside both spaces gets its class first, with
     *   {@link OptimisationConfigurationSetup#setupConfigurationData} as in
     *   {@link OptimisationConfigurationSetup#setUp}.
     */
    private OptimisationModule transform(final String goal,
                                         final String problemDocumentation,
                                         final String algorithmDocumentation) {
        final String text = OL.formatted(goal, problemDocumentation, algorithmDocumentation);
        final de.evoal.languages.v202704.ol.OptimisationModule model = LanguageHelper.parse("search.ol", text);
        final ProblemInstance problem = OptimisationConfigurationSetup.problemOf(model);
        final Pair<EClass, EClass> spaceClasses = eClassProvider.eClassFor(problem);
        final EClass searchClass = spaceClasses.getFirst();
        final EClass optimisationClass = spaceClasses.getSecond();
        final Space searchSpace = new Space(searchClass);
        final Space optimisationSpace = new Space(optimisationClass);
        final Space space = optimisationSpace.merge(searchSpace);

        final AlgorithmInstance algorithm = model.getAlgorithm();
        setup.setupConfigurationData(problem, algorithm);

        return transformer.transform(model, space);
    }

    /**
     * Transforms the problem that minimises {@code y} and gives the data.
     */
    private OptimisationModule transformWithData(final String given) {
        return transform("minimise data 'y'\n" + given, "", "");
    }

    /**
     * @return The DL type of the configuration.
     */
    private static String typeOf(final Configuration configuration) {
        return DynamicEClassProvider.dlTypeOf(configuration);
    }

    @Nested
    @DisplayName("given a problem that minimises y and statistics writers for the problem and the algorithm")
    class MinimisingProblem {
        private OptimisationModule result;

        @BeforeEach
        public void setUp() {
            result = transform("minimise data 'y'",
                               "document := ['candidates-per-iteration' {}];",
                               "document := ['metrics-per-iteration' {}];");
        }

        @Test
        public void theAlgorithmBecomesAConfigurationOfItsType() {
            // when
            final Configuration algorithm = result.getAlgorithm();

            // then
            final String type = typeOf(algorithm);
            Assertions.assertEquals("de.evoal.optimisation.test.imported.algorithm.test-algorithm", type);
        }

        @Test
        public void theDocumentationOfTheAlgorithmIsKeptApart() {
            // when
            final List<Configuration> documentation = result.getDocumentation();

            // then
            final List<String> types = documentation.stream()
                                                    .map(OptimisationModelTransformerTest::typeOf)
                                                    .toList();
            final List<String> expected = List.of("de.evoal.optimisation.core.metrics-per-iteration");
            Assertions.assertEquals(expected, types);
        }

        @Test
        public void theGoalRefersToTheFeatureOfItsDataInTheOptimisationSpace() {
            // when
            final Problem problem = result.getProblem();

            // then
            final List<OptimisationGoal> goals = problem.getGoals();
            final EClass optimisationSpace = problem.getOptimisationSpace();
            final EStructuralFeature y = optimisationSpace.getEStructuralFeature("y");
            final OptimisationGoal goal = goals.getFirst();
            final EStructuralFeature data = goal.getData();
            final int numberOfGoals = goals.size();
            Assertions.assertEquals(1, numberOfGoals);
            Assertions.assertInstanceOf(MinimiseGoal.class, goal);
            Assertions.assertSame(y, data);
        }

        @Test
        public void theProblemHasItsNameSpacesFunctionAndDocumentation() {
            // when
            final Problem problem = result.getProblem();

            // then
            final String name = problem.getName();
            final EClass searchSpace = problem.getSearchSpace();
            final EStructuralFeature x = searchSpace.getEStructuralFeature("x");
            final Configuration function = problem.getOptimisationFunction();
            final String functionType = typeOf(function);
            final List<String> documentation = problem.getDocumentation()
                                                      .stream()
                                                      .map(OptimisationModelTransformerTest::typeOf)
                                                      .toList();
            final List<String> expectedDocumentation = List.of("de.evoal.optimisation.core.candidates-per-iteration");
            Assertions.assertEquals("sphere", name);
            Assertions.assertNotNull(x);
            Assertions.assertEquals("de.evoal.optimisation.core.unknown-function", functionType);
            Assertions.assertEquals(expectedDocumentation, documentation);
        }
    }

    @Nested
    @DisplayName("given a problem that maximises y without statistics writers")
    class MaximisingProblem {
        @Test
        public void theGoalIsAMaximisationAndTheDocumentationIsEmpty() {
            // when
            final OptimisationModule result = transform("maximise data 'y'", "", "");

            // then
            final Problem problem = result.getProblem();
            final List<OptimisationGoal> goals = problem.getGoals();
            final OptimisationGoal goal = goals.getFirst();
            final List<Configuration> problemDocumentation = problem.getDocumentation();
            final List<Configuration> algorithmDocumentation = result.getDocumentation();
            final boolean withoutProblemDocumentation = problemDocumentation.isEmpty();
            final boolean withoutAlgorithmDocumentation = algorithmDocumentation.isEmpty();
            Assertions.assertInstanceOf(MaximiseGoal.class, goal);
            Assertions.assertTrue(withoutProblemDocumentation);
            Assertions.assertTrue(withoutAlgorithmDocumentation);
        }
    }

    @Nested
    @DisplayName("given a problem with a target goal on y")
    class TargetProblem {
        @Test
        public void aConstantTargetIsKeptWithItsDistance() {
            // when
            final OptimisationModule result = transform("optimise data 'y' towards 3.0 with distance {}", "", "");

            // then
            final Problem problem = result.getProblem();
            final List<OptimisationGoal> goals = problem.getGoals();
            final TargetGoal goal = (TargetGoal) goals.getFirst();
            final boolean fromEvaluation = goal.isFromEvaluation();
            final Object target = goal.getValue();
            final Configuration distance = goal.getDistance();
            final String distanceType = typeOf(distance);
            Assertions.assertFalse(fromEvaluation);
            Assertions.assertEquals(3.0, target);
            Assertions.assertEquals("de.evoal.optimisation.core.distance", distanceType);
        }

        @Test
        public void aTargetFromTheEvaluationHasNoValue() {
            // when
            final OptimisationModule result = transform("optimise data 'y' towards target with 'squared-distance' {}",
                                                        "", "");

            // then
            final Problem problem = result.getProblem();
            final List<OptimisationGoal> goals = problem.getGoals();
            final TargetGoal goal = (TargetGoal) goals.getFirst();
            final boolean fromEvaluation = goal.isFromEvaluation();
            final Object target = goal.getValue();
            final Configuration distance = goal.getDistance();
            final String distanceType = typeOf(distance);
            Assertions.assertTrue(fromEvaluation);
            Assertions.assertNull(target);
            Assertions.assertEquals("de.evoal.optimisation.core.squared-distance", distanceType);
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("targets")
        public void aTargetIsEvaluated(final String target, final Number expected) {
            // when
            final OptimisationModule result = transform("optimise data 'y' towards " + target + " with distance {}",
                                                        "", "");

            // then
            final List<OptimisationGoal> goals = result.getProblem()
                                                       .getGoals();
            final TargetGoal goal = (TargetGoal) goals.getFirst();
            Assertions.assertEquals(expected, goal.getValue());
        }

        private static Stream<Arguments> targets() {
            return Stream.of(Arguments.of("3", 3),
                             Arguments.of("-1.0", -1.0),
                             Arguments.of("1 / 3", 1.0 / 3.0),
                             Arguments.of("'test-target'", 2.5));
        }
    }

    @Nested
    @DisplayName("given a problem with or without data of its own")
    class ProblemData {
        @Test
        public void aProblemWithoutDataHasNone() {
            // when
            final OptimisationModule result = transform("minimise data 'y'", "", "");

            // then
            final Configuration data = result.getProblem()
                                             .getProblemData();
            Assertions.assertNull(data);
        }

        @Test
        public void theDataBecomesAConfigurationOfItsType() {
            // when
            final OptimisationModule result = transformWithData("given 'test-file' { file := \"graph.txt\"; }");

            // then
            final Configuration data = result.getProblem()
                                             .getProblemData();
            final String type = typeOf(data);
            final EStructuralFeature fileFeature = data.eClass()
                                                       .getEStructuralFeature("file");
            final Object file = data.eGet(fileFeature);
            Assertions.assertEquals("de.evoal.optimisation.test.imported.types.test-file", type);
            Assertions.assertEquals("graph.txt", file);
        }

        @Test
        public void theDataBeforeTheDocumentationKeepsBoth() {
            // given
            final String goalAndData = "minimise data 'y'\ngiven 'test-file' { file := \"graph.txt\"; }";
            final String documentation = "document := ['candidates-per-iteration' {}];";

            // when
            final OptimisationModule result = transform(goalAndData, documentation, "");

            // then
            final Problem problem = result.getProblem();
            final Configuration data = problem.getProblemData();
            final int numberOfWriters = problem.getDocumentation()
                                               .size();
            Assertions.assertNotNull(data);
            Assertions.assertEquals(1, numberOfWriters);
        }

        @Test
        public void dataOutsideBothSpacesIsReferredToByItsFeature() {
            // when
            final OptimisationModule result = transformWithData("given 'test-table' { column := data 'z'; }");

            // then
            final Problem problem = result.getProblem();
            final Configuration data = problem.getProblemData();
            final EStructuralFeature columnFeature = data.eClass()
                                                         .getEStructuralFeature("column");
            final EStructuralFeature column = (EStructuralFeature) data.eGet(columnFeature);
            final String name = column.getName();
            final EClass searchSpace = problem.getSearchSpace();
            final EClass optimisationSpace = problem.getOptimisationSpace();
            final boolean inTheSearchSpace = searchSpace.getEAllStructuralFeatures()
                                                        .contains(column);
            final boolean inTheOptimisationSpace = optimisationSpace.getEAllStructuralFeatures()
                                                                    .contains(column);
            Assertions.assertEquals("z", name);
            Assertions.assertFalse(inTheSearchSpace);
            Assertions.assertFalse(inTheOptimisationSpace);
        }
    }

    @Nested
    @DisplayName("given data of the problem that only a constant names")
    class ConstantData {
        @ParameterizedTest
        @CsvSource(quoteCharacter = '"', delimiter = '|', value = {
            "'test-table'   { column := 'column'; }          | z",
            "'test-table'   { column := 'imported-column'; } | z",
            "'test-columns' { columns := 'columns'; }        | x z",
            "'test-tables'  { table := 'table'; }            | z"
        })
        public void theDataIsReferredToByItsFeature(final String data, final String expected) {
            // when
            final OptimisationModule result = transformWithData("given " + data);

            // then
            final Configuration configuration = result.getProblem()
                                                      .getProblemData();
            final List<String> names = namesOfDataIn(configuration);
            final String joined = String.join(" ", names);
            Assertions.assertEquals(expected, joined);
        }
    }

    @Nested
    @DisplayName("given constants with a statistics writer")
    class ConstantWriters {
        @Test
        public void eachReferenceBecomesAWriterOfItsOwn() {
            // given
            final String documentation = "document := ['test-writer', 'test-writer-again'];";

            // when
            final OptimisationModule result = transform("minimise data 'y'", documentation, documentation);

            // then
            final List<Configuration> ofTheProblem = result.getProblem()
                                                           .getDocumentation();
            final List<Configuration> ofTheAlgorithm = result.getDocumentation();
            final List<String> types = Stream.concat(ofTheProblem.stream(), ofTheAlgorithm.stream())
                                             .map(OptimisationModelTransformerTest::typeOf)
                                             .toList();
            final String writer = "de.evoal.optimisation.test.imported.types.test-statistics-writer";
            Assertions.assertEquals(List.of(writer, writer, writer, writer), types);
            Assertions.assertNotSame(ofTheProblem.getFirst(), ofTheProblem.getLast());
        }
    }
}
