package de.evoal.optimisation.local_search.main.neighbour;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EStructuralFeature;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.ecore.misc.EClassifierHelper;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.EnumDefinition;
import de.evoal.languages.v202704.base.definitions.EnumLiteralDefinition;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

public class OneExchangeNeighbourhoodStrategyTest {
    private static final long SEED = 42;

    private final FeatureBoundaries boundaries = new FeatureBoundaries();

    /**
     * @return A candidate with the values of the features. A text is the name of a literal.
     */
    private static TypedEObject candidate(final Space space, final Map<String, Object> values) {
        final TypedEObject candidate = space.newEObject();
        values.forEach((name, value) -> set(candidate, name, value));

        return candidate;
    }

    private static EStructuralFeature feature(final Space space, final String name) {
        return space.find(name).orElseThrow();
    }

    /**
     * @return The strategy with the fixed order.
     */
    private static OneExchangeNeighbourhoodStrategy fixedOrder(final Space space, final NumberNeighbours numbers) {
        final RandomGenerator random = generator(SEED, OneExchangeNeighbourhoodStrategy.NAME);

        return new OneExchangeNeighbourhoodStrategy(space, numbers, false, random);
    }

    private FixedSteps fixedSteps(final Space space, final Map<String, Double> steps) {
        final Map<EStructuralFeature, Double> stepOfFeature =
                steps.entrySet()
                     .stream()
                     .collect(Collectors.toMap(entry -> feature(space, entry.getKey()), Map.Entry::getValue));

        return new FixedSteps(boundaries, stepOfFeature);
    }

    private GaussianSamples gaussianSamples(final long seed, final int count, final double standardDeviation) {
        final RandomGenerator random = generator(seed, GaussianSamples.NAME);

        return new GaussianSamples(boundaries, count, standardDeviation, random);
    }

    private static RandomGenerator generator(final long seed, final String name) {
        final RandomService randomService = RandomService.withSeed(seed);

        return randomService.random(name);
    }

    /**
     * @param data The data descriptions of the search space.
     */
    private static DataDescriptionModule module(final String data) {
        return LanguageHelper.parse("test.ddl", """
                import "definitions" from 'de.evoal.core.constraints';

                module test {
                    types:
                        nominal enum 'colour' ( red, green, blue, black );
                        ordinal enum 'size' ( small, medium, large );
                    data:
                        %s
                }
                """.formatted(data));
    }

    private static List<String> neighbours(final OneExchangeNeighbourhoodStrategy strategy,
                                           final TypedEObject candidate) {
        return strategy.neighbours(candidate)
                       .map(TypedEObject::toString)
                       .toList();
    }

    /**
     * @return The strategy with the random order.
     */
    private static OneExchangeNeighbourhoodStrategy randomOrder(final long seed,
                                                                final Space space,
                                                                final NumberNeighbours numbers) {
        final RandomGenerator random = generator(seed, OneExchangeNeighbourhoodStrategy.NAME);

        return new OneExchangeNeighbourhoodStrategy(space, numbers, true, random);
    }

    private static void set(final TypedEObject candidate, final String name, final Object value) {
        final Space space = candidate.eSpace();
        final EStructuralFeature feature = feature(space, name);
        final Object converted = feature.getEType() instanceof EEnum type ? type.getEEnumLiteral((String) value)
                                                                           : value;

        candidate.eSet(feature, converted);
    }

    private static Space space(final String data) {
        final DataDescriptionModule module = module(data);
        final DynamicEClassProvider types = new DynamicEClassProvider();
        final EClass eClass = new EClassProvider(types).eClassFor(module);

        return new Space(eClass);
    }

    @Nested
    @DisplayName("given a variable of every kind")
    class EveryKind {
        private TypedEObject candidate;

        private NumberNeighbours numbers;

        private final Space space = space("""
                data 'c' of enum 'colour';
                data 's' of enum 'size';
                boolean data 'b';
                quotient integer data 'n';
                quotient real data 'x';
                """);

        @BeforeEach
        public void setUp() {
            candidate = candidate(space, Map.of("c", "green", "s", "medium", "b", true, "n", 5, "x", 0.5));
            numbers = fixedSteps(space, Map.of("n", 2.0, "x", 0.25));
        }

