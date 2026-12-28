package de.evoal.optimisation.api.evaluation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;

import jakarta.annotation.PreDestroy;
import jakarta.inject.Inject;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.board.CoreBlackboardEntries;
import de.evoal.core.api.cdi.RunScoped;
import de.evoal.core.api.cdi.ScopeControl;

/**
 * The threads that evaluate the candidates of a run in parallel. The algorithms also use them
 *   for other independent work per candidate, e.g., the moves of the particles of a swarm.
 * <p>
 * The number of threads is read from {@link CoreBlackboardEntries#EVALUATION_THREADS}
 *   ({@code --threads} of the launcher or {@code -Bcore:evaluation-threads=...}, and the start scripts pass the
 *   environment variable {@code EVOAL_THREADS} as {@code --threads}). The default is the number of available
 *   processors. The number counts the thread that calls {@link #invokeAll}, so p threads are the calling
 *   thread and p - 1 pool threads. The results of a run do not depend on the number of threads.
 * <p>
 * The pool threads are platform daemon threads named {@code evoal-evaluation-<n>}. They are
 *   created on the first parallel batch and stopped at the end of the run. A batch of n
 *   tasks has one shared index of the next task. The calling thread wakes one pool thread
 *   (a helper) and runs tasks itself. Every helper wakes the next one before it takes a task,
 *   while tasks are left and fewer than min(n, p) - 1 helpers have been woken. Every thread
 *   takes the next index, runs its task and stores the result at that index, until no task is
 *   left. Then the calling thread waits once for the tasks that helpers still run. So a batch
 *   costs one hand-over to the pool, and the calling thread evaluates its share. A helper that
 *   wakes after all tasks of its batch are taken returns at once, since every batch has its own
 *   index.
 * <p>
 * The calling thread runs its tasks in its own scopes, a helper in the scopes of the calling
 *   code ({@link ScopeControl#capture()}), so every task sees the run-scoped beans of its run.
 *   The stack size of the calling thread can differ from that of the pool threads, so a very
 *   deep recursion in a task could overflow the stack on one thread and not on another.
 */
@RunScoped
@Slf4j
public class EvaluationExecutor {
    @Inject
    private Blackboard board;

    /**
     * The pool threads, created on the first parallel batch.
     */
    private ExecutorService executor;

    /**
     * Takes the scopes of the run to the threads, {@code null} for an executor with a fixed
     *   number of threads.
     */
    @Inject
    private ScopeControl scopes;

    /**
     * The number of threads, read on first use.
     */
    private int threads;

    /**
     * Creates an executor whose number of threads is read from the blackboard.
     */
    public EvaluationExecutor() {
    }

    /**
     * @return {@code true} iff threads have been created and not yet stopped.
     */
    boolean hasThreads() {
        return executor != null;
    }

    /**
     * Runs the tasks and waits until all of them have ended. With one thread or one task, the
     *   tasks run one after another on the calling thread. Otherwise the calling thread and up
     *   to {@link #threads()} - 1 pool threads run them, the pool threads in the scopes of the
     *   calling code.
     *
     * @param tasks The independent tasks.
     * @return The results of the tasks, in the order of the tasks.
     * @throws RuntimeException the failure of the task with the lowest index, after all tasks
     *   have ended. The failures of the other tasks are suppressed exceptions of it. A
     *   checked exception or another throwable that is neither a runtime exception nor an
     *   error is wrapped in an {@link IllegalStateException}.
     */
    public <T> List<T> invokeAll(final List<? extends Callable<T>> tasks) {
        final boolean sequential = tasks.size() <= 1 || threads() <= 1;
        final List<Result<T>> results = sequential ? runSequentially(tasks) : runInParallel(tasks);

        Throwable failure = null;
        final List<T> values = new ArrayList<>(results.size());
        for(final Result<T> result : results) {
            final Throwable resultFailure = result.failure();
            if(resultFailure == null) {
                final T value = result.value();
                values.add(value);
            } else if(failure == null) {
                failure = resultFailure;
            } else {
                failure.addSuppressed(resultFailure);
            }
        }

        if(failure instanceof RuntimeException exception) {
            throw exception;
        }
        if(failure instanceof Error error) {
            throw error;
        }
        if(failure != null) {
            throw new IllegalStateException("A task failed.", failure);
        }

        return values;
    }

    /**
     * @return The pool of {@link #threads()} - 1 threads, created on first use.
     */
    private ExecutorService pool() {
        if(executor == null) {
            final int numberOfPoolThreads = threads() - 1;
            final ThreadFactory factory = new EvaluationThreadFactory();
            executor = Executors.newFixedThreadPool(numberOfPoolThreads, factory);
        }

        return executor;
    }

