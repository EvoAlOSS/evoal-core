package de.evoal.optimisation.api.run;

import jakarta.inject.Inject;

import de.evoal.core.api.cdi.RunScoped;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;
import de.evoal.models.v202704.optimisation.memory.MetricDefinition;
import de.evoal.models.v202704.optimisation.memory.MetricKind;
import de.evoal.models.v202704.optimisation.memory.MetricScope;
import de.evoal.models.v202704.optimisation.memory.MetricValueType;

import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.execution.MetricContributor;

/**
 * Records when the run started and finished and when each of its iterations finished, as three integer
 *   metrics in milliseconds since 1970-01-01T00:00:00Z (Unix time, UTC). Every run defines them:
 * <ul>
 *   <li>{@value #RUN_START}, an execution metric of the kind {@code measure}: when the run starts. The
 *     {@link de.evoal.optimisation.api.events.RunEventDispatcher} records it ({@link #start()}) before the
 *     listeners get {@link de.evoal.optimisation.api.events.RunStarted}, so it is already in the first file
 *     of a run.</li>
 *   <li>{@value #ITERATION_END}, an iteration metric of the kind {@code counter}: when the kernel finished
 *     the iteration, also one that an exhausted budget interrupted. It is recorded with the other iteration
 *     metrics ({@link #contributeTo(Iteration)}) before the listeners get
 *     {@link de.evoal.optimisation.api.events.IterationFinished}.</li>
 *   <li>{@value #RUN_END}, an execution metric of the kind {@code measure}: when the run finishes. The
 *     dispatcher records it ({@link #now()}) before the listeners get
 *     {@link de.evoal.optimisation.api.events.RunFinished}.</li>
 * </ul>
 * The times come from the {@link RunClock} of the run, which reads the wall clock only at the start. So
 *   the times of a run never decrease, which is why {@value #ITERATION_END} is a counter, and their
 *   differences are durations: the elapsed time is {@value #ITERATION_END} minus {@value #RUN_START}, the
 *   duration of the run {@value #RUN_END} minus {@value #RUN_START}.
 * <p>
 * Every run has its own times, also every run of an evaluation. The times are read only on the thread
 *   of the run.
 */
@RunScoped
public class RunTimes implements MetricContributor {
    /**
     * The iteration metric that holds when the iteration finished.
     */
    public static final String ITERATION_END = "iteration.end";

    /**
     * The execution metric that holds when the run finished.
     */
    public static final String RUN_END = "run.end";

    /**
     * The execution metric that holds when the run started.
     */
    public static final String RUN_START = "run.start";

    /**
     * The clock of the run.
     */
    private final RunClock clock;

    /**
     * Required for the proxy of the CDI container.
     */
    protected RunTimes() {
        this(null);
    }

    /**
     * @param clock The clock of the run, not started yet.
     */
    @Inject
    public RunTimes(final RunClock clock) {
        this.clock = clock;
    }

    /**
     * Defines {@value #RUN_START}, {@value #ITERATION_END} and {@value #RUN_END}, in this order.
     */
    @Override
    public void contributeDefinitions(final ExecutionRecorder recorder) {
        final String runStartDescription = "The time when the run started, in milliseconds since "
                                           + "1970-01-01T00:00:00Z (Unix time, UTC), read from the system clock. "
                                           + "It is recorded before the run publishes its start, so the first file "
                                           + "of the run has it.";
        final String iterationEndDescription = "The time when the iteration finished, in milliseconds since "
                                               + "1970-01-01T00:00:00Z (Unix time, UTC), also for an iteration that "
                                               + "an exhausted budget interrupted. It is the start of the run plus "
                                               + "the elapsed time of a monotonic clock, so it never decreases "
                                               + "within a run.";
        final String runEndDescription = "The time when the run finished, in milliseconds since "
                                         + "1970-01-01T00:00:00Z (Unix time, UTC), recorded after its last "
                                         + "iteration. It is the start of the run plus the elapsed time of a "
                                         + "monotonic clock.";
        final MetricDefinition runStart = toDefinition(RUN_START, MetricKind.MEASURE, MetricScope.EXECUTION,
                                                       runStartDescription);
        final MetricDefinition iterationEnd = toDefinition(ITERATION_END, MetricKind.COUNTER, MetricScope.ITERATION,
                                                           iterationEndDescription);
        final MetricDefinition runEnd = toDefinition(RUN_END, MetricKind.MEASURE, MetricScope.EXECUTION,
                                                     runEndDescription);

        recorder.define(runStart);
        recorder.define(iterationEnd);
        recorder.define(runEnd);
    }

    /**
     * Puts the current time of the run into the iteration as {@value #ITERATION_END}.
     *
     * @throws IllegalStateException if the run has not started.
     */
    @Override
    public void contributeTo(final Iteration iteration) {
        final long end = clock.millis();

        iteration.getMetrics()
                 .put(ITERATION_END, end);
    }

    /**
     * @return The current time of the run in milliseconds since 1970-01-01T00:00:00Z.
     * @throws IllegalStateException if the run has not started.
     */
    public long now() {
        return clock.millis();
    }

    /**
     * Starts the clock of the run.
     *
     * @return The start of the run in milliseconds since 1970-01-01T00:00:00Z.
     * @throws IllegalStateException if the run has already started: the kernel runs once per run scope.
     */
    public long start() {
        return clock.start();
    }

    /**
     * @return The definition of an integer metric.
     */
    private static MetricDefinition toDefinition(final String name,
                                                 final MetricKind kind,
                                                 final MetricScope scope,
                                                 final String description) {
        final MetricDefinition definition = MemoryFactory.eINSTANCE.createMetricDefinition();
        definition.setName(name);
        definition.setKind(kind);
        definition.setValueType(MetricValueType.INTEGER);
        definition.setScope(scope);
        definition.setDescription(description);

        return definition;
    }
}
