package de.evoal.optimisation.cma_es.main;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.optimisation.cma_es.main.distribution.LearningRates;
import de.evoal.optimisation.cma_es.main.distribution.StrategyParameters;

/**
 * Tests {@link CmaEsAlgorithm#parametersFor(int, int, Integer, boolean, LearningRates)}, the
 *   parameters that CMA-ES derives for the population size of every run of a restart
 *   strategy.
 */
public class CmaEsAlgorithmTest {
    private static final int DIMENSION = 2;

    /**
     * The population sizes of the first run and of five restarts of IPOP at n = 2 with the
     *   default population size 6 and the factor 2. The schedule itself is tested by
     *   {@code RestartScheduleTest} and {@code MaximumRestartsTest}.
     */
    private static final List<Integer> IPOP_SIZES = List.of(6, 12, 24, 48, 96, 192);

    @Nested
    @DisplayName("given n = 2, the population sizes of IPOP and a configured c_1 = 0.5")
    class ConfiguredC1 {
        private final LearningRates rates = new LearningRates(null, null, null, 0.5, null, null);

        @Test
        public void everyRestartHasValidParametersWithTheDiagonalModel() {
            for(final int lambda : IPOP_SIZES) {
                // when
                final StrategyParameters parameters = Assertions.assertDoesNotThrow(
                        () -> CmaEsAlgorithm.parametersFor(DIMENSION, lambda, null, true, rates),
                        "lambda = " + lambda);

                // then
                Assertions.assertEquals(0.5, parameters.c1(), "lambda = " + lambda);
                Assertions.assertTrue(parameters.c1() + parameters.cMu() <= 1.0, "lambda = " + lambda);
            }
        }

        @Test
        public void everyRestartHasValidParametersWithTheFullModel() {
            for(final int lambda : IPOP_SIZES) {
                // when
                final StrategyParameters parameters = Assertions.assertDoesNotThrow(
                        () -> CmaEsAlgorithm.parametersFor(DIMENSION, lambda, null, false, rates),
                        "lambda = " + lambda);

                // then
                Assertions.assertEquals(0.5, parameters.c1(), "lambda = " + lambda);
                Assertions.assertTrue(parameters.c1() + parameters.cMu() <= 1.0, "lambda = " + lambda);
            }
        }

        @Test
        public void theFirstPopulationSizeIsTheDefault() {
            // then
            Assertions.assertEquals(StrategyParameters.defaultPopulationSize(DIMENSION), IPOP_SIZES.getFirst());
        }
    }
}