        @Test
        public void aRandomNeighbourReachesEveryNeighbour() {
            // given
            final OneExchangeNeighbourhoodStrategy strategy = fixedOrder(space, numbers);
            final List<String> neighbours = neighbours(strategy, candidate);

            // when
            final Set<String> chosen = IntStream.range(0, 500)
                                                .mapToObj(index -> strategy.randomNeighbour(candidate))
                                                .flatMap(Optional::stream)
                                                .map(TypedEObject::toString)
                                                .collect(Collectors.toSet());

            // then
            final Set<String> expected = Set.copyOf(neighbours);
            Assertions.assertEquals(expected, chosen);
        }

        @Test
        public void theCandidateStaysAsItIs() {
            // given
            final OneExchangeNeighbourhoodStrategy strategy = fixedOrder(space, numbers);
            final String before = candidate.toString();

            // when
            neighbours(strategy, candidate);

            // then
            final String after = candidate.toString();
            Assertions.assertEquals(before, after);
        }

        @Test
        public void theFixedOrderChangesOneVariableAfterTheOther() {
            // given
            final OneExchangeNeighbourhoodStrategy strategy = fixedOrder(space, numbers);

            // when
            final List<String> neighbours = neighbours(strategy, candidate);

            // then
            final List<String> expected = List.of("[c=red, s=medium, b=true, n=5, x=0.5]",
                                                  "[c=blue, s=medium, b=true, n=5, x=0.5]",
                                                  "[c=black, s=medium, b=true, n=5, x=0.5]",
                                                  "[c=green, s=large, b=true, n=5, x=0.5]",
                                                  "[c=green, s=small, b=true, n=5, x=0.5]",
                                                  "[c=green, s=medium, b=false, n=5, x=0.5]",
                                                  "[c=green, s=medium, b=true, n=7, x=0.5]",
                                                  "[c=green, s=medium, b=true, n=3, x=0.5]",
                                                  "[c=green, s=medium, b=true, n=5, x=0.75]",
                                                  "[c=green, s=medium, b=true, n=5, x=0.25]");
            Assertions.assertEquals(expected, neighbours);
        }

        @Test
        public void theRandomOrderChangesBetweenCalls() {
            // given
            final OneExchangeNeighbourhoodStrategy strategy = randomOrder(SEED, space, numbers);

            // when
            final List<String> first = neighbours(strategy, candidate);
            final List<String> second = neighbours(strategy, candidate);

            // then
            Assertions.assertNotEquals(first, second);
        }

        @Test
        public void theRandomOrderHasTheSameNeighbours() {
            // given
            final OneExchangeNeighbourhoodStrategy fixed = fixedOrder(space, numbers);
            final OneExchangeNeighbourhoodStrategy random = randomOrder(SEED, space, numbers);

            // when
            final List<String> inFixedOrder = neighbours(fixed, candidate);
            final List<String> inRandomOrder = neighbours(random, candidate);

            // then
            final Set<String> expected = Set.copyOf(inFixedOrder);
            final Set<String> actual = Set.copyOf(inRandomOrder);
            Assertions.assertEquals(10, inRandomOrder.size());
            Assertions.assertEquals(expected, actual);
        }

        @Test
        public void theSameSeedGivesTheSameNeighbours() {
            // given
            final GaussianSamples firstSamples = gaussianSamples(SEED, 4, 0.2);
            final GaussianSamples secondSamples = gaussianSamples(SEED, 4, 0.2);
            final Space bounded = space("""
                    data 'c' of enum 'colour';
                    @LowerBoundary { boundary := 0; }
                    @UpperBoundary { boundary := 1; }
                    quotient real data 'x';
                    """);
            final TypedEObject start = candidate(bounded, Map.of("c", "red", "x", 0.5));
            final OneExchangeNeighbourhoodStrategy firstStrategy = randomOrder(SEED, bounded, firstSamples);
            final OneExchangeNeighbourhoodStrategy secondStrategy = randomOrder(SEED, bounded, secondSamples);

            // when
            final List<String> first = neighbours(firstStrategy, start);
            final List<String> second = neighbours(secondStrategy, start);

            // then
            Assertions.assertEquals(7, first.size());
            Assertions.assertEquals(first, second);
        }

        private List<Class<?>> typesOf(final TypedEObject neighbour) {
            return Stream.of("b", "n", "x")
                         .map(name -> feature(space, name))
                         .<Class<?>>map(feature -> neighbour.eGet(feature).getClass())
                         .toList();
        }

