package de.evoal.optimisation.api.evaluation;

import java.lang.reflect.Field;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.board.CoreBlackboardEntries;
import de.evoal.core.api.cdi.ScopeControl;

/**
 * The executor of the evaluations ({@link EvaluationExecutor}): the configured number of threads, the
 *   calling thread and the pool threads that run a batch, the scopes of the tasks and the order of results
 *   and failures of {@link EvaluationExecutor#invokeAll}.
 */
public class EvaluationExecutorTest {
    /**
     * Stands for the run of the calling code, which the captured scopes take to the pool threads.
     */
    private static final ScopedValue<String> RUN = ScopedValue.newInstance();

    /**
     * Waits at the barrier and returns the thread that ran the task. The timeout makes a batch whose tasks
     *   cannot meet fail instead of hanging.
     */
    private static Thread awaitAndReturnThread(final CyclicBarrier barrier) throws Exception {
        barrier.await(10, TimeUnit.SECONDS);

        return Thread.currentThread();
    }

    /**
     * @return The value after counting the task in {@code running} and recording the largest number of
     *   tasks that ran at the same time in {@code mostRunning}.
     */
    private static Integer countWhileRunning(final int value,
                                             final AtomicInteger running,
                                             final AtomicInteger mostRunning) throws InterruptedException {
        final int nowRunning = running.incrementAndGet();
        mostRunning.accumulateAndGet(nowRunning, Math::max);
        Thread.sleep(1);
        running.decrementAndGet();

        return value;
    }

    /**
     * @return An executor with the number of threads whose captured scopes bind {@link #RUN} to the
     *   given run, as the scopes of a run do.
     */
    @SuppressWarnings("unchecked")
    private static EvaluationExecutor inRun(final int threads, final String run) throws Exception {
        final ScopeControl.Bindings bindings = Mockito.mock(ScopeControl.Bindings.class);
        Mockito.when(bindings.call(ArgumentMatchers.any()))
               .thenAnswer(invocation -> {
                   final ScopedValue.CallableOp<Object, RuntimeException> operation = invocation.getArgument(0);

                   return ScopedValue.where(RUN, run)
                                     .call(operation);
               });
        final ScopeControl scopes = Mockito.mock(ScopeControl.class);
        Mockito.when(scopes.capture()).thenReturn(bindings);

        final EvaluationExecutor executor = EvaluationExecutor.withThreads(threads);
        final Field scopesField = EvaluationExecutor.class.getDeclaredField("scopes");
        scopesField.setAccessible(true);
        scopesField.set(executor, scopes);

        return executor;
    }

    /**
     * @return The names of the threads.
     */
    private static Set<String> namesOf(final List<Thread> threads) {
        return threads.stream()
                      .map(Thread::getName)
                      .collect(Collectors.toSet());
    }

