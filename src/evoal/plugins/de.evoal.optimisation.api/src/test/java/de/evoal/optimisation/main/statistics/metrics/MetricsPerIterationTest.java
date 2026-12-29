package de.evoal.optimisation.main.statistics.metrics;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;

import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.run.RunTimes;
import de.evoal.optimisation.api.run.RunTimesFixtures;
import de.evoal.optimisation.api.statistics.io.Writer;
import de.evoal.optimisation.api.statistics.io.WriterStrategy;
import de.evoal.optimisation.api.statistics.writer.Column;
import de.evoal.optimisation.api.statistics.writer.ColumnType;

/**
 * The metrics per iteration ({@link MetricsPerIteration}): the column of every iteration metric of the run and the
 *   value of each metric in the row of an iteration.
 */
public class MetricsPerIterationTest {
    /**
     * 2026-12-28T10:00:00Z in milliseconds since 1970-01-01T00:00:00Z.
     */
    private static final long START = 1_798_452_000_000L;

    /**
     * The header the writer created its output with.
     */
    private List<Column> header;

    private final ExecutionRecorder recorder = new ExecutionRecorder();

    /**
     * The records the writer wrote.
     */
    private final List<Object[]> records = new ArrayList<>();

    private final MetricsPerIteration writer = new MetricsPerIteration();

    private static void inject(final Object target, final String name, final Object value) throws Exception {
        final Field field = target.getClass()
                                  .getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    /**
     * @return An output that keeps the records it gets.
     */
    private Writer output() {
        return new Writer() {
            @Override
            public void addRecord(final Object[] data) {
                records.add(data);
            }

            @Override
            public void close() {
            }

            @Override
            public void flush() {
            }

            @Override
            public String getName() {
                return "metrics-per-iteration";
            }

            @Override
            public boolean isStopped() {
                return false;
            }

            @Override
            public void stop() {
            }
        };
    }

    /**
     * @return A strategy that keeps the header and creates an output that keeps the records.
     */
    private WriterStrategy strategy() {
        final Writer output = output();

        return new WriterStrategy() {
            @Override
            public Writer create(final String name, final List<Column> columns) {
                header = columns;

                return output;
            }

            @Override
            public void flush(final Writer flushed) {
            }
        };
    }

    @Nested
    @DisplayName("given a run with the times of the run as its only contributor")
    class TimesOfTheRun {
        /**
         * The nanoseconds of the monotonic source.
         */
        private long nanoseconds;

        private RunTimes times;

        /**
         * Starts a run whose recorder has the definitions of the times and whose clock starts at {@link #START}
         *   and moves 1250 milliseconds until the iteration ends.
         */
        @BeforeEach
        public void startRun() throws Exception {
            times = RunTimesFixtures.times(START, () -> nanoseconds);
            RunTimesFixtures.defineContributions(recorder, times);
            recorder.beginExecution();

            final WriterStrategy strategy = strategy();
            inject(writer, "recorder", recorder);
            inject(writer, "strategy", strategy);

            times.start();
            nanoseconds = 1_250_000_000L;
        }

        @Test
        public void theEndOfTheIterationIsAnIntegerColumn() {
            // given
            final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();
            iteration.setNumber(0);
            recorder.recordMetrics(iteration);

            // when
            writer.add(iteration);

            // then
            final List<Column> expectedHeader = List.of(new Column("iteration", ColumnType.INTEGER),
                                                        new Column(RunTimes.ITERATION_END, ColumnType.INTEGER));
            Assertions.assertEquals(expectedHeader, header);
        }

        @Test
        public void theRowHoldsTheEndOfTheIterationAsALong() {
            // given
            final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();
            iteration.setNumber(0);
            recorder.recordMetrics(iteration);

            // when
            writer.add(iteration);

            // then
            final Object[] row = records.getFirst();
            final Long end = Assertions.assertInstanceOf(Long.class, row[1]);
            final String cell = end.toString();
            Assertions.assertEquals(2, row.length);
            Assertions.assertEquals("1798452001250", cell);
        }
    }
}