        @Test
        public void valuesHaveTheTypeOfTheirFeature() {
            // given
            final OneExchangeNeighbourhoodStrategy strategy = fixedOrder(space, numbers);

            // when
            final Set<List<Class<?>>> types = strategy.neighbours(candidate)
                                                      .map(this::typesOf)
                                                      .collect(Collectors.toSet());

            // then
            final List<Class<?>> expected = List.of(Boolean.class, Integer.class, Double.class);
            Assertions.assertEquals(Set.of(expected), types);
        }
    }

    @Nested
    @DisplayName("given an ordinal enum")
    class OrdinalEnum {
        private final Space space = space("data 's' of enum 'size';");

        @ParameterizedTest
        @CsvSource({"small, [s=medium]", "large, [s=medium]"})
        public void anEndHasOneNeighbour(final String size, final String neighbour) {
            // given
            final OneExchangeNeighbourhoodStrategy strategy = fixedOrder(space, null);
            final TypedEObject candidate = candidate(space, Map.of("s", size));

            // when
            final List<String> neighbours = neighbours(strategy, candidate);

            // then
            final List<String> expected = List.of(neighbour);
            Assertions.assertEquals(expected, neighbours);
        }
    }

    @Nested
    @DisplayName("given a candidate with literals of a file that is loaded twice")
    class LoadedTwice {
        private final Space space = space("""
                data 'c' of enum 'colour';
                data 's' of enum 'size';
                """);

        private EEnumLiteral literal(final String feature, final EnumDefinition definition, final int position) {
            final EEnum type = (EEnum) feature(space, feature).getEType();
            final EnumLiteralDefinition literal = definition.getLiterals().get(position);

            return EClassifierHelper.toLiteral(type, literal);
        }

        @Test
        public void theCurrentLiteralIsNoNeighbour() {
            // given
            final DataDescriptionModule secondModule = module("");
            final EnumDefinition colour = (EnumDefinition) secondModule.getTypes().get(0);
            final EnumDefinition size = (EnumDefinition) secondModule.getTypes().get(1);
            final EEnumLiteral green = literal("c", colour, 1);
            final EEnumLiteral small = literal("s", size, 0);
            final EStructuralFeature c = feature(space, "c");
            final EStructuralFeature s = feature(space, "s");
            final TypedEObject candidate = space.newEObject();
            candidate.eSet(c, green);
            candidate.eSet(s, small);
            final OneExchangeNeighbourhoodStrategy strategy = fixedOrder(space, null);

            // when
            final List<String> neighbours = neighbours(strategy, candidate);

            // then
            final List<String> expected = List.of("[c=red, s=small]", "[c=blue, s=small]", "[c=black, s=small]",
                                                  "[c=green, s=medium]");
            Assertions.assertEquals(expected, neighbours);
        }
    }

    @Nested
    @DisplayName("given more variables than the Moore neighbourhood supports")
    class ManyVariables {
        @Test
        public void everyVariableHasItsNeighbours() {
            // given
            final String data = IntStream.range(0, 40)
                                         .mapToObj("boolean data 'b%d';"::formatted)
                                         .collect(Collectors.joining("\n"));
            final Space space = space(data);
            final TypedEObject candidate = space.newEObject();
            space.forEach(feature -> candidate.eSet(feature, false));
            final OneExchangeNeighbourhoodStrategy strategy = fixedOrder(space, null);

            // when
            final List<String> neighbours = neighbours(strategy, candidate);

            // then
            final Set<String> distinct = Set.copyOf(neighbours);
            Assertions.assertEquals(40, neighbours.size());
            Assertions.assertEquals(40, distinct.size());
        }
    }

    @Nested
    @DisplayName("given numbers with boundaries and fixed steps")
    class StepsWithinBoundaries {
        private final Space space = space("""
                @LowerBoundary { boundary := 0; }
                @UpperBoundary { boundary := 10; }
                quotient integer data 'n';
                @LowerBoundary { boundary := 0; inclusive := false; }
                @UpperBoundary { boundary := 1; }
                quotient real data 'x';
                """);

        @ParameterizedTest
        @CsvSource(delimiter = ';', value = {
            "9; 0.5; [n=6, x=0.5], [n=9, x=1.0]",
            "7; 1.0; [n=10, x=1.0], [n=4, x=1.0], [n=7, x=0.5]",
            "2; 0.75; [n=5, x=0.75], [n=2, x=0.25]"})
        public void neighboursOutsideAreSkipped(final int n, final double x, final String expected) {
            // given
            final FixedSteps numbers = fixedSteps(space, Map.of("n", 3.0, "x", 0.5));
            final OneExchangeNeighbourhoodStrategy strategy = fixedOrder(space, numbers);
            final TypedEObject candidate = candidate(space, Map.of("n", n, "x", x));

            // when
            final List<String> neighbours = neighbours(strategy, candidate);

            // then
            final String actual = String.join(", ", neighbours);
            Assertions.assertEquals(expected, actual);
        }