    /**
     * @return A pool with one thread that rejects every further task while that thread works, and records
     *   what escapes its tasks in {@code uncaught}.
     */
    private static ExecutorService poolOfOneThread(final List<Throwable> uncaught) {
        final ThreadFactory factory = runnable -> Thread.ofPlatform()
                                                        .name("one-helper")
                                                        .daemon(true)
                                                        .uncaughtExceptionHandler((thread, e) -> uncaught.add(e))
                                                        .unstarted(runnable);

        return new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS, new SynchronousQueue<>(), factory);
    }

    /**
     * Throws the throwable without declaring it, as code that hides a checked throwable from the compiler
     *   does.
     */
    @SuppressWarnings("unchecked")
    private static <X extends Throwable> Integer sneakyThrow(final Throwable throwable) throws X {
        throw (X) throwable;
    }

    /**
     * Returns the value after a random delay of up to 2 milliseconds.
     */
    private static Integer returnAfterRandomDelay(final int value) throws InterruptedException {
        final int delay = ThreadLocalRandom.current().nextInt(3);
        Thread.sleep(delay);

        return value;
    }

    /**
     * @return The tasks that meet at one barrier of their number and return the thread that ran them.
     */
    private static List<Callable<Thread>> tasksAtOneBarrier(final int numberOfTasks) {
        final CyclicBarrier barrier = new CyclicBarrier(numberOfTasks);
        final List<Callable<Thread>> tasks = new ArrayList<>();
        for(int i = 0; i < numberOfTasks; ++i) {
            tasks.add(() -> awaitAndReturnThread(barrier));
        }

        return tasks;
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

    /**
     * @return An executor with the number of threads whose pool threads come from the given pool.
     */
    private static EvaluationExecutor withPool(final int threads, final ExecutorService pool) throws Exception {
        final EvaluationExecutor executor = EvaluationExecutor.withThreads(threads);
        final Field poolField = EvaluationExecutor.class.getDeclaredField("executor");
        poolField.setAccessible(true);
        poolField.set(executor, pool);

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
        public void invokeAllThrowsAThrowableThatIsNeitherExceptionNorErrorAfterAllTasks() {
            // given
            final CyclicBarrier barrier = new CyclicBarrier(2);
            final List<Callable<Integer>> tasks = new ArrayList<>();
            for(int i = 0; i < 2; ++i) {
                final Throwable throwable = new Throwable("task-" + i);
                tasks.add(() -> {
                    awaitAndReturnThread(barrier);

                    return sneakyThrow(throwable);
                });
            }

            // when
            final IllegalStateException failure = Assertions.assertTimeoutPreemptively(
                    Duration.ofSeconds(20),
                    () -> Assertions.assertThrows(IllegalStateException.class, () -> executor.invokeAll(tasks)));

            // then
            final Throwable cause = failure.getCause();
            final String message = cause.getMessage();
            final String suppressedMessage = cause.getSuppressed()[0].getMessage();

            Assertions.assertEquals("task-0", message);
            Assertions.assertEquals("task-1", suppressedMessage);
        }

        @Test
        public void runsTasksOnTheCallingThreadOrOnNamedDaemonThreads() {
            // given
            final List<Callable<Thread>> tasks = List.of(Thread::currentThread, Thread::currentThread);

            // when
            final List<Thread> threads = executor.invokeAll(tasks);

            // then
            final Thread caller = Thread.currentThread();
            for(final Thread thread : threads) {
                final String name = thread.getName();
                final boolean isCaller = thread == caller;
                final boolean isNamedDaemon = name.startsWith("evoal-evaluation-") && thread.isDaemon();

                Assertions.assertTrue(isCaller || isNamedDaemon, name);
            }
        }

        @Test
        public void runsTwoTasksAtTheSameTimeOneOfThemOnTheCallingThread() {
            // given
            final List<Callable<Thread>> tasks = tasksAtOneBarrier(2);

            // when
            final List<Thread> threads = executor.invokeAll(tasks);

            // then
            final Thread caller = Thread.currentThread();
            final Set<String> names = namesOf(threads);
            final boolean callerTookPart = threads.contains(caller);

            Assertions.assertEquals(2, names.size());
            Assertions.assertTrue(callerTookPart);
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
    @DisplayName("given an executor with three threads whose pool takes only one helper")
    class ThreeThreadsWithOneHelper {
        private EvaluationExecutor executor;

        private final List<Throwable> uncaught = Collections.synchronizedList(new ArrayList<>());

        @Test
        public void theHelperRunsTasksAlthoughThePoolRejectsTheNextHelper() {
            // given
            final CyclicBarrier barrier = new CyclicBarrier(2);
            final List<Callable<Thread>> tasks = new ArrayList<>();
            for(int i = 0; i < 4; ++i) {
                tasks.add(() -> awaitAndReturnThread(barrier));
            }

            // when
            final List<Thread> threads = executor.invokeAll(tasks);

            // then
            final Thread caller = Thread.currentThread();
            final Set<String> names = namesOf(threads);
            final boolean callerTookPart = threads.contains(caller);

            Assertions.assertEquals(Set.of(caller.getName(), "one-helper"), names);
            Assertions.assertTrue(callerTookPart);
            Assertions.assertEquals(List.of(), uncaught);
        }

        @BeforeEach
        public void setUp() throws Exception {
            final ExecutorService pool = poolOfOneThread(uncaught);
            executor = withPool(3, pool);
        }

        @AfterEach
        public void shutDown() {
            executor.shutdown();
        }
    }

    @Nested
    @DisplayName("given an executor with two threads in a run")
    class TwoThreadsInARun {
        private EvaluationExecutor executor;

        @Test
        public void tasksOnPoolThreadsSeeTheRunOfTheCallingCode() throws Exception {
            // given
            final CyclicBarrier barrier = new CyclicBarrier(2);
            final Callable<String> task = () -> {
                awaitAndReturnThread(barrier);

                return RUN.get();
            };
            final List<Callable<String>> tasks = List.of(task, task);

            // when
            final List<String> runs = ScopedValue.where(RUN, "run-7")
                                                 .call(() -> executor.invokeAll(tasks));

            // then
            Assertions.assertEquals(List.of("run-7", "run-7"), runs);
        }

        @BeforeEach
        public void setUp() throws Exception {
            executor = inRun(2, "run-7");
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
        public void invokeAllThrowsTheFailureOfATaskOnTheCallingThreadAfterAllTasks() {
            // given
            final Thread caller = Thread.currentThread();
            final CyclicBarrier barrier = new CyclicBarrier(4);
            final List<Callable<Integer>> tasks = new ArrayList<>();
            for(int i = 0; i < 16; ++i) {
                final int value = i;
                tasks.add(() -> {
                    // every round of four tasks at the barrier has one task on the calling thread
                    awaitAndReturnThread(barrier);
                    finished.incrementAndGet();
                    if(Thread.currentThread() == caller) {
                        throw new IllegalArgumentException("caller");
                    }

                    return value;
                });
            }

            // when
            final IllegalArgumentException failure = Assertions.assertThrows(IllegalArgumentException.class,
                                                                             () -> executor.invokeAll(tasks));

            // then
            final String message = failure.getMessage();
            final int finishedTasks = finished.get();

            Assertions.assertEquals("caller", message);
            Assertions.assertEquals(16, finishedTasks);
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

        @Test
        public void invokeAllThrowsTheFailureWithTheLowestIndexAlsoIfEveryTaskFails() {
            // given
            final List<Callable<Integer>> tasks = new ArrayList<>();
            for(int i = 0; i < 8; ++i) {
                final int value = i;
                tasks.add(() -> {
                    finished.incrementAndGet();
                    throw new IllegalArgumentException("task-" + value);
                });
            }

            // when
            final IllegalArgumentException failure = Assertions.assertThrows(IllegalArgumentException.class,
                                                                             () -> executor.invokeAll(tasks));

            // then
            final String message = failure.getMessage();
            final int numberOfSuppressed = failure.getSuppressed().length;
            final int finishedTasks = finished.get();

            Assertions.assertEquals("task-0", message);
            Assertions.assertEquals(7, numberOfSuppressed);
            Assertions.assertEquals(8, finishedTasks);
        }

        @Test
        public void manyBatchesInARowHaveAllTheirResultsInTheOrderOfTheTasks() {
            for(int batch = 0; batch < 10_000; ++batch) {
                // given
                final int numberOfTasks = 2 + batch % 15;
                final int offset = batch * 100;
                final List<Callable<Integer>> tasks = new ArrayList<>();
                for(int i = 0; i < numberOfTasks; ++i) {
                    final int value = offset + i;
                    tasks.add(() -> value);
                }

                // when
                final List<Integer> results = executor.invokeAll(tasks);

                // then
                final List<Integer> expected = IntStream.range(offset, offset + numberOfTasks)
                                                        .boxed()
                                                        .toList();
                Assertions.assertEquals(expected, results);
            }
        }

        @Test
        public void runsFourTasksAtABarrierOfFourOnFourThreads() {
            // given
            final List<Callable<Thread>> tasks = tasksAtOneBarrier(4);

            // when
            final List<Thread> threads = executor.invokeAll(tasks);

            // then
            final Thread caller = Thread.currentThread();
            final Set<String> names = namesOf(threads);
            final boolean callerTookPart = threads.contains(caller);

            Assertions.assertEquals(4, names.size());
            Assertions.assertTrue(callerTookPart);
        }

        @Test
        public void runsSixteenTasksOnAtMostFourThreadsAtTheSameTime() {
            // given
            final AtomicInteger running = new AtomicInteger();
            final AtomicInteger mostRunning = new AtomicInteger();
            final List<Thread> threads = new ArrayList<>();
            final List<Callable<Integer>> tasks = new ArrayList<>();
            for(int i = 0; i < 16; ++i) {
                final int value = i;
                tasks.add(() -> {
                    final Thread thread = Thread.currentThread();
                    synchronized(threads) {
                        threads.add(thread);
                    }

                    return countWhileRunning(value, running, mostRunning);
                });
            }

            // when
            final List<Integer> results = executor.invokeAll(tasks);

            // then
            final List<Integer> expected = IntStream.range(0, 16)
                                                    .boxed()
                                                    .toList();
            final int numberOfThreads = namesOf(threads).size();
            final int mostAtTheSameTime = mostRunning.get();

            Assertions.assertEquals(expected, results);
            Assertions.assertTrue(numberOfThreads <= 4, () -> numberOfThreads + " threads");
            Assertions.assertTrue(mostAtTheSameTime <= 4, () -> mostAtTheSameTime + " tasks at the same time");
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
