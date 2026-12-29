package de.evoal.optimisation.api.events;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.mockito.InOrder;
import org.mockito.Mockito;

import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;

import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.run.RunTimes;

/**
 * The dispatcher of the run events ({@link RunEventDispatcher}): the order in which listeners receive the events, the
 *   metrics and times recorded before the start, a finished iteration and the end of the run reach them, and the end
 *   of the dispatching.
 */
public class RunEventDispatcherTest {
    /**
     * The end of the run, 2026-12-28T10:00:02.5Z in milliseconds since 1970-01-01T00:00:00Z.
     */
    private static final long END = 1_798_452_002_500L;

    /**
     * The start of the run, 2026-12-28T10:00:00Z in milliseconds since 1970-01-01T00:00:00Z.
     */
    private static final long START = 1_798_452_000_000L;

    /**
     * The events in the order the listeners received them, prefixed by the listener's name.
     */
    private final List<String> received = new ArrayList<>();

    private final ExecutionRecorder recorder = Mockito.mock(ExecutionRecorder.class);

    /**
     * The clock of the run, which returns {@link #START} and {@link #END}.
     */
    private final RunTimes times = Mockito.mock(RunTimes.class);

    private final RunEventDispatcher dispatcher = new RunEventDispatcher(recorder, times);

    private static Iteration iteration() {
        return MemoryFactory.eINSTANCE.createIteration();
    }

    private RunListener listener(final String name) {
        return event -> receive(name, event);
    }

    /**
     * Notes that the listener of the given name received the event.
     */
    private void receive(final String name, final RunEvent event) {
        final Class<? extends RunEvent> type = event.getClass();
        final String typeName = type.getSimpleName();
        received.add(name + ":" + typeName);
    }

    @Nested
    @DisplayName("given no dispatching")
    class NoDispatching {
        @Test
        public void eventsAreIgnored() {
            // when
            dispatcher.publish(new RunStarted(null));
            dispatcher.publish(new IterationFinished(iteration()));
            dispatcher.publish(new RunFinished(null));

            // then
            Mockito.verifyNoInteractions(recorder, times);
        }
    }

    @Nested
    @DisplayName("given dispatched events")
    class DispatchedEvents {
        @Test
        public void anExceptionOfAListenerReachesThePublisher() {
            // given
            final RunListener failing = event -> {
                throw new IllegalStateException("listener failed");
            };
            final RunListener later = listener("later");
            final List<RunListener> listeners = List.of(failing, later);
            dispatcher.dispatchTo(listeners);

            // when
            final Executable publication = () -> dispatcher.publish(new IterationStarted(0));

            // then
            final List<String> expected = List.of();
            Assertions.assertThrows(IllegalStateException.class, publication);
            Assertions.assertEquals(expected, received);
        }

        @BeforeEach
        public void dispatch() {
            final RunListener first = listener("first");
            final RunListener second = listener("second");
            final List<RunListener> listeners = List.of(first, second);
            dispatcher.dispatchTo(listeners);
        }

        @Test
        public void dispatchingAgainReplacesTheListeners() {
            // given
            final RunListener next = listener("next");
            final List<RunListener> listeners = List.of(next);
            dispatcher.dispatchTo(listeners);

            // when
            dispatcher.publish(new IterationStarted(0));

            // then
            final List<String> expected = List.of("next:IterationStarted");
            Assertions.assertEquals(expected, received);
        }

        @Test
        public void laterEventsAreIgnoredWhenTheDispatchingStops() {
            // given
            dispatcher.stopDispatching();

            // when
            dispatcher.publish(new IterationStarted(1));

            // then
            final List<String> expected = List.of();
            Assertions.assertEquals(expected, received);
        }

        @Test
        public void listenersReceiveTheEventsInRegistrationOrder() {
            // when
            dispatcher.publish(new RunStarted(null));
            dispatcher.publish(new IterationStarted(0));
            dispatcher.publish(new StepExecuted(0, MemoryFactory.eINSTANCE.createOrderedIterationStep()));
            dispatcher.publish(new IterationFinished(iteration()));
            dispatcher.publish(new RunFinished(null));

            // then
            final List<String> expected = List.of("first:RunStarted", "second:RunStarted",
                                                  "first:IterationStarted", "second:IterationStarted",
                                                  "first:StepExecuted", "second:StepExecuted",
                                                  "first:IterationFinished", "second:IterationFinished",
                                                  "first:RunFinished", "second:RunFinished");
            Assertions.assertEquals(expected, received);
        }

        @Test
        public void onlyFinishedIterationsRecordMetrics() {
            // when
            dispatcher.publish(new RunStarted(null));
            dispatcher.publish(new IterationStarted(0));
            dispatcher.publish(new RunFinished(null));

            // then
            Mockito.verify(recorder, Mockito.never()).recordMetrics(Mockito.any());
        }

        @Test
        public void otherEventsRecordNothing() {
            // when
            dispatcher.publish(new IterationStarted(0));
            dispatcher.publish(new StepExecuted(0, MemoryFactory.eINSTANCE.createOrderedIterationStep()));

            // then
            Mockito.verifyNoInteractions(recorder, times);
        }

        @Test
        public void theEndOfTheRunIsRecordedBeforeTheListenersReceiveIt() {
            // given
            Mockito.when(times.now())
                   .thenReturn(END);
            final RunListener listener = Mockito.mock(RunListener.class);
            final List<RunListener> listeners = List.of(listener);
            dispatcher.dispatchTo(listeners);
            final RunFinished event = new RunFinished(null);

            // when
            dispatcher.publish(event);

            // then
            final InOrder order = Mockito.inOrder(times, recorder, listener);
            order.verify(times).now();
            order.verify(recorder).recordExecutionMetric(RunTimes.RUN_END, END);
            order.verify(listener).on(event);
        }

        @Test
        public void theMetricsAreRecordedBeforeTheListenersReceiveTheIteration() {
            // given
            final RunListener listener = Mockito.mock(RunListener.class);
            final List<RunListener> listeners = List.of(listener);
            dispatcher.dispatchTo(listeners);
            final IterationFinished event = new IterationFinished(iteration());

            // when
            dispatcher.publish(event);

            // then
            final InOrder order = Mockito.inOrder(recorder, listener);
            final Iteration iteration = event.iteration();
            order.verify(recorder).recordMetrics(iteration);
            order.verify(listener).on(event);
        }

        @Test
        public void theStartOfTheRunIsRecordedBeforeTheListenersReceiveIt() {
            // given
            Mockito.when(times.start())
                   .thenReturn(START);
            final RunListener listener = Mockito.mock(RunListener.class);
            final List<RunListener> listeners = List.of(listener);
            dispatcher.dispatchTo(listeners);
            final RunStarted event = new RunStarted(null);

            // when
            dispatcher.publish(event);

            // then
            final InOrder order = Mockito.inOrder(times, recorder, listener);
            order.verify(times).start();
            order.verify(recorder).recordExecutionMetric(RunTimes.RUN_START, START);
            order.verify(listener).on(event);
        }
    }
}