        @Test
        public void thereIsNoNeighbourIfAllAreOutside() {
            // given
            final FixedSteps numbers = fixedSteps(space, Map.of("n", 11.0, "x", 1.0));
            final OneExchangeNeighbourhoodStrategy strategy = randomOrder(SEED, space, numbers);
            final TypedEObject candidate = candidate(space, Map.of("n", 5, "x", 0.5));

            // when
            final List<String> neighbours = neighbours(strategy, candidate);
            final Optional<TypedEObject> randomNeighbour = strategy.randomNeighbour(candidate);

            // then
            Assertions.assertTrue(neighbours.isEmpty());
            Assertions.assertTrue(randomNeighbour.isEmpty());
        }
    }

    @Nested
    @DisplayName("given numbers without boundaries and fixed steps")
    class StepsWithoutBoundaries {
        private final Space space = space("""
                quotient integer data 'n';
                quotient real data 'x';
                """);

        @Test
        public void aStepThatIsTooSmallGivesNoNeighbour() {
            // given
            final FixedSteps numbers = fixedSteps(space, Map.of("n", 1.0, "x", 1E-20));
            final OneExchangeNeighbourhoodStrategy strategy = fixedOrder(space, numbers);
            final TypedEObject candidate = candidate(space, Map.of("n", 5, "x", 1.0));

            // when
            final List<String> neighbours = neighbours(strategy, candidate);

            // then
            final List<String> expected = List.of("[n=6, x=1.0]", "[n=4, x=1.0]");
            Assertions.assertEquals(expected, neighbours);
        }

        @Test
        public void anIntegerDoesNotOverflow() {
            // given
            final FixedSteps numbers = fixedSteps(space, Map.of("n", 1.0, "x", 1E-20));
            final OneExchangeNeighbourhoodStrategy strategy = fixedOrder(space, numbers);
            final TypedEObject candidate = candidate(space, Map.of("n", Integer.MAX_VALUE, "x", 1.0));

            // when
            final List<String> neighbours = neighbours(strategy, candidate);

            // then
            final List<String> expected = List.of("[n=2147483646, x=1.0]");
            Assertions.assertEquals(expected, neighbours);
        }
    }

    @Nested
    @DisplayName("given numbers with only one value within their boundaries")
    class OneValue {
        private final Space space = space("""
                @LowerBoundary { boundary := 5; }
                @UpperBoundary { boundary := 5; }
                quotient integer data 'n';
                @LowerBoundary { boundary := 1; inclusive := false; }
                @UpperBoundary { boundary := 3; inclusive := false; }
                quotient integer data 'm';
                @LowerBoundary { boundary := 0.5; }
                @UpperBoundary { boundary := 0.5; }
                quotient real data 'x';
                """);

        private final TypedEObject candidate = candidate(space, Map.of("n", 5, "m", 2, "x", 0.5));

        @Test
        public void samplesGiveNoNeighbour() {
            // given
            final GaussianSamples numbers = gaussianSamples(SEED, 4, 0.2);
            final OneExchangeNeighbourhoodStrategy strategy = fixedOrder(space, numbers);

            // when
            final List<String> neighbours = neighbours(strategy, candidate);

            // then
            Assertions.assertTrue(neighbours.isEmpty());
        }

        @Test
        public void stepsGiveNoNeighbour() {
            // given
            final FixedSteps numbers = fixedSteps(space, Map.of("n", 1.0, "m", 1.0, "x", 0.1));
            final OneExchangeNeighbourhoodStrategy strategy = fixedOrder(space, numbers);

            // when
            final List<String> neighbours = neighbours(strategy, candidate);

            // then
            Assertions.assertTrue(neighbours.isEmpty());
        }
    }

    @Nested
    @DisplayName("given numbers with boundaries and samples")
    class Samples {
        private final Space space = space("""
                @LowerBoundary { boundary := 1; }
                @UpperBoundary { boundary := 3; }
                quotient integer data 'n';
                @LowerBoundary { boundary := -2; inclusive := false; }
                @UpperBoundary { boundary := 8; }
                quotient real data 'x';
                """);

