package de.evoal.pipeline.impl.components.distributions;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.random.RandomGenerator;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import de.evoal.core.api.random.RandomService;

import de.evoal.pipeline.api.distribution.Distribution;
import de.evoal.pipeline.api.distribution.UnivariateDistribution;

/**
 * The values per sample ({@link Distribution#dimension()}) of each distribution type, pinned to the table
 *   {@code values-per-sample.txt}, which the checks of evoal-lang are tested against as well.
 */
public class ValuesPerSampleTest {
    /**
     * A distribution of each type of {@code distributions.dl} by its name, built for the values per sample of the
     *   table where the type has a choice.
     */
    private static final Map<String, IntFunction<Distribution>> DISTRIBUTIONS = Map.ofEntries(
            Map.entry("bernoulli-distribution", n -> new BernoulliDistribution(0.5, random())),
            Map.entry("beta-distribution", n -> new BetaDistribution(2.0, 3.0, 0.0, 1.0, random())),
            Map.entry("binomial-distribution", n -> new BinomialDistribution(10, 0.5, random())),
            Map.entry("categorical-distribution",
                      n -> new CategoricalDistribution(List.of(1.0, 2.0), new double[] {0.5, 0.5}, random())),
            Map.entry("copula-distribution", ValuesPerSampleTest::copula),
            Map.entry("exponential-distribution", n -> new ExponentialDistribution(1.0, random())),
            Map.entry("gamma-distribution", n -> new GammaDistribution(2.0, 1.0, random())),
            Map.entry("gaussian-mixture-distribution",
                      n -> new GaussianMixtureDistribution(new double[] {0.5, 0.5}, new double[] {0.0, 1.0},
                                                           new double[] {1.0, 1.0}, random())),
            Map.entry("log-normal-distribution", n -> new LogNormalDistribution(0.0, 1.0, random())),
            Map.entry("multivariate-normal-distribution",
                      n -> new MultivariateNormalDistribution(new double[n], identity(n), random())),
            Map.entry("normal-distribution", n -> new NormalDistribution(0.0, 1.0, random())),
            Map.entry("poisson-distribution", n -> new PoissonDistribution(2.0, random())),
            Map.entry("random-points", n -> new RandomPoints(new double[n], ones(n), random())),
            Map.entry("sobol-sequence", n -> new SobolSequence(new double[n], ones(n), new RandomShift(), random())),
            Map.entry("triangular-distribution", n -> new TriangularDistribution(0.0, 0.5, 1.0, random())),
            Map.entry("truncated-normal-distribution",
                      n -> new TruncatedNormalDistribution(0.0, 1.0, -1.0, 1.0, random())),
            Map.entry("uniform-distribution", n -> new UniformDistribution(0.0, 1.0, random())),
            Map.entry("weibull-distribution", n -> new WeibullDistribution(2.0, 1.0, random())));

    /**
     * @return A copula distribution with a normal marginal per value.
     */
    private static Distribution copula(final int values) {
        final List<UnivariateDistribution> marginals = Arrays.stream(new int[values])
                                                             .mapToObj(i -> new NormalDistribution(0.0, 1.0,
                                                                                                   random()))
                                                             .map(UnivariateDistribution.class::cast)
                                                             .toList();
        final SobolSequence points = new SobolSequence(new double[values], ones(values), new RandomShift(),
                                                       random());

        return new CopulaDistribution(new IndependenceCopula(), marginals, points);
    }

    private static double [][] identity(final int size) {
        final double [][] result = new double[size][size];
        for(int i = 0; i < size; ++i) {
            result[i][i] = 1.0;
        }

        return result;
    }

    private static double [] ones(final int size) {
        final double [] result = new double[size];
        Arrays.fill(result, 1.0);

        return result;
    }

    private static RandomGenerator random() {
        return RandomStreams.of(RandomService.withSeed(42))
                            .forNewInstance("test");
    }

    /**
     * @return The values per sample by the names of the distribution types, in the order of the table.
     */
    static Map<String, Integer> table() throws IOException {
        final Map<String, Integer> result = new LinkedHashMap<>();
        try(InputStream input = ValuesPerSampleTest.class.getResourceAsStream("/de/evoal/pipeline/test/"
                                                                              + "values-per-sample.txt")) {
            final String text = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            for(final String line : text.lines().toList()) {
                if(line.isBlank() || line.startsWith("#")) {
                    continue;
                }

                final String[] parts = line.split(" ");
                result.put(parts[0].replace("'", ""), Integer.valueOf(parts[1]));
            }
        }

        return result;
    }

    static List<String> types() throws IOException {
        return List.copyOf(table().keySet());
    }

    @Nested
    @DisplayName("given the table of the values per sample")
    class GivenTheTable {
        @ParameterizedTest
        @MethodSource("de.evoal.pipeline.impl.components.distributions.ValuesPerSampleTest#types")
        public void aDistributionOfTheTypeGivesItsValuesPerSample(final String type) throws IOException {
            // given
            final int values = table().get(type);

            // when
            final Distribution distribution = DISTRIBUTIONS.get(type)
                                                           .apply(values);

            // then
            Assertions.assertEquals(values, distribution.dimension());
        }

        @Test
        public void itHasEveryDistributionOfTheTest() throws IOException {
            // when
            final List<String> types = types();

            // then
            Assertions.assertEquals(DISTRIBUTIONS.keySet().stream().sorted().toList(), types);
        }
    }
}
