package de.evoal.optimisation.api.run;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;
import de.evoal.models.v202704.optimisation.memory.MetricDefinition;
import de.evoal.models.v202704.optimisation.memory.MetricKind;
import de.evoal.models.v202704.optimisation.memory.MetricScope;
import de.evoal.models.v202704.optimisation.memory.MetricValueType;

import de.evoal.optimisation.api.execution.ExecutionRecorder;

/**
 * The times of a run ({@link RunTimes}): the definitions of {@code run.start}, {@code iteration.end} and
 *   {@code run.end}, and the times it gives and puts into an iteration.
 */
public class RunTimesTest {
    /**
     * 2026-12-28T10:00:00Z in milliseconds since 1970-01-01T00:00:00Z.
     */
    private static final long START = 1_798_452_000_000L;

    /**
     * The nanoseconds of the monotonic source, set by a test.
     */
    private final AtomicLong nanoseconds = new AtomicLong(5L);

    private final RunTimes times = times();

    /**
     * @return Times whose clock starts at {@link #START} and reads the nanoseconds of {@link #nanoseconds}.
     */
    private RunTimes times() {
        final Instant start = Instant.ofEpochMilli(START);
        final Clock wall = Clock.fixed(start, ZoneOffset.UTC);
        final RunClock clock = new RunClock(wall, nanoseconds::get);

        return new RunTimes(clock);
    }

    @Nested
    @DisplayName("given a recorder in its definition phase")
    class Definitions {
        /**
         * @return The definitions the recorder received, in their order.
         */
        private static List<MetricDefinition> definitionsOf(final ExecutionRecorder recorder) {
            final ArgumentCaptor<MetricDefinition> captor = ArgumentCaptor.forClass(MetricDefinition.class);
            Mockito.verify(recorder, Mockito.times(3)).define(captor.capture());

            return captor.getAllValues();
        }

        @Test
        public void everyDescriptionNamesTheUnit() {
            // given
            final ExecutionRecorder recorder = Mockito.mock(ExecutionRecorder.class);

            // when
            times.contributeDefinitions(recorder);
            final List<String> descriptions = definitionsOf(recorder).stream()
                                                                     .map(MetricDefinition::getDescription)
                                                                     .toList();

            // then
            for(final String description : descriptions) {
                final boolean namesTheUnit = description.contains("milliseconds since 1970-01-01T00:00:00Z")
                                             && description.contains("UTC");

                Assertions.assertTrue(namesTheUnit, description);
            }
        }

        @Test
        public void theKindsAreMeasureCounterMeasure() {
            // given
            final ExecutionRecorder recorder = Mockito.mock(ExecutionRecorder.class);

            // when
            times.contributeDefinitions(recorder);
            final List<MetricKind> kinds = definitionsOf(recorder).stream()
                                                                  .map(MetricDefinition::getKind)
                                                                  .toList();

            // then
            final List<MetricKind> expected = List.of(MetricKind.MEASURE, MetricKind.COUNTER, MetricKind.MEASURE);
            Assertions.assertEquals(expected, kinds);
        }

        @Test
        public void theScopesAreExecutionIterationExecution() {
            // given
            final ExecutionRecorder recorder = Mockito.mock(ExecutionRecorder.class);

            // when
            times.contributeDefinitions(recorder);
            final List<MetricScope> scopes = definitionsOf(recorder).stream()
                                                                    .map(MetricDefinition::getScope)
                                                                    .toList();

            // then
            final List<MetricScope> expected = List.of(MetricScope.EXECUTION, MetricScope.ITERATION,
                                                       MetricScope.EXECUTION);
            Assertions.assertEquals(expected, scopes);
        }

        @Test
        public void theThreeTimesAreDefinedInOrder() {
            // given
            final ExecutionRecorder recorder = Mockito.mock(ExecutionRecorder.class);

            // when
            times.contributeDefinitions(recorder);
            final List<String> names = definitionsOf(recorder).stream()
                                                              .map(MetricDefinition::getName)
                                                              .toList();

            // then
            final List<String> expected = List.of("run.start", "iteration.end", "run.end");
            Assertions.assertEquals(expected, names);
        }

        @Test
        public void theValuesAreIntegers() {
            // given
            final ExecutionRecorder recorder = Mockito.mock(ExecutionRecorder.class);

            // when
            times.contributeDefinitions(recorder);
            final boolean allIntegers = definitionsOf(recorder).stream()
                                                               .map(MetricDefinition::getValueType)
                                                               .allMatch(MetricValueType.INTEGER::equals);

            // then
            Assertions.assertTrue(allIntegers);
        }
    }

    @Nested
    @DisplayName("given a started run")
    class StartedRun {
        @Test
        public void anIterationGetsItsEndAsALong() {
            // given
            nanoseconds.set(1_250_000_005L);
            final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();

            // when
            times.contributeTo(iteration);

            // then
            final Number end = iteration.getMetrics()
                                        .get(RunTimes.ITERATION_END);
            final Long value = Assertions.assertInstanceOf(Long.class, end);
            final Long expected = START + 1250;
            Assertions.assertEquals(expected, value);
        }

        @Test
        public void nowIsTheStartPlusTheElapsedTime() {
            // given
            nanoseconds.set(2_500_000_005L);

            // when
            final long now = times.now();

            // then
            Assertions.assertEquals(START + 2500, now);
        }

        @BeforeEach
        public void startRun() {
            times.start();
        }
    }

    @Nested
    @DisplayName("given a run that has not started")
    class NotStarted {
        @Test
        public void anIterationCannotGetItsEnd() {
            // given
            final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();

            // when
            final Executable contribution = () -> times.contributeTo(iteration);

            // then
            Assertions.assertThrows(IllegalStateException.class, contribution);
        }

        @Test
        public void theStartIsTheWallTime() {
            // given
            nanoseconds.set(7_000_000_000L);

            // when
            final long start = times.start();

            // then
            Assertions.assertEquals(START, start);
        }
    }
}