        @Test
        public void aCurrentValueOutsideTheBoundariesHasNoNeighbours() {
            // given
            final GaussianSamples samples = gaussianSamples(SEED, 4, 0.01);

            // when
            final List<Object> reals = samplesOf("x", 1000.0, samples);
            final List<Object> wholeNumbers = samplesOf("n", 1000, samples);

            // then
            Assertions.assertTrue(reals.isEmpty());
            Assertions.assertTrue(wholeNumbers.isEmpty());
        }

        @ParameterizedTest
        @ValueSource(doubles = {1E-20, 0.2, 1.0})
        public void anIntegerWithASmallRangeAlwaysHasAllItsNeighbours(final double standardDeviation) {
            // given
            final GaussianSamples samples = gaussianSamples(SEED, 100, standardDeviation);

            // when
            final List<Object> aroundTwo = samplesOf("n", 2, samples);
            final List<Object> aroundThree = samplesOf("n", 3, samples);

            // then
            final Set<Object> distinctAroundTwo = new HashSet<>(aroundTwo);
            Assertions.assertEquals(100, aroundTwo.size());
            Assertions.assertEquals(Set.of(1, 3), distinctAroundTwo);
            Assertions.assertEquals(100, aroundThree.size());
            Assertions.assertTrue(aroundThree.contains(2));
            Assertions.assertFalse(aroundThree.contains(3));
            Assertions.assertFalse(aroundThree.contains(4));
        }

        @Test
        public void everyNumberHasTheGivenNumberOfNeighbours() {
            // given
            final GaussianSamples samples = gaussianSamples(SEED, 4, 0.2);
            final OneExchangeNeighbourhoodStrategy strategy = fixedOrder(space, samples);
            final TypedEObject candidate = candidate(space, Map.of("n", 2, "x", 0.5));

            // when
            final List<TypedEObject> neighbours = strategy.neighbours(candidate).toList();

            // then
            final EStructuralFeature n = feature(space, "n");
            final EStructuralFeature x = feature(space, "x");
            final List<Integer> changesOfN = neighbours.stream()
                                                       .map(neighbour -> neighbour.eGetAsInteger(n))
                                                       .filter(value -> value != 2)
                                                       .toList();
            final List<Double> changesOfX = neighbours.stream()
                                                      .map(neighbour -> neighbour.eGetAsDouble(x))
                                                      .filter(value -> value != 0.5)
                                                      .toList();
            Assertions.assertEquals(8, neighbours.size());
            Assertions.assertEquals(4, changesOfN.size());
            Assertions.assertEquals(4, changesOfX.size());
        }

        private List<Object> samplesOf(final String name, final Object current, final GaussianSamples samples) {
            final EStructuralFeature feature = feature(space, name);

            return samples.valuesAround(feature, current);
        }

        @Test
        public void samplesThatDoNotChangeARealAreNoNeighbours() {
            // given
            final GaussianSamples samples = gaussianSamples(SEED, 4, 1E-20);

            // when
            final List<Object> reals = samplesOf("x", 1.0, samples);

            // then
            Assertions.assertTrue(reals.isEmpty());
        }

        @Test
        public void theyAreNormallyDistributedWithTheShareOfTheRange() {
            // given: the range of 10 and a share of 0.05 give a standard deviation of 0.5
            final GaussianSamples samples = gaussianSamples(SEED, 100_000, 0.05);

            // when
            final List<Object> reals = samplesOf("x", 3.0, samples);

            // then
            final double mean = reals.stream()
                                     .mapToDouble(value -> (Double) value)
                                     .average()
                                     .orElseThrow();
            final double variance = reals.stream()
                                         .mapToDouble(value -> (Double) value - mean)
                                         .map(difference -> difference * difference)
                                         .average()
                                         .orElseThrow();
            Assertions.assertEquals(100_000, reals.size());
            Assertions.assertEquals(3.0, mean, 0.01);
            Assertions.assertEquals(0.25, variance, 0.01);
        }

        @Test
        public void theyAreWithinTheBoundaries() {
            // given
            final GaussianSamples samples = gaussianSamples(SEED, 1000, 1.0);

            // when
            final List<Object> reals = samplesOf("x", 7.5, samples);

            // then
            final boolean areWithin = reals.stream()
                                           .mapToDouble(value -> (Double) value)
                                           .allMatch(value -> value > -2.0 && value <= 8.0);
            Assertions.assertEquals(1000, reals.size());
            Assertions.assertTrue(areWithin);
        }
    }
}
