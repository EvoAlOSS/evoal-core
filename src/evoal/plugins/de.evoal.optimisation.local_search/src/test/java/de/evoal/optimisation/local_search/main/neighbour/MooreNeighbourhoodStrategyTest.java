package de.evoal.optimisation.local_search.main.neighbour;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.mockito.Mockito;

import org.slf4j.LoggerFactory;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.ecore.info.BoundaryExtractor.Bound;
import de.evoal.core.api.ecore.info.BoundaryExtractor.Extracted;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.api.utils.VariableToEObjectHelper;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

public class MooreNeighbourhoodStrategyTest {
    private final EClass eClass = EcoreFactory.eINSTANCE.createEClass();

    public MooreNeighbourhoodStrategyTest() {
        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers().add(eClass);
    }

    private EAttribute feature(final String name, final EClassifier type) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(type);

        final EList<EStructuralFeature> features = eClass.getEStructuralFeatures();
        features.add(attribute);

        return attribute;
    }

    /**
     * Creates the strategy with the fixed neighbour order and the random generator of the
     *   given seed, which only {@code randomNeighbour} uses.
     */
    private static MooreNeighbourhoodStrategy fixedStrategy(final long seed,
                                                            final Space space,
                                                            final Object... steps) throws Exception {
        final RandomService randomService = RandomService.withSeed(seed);
        final RandomGenerator random = randomService.random(MooreNeighbourhoodStrategy.STREAM);
        final MooreNeighbourhoodStrategy strategy = strategy(space, steps);
        inject(strategy, "random", random);

        return strategy;
    }

    private static void inject(final Object target, final String name, final Object value) throws Exception {
        final Field field = MooreNeighbourhoodStrategy.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    /**
     * @return The values of the features in every neighbour of the candidate, in the order of the
     *   neighbours.
     */
    private static List<List<Object>> neighbourValues(final MooreNeighbourhoodStrategy strategy,
                                                      final TypedEObject candidate,
                                                      final EAttribute... features) {
        return strategy.neighbours(candidate)
                       .map(neighbour -> valuesOf(neighbour, features))
                       .toList();
    }

    /**
     * Creates the strategy with the random neighbour order of the given seed.
     */
    private static MooreNeighbourhoodStrategy randomStrategy(final long seed,
                                                             final Space space,
                                                             final Object... steps) throws Exception {
        final MooreNeighbourhoodStrategy strategy = fixedStrategy(seed, space, steps);
        inject(strategy, "randomOrder", true);

        return strategy;
    }

    /**
     * Creates the strategy with the fixed neighbour order. The steps are pairs of feature and
     *   step size.
     */
    private static MooreNeighbourhoodStrategy strategy(final Space space, final Object... steps) throws Exception {
        final TypedEObject stepValues = space.newEObject();
        for(int i = 0; i < steps.length; i += 2) {
            final EAttribute feature = (EAttribute) steps[i];
            stepValues.eSet(feature, steps[i + 1]);
        }

        final FeatureBoundaries boundaries = new FeatureBoundaries();
        final MooreNeighbourhoodStrategy strategy = new MooreNeighbourhoodStrategy();
        inject(strategy, "space", space);
        inject(strategy, "stepValues", stepValues);
        inject(strategy, "boundaries", boundaries);

        return strategy;
    }

    private static List<Object> valuesOf(final TypedEObject candidate, final EAttribute... features) {
        return Arrays.stream(features)
                     .map(candidate::eGet)
                     .toList();
    }

    @Nested
    @DisplayName("given two real features at the origin")
    class TwoRealFeatures {
        private TypedEObject base;

        private Space space;

        private EAttribute x;

        private EAttribute y;

        @BeforeEach
        public void setUp() {
            x = feature("x", EcorePackage.Literals.EDOUBLE);
            y = feature("y", EcorePackage.Literals.EDOUBLE);
            space = new Space(eClass);

            base = space.newEObject();
            base.eSet(x, 0.0);
            base.eSet(y, 0.0);
        }

        @Test
        public void aRandomNeighbourIsRandomEvenWithTheFixedOrder() throws Exception {
            // given
            final MooreNeighbourhoodStrategy strategy = fixedStrategy(42, space, x, 0.5, y, 1.0);
            final List<List<Object>> neighbours = neighbourValues(strategy, base, x, y);

            // when
            final Set<List<Object>> chosen = new HashSet<>();
            for(int i = 0; i < 200; i++) {
                final TypedEObject neighbour = strategy.randomNeighbour(base).orElseThrow();
                final List<Object> values = valuesOf(neighbour, x, y);
                chosen.add(values);
            }

            // then: every choice is a neighbour, and 200 draws hit (almost surely) all 8 of them
            final Set<List<Object>> expected = Set.copyOf(neighbours);
            Assertions.assertEquals(expected, chosen);
        }

        @Test
        public void allCombinationsExceptTheCandidateAreGenerated() throws Exception {
            // given
            final MooreNeighbourhoodStrategy strategy = strategy(space, x, 0.5, y, 1.0);

            // when
            final List<List<Object>> neighbours = neighbourValues(strategy, base, x, y);

            // then: 3^2 combinations without the unchanged candidate
            final List<Object> unchanged = List.of(0.0, 0.0);
            Assertions.assertEquals(8, neighbours.size());
            Assertions.assertFalse(neighbours.contains(unchanged));
        }

        @Test
        public void theFixedOrderEndsWithDecreasingAllFeatures() throws Exception {
            // given
            final MooreNeighbourhoodStrategy strategy = strategy(space, x, 0.5, y, 1.0);

            // when
            final List<List<Object>> neighbours = neighbourValues(strategy, base, x, y);

            // then
            final List<Object> expected = List.of(-0.5, -1.0);
            final List<Object> last = neighbours.getLast();
            Assertions.assertEquals(expected, last);
        }

        @Test
        public void theRandomOrderChangesBetweenCalls() throws Exception {
            // given
            final MooreNeighbourhoodStrategy strategy = randomStrategy(42, space, x, 0.5, y, 1.0);

            // when
            final List<List<Object>> first = neighbourValues(strategy, base, x, y);
            final List<List<Object>> second = neighbourValues(strategy, base, x, y);

            // then
            Assertions.assertNotEquals(first, second);
        }

        @Test
        public void theRandomOrderGeneratesTheSameNeighbours() throws Exception {
            // given
            final MooreNeighbourhoodStrategy fixedStrategy = strategy(space, x, 0.5, y, 1.0);
            final MooreNeighbourhoodStrategy randomStrategy = randomStrategy(42, space, x, 0.5, y, 1.0);

            // when
            final List<List<Object>> fixed = neighbourValues(fixedStrategy, base, x, y);
            final List<List<Object>> random = neighbourValues(randomStrategy, base, x, y);

            // then
            final Set<List<Object>> fixedValues = Set.copyOf(fixed);
            final Set<List<Object>> randomValues = Set.copyOf(random);
            Assertions.assertEquals(8, random.size());
            Assertions.assertEquals(fixedValues, randomValues);
        }

        @Test
        public void theRandomOrderIsReproducibleWithTheSameSeed() throws Exception {
            // given
            final MooreNeighbourhoodStrategy firstStrategy = randomStrategy(42, space, x, 0.5, y, 1.0);
            final MooreNeighbourhoodStrategy secondStrategy = randomStrategy(42, space, x, 0.5, y, 1.0);

            // when
            final List<List<Object>> first = neighbourValues(firstStrategy, base, x, y);
            final List<List<Object>> second = neighbourValues(secondStrategy, base, x, y);

            // then
            Assertions.assertEquals(first, second);
        }
    }

    @Nested
    @DisplayName("given features of different types")
    class DifferentTypes {
        @Test
        public void valuesHaveTheTypeOfTheirFeature() throws Exception {
            // given
            final EAttribute real = feature("real", EcorePackage.Literals.EDOUBLE);
            final EAttribute single = feature("single", EcorePackage.Literals.EFLOAT);
            final EAttribute integer = feature("integer", EcorePackage.Literals.EINT);
            final EAttribute flag = feature("flag", EcorePackage.Literals.EBOOLEAN);
            final Space space = new Space(eClass);

            final TypedEObject base = space.newEObject();
            base.eSet(real, 1.0);
            base.eSet(single, 1.0f);
            base.eSet(integer, 1);
            base.eSet(flag, true);

            final MooreNeighbourhoodStrategy strategy = strategy(space, real, 0.1, single, 0.1f, integer, 2);

            // when
            final List<List<Object>> neighbours = neighbourValues(strategy, base, real, single, integer, flag);

            // then
            Assertions.assertEquals(26, neighbours.size());
            for(final List<Object> values : neighbours) {
                Assertions.assertInstanceOf(Double.class, values.get(0));
                Assertions.assertInstanceOf(Float.class, values.get(1));
                Assertions.assertInstanceOf(Integer.class, values.get(2));
                Assertions.assertEquals(true, values.get(3));
            }
        }
    }

    @Nested
    @DisplayName("given a nominal and an ordinal enum")
    class Enums {
        private final DataDescriptionModule module = LanguageHelper.parse("test.ddl", """
                module test {
                    types:
                        nominal enum 'colour' ( red, green );
                        ordinal enum 'size' ( tiny, small, medium, large, huge );
                    data:
                        data 'c' of enum 'colour';
                        data 's' of enum 'size';
                }
                """);

        private final Space space = new Space(new EClassProvider(new DynamicEClassProvider()).eClassFor(module));

        private final EStructuralFeature c = space.find("c").orElseThrow();

        private final EStructuralFeature s = space.find("s").orElseThrow();

        private TypedEObject candidate(final String size) {
            final TypedEObject candidate = space.newEObject();
            candidate.eSet(c, literal(c, "green"));
            candidate.eSet(s, literal(s, size));

            return candidate;
        }

        /**
         * @return The strategy, configured with the step size of c and one or more of s.
         */
        private MooreNeighbourhoodStrategy configured(final Object stepOfC, final Object... stepsOfS) throws Exception {
            final AttributeHelper helper = Mockito.mock(AttributeHelper.class);
            final EObject configuration = EcoreUtil.create(eClass);
            final EEnumLiteral order = EcoreFactory.eINSTANCE.createEEnumLiteral();
            order.setName("fixed");

            final Stream<EObject> ofC = Stream.of(stepSize(helper, c, stepOfC));
            final Stream<EObject> ofS = Arrays.stream(stepsOfS)
                                              .map(step -> stepSize(helper, s, step));
            final List<EObject> stepSizes = Stream.concat(ofC, ofS).toList();
            Mockito.doReturn(stepSizes).when(helper).lookup(configuration, "step-size");
            Mockito.doReturn(order).when(helper).lookup(configuration, "neighbour-order");

            final RandomService randomService = RandomService.withSeed(42);
            final MooreNeighbourhoodStrategy strategy = strategy(space);
            inject(strategy, "helper", helper);
            inject(strategy, "randomService", randomService);
            inject(strategy, "variableHelper", new VariableToEObjectHelper());

            return strategy.init(configuration);
        }

        private static EEnumLiteral literal(final EStructuralFeature feature, final String name) {
            final EEnum type = (EEnum) feature.getEType();

            return type.getEEnumLiteral(name);
        }

        private static EObject stepSize(final AttributeHelper helper,
                                        final EStructuralFeature feature,
                                        final Object step) {
            final EObject stepSize = Mockito.mock(EObject.class);
            Mockito.doReturn(feature).when(helper).lookup(stepSize, "var");
            Mockito.doReturn(step).when(helper).lookup(stepSize, "val");

            return stepSize;
        }

        @Test
        public void aNominalEnumNeedsTheStepSizeZero() {
            // when
            final Exception e = Assertions.assertThrows(IllegalArgumentException.class, () -> configured(1, 1));

            // then
            Assertions.assertEquals("The 'step-size' of the enum data 'c' has to be 0, since its enum is nominal and "
                                    + "has no order, but got '1'.", e.getMessage());
        }

        @ParameterizedTest
        @CsvSource({"1, medium, large, small", "2, medium, huge, tiny", "1, tiny, small, ", "1, huge, , large",
                    "2, small, large, ", "3, medium, , ", "0, medium, , "})
        public void anOrdinalEnumMovesByLiteralsWithinItsEnds(final double step, final String size, final String next,
                                                              final String previous) throws Exception {
            // given
            final MooreNeighbourhoodStrategy strategy = configured(0, step);
            final TypedEObject candidate = candidate(size);

            // when
            final List<String> neighbours = strategy.neighbours(candidate)
                                                    .map(neighbour -> neighbour.eGet(c) + " " + neighbour.eGet(s))
                                                    .toList();

            // then
            final List<String> expected = Stream.of(next, previous)
                                                .filter(Objects::nonNull)
                                                .map("green "::concat)
                                                .toList();
            Assertions.assertEquals(expected, neighbours);
        }

        @Test
        public void aRepeatedStepSizeIsReportedAndTheLastOneCounts() throws Exception {
            // given
            final ListAppender<ILoggingEvent> appender = new ListAppender<>();
            final Logger logger = (Logger) LoggerFactory.getLogger(MooreNeighbourhoodStrategy.class);
            final Level levelBefore = logger.getLevel();
            logger.setLevel(Level.WARN);
            appender.start();
            logger.addAppender(appender);

            // when
            final MooreNeighbourhoodStrategy strategy = configured(0, 1, 2);
            logger.detachAppender(appender);
            logger.setLevel(levelBefore);

            // then
            final List<String> warnings = appender.list.stream()
                                                       .map(ILoggingEvent::getFormattedMessage)
                                                       .toList();
            final TypedEObject candidate = candidate("medium");
            final List<Object> sizes = strategy.neighbours(candidate)
                                               .map(neighbour -> neighbour.eGet(s))
                                               .toList();
            final List<String> expected = List.of("Variable 's' is specified more than once. Using the last value.");
            Assertions.assertEquals(expected, warnings);
            Assertions.assertEquals(List.of(literal(s, "huge"), literal(s, "tiny")), sizes);
        }

        @Test
        public void aStepSizeThatIsNoWholeNumberIsRejected() {
            // when
            final Exception e = Assertions.assertThrows(IllegalArgumentException.class, () -> configured(0, 0.5));

            // then
            Assertions.assertEquals("The 'step-size' of the enum data 's' has to be a whole number, the number of "
                                    + "literals, but got '0.5'.", e.getMessage());
        }
    }

    @Nested
    @DisplayName("given a real and a boolean feature")
    class RealAndBooleanFeature {
        private TypedEObject base;

        private EAttribute flag;

        private Space space;

        private EAttribute x;

        @BeforeEach
        public void setUp() {
            flag = feature("flag", EcorePackage.Literals.EBOOLEAN);
            x = feature("x", EcorePackage.Literals.EDOUBLE);
            space = new Space(eClass);

            base = space.newEObject();
            base.eSet(flag, true);
            base.eSet(x, 1.0);
        }

        @Test
        public void onlyTheRealFeatureIsChanged() throws Exception {
            // given
            final MooreNeighbourhoodStrategy strategy = strategy(space, x, 0.5);

            // when
            final List<List<Object>> neighbours = neighbourValues(strategy, base, flag, x);

            // then: no copies of the candidate and no neighbour twice
            final List<Object> increased = List.of(true, 1.5);
            final List<Object> decreased = List.of(true, 0.5);
            final List<List<Object>> expected = List.of(increased, decreased);
            Assertions.assertEquals(expected, neighbours);
        }

        @Test
        public void thereIsNoNeighbourIfTheStepSizeIsZero() throws Exception {
            // given
            final MooreNeighbourhoodStrategy strategy = randomStrategy(42, space, x, 0.0);

            // when
            final List<TypedEObject> neighbours = strategy.neighbours(base).toList();
            final Optional<TypedEObject> randomNeighbour = strategy.randomNeighbour(base);

            // then
            Assertions.assertTrue(neighbours.isEmpty());
            Assertions.assertTrue(randomNeighbour.isEmpty());
        }
    }

    @Nested
    @DisplayName("given only a boolean feature")
    class OnlyABooleanFeature {
        @Test
        public void thereIsNoNeighbour() throws Exception {
            // given
            final EAttribute flag = feature("flag", EcorePackage.Literals.EBOOLEAN);
            final Space space = new Space(eClass);
            final TypedEObject base = space.newEObject();
            base.eSet(flag, true);
            final MooreNeighbourhoodStrategy strategy = randomStrategy(42, space);

            // when
            final List<TypedEObject> neighbours = strategy.neighbours(base).toList();
            final Optional<TypedEObject> randomNeighbour = strategy.randomNeighbour(base);

            // then
            Assertions.assertTrue(neighbours.isEmpty());
            Assertions.assertTrue(randomNeighbour.isEmpty());
        }
    }

    @Nested
    @DisplayName("given two integer features")
    class TwoIntegerFeatures {
        private TypedEObject base;

        private EAttribute m;

        private EAttribute n;

        private Space space;

        @BeforeEach
        public void setUp() {
            m = feature("m", EcorePackage.Literals.EINT);
            n = feature("n", EcorePackage.Literals.EINT);
            space = new Space(eClass);

            base = space.newEObject();
            base.eSet(m, 10);
            base.eSet(n, 20);
        }

        @Test
        public void aFeatureWithAStepSizeOfZeroStaysFixed() throws Exception {
            // given
            final MooreNeighbourhoodStrategy strategy = strategy(space, m, 0, n, 2);

            // when
            final List<List<Object>> neighbours = neighbourValues(strategy, base, m, n);

            // then
            final List<Object> increased = List.of(10, 22);
            final List<Object> decreased = List.of(10, 18);
            final List<List<Object>> expected = List.of(increased, decreased);
            Assertions.assertEquals(expected, neighbours);
        }

        @Test
        public void allCombinationsExceptTheCandidateAreGenerated() throws Exception {
            // given
            final MooreNeighbourhoodStrategy strategy = strategy(space, m, 1, n, 2);

            // when
            final List<List<Object>> neighbours = neighbourValues(strategy, base, m, n);

            // then
            final Set<List<Object>> expected = Set.of(List.of(9, 18), List.of(10, 18), List.of(11, 18),
                                                      List.of(9, 20), List.of(11, 20),
                                                      List.of(9, 22), List.of(10, 22), List.of(11, 22));
            final Set<List<Object>> distinctNeighbours = Set.copyOf(neighbours);
            Assertions.assertEquals(8, neighbours.size());
            Assertions.assertEquals(expected, distinctNeighbours);
        }
    }

    @Nested
    @DisplayName("given a candidate near its boundaries")
    class NearBoundaries {
        private void annotate(final EAttribute feature, final Bound lower, final Bound upper) {
            final Optional<Bound> lowerBound = Optional.of(lower);
            final Optional<Bound> upperBound = Optional.of(upper);
            final Extracted bounds = new Extracted(lowerBound, upperBound);

            FeatureBoundaries.annotate(feature, bounds);
        }

        @Test
        public void aRandomNeighbourIsWithinTheBoundaries() throws Exception {
            // given
            final EAttribute x = feature("x", EcorePackage.Literals.EDOUBLE);
            annotate(x, new Bound(-1.0, true), new Bound(1.0, false));
            final Space space = new Space(eClass);

            final TypedEObject base = space.newEObject();
            base.eSet(x, 0.5);

            final MooreNeighbourhoodStrategy strategy = fixedStrategy(42, space, x, 0.5);

            // when
            final Set<Object> chosen = new HashSet<>();
            for(int i = 0; i < 10; i++) {
                final TypedEObject neighbour = strategy.randomNeighbour(base).orElseThrow();
                final Object value = neighbour.eGet(x);
                chosen.add(value);
            }

            // then: the only neighbour within the boundaries is 0.0
            final Set<Object> expected = Set.of(0.0);
            Assertions.assertEquals(expected, chosen);
        }

        @Test
        public void integerOverflowIsSkipped() throws Exception {
            // given
            final EAttribute n = feature("n", EcorePackage.Literals.EINT);
            final Space space = new Space(eClass);

            final TypedEObject base = space.newEObject();
            base.eSet(n, Integer.MAX_VALUE);

            final MooreNeighbourhoodStrategy strategy = strategy(space, n, 1);

            // when
            final List<List<Object>> neighbours = neighbourValues(strategy, base, n);

            // then
            final List<Object> decreased = List.of(Integer.MAX_VALUE - 1);
            final List<List<Object>> expected = List.of(decreased);
            Assertions.assertEquals(expected, neighbours);
        }

        @Test
        public void neighboursOutsideOfTheBoundariesAreSkipped() throws Exception {
            // given
            final EAttribute x = feature("x", EcorePackage.Literals.EDOUBLE);
            annotate(x, new Bound(-1.0, true), new Bound(1.0, false));
            final Space space = new Space(eClass);

            final TypedEObject base = space.newEObject();
            base.eSet(x, 0.5);

            final MooreNeighbourhoodStrategy strategy = strategy(space, x, 0.5);

            // when
            final List<List<Object>> neighbours = neighbourValues(strategy, base, x);

            // then: 1.0 is excluded by the upper boundary, 0.5 is the unchanged candidate
            final List<Object> decreased = List.of(0.0);
            final List<List<Object>> expected = List.of(decreased);
            Assertions.assertEquals(expected, neighbours);
        }

        @Test
        public void thereIsNoRandomNeighbourIfAllAreOutsideOfTheBoundaries() throws Exception {
            // given
            final EAttribute x = feature("x", EcorePackage.Literals.EDOUBLE);
            annotate(x, new Bound(0.5, true), new Bound(0.5, true));
            final Space space = new Space(eClass);

            final TypedEObject base = space.newEObject();
            base.eSet(x, 0.5);

            final MooreNeighbourhoodStrategy strategy = fixedStrategy(42, space, x, 0.5);

            // when
            final Optional<TypedEObject> neighbour = strategy.randomNeighbour(base);

            // then
            Assertions.assertTrue(neighbour.isEmpty());
        }
    }
}
