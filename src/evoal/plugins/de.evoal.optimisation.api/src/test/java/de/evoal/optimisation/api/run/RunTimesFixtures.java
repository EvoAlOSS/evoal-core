package de.evoal.optimisation.api.run;

import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.function.LongSupplier;

import jakarta.enterprise.inject.Instance;

import org.mockito.Mockito;

import de.evoal.core.api.reproducibility.ReproducibilityProtocol;
import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.execution.MetricContributor;

/**
 * The times of a run with a clock that a test controls, and a recorder that defines their metrics, for the tests of
 *   the kernel, the run events and the writers.
 */
public final class RunTimesFixtures {
    private RunTimesFixtures() {
    }

    /**
     * Makes the contributors the metric contributors of the recorder, as CDI would, gives it a new reproducibility
     *   protocol and lets the contributors define their metrics.
     *
     * @param recorder A new recorder.
     * @param contributors The metric contributors of the run, e.g. the times of the run.
     */
    public static void defineContributions(final ExecutionRecorder recorder, final MetricContributor... contributors)
            throws ReflectiveOperationException {
        final List<MetricContributor> contributorList = List.of(contributors);
        @SuppressWarnings("unchecked")
        final Instance<MetricContributor> instance = Mockito.mock(Instance.class, Mockito.CALLS_REAL_METHODS);
        Mockito.doAnswer(invocation -> contributorList.iterator())
               .when(instance)
               .iterator();
        final ReproducibilityProtocol reproducibility = new ReproducibilityProtocol();
        inject(recorder, "contributors", instance);
        inject(recorder, "reproducibility", reproducibility);

        recorder.defineContributions();
    }

    /**
     * @param startMillis The start of the run in milliseconds since 1970-01-01T00:00:00Z.
     * @return New times of a run whose clock stands still at the start, so that the times do not depend on how long
     *   the run takes.
     */
    public static RunTimes fixedTimes(final long startMillis) {
        return times(startMillis, () -> 0L);
    }

    private static void inject(final ExecutionRecorder recorder, final String name, final Object value)
            throws ReflectiveOperationException {
        final Field field = ExecutionRecorder.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(recorder, value);
    }

    /**
     * @param startMillis The start of the run in milliseconds since 1970-01-01T00:00:00Z.
     * @param nanoseconds The monotonic source of nanoseconds of the clock.
     * @return New times of a run that starts at the start and moves with the source of nanoseconds.
     */
    public static RunTimes times(final long startMillis, final LongSupplier nanoseconds) {
        final Instant start = Instant.ofEpochMilli(startMillis);
        final Clock wall = Clock.fixed(start, ZoneOffset.UTC);
        final RunClock clock = new RunClock(wall, nanoseconds);

        return new RunTimes(clock);
    }
}
