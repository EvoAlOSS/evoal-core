package de.evoal.pipeline.impl.components.split;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import java.util.stream.IntStream;

import lombok.NonNull;

import de.evoal.core.api.utils.Requirements;

import de.evoal.pipeline.api.split.RowDistance;

/**
 * The selection of Kennard and Stone (1969, pp. 139–140, eq. 2.2 to 2.5): the two rows farthest apart, then again and
 *   again the row whose distance to its nearest chosen row is largest (maximin). The ties of the start go to the pair
 *   with the smallest first index, and the ties of a later row to the smallest index (p. 140). The paper leaves open
 *   the ties of pairs with the same first index, which go to the smallest second index.
 * <p>
 * The search of the pair takes n² / 2 distances. Every chosen row then updates the distance of every row that is not
 *   chosen yet to its nearest chosen row, n distances per chosen row. Both run in tasks on a number of threads. Each
 *   task finds the best candidate of its rows, and the candidates are compared with the tie rules above, so the
 *   result is the same for every number of threads.
 */
final class KennardStone {
    /**
     * The number of tasks per thread, so that threads that finish early take other tasks.
     */
    private static final int TASKS_PER_THREAD = 4;

    /**
     * The fitted distance between two rows.
     */
    private final RowDistance distance;

    /**
     * The number of threads, 1 for none besides the calling thread.
     */
    private final int threads;

    /**
     * @param distance The distance between two rows, fitted to the rows.
     * @param threads The number of threads, at least 1.
     */
    KennardStone(final @NonNull RowDistance distance, final int threads) {
        final boolean hasThreads = threads >= 1;
        final Supplier<String> message = () -> "Kennard-Stone needs at least 1 thread, but it has " + threads + ".";
        Requirements.requireTrue(hasThreads, message);

        this.distance = distance;
        this.threads = threads;
    }

    /**
     * @return The better of two candidates by the tie rules: the one with the larger distance, at the same distance
     *   the one with the smaller first index, then the one with the smaller second index. {@code null} counts as the
     *   worst candidate.
     */
    private static Candidate better(final Candidate first, final Candidate second) {
        if(first == null) {
            return second;
        }

        if(second == null || first.distance() > second.distance()) {
            return first;
        }

        if(second.distance() > first.distance()) {
            return second;
        }

        final boolean isFirstEarlier = first.first() < second.first()
                                       || first.first() == second.first() && first.second() < second.second();

        return isFirstEarlier ? first : second;
    }

    /**
     * Finds the pair of rows farthest apart, among the pairs whose first row is in the task.
     *
     * @param task The number of the task: it takes the first rows {@code task}, {@code task + tasks}, ..., so that
     *   the tasks get about the same number of pairs.
     * @throws IllegalArgumentException if the distance of a pair is not finite, e.g. since it overflows.
     */
    private Candidate farthestPairOf(final double[][] rows, final int task, final int tasks) {
        Candidate best = null;
        for(int first = task; first < rows.length; first += tasks) {
            for(int second = first + 1; second < rows.length; ++second) {
                final double pairDistance = distance.distance(rows[first], rows[second]);
                requireFinite(pairDistance, first, second);
                final boolean isFarther = best == null || pairDistance > best.distance();
                if(isFarther) {
                    best = new Candidate(pairDistance, first, second);
                }
            }
        }

        return best;
    }

    /**
     * Gives the first rows of the order of Kennard and Stone.
     *
     * @param rows The values of the features of every row (first index the row), finite.
     * @param count The number of rows to choose, from 0 to the number of rows.
     * @return The indexes of the chosen rows, in the order in which they are chosen.
     */
    int[] order(final double @NonNull [][] rows, final int count) {
        return select(rows, count).order();
    }

    /**
     * @param first The index of the first row of the pair.
     * @param second The index of the second row of the pair.
     * @throws IllegalArgumentException if the distance is not finite, naming the rows as they are counted from 1.
     */
    private static void requireFinite(final double pairDistance, final int first, final int second) {
        if(Double.isFinite(pairDistance)) {
            return;
        }

        final int firstNumber = first + 1;
        final int secondNumber = second + 1;
        throw new IllegalArgumentException("The distance of the rows " + firstNumber + " and " + secondNumber + " is "
                                           + pairDistance + ", but Kennard-Stone needs a finite one: the values of "
                                           + "the features are too large or too far apart for the distance.");
    }

    /**
     * Runs the tasks, on the threads if there are several, and waits until all of them have ended.
     *
     * @return The results of the tasks, in their order.
     */
    private static <T> List<T> run(final ExecutorService executor, final List<Callable<T>> tasks) {
        final List<T> results = new ArrayList<>(tasks.size());
        if(executor == null) {
            for(final Callable<T> task : tasks) {
                final T result = runTask(task);
                results.add(result);
            }

            return results;
        }

        try {
            final List<Future<T>> futures = executor.invokeAll(tasks);
            for(final Future<T> future : futures) {
                final T result = future.get();
                results.add(result);
            }
        } catch(final InterruptedException e) {
            Thread.currentThread()
                  .interrupt();
            throw new IllegalStateException("Interrupted while choosing the rows by Kennard-Stone.", e);
        } catch(final ExecutionException e) {
            final Throwable cause = e.getCause();
            if(cause instanceof RuntimeException exception) {
                throw exception;
            }

            throw new IllegalStateException("Choosing the rows by Kennard-Stone failed.", cause);
        }

        return results;
    }

