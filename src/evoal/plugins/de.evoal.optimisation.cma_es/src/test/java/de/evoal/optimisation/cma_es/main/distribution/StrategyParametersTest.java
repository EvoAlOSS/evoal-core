package de.evoal.optimisation.cma_es.main.distribution;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Tests {@link StrategyParameters}, the defaults of table 1 of the tutorial and the configured
 *   strategy parameters, and the expected length of a standard normal vector.
 */
public class StrategyParametersTest {
    private static final double TOLERANCE = 1.0e-8;

    @Nested
    @DisplayName("given 20 search variables and lambda = 12")
    class TwentyVariables {
        /**
         * The values of the example of {@code cma.options_parameters.CMAParameters} in pycma
         *   4.6.0, whose formulas for these parameters are those of the tutorial.
         */
        private final StrategyParameters parameters = StrategyParameters.defaults(20, 12, 6);

        @Test
        public void weightsAndSelectionMassAreThoseOfTheTutorial() {
            // when
            final double[] weights = parameters.weights();
            final double massOfSelection = parameters.effectiveSelectionMass();

            // then
            final double[] expected = {0.4024029428, 0.2533890840, 0.1662215645, 0.1043752252, 0.05640347757,
                                       0.01720770576};
            Assertions.assertArrayEquals(expected, weights, TOLERANCE);
            Assertions.assertEquals(3.7, massOfSelection, 0.05);
        }

        @Test
        public void strategyParametersAreThoseOfTheTutorial() {
            // when
            final double massOfSelection = parameters.effectiveSelectionMass();

            // then
            final double expectedCSigma = (massOfSelection + 2.0) / (20.0 + massOfSelection + 5.0);
            Assertions.assertEquals(0.171767, parameters.cC(), 1.0e-6);
            Assertions.assertEquals(0.00437235, parameters.c1(), 1.0e-8);
            Assertions.assertEquals(0.00921656, parameters.cMu(), 1.0e-8);
            Assertions.assertEquals(expectedCSigma, parameters.cSigma(), 1.0e-15);
            Assertions.assertEquals(1.0 + parameters.cSigma(), parameters.dSigma(), 1.0e-15);
            Assertions.assertEquals(1.0, parameters.cM());
        }

        @Test
        public void separableParametersScaleTheCovarianceLearningRates() {
            // when
            final StrategyParameters separable
                    = StrategyParameters.separableDefaults(20, 12, 6, ConfiguredStrategyParameters.DEFAULTS);

            // then
            Assertions.assertEquals(parameters.c1() * 22.0 / 3.0, separable.c1(), 1.0e-15);
            Assertions.assertEquals(parameters.cMu() * 22.0 / 3.0, separable.cMu(), 1.0e-15);
            Assertions.assertEquals(parameters.cC(), separable.cC());
        }
    }

    @Nested
    @DisplayName("given configured strategy parameters")
    class ConfiguredRates {
        private static final ConfiguredStrategyParameters C1
                = new ConfiguredStrategyParameters(null, null, null, 0.5, null, null);

        private static final int DIMENSION = 2;

        @Test
        public void aConfiguredCMuAboveOneMinusTheDefaultC1IsRejected() {
            // given
            final ConfiguredStrategyParameters rates
                    = new ConfiguredStrategyParameters(null, null, null, null, 0.99, null);

            // when
            final IllegalArgumentException exception = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> StrategyParameters.defaults(DIMENSION, 6, 3, rates));

            // then
            Assertions.assertTrue(exception.getMessage().contains("configured c_mu = 0.99"), exception.getMessage());
            Assertions.assertTrue(exception.getMessage().contains("default c_1"), exception.getMessage());
        }

        @ParameterizedTest(name = "lambda = {0}")
        @ValueSource(ints = {6, 12, 24, 48, 96})
        public void cMuIsDerivedFromTheConfiguredC1(final int lambda) {
            // when
            final StrategyParameters parameters = StrategyParameters.defaults(DIMENSION, lambda, lambda / 2, C1);

            // then
            final double expectedCMu = Math.min(0.5, rankMuTerm(parameters, 1.0));
            Assertions.assertEquals(0.5, parameters.c1());
            Assertions.assertEquals(expectedCMu, parameters.cMu(), 1.0e-15);
            Assertions.assertTrue(parameters.c1() + parameters.cMu() <= 1.0);
        }

