package de.evoal.optimisation.api.events;

import java.util.List;

import jakarta.inject.Inject;

import de.evoal.core.api.cdi.RunScoped;
import de.evoal.models.v202704.optimisation.memory.Iteration;

import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.run.RunTimes;

/**
 * Passes the events of the current run to the listeners of the run, synchronously on the
 *   thread of the run and in the order the listeners were registered.
 * <p>
 * Before the listeners receive an event, the dispatcher records what the memory model holds
 *   about it, so that every listener sees the same values:
 * <ul>
 *   <li>before a {@link RunStarted}, the start of the run ({@value RunTimes#RUN_START}),</li>
 *   <li>before an {@link IterationFinished}, the iteration metrics
 *     ({@link ExecutionRecorder#recordMetrics}), among them the end of the iteration
 *     ({@value RunTimes#ITERATION_END}),</li>
 *   <li>before a {@link RunFinished}, the end of the run ({@value RunTimes#RUN_END}).</li>
 * </ul>
 * Recording the metrics is not a listener, because the stopping criteria read them and
 *   listeners must not change the search.
 * <p>
 * Every run has its own dispatcher. Events published while the kernel does not dispatch
 *   them, e.g. by an algorithm that does not use the kernel, are ignored.
 */
@RunScoped
public class RunEventDispatcher {
    /**
     * The listeners of the run in the order of registration, empty while the events are not
     *   dispatched.
     */
    private List<RunListener> listeners = List.of();

    /**
     * Records the metrics of the iterations.
     */
    private final ExecutionRecorder recorder;

    /**
     * Whether the events are dispatched.
     */
    private boolean running;

    /**
     * The clock of the run, which gives the start and the end of the run.
     */
    private final RunTimes times;

    /**
     * Required for the proxy of the CDI container.
     */
    protected RunEventDispatcher() {
        this(null, null);
    }

    /**
     * @param recorder Records the metrics of the run and of its iterations.
     * @param times The clock of the run, which gives the start and the end of the run.
     */
    @Inject
    public RunEventDispatcher(final ExecutionRecorder recorder, final RunTimes times) {
        this.recorder = recorder;
        this.times = times;
    }

    /**
     * Starts dispatching the events of the run to its listeners.
     *
     * @param listeners The listeners of the run in the order they receive the events.
     */
    public void dispatchTo(final List<RunListener> listeners) {
        this.listeners = List.copyOf(listeners);
        running = true;
    }

    /**
     * Passes an event to the listeners of the current run. For a {@link RunStarted}, the start
     *   of the run is recorded first, for an {@link IterationFinished} the iteration metrics and
     *   for a {@link RunFinished} the end of the run. Exceptions of a listener are passed on to
     *   the publisher, and the remaining listeners do not receive the event.
     *
     * @param event The event.
     */
    public void publish(final RunEvent event) {
        if(!running) {
            return;
        }

        record(event);

        for(final RunListener listener : listeners) {
            listener.on(event);
        }
    }

    /**
     * Records the metrics that belong to the event: the start of the run for a
     *   {@link RunStarted}, the iteration metrics for an {@link IterationFinished} and the end of
     *   the run for a {@link RunFinished}.
     */
    private void record(final RunEvent event) {
        if(event instanceof RunStarted) {
            final long start = times.start();
            recorder.recordExecutionMetric(RunTimes.RUN_START, start);
        } else if(event instanceof IterationFinished(final Iteration iteration)) {
            recorder.recordMetrics(iteration);
        } else if(event instanceof RunFinished) {
            final long end = times.now();
            recorder.recordExecutionMetric(RunTimes.RUN_END, end);
        }
    }

    /**
     * Stops dispatching at the end of the run. Later events are ignored.
     */
    public void stopDispatching() {
        running = false;
        listeners = List.of();
    }
}