    private static <T> T runTask(final Callable<T> task) {
        try {
            return task.call();
        } catch(final RuntimeException e) {
            throw e;
        } catch(final Exception e) {
            throw new IllegalStateException("Choosing the rows by Kennard-Stone failed.", e);
        }
    }

    /**
     * Chooses rows by Kennard-Stone.
     *
     * @param rows The values of the features of every row (first index the row), finite.
     * @param count The number of rows to choose, from 0 to the number of rows.
     * @return The chosen rows and the number of the other rows at the distance 0 from a chosen row.
     */
    Selection select(final double @NonNull [][] rows, final int count) {
        final boolean isPossibleCount = count >= 0 && count <= rows.length;
        final Supplier<String> message = () -> "Kennard-Stone can choose from 0 to " + rows.length + " rows, but not "
                                               + count + ".";
        Requirements.requireTrue(isPossibleCount, message);

        if(count == 0) {
            return new Selection(new int[0], 0);
        }

        if(rows.length == 1) {
            return new Selection(new int[] {0}, 0);
        }

        final int numberOfThreads = Math.min(threads, rows.length);
        final int tasks = numberOfThreads == 1 ? 1 : numberOfThreads * TASKS_PER_THREAD;
        if(numberOfThreads == 1) {
            return select(rows, count, null, tasks);
        }

        final ThreadFactory factory = new SelectionThreadFactory();
        try(ExecutorService executor = Executors.newFixedThreadPool(numberOfThreads, factory)) {
            return select(rows, count, executor, tasks);
        }
    }

    /**
     * Chooses rows by Kennard-Stone with the executor, {@code null} for the calling thread.
     */
    private Selection select(final double[][] rows, final int count, final ExecutorService executor,
                             final int tasks) {
        final List<Callable<Candidate>> pairTasks = new ArrayList<>();
        for(int task = 0; task < tasks; ++task) {
            final int number = task;
            pairTasks.add(() -> farthestPairOf(rows, number, tasks));
        }

        final Candidate pair = run(executor, pairTasks).stream()
                                                       .reduce(null, KennardStone::better);

        final int[] order = new int[count];
        final boolean[] isChosen = new boolean[rows.length];
        final double[] nearest = new double[rows.length];
        Arrays.fill(nearest, Double.POSITIVE_INFINITY);
        order[0] = pair.first();
        isChosen[pair.first()] = true;
        Candidate next = update(rows, pair.first(), isChosen, nearest, executor, tasks);
        for(int position = 1; position < count; ++position) {
            final int row = position == 1 ? pair.second() : next.first();
            order[position] = row;
            isChosen[row] = true;
            next = update(rows, row, isChosen, nearest, executor, tasks);
        }

        final int replicates = (int) IntStream.range(0, rows.length)
                                              .filter(row -> !isChosen[row] && nearest[row] == 0)
                                              .count();

        return new Selection(order, replicates);
    }

    /**
     * Updates the distance of every row that is not chosen to its nearest chosen row, with the row that was chosen
     *   last.
     *
     * @return The row that is not chosen with the largest distance to its nearest chosen row, ties to the smallest
     *   index, as the first row of a candidate, {@code null} if every row is chosen.
     */
    private Candidate update(final double[][] rows, final int chosen, final boolean[] isChosen,
                             final double[] nearest, final ExecutorService executor, final int tasks) {
        final int size = (rows.length + tasks - 1) / tasks;
        final List<Callable<Candidate>> updateTasks = new ArrayList<>();
        for(int start = 0; start < rows.length; start += size) {
            final int from = start;
            final int to = Math.min(rows.length, start + size);
            updateTasks.add(() -> updateRows(rows, chosen, isChosen, nearest, from, to));
        }

        return run(executor, updateTasks).stream()
                                         .reduce(null, KennardStone::better);
    }

    /**
     * Updates the rows from {@code from} (inclusive) to {@code to} (exclusive), as {@link #update} does for all.
     */
    private Candidate updateRows(final double[][] rows, final int chosen, final boolean[] isChosen,
                                 final double[] nearest, final int from, final int to) {
        Candidate best = null;
        for(int row = from; row < to; ++row) {
            if(isChosen[row]) {
                continue;
            }

            final double rowDistance = distance.distance(rows[row], rows[chosen]);
            if(rowDistance < nearest[row]) {
                nearest[row] = rowDistance;
            }

            final boolean isFarther = best == null || nearest[row] > best.distance();
            if(isFarther) {
                best = new Candidate(nearest[row], row, row);
            }
        }

        return best;
    }

    /**
     * A candidate of a step: a pair of rows for the start, a row (both indexes the same) for a later step.
     *
     * @param distance The distance of the pair, or of the row to its nearest chosen row.
     * @param first The first row.
     * @param second The second row of a pair, the row itself for a later step.
     */
    private record Candidate(double distance, int first, int second) {
    }

    /**
     * The result of a selection.
     *
     * @param order The indexes of the chosen rows, in the order in which they were chosen.
     * @param replicates The number of rows that are not chosen and at the distance 0 from a chosen row.
     */
    record Selection(int[] order, int replicates) {
    }

    /**
     * Creates the named daemon threads of a selection.
     */
    private static final class SelectionThreadFactory implements ThreadFactory {
        private final AtomicInteger counter = new AtomicInteger();

        @Override
        public Thread newThread(final Runnable runnable) {
            final int number = counter.getAndIncrement();

            return Thread.ofPlatform()
                         .name("evoal-kennard-stone-" + number)
                         .daemon(true)
                         .unstarted(runnable);
        }
    }
}