    private static int requireValidThreadCount(final int value, final String configured) {
        if(value < 1) {
            throw new IllegalArgumentException("The value of " + CoreBlackboardEntries.EVALUATION_THREADS
                                               + " has to be at least 1: " + configured);
        }

        return value;
    }

    /**
     * Runs the tasks on the calling thread and the pool threads, the latter in the scopes of
     *   the calling code.
     *
     * @return The results of the tasks, in the order of the tasks.
     */
    private <T> List<Result<T>> runInParallel(final List<? extends Callable<T>> tasks) {
        final ScopeControl.Bindings bindings = scopes == null ? null : scopes.capture();
        final int numberOfThreads = Math.min(tasks.size(), threads());
        final int numberOfHelpers = numberOfThreads - 1;
        final ExecutorService helpers = pool();
        final Batch<T> batch = new Batch<>(tasks, bindings, numberOfHelpers, helpers);

        return batch.run();
    }

    /**
     * Runs the tasks one after another on the calling thread.
     *
     * @return The results of the tasks, in the order of the tasks.
     */
    private static <T> List<Result<T>> runSequentially(final List<? extends Callable<T>> tasks) {
        final List<Result<T>> results = new ArrayList<>(tasks.size());
        for(final Callable<T> task : tasks) {
            final Result<T> result = Result.of(task);
            results.add(result);
        }

        return results;
    }

