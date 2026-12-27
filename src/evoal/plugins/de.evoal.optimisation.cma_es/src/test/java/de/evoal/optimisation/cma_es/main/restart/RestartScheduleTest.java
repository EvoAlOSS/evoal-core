package de.evoal.optimisation.cma_es.main.restart;

import java.util.Optional;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Tests the schedules of the restart strategies: the population sizes, step sizes and
 *   iteration limits of the CMA-ES runs of IPOP and BIPOP.
 */
public class RestartScheduleTest {
    @Nested
    @DisplayName("given IPOP with factor 2 and at most 2 restarts")
    class Ipop {
        private final RestartSchedule schedule = new IpopRestart(2.0, 2).schedule(10);

        @Test
        public void populationDoublesUntilTheLimit() {
            // when
            final RunSetting first = schedule.first();
            final Optional<RunSetting> second = schedule.next(1000, new SplittableRandom(1));
            final Optional<RunSetting> third = schedule.next(1000, new SplittableRandom(1));
            final Optional<RunSetting> fourth = schedule.next(1000, new SplittableRandom(1));

            // then
            Assertions.assertEquals(10, first.populationSize());
            Assertions.assertEquals(20, second.orElseThrow().populationSize());
            Assertions.assertEquals(40, third.orElseThrow().populationSize());
            Assertions.assertEquals(1.0, third.orElseThrow().stepSizeFactor());
            Assertions.assertTrue(fourth.isEmpty());
        }
    }

    @Nested
    @DisplayName("given BIPOP with factor 2, the default population size 10 and fixed random numbers")
    class Bipop {
        private final RestartSchedule schedule = new BipopRestart(2.0, 9).schedule(10);

        @Test
        public void theFirstRestartIsLarge() {
            // when: the first run sampled 100 candidates for the small regime
            final RunSetting large = schedule.next(100, new FixedRandom()).orElseThrow();

            // then
            Assertions.assertEquals(Regime.LARGE, large.regime());
            Assertions.assertEquals(20, large.populationSize());
            Assertions.assertEquals(1.0, large.stepSizeFactor());
            Assertions.assertEquals(Long.MAX_VALUE, large.maximumIterations());
        }

        @Test
        public void aSmallRestartHasTheSizeStepSizeAndIterationLimitOfTheSchedule() {
            // given: v = 0.5, then u = 0.5, after one large restart (k = 1) of 400 candidates
            final RandomGenerator random = new FixedRandom(0.5, 0.5);
            schedule.next(100, random);

            // when
            final RunSetting small = schedule.next(400, random).orElseThrow();

            // then: floor(10 * 2^0.25) = 11, 0.01^0.5 = 0.1 and ceil(0.5 * 400 / 11) = 19
            Assertions.assertEquals(Regime.SMALL, small.regime());
            Assertions.assertEquals(11, small.populationSize());
            Assertions.assertEquals(0.1, small.stepSizeFactor(), 1.0e-15);
            Assertions.assertEquals(19L, small.maximumIterations());
        }

        @Test
        public void aSmallRestartWithUZeroHasTheDefaultPopulationSize() {
            // given: v = 1, then u = 0
            final RandomGenerator random = new FixedRandom(1.0, 0.0);
            schedule.next(100, random);

            // when
            final RunSetting small = schedule.next(400, random).orElseThrow();

            // then: (f^k)^0 = 1, so the size is lambda_def, at least 2, and ceil(0.5 * 400 / 10) = 20
            Assertions.assertEquals(10, small.populationSize());
            Assertions.assertEquals(0.01, small.stepSizeFactor(), 1.0e-15);
            Assertions.assertEquals(20L, small.maximumIterations());
        }

        @Test
        public void smallRestartsFollowUntilTheSmallRegimeSampledAsManyCandidatesAsTheLargeOne() {
            // given: the first run (small regime) sampled 100 candidates, the large restart 400
            final RandomGenerator random = new FixedRandom(0.0, 1.0, 0.0, 1.0, 0.0, 1.0);
            schedule.next(100, random);

            // when: the small regime reaches 400 candidates after three small restarts of 100
            final RunSetting first = schedule.next(400, random).orElseThrow();
            final RunSetting second = schedule.next(100, random).orElseThrow();
            final RunSetting third = schedule.next(100, random).orElseThrow();
            final RunSetting nextLarge = schedule.next(100, random).orElseThrow();

            // then: with u = 1 a small restart has the size floor(10 * 2^1) of the latest large one
            Assertions.assertEquals(Regime.SMALL, first.regime());
            Assertions.assertEquals(20, first.populationSize());
            Assertions.assertEquals(Regime.SMALL, second.regime());
            Assertions.assertEquals(Regime.SMALL, third.regime());
            Assertions.assertEquals(Regime.LARGE, nextLarge.regime());
            Assertions.assertEquals(40, nextLarge.populationSize());
        }
    }

    @Nested
    @DisplayName("given a run setting with an iteration limit of 100")
    class LimitedSetting {
        private final RunSetting setting = new RunSetting(10, 0.5, 100L, Regime.SMALL);

        @Test
        public void aSmallerFurtherLimitWins() {
            // when
            final RunSetting limited = setting.limitedTo(40L);

            // then
            Assertions.assertEquals(40L, limited.maximumIterations());
            Assertions.assertEquals(10, limited.populationSize());
            Assertions.assertEquals(0.5, limited.stepSizeFactor());
            Assertions.assertEquals(Regime.SMALL, limited.regime());
        }

        @Test
        public void aLargerFurtherLimitKeepsTheOwnOne() {
            // when
            final RunSetting limited = setting.limitedTo(1000L);

            // then
            Assertions.assertEquals(100L, limited.maximumIterations());
        }

        @Test
        public void noFurtherLimitKeepsTheOwnOne() {
            // when
            final RunSetting limited = setting.limitedTo(Long.MAX_VALUE);

            // then
            Assertions.assertEquals(100L, limited.maximumIterations());
        }
    }

    /**
     * Random numbers that return the given values of {@link #nextDouble()} in their order.
     */
    private static final class FixedRandom implements RandomGenerator {
        /**
         * The values of {@link #nextDouble()}.
         */
        private final double[] values;

        /**
         * The index of the next value.
         */
        private int next;

        private FixedRandom(final double... values) {
            this.values = values;
        }

        @Override
        public double nextDouble() {
            final double value = values[next];
            ++next;

            return value;
        }

        /**
         * @throws UnsupportedOperationException always: the schedules draw only doubles.
         */
        @Override
        public long nextLong() {
            throw new UnsupportedOperationException("The schedules draw only doubles.");
        }
    }
}
