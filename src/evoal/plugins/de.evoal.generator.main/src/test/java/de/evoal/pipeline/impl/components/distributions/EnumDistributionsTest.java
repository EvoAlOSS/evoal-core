package de.evoal.pipeline.impl.components.distributions;

import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.eclipse.emf.ecore.EStructuralFeature;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.random.RandomService;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.EnumSpace;
import de.evoal.pipeline.api.distribution.Distribution;

/**
 * The literals of an enum as the values of {@link CategoricalDistribution}.
 */
public class EnumDistributionsTest {
    private final EnumSpace data = new EnumSpace();

    private CategoricalDistribution colours() {
        return distribution(data.literalsOf("c"), 0.5, 0.3, 0.2);
    }

    private CopulaDistribution copula() {
        final double[] lower = {0.0, 0.0};
        final double[] upper = {1.0, 1.0};
        final SobolSequence points = new SobolSequence(lower, upper, new RandomShift(), random());
        final NormalDistribution normal = new NormalDistribution(0.0, 1.0, random());

        return new CopulaDistribution(new IndependenceCopula(), List.of(normal, colours()), points);
    }

    private static CategoricalDistribution distribution(final List<?> values, final double... probabilities) {
        return new CategoricalDistribution(values, probabilities, random());
    }

    private static RandomGenerator random() {
        final RandomService service = RandomService.withSeed(42);

        return RandomStreams.of(service).forNewInstance("test");
    }

    private DistributionBasedData step(final Distribution distribution, final String... writes) {
        final List<EStructuralFeature> written = List.of(writes)
                                                     .stream()
                                                     .map(data::feature)
                                                     .toList();
        final Space reads = data.space.subSpace(List.of());
        final DistributionBasedData step = new DistributionBasedData(new EAnnotationHelper());
        step.setFeatures(data.space, reads, data.space.subSpace(written));
        step.configure(List.of(distribution), List.of("categorical-distribution"));

        return step;
    }

    @Nested
    @DisplayName("given the literals of an enum")
    class Literals {
        /**
         * @return How often the step writes each value to 'c' in 1000 rows.
         */
        private Map<Object, Long> countsOf(final DistributionBasedData step) {
            final EStructuralFeature c = data.feature("c");

            return IntStream.range(0, 1000)
                            .mapToObj(i -> step.apply(data.space.newEObject()))
                            .collect(Collectors.groupingBy(row -> row.eGet(c), Collectors.counting()));
        }

        private void assertLiterals(final Map<Object, Long> counts) {
            Assertions.assertEquals(3, counts.size());
            Assertions.assertEquals(500, counts.get(data.literal("c", "red")), 70);
            Assertions.assertEquals(300, counts.get(data.literal("c", "green")), 70);
            Assertions.assertEquals(200, counts.get(data.literal("c", "blue")), 70);
        }

        @Test
        public void theyAreWrittenToDataOfTheirEnum() {
            // given
            final DistributionBasedData step = step(colours(), "c");

            // when
            final Map<Object, Long> counts = countsOf(step);

            // then
            assertLiterals(counts);
        }

        @Test
        public void aCopulaWritesThemToDataOfTheirEnum() {
            // given
            final DistributionBasedData step = step(copula(), "x", "c");

            // when
            final Map<Object, Long> counts = countsOf(step);

            // then
            assertLiterals(counts);
        }

        @Test
        public void theirOrderInTheListDoesNotChangeTheLiterals() {
            // given
            final CategoricalDistribution blue = distribution(data.literalsOf("c").reversed(), 1.0, 0.0, 0.0);
            final DistributionBasedData step = step(blue, "c");

            // when
            final TypedEObject row = step.apply(data.space.newEObject());

            // then
            final EStructuralFeature c = data.feature("c");
            Assertions.assertEquals(data.literal("c", "blue"), row.eGet(c));
        }

        @Test
        public void dataOfAnotherEnumIsRejected() {
            // when
            final Exception e = Assertions.assertThrows(IllegalArgumentException.class, () -> step(colours(), "s"));

            // then
            Assertions.assertEquals("'distribution-based-data' writes the literals of 'categorical-distribution' to "
                                    + "'s', which is not data of the enum 'colour'.", e.getMessage());
        }

        @Test
        public void dataWithoutAnEnumIsRejected() {
            // then
            Assertions.assertThrows(IllegalArgumentException.class, () -> step(colours(), "n"));
            Assertions.assertThrows(IllegalArgumentException.class, () -> step(colours(), "x"));
            Assertions.assertThrows(IllegalArgumentException.class, () -> step(copula(), "x", "n"));
        }

        @Test
        public void noiseIsRejected() {
            // given
            final NoiseData noise = new NoiseData();

            // then
            Assertions.assertThrows(InitializationException.class, () -> noise.configure(List.of(colours())));
            Assertions.assertThrows(InitializationException.class, () -> noise.configure(List.of(copula())));
        }
    }

    @Nested
    @DisplayName("given numbers")
    class Numbers {
        @Test
        public void dataOfAnEnumIsRejected() {
            // given
            final CategoricalDistribution numbers = distribution(List.of(0, 1), 0.5, 0.5);

            // when
            final Exception e = Assertions.assertThrows(IllegalArgumentException.class, () -> step(numbers, "c"));

            // then
            Assertions.assertTrue(e.getMessage().contains("'c', which is not integer data"), e.getMessage());
        }

        @Test
        public void aRealNumberThatIsWholeIsAccepted() {
            // when
            final CategoricalDistribution distribution = distribution(List.of(2.0), 1.0);

            // then
            Assertions.assertEquals(2.0, distribution.quantile(0.5));
        }

        @Test
        public void noiseIsAccepted() {
            // given
            final NoiseData noise = new NoiseData();
            final Distribution numbers = distribution(List.of(0, 1), 0.5, 0.5);

            // then
            Assertions.assertDoesNotThrow(() -> noise.configure(List.of(numbers)));
        }
    }

    @Nested
    @DisplayName("given other values")
    class OtherValues {
        private void assertRejected(final Object... values) {
            final Exception e = Assertions.assertThrows(IllegalArgumentException.class,
                                                        () -> distribution(List.of(values), 0.5, 0.5));

            Assertions.assertEquals("The values of the categorical distribution have to be whole numbers or literals "
                                    + "of one enum.", e.getMessage());
        }

        @Test
        public void literalsOfTwoEnumsAreRejected() {
            assertRejected(data.literalsOf("c").getFirst(), data.literalsOf("s").getFirst());
        }

        @Test
        public void literalsAndNumbersAreRejected() {
            assertRejected(data.literalsOf("c").getFirst(), 1);
        }

        @Test
        public void fractionsAndTextsAreRejected() {
            assertRejected(1, 1.5);
            assertRejected("red", "green");
        }
    }
}