    /**
     * Stops the threads at the end of the run.
     */
    @PreDestroy
    public void shutdown() {
        if(executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }

    /**
     * Reads the number of threads of {@link CoreBlackboardEntries#EVALUATION_THREADS}, for the executor and for other
     *   components that run parallel work of a run, e.g. the Kennard-Stone split.
     *
     * @param board The blackboard of the run.
     * @return The number of threads, the number of available processors if the entry is not set or blank.
     * @throws IllegalArgumentException if the value is no number or less than 1.
     */
    public static int threadCount(final @NonNull Blackboard board) {
        final Object configured = board.getOrNull(CoreBlackboardEntries.EVALUATION_THREADS);

        if(configured == null || configured.toString().isBlank()) {
            return Runtime.getRuntime()
                          .availableProcessors();
        }

        final String text = configured.toString();
        final String trimmed = text.trim();
        try {
            final int value = configured instanceof Number number ? number.intValue() : Integer.parseInt(trimmed);

            return requireValidThreadCount(value, text);
        } catch(final NumberFormatException e) {
            throw new IllegalArgumentException("The value of " + CoreBlackboardEntries.EVALUATION_THREADS
                                               + " is not a number: " + configured, e);
        }
    }

    /**
     * @return The number of threads that evaluate (at least 1), the calling thread included.
     */
    public int threads() {
        if(threads == 0) {
            threads = threadCount(board);
            log.info("Evaluating with up to {} thread(s).", threads);
        }

        return threads;
    }

    /**
     * Creates an executor with a fixed number of threads, e.g., for testing.
     *
     * @param threads The number of threads.
     * @return The executor.
     */
    public static EvaluationExecutor withThreads(final int threads) {
        final EvaluationExecutor executor = new EvaluationExecutor();
        final String configured = Integer.toString(threads);
        executor.threads = requireValidThreadCount(threads, configured);

        return executor;
    }

    /**
     * One parallel batch: the tasks, their results and the shared index of the next task.
     *   The calling thread and the helpers run the same loop over the index.
     */
    private static final class Batch<T> {
        /**
         * The scopes of the calling code for the helpers, {@code null} for an executor without
         *   scopes.
         */
        private final ScopeControl.Bindings bindings;

        /**
         * The thread that started the batch and waits for its end.
         */
        private final Thread caller;

        /**
         * The failures by task index of the tasks whose result could not be stored, e.g., for
         *   lack of memory. The array exists before the tasks run, so storing a failure in it
         *   needs no memory.
         */
        private final Throwable[] failuresWithoutResult;

        /**
         * The number of tasks that have ended. A result is stored before this counter is
         *   increased, so the calling thread sees every result once it reaches the number of
         *   tasks.
         */
        private final AtomicInteger finished = new AtomicInteger();

        /**
         * The pool that runs the helpers.
         */
        private final ExecutorService helpers;

        /**
         * The index of the next task to take.
         */
        private final AtomicInteger nextTask = new AtomicInteger();

        /**
         * The largest number of helpers of the batch.
         */
        private final int numberOfHelpers;

        /**
         * The results by task index.
         */
        private final Result<T>[] results;

        private final List<? extends Callable<T>> tasks;

        /**
         * The number of helpers woken so far. It can exceed {@link #numberOfHelpers}, which
         *   then wakes no helper.
         */
        private final AtomicInteger wokenHelpers = new AtomicInteger();

        @SuppressWarnings("unchecked")
        private Batch(final List<? extends Callable<T>> tasks,
                      final ScopeControl.Bindings bindings,
                      final int numberOfHelpers,
                      final ExecutorService helpers) {
            this.tasks = tasks;
            this.bindings = bindings;
            this.numberOfHelpers = numberOfHelpers;
            this.helpers = helpers;
            this.caller = Thread.currentThread();
            this.results = (Result<T>[]) new Result<?>[tasks.size()];
            this.failuresWithoutResult = new Throwable[tasks.size()];
        }

        /**
         * Waits until every task has ended, also the tasks of helpers when the calling thread
         *   is interrupted.
         *
         * @throws IllegalStateException if the calling thread was interrupted while it waited.
         */
        private void awaitTasks() {
            final int numberOfTasks = tasks.size();
            boolean interrupted = false;
            while(finished.get() < numberOfTasks) {
                LockSupport.park(this);

                if(Thread.interrupted()) {
                    interrupted = true;
                }
            }

            if(interrupted) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while waiting for a task.");
            }
        }

        /**
         * The loop of a helper: wakes the next helper, then runs tasks in the scopes of the
         *   calling code.
         */
        private void help() {
            wakeHelper();

            if(bindings == null) {
                runTasks();
            } else {
                bindings.call(this::runTasksInScopes);
            }
        }

        /**
         * Runs the batch on the calling thread and the helpers.
         *
         * @return The results of the tasks, in the order of the tasks.
         */
        private List<Result<T>> run() {
            wakeHelper();
            runTasks();
            awaitTasks();

            for(int index = 0; index < results.length; ++index) {
                if(results[index] == null) {
                    final Throwable failure = failuresWithoutResult[index];
                    results[index] = new Result<>(null, failure);
                }
            }

            return Arrays.asList(results);
        }

        /**
         * Runs the task, stores its result and counts it as finished, also if storing the result
         *   fails. The thread that ends the last task wakes the calling thread.
         *
         * @param index The index of the task.
         */
        private void runTask(final int index) {
            try {
                final Callable<T> task = tasks.get(index);
                results[index] = Result.of(task);
            } catch(final Throwable failure) {
                // Result.of catches every failure of the task, so only storing its result can fail here
                failuresWithoutResult[index] = failure;
            } finally {
                final int numberOfFinishedTasks = finished.incrementAndGet();
                final boolean lastTask = numberOfFinishedTasks == tasks.size();
                final boolean onHelper = Thread.currentThread() != caller;
                if(lastTask && onHelper) {
                    LockSupport.unpark(caller);
                }
            }
        }

        /**
         * Takes the next task and runs it, until no task is left.
         */
        private void runTasks() {
            final int numberOfTasks = tasks.size();
            int index = nextTask.getAndIncrement();
            while(index < numberOfTasks) {
                runTask(index);

                index = nextTask.getAndIncrement();
            }
        }

        /**
         * {@link #runTasks()} as an operation for {@link ScopeControl.Bindings#call}.
         *
         * @return {@code null}.
         */
        private Void runTasksInScopes() {
            runTasks();

            return null;
        }

        /**
         * Wakes one more helper while tasks are left and fewer helpers than
         *   {@link #numberOfHelpers} have been woken. If the pool rejects the helper, e.g.,
         *   after the end of the run, the threads that already run the batch take its tasks.
         */
        private void wakeHelper() {
            final boolean tasksLeft = nextTask.get() < tasks.size();
            if(!tasksLeft) {
                return;
            }

            final int woken = wokenHelpers.getAndIncrement();
            if(woken < numberOfHelpers) {
                try {
                    helpers.execute(this::help);
                } catch(final RejectedExecutionException e) {
                    log.warn("The evaluation threads rejected a helper of a parallel batch, the threads that already "
                             + "run the batch take its tasks.", e);
                }
            }
        }
    }

    /**
     * The result of a task: either its value or its failure.
     */
    private record Result<T>(T value, Throwable failure) {
        static <T> Result<T> of(final Callable<T> task) {
            try {
                final T value = task.call();

                return new Result<>(value, null);
            } catch(final Throwable failure) {
                return new Result<>(null, failure);
            }
        }
    }

    /**
     * Creates the named daemon threads.
     */
    private static final class EvaluationThreadFactory implements ThreadFactory {
        private final AtomicInteger counter = new AtomicInteger();

        @Override
        public Thread newThread(final Runnable runnable) {
            final int number = counter.getAndIncrement();

            return Thread.ofPlatform()
                         .name("evoal-evaluation-" + number)
                         .daemon(true)
                         .unstarted(runnable);
        }
    }
}
