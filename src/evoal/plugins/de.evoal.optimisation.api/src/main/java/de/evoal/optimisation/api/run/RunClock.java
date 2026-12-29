package de.evoal.optimisation.api.run;

import java.time.Clock;
import java.util.function.LongSupplier;

/**
 * The clock of a run, in milliseconds since 1970-01-01T00:00:00Z (Unix time, UTC). It reads the
 *   wall clock once, when the run starts ({@link #start()}). Every later time ({@link #millis()}) is
 *   the start plus the time that has elapsed since then on a monotonic source of nanoseconds (e.g.
 *   {@link System#nanoTime()}), rounded down to whole milliseconds.
 * <p>
 * So the times of a run never decrease, and their differences are exact durations, even if the
 *   system clock is corrected during the run. A long run can therefore drift from the system time
 *   by the corrections the system clock gets.
 * <p>
 * Every run has its own clock ({@link de.evoal.optimisation.api.cdi.RunClockProducer}). A test passes
 *   a fixed wall clock and a fixed or stepping source of nanoseconds.
 */
public class RunClock {
    /**
     * The number of nanoseconds of a millisecond.
     */
    private static final long NANOSECONDS_PER_MILLISECOND = 1_000_000L;

    /**
     * The monotonic source of nanoseconds, whose values only have a meaning as differences.
     */
    private final LongSupplier nanoseconds;

    /**
     * The nanoseconds of the source when the run started.
     */
    private long nanosecondsAtStart;

    /**
     * Whether the run has started.
     */
    private boolean started;

    /**
     * The wall time when the run started, in milliseconds since 1970-01-01T00:00:00Z.
     */
    private long startMillis;

    /**
     * The wall clock, read once when the run starts.
     */
    private final Clock wall;

    /**
     * @param wall The wall clock, read once when the run starts.
     * @param nanoseconds The monotonic source of nanoseconds, e.g. {@code System::nanoTime}.
     */
    public RunClock(final Clock wall, final LongSupplier nanoseconds) {
        this.wall = wall;
        this.nanoseconds = nanoseconds;
    }

    /**
     * @return The current time of the run in milliseconds since 1970-01-01T00:00:00Z: the start plus
     *   the elapsed nanoseconds of the source, rounded down to whole milliseconds.
     * @throws IllegalStateException if the run has not started.
     */
    public long millis() {
        if(!started) {
            throw new IllegalStateException("The clock of the run is read before the run started.");
        }

        final long elapsedNanoseconds = nanoseconds.getAsLong() - nanosecondsAtStart;
        final long elapsedMillis = Math.floorDiv(elapsedNanoseconds, NANOSECONDS_PER_MILLISECOND);

        return startMillis + elapsedMillis;
    }

    /**
     * Starts the clock of the run: reads the wall clock and the source of nanoseconds once.
     *
     * @return The wall time of the start in milliseconds since 1970-01-01T00:00:00Z.
     * @throws IllegalStateException if the clock has already started, e.g. by a second run of the kernel in the
     *   same run scope.
     */
    public long start() {
        if(started) {
            throw new IllegalStateException("The clock of the run has already started: the kernel runs once per run "
                                            + "scope, so a second OptimisationRun.execute needs a new run scope.");
        }

        startMillis = wall.millis();
        nanosecondsAtStart = nanoseconds.getAsLong();
        started = true;

        return startMillis;
    }
}