        @Test
        public void configuredParametersAreUsedUnchanged() {
            // given
            final ConfiguredStrategyParameters rates = new ConfiguredStrategyParameters(0.3, 2.0, 0.4, 0.1, 0.2, 0.9);

            // when
            final StrategyParameters parameters = StrategyParameters.defaults(DIMENSION, 6, 3, rates);

            // then
            Assertions.assertEquals(0.3, parameters.cSigma());
            Assertions.assertEquals(2.0, parameters.dSigma());
            Assertions.assertEquals(0.4, parameters.cC());
            Assertions.assertEquals(0.1, parameters.c1());
            Assertions.assertEquals(0.2, parameters.cMu());
            Assertions.assertEquals(0.9, parameters.cM());
        }

        @Test
        public void dSigmaIsDerivedFromTheConfiguredCSigma() {
            // given
            final StrategyParameters defaults = StrategyParameters.defaults(DIMENSION, 6, 3);
            final ConfiguredStrategyParameters rates
                    = new ConfiguredStrategyParameters(0.7, null, null, null, null, null);

            // when
            final StrategyParameters parameters = StrategyParameters.defaults(DIMENSION, 6, 3, rates);

            // then
            final double expectedDSigma = defaults.dSigma() - defaults.cSigma() + 0.7;
            Assertions.assertEquals(0.7, parameters.cSigma());
            Assertions.assertEquals(expectedDSigma, parameters.dSigma(), 1.0e-14);
        }

        private static double rankMuTerm(final StrategyParameters parameters, final double factor) {
            final double mass = parameters.effectiveSelectionMass();
            final double numerator = 0.25 + mass + 1.0 / mass - 2.0;
            final double denominator = (DIMENSION + 2.0) * (DIMENSION + 2.0) + mass;

            return factor * 2.0 * numerator / denominator;
        }

        @Test
        public void theDiagonalModelScalesOnlyTheDefaults() {
            // given
            final double factor = (DIMENSION + 2.0) / 3.0;
            final ConfiguredStrategyParameters configuredC1
                    = new ConfiguredStrategyParameters(null, null, null, 0.1, null, null);
            final ConfiguredStrategyParameters configuredC1AndCMu
                    = new ConfiguredStrategyParameters(null, null, null, 0.1, 0.2, null);

            // when
            final StrategyParameters withC1 = StrategyParameters.separableDefaults(DIMENSION, 12, 6, configuredC1);
            final StrategyParameters withBoth = StrategyParameters.separableDefaults(DIMENSION, 12, 6,
                                                                                     configuredC1AndCMu);

            // then
            final double expectedCMu = Math.min(0.9, rankMuTerm(withC1, factor));
            Assertions.assertEquals(0.1, withC1.c1());
            Assertions.assertEquals(expectedCMu, withC1.cMu(), 1.0e-15);
            Assertions.assertEquals(0.1, withBoth.c1());
            Assertions.assertEquals(0.2, withBoth.cMu());
        }

        @Test
        public void theRankMuTermIsCappedAtOneMinusTheConfiguredC1() {
            // when
            final StrategyParameters parameters = StrategyParameters.defaults(DIMENSION, 48, 24, C1);

            // then the raw rank-mu term exceeds 1 - c_1, so c_mu is capped
            Assertions.assertTrue(rankMuTerm(parameters, 1.0) > 0.5);
            Assertions.assertEquals(0.5, parameters.cMu());
        }
    }

    @Nested
    @DisplayName("given the default population size")
    class DefaultPopulationSize {
        @ParameterizedTest(name = "n = {0}")
        @CsvSource({"2, 6", "10, 10", "1000, 24"})
        public void populationSizeIsFourPlusThreeLogarithmOfN(final int dimension, final int expected) {
            // when
            final int populationSize = StrategyParameters.defaultPopulationSize(dimension);

            // then
            Assertions.assertEquals(expected, populationSize);
        }

        @Test
        public void tooManyParentsAreRejected() {
            // when
            final Executable defaults = () -> StrategyParameters.defaults(10, 10, 6);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, defaults);
        }
    }

    @Nested
    @DisplayName("given the expected length of a standard normal vector")
    class ExpectedLength {
        @Test
        public void expectedLengthIsExact() {
            // when
            final double ofTwo = Distribution.expectedLength(2);
            final double ofThree = Distribution.expectedLength(3);
            final double ofHundred = Distribution.expectedLength(100);

            // then, with the values of cma.utilities.math.Mh.chiN in pycma 4.6.0
            final double expectedOfTwo = Math.sqrt(Math.PI / 2.0);
            Assertions.assertEquals(expectedOfTwo, ofTwo, 1.0e-15);
            Assertions.assertEquals(1.595769121605731, ofThree, 1.0e-15);
            Assertions.assertEquals(9.97503163955105, ofHundred, 1.0e-13);
        }
    }
}
