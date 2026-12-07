package de.evoal.optimisation.api.evaluation;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.mockito.Mockito;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.board.CoreBlackboardEntries;

/**
 * The executor of the evaluations ({@link EvaluationExecutor}): the configured number of threads, the
 *   worker threads and the order of results and failures of {@link EvaluationExecutor#invokeAll}.
 */
public class EvaluationExecutorTest {
    /**
     * Returns the value after a random delay of up to 2 milliseconds.
     */
    private static Integer returnAfterRandomDelay(final int value) throws InterruptedException {
        final int delay = ThreadLocalRandom.current().nextInt(3);
        Thread.sleep(delay);

        return value;
    }

    private static EvaluationExecutor withConfiguredThreads(final Object configured) throws Exception {
        final Blackboard board = Mockito.mock(Blackboard.class);
        Mockito.when(board.getOrNull(CoreBlackboardEntries.EVALUATION_THREADS)).thenReturn(configured);

        final EvaluationExecutor executor = new EvaluationExecutor();
        final Field boardField = EvaluationExecutor.class.getDeclaredField("board");
        boardField.setAccessible(true);
        boardField.set(executor, board);

        return executor;
    }

    @Nested
    @DisplayName("given a number of evaluation threads on the blackboard")
    class ConfiguredThreads {
        @Test
        public void readsTheNumberOfThreads() throws Exception {
            // given
            final EvaluationExecutor executor = withConfiguredThreads("3");

            // when
            final int threads = executor.threads();

            // then
            Assertions.assertEquals(3, threads);
        }

        @Test
        public void rejectsInvalidNumbers() throws Exception {
            // given
            final EvaluationExecutor zero = withConfiguredThreads("0");
            final EvaluationExecutor many = withConfiguredThreads("many");

            // when
            final Executable readZero = zero::threads;
            final Executable readMany = many::threads;

            // then
            Assertions.assertThrows(IllegalArgumentException.class, readZero);
            Assertions.assertThrows(IllegalArgumentException.class, readMany);
        }

        @Test
        public void usesTheNumberOfProcessorsByDefault() throws Exception {
            // given
            final EvaluationExecutor executor = withConfiguredThreads(null);

            // when
            final int threads = executor.threads();

            // then
            final int processors = Runtime.getRuntime().availableProcessors();
            Assertions.assertEquals(processors, threads);
        }
    }

    @Nested
    @DisplayName("given an executor with two threads")
    class TwoThreads {
        private EvaluationExecutor executor;

        @Test
        public void runsTasksOnNamedDaemonThreads() {
            // given
            final List<Callable<Thread>> tasks = List.of(Thread::currentThread, Thread::currentThread);

            // when
            final List<Thread> threads = executor.invokeAll(tasks);

            // then
            for(final Thread thread : threads) {
                final String name = thread.getName();
                final boolean isNamed = name.startsWith("evoal-evaluation-");
                final boolean isDaemon = thread.isDaemon();

                Assertions.assertTrue(isNamed);
                Assertions.assertTrue(isDaemon);
            }
        }

        @BeforeEach
        public void setUp() {
            executor = EvaluationExecutor.withThreads(2);
        }

        @AfterEach
        public void shutDown() {
            executor.shutdown();
        }
    }

    @Nested
    @DisplayName("given an executor with four threads")
    class FourThreads {
        private EvaluationExecutor executor;

        private final AtomicInteger finished = new AtomicInteger();

        /**
         * Counts the task as finished and fails for the values 5 and 12.
         */
        private Integer countAndFailForFiveAndTwelve(final int value) {
            finished.incrementAndGet();

            final boolean fails = value == 5 || value == 12;
            if(fails) {
                throw new IllegalArgumentException("task-" + value);
            }

            return value;
        }

        @Test
        public void invokeAllReturnsTheResultsInTheOrderOfTheTasks() {
            // given
            final List<Callable<Integer>> tasks = new ArrayList<>();
            for(int i = 0; i < 50; ++i) {
                final int value = i;
                tasks.add(() -> returnAfterRandomDelay(value));
            }

            // when
            final List<Integer> results = executor.invokeAll(tasks);

            // then
            final List<Integer> expected = IntStream.range(0, 50)
                                                    .boxed()
                                                    .toList();
            Assertions.assertEquals(expected, results);
        }

        @Test
        public void invokeAllThrowsTheFailureWithTheLowestIndexAfterAllTasks() {
            // given
            final List<Callable<Integer>> tasks = new ArrayList<>();
            for(int i = 0; i < 20; ++i) {
                final int value = i;
                tasks.add(() -> countAndFailForFiveAndTwelve(value));
            }

            // when
            final IllegalArgumentException failure = Assertions.assertThrows(IllegalArgumentException.class,
                                                                             () -> executor.invokeAll(tasks));

            // then
            final String message = failure.getMessage();
            final Throwable suppressed = failure.getSuppressed()[0];
            final String suppressedMessage = suppressed.getMessage();
            final int finishedTasks = finished.get();

            Assertions.assertEquals("task-5", message);
            Assertions.assertEquals("task-12", suppressedMessage);
            Assertions.assertEquals(20, finishedTasks);
        }

        @BeforeEach
        public void setUp() {
            executor = EvaluationExecutor.withThreads(4);
        }

        @AfterEach
        public void shutDown() {
            executor.shutdown();
        }
    }

    @Nested
    @DisplayName("given an executor with one thread")
    class OneThread {
        private EvaluationExecutor executor;

        @Test
        public void invokeAllRunsOnTheCallingThreadWithOneThread() {
            // given
            final List<Callable<Thread>> tasks = List.of(Thread::currentThread, Thread::currentThread);

            // when
            final List<Thread> threads = executor.invokeAll(tasks);

            // then
            final Thread caller = Thread.currentThread();
            final List<Thread> expected = List.of(caller, caller);
            final boolean hasThreads = executor.hasThreads();

            Assertions.assertEquals(expected, threads);
            Assertions.assertFalse(hasThreads);
        }

        @BeforeEach
        public void setUp() {
            executor = EvaluationExecutor.withThreads(1);
        }
    }
}
