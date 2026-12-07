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

/**
 * The dispatcher of the run events ({@link RunEventDispatcher}): the order in which listeners receive the events, the
 *   metrics recorded before a finished iteration reaches them, and the end of the dispatching.
 */
public class RunEventDispatcherTest {
    /**
     * The events in the order the listeners received them, prefixed by the listener's name.
     */
    private final List<String> received = new ArrayList<>();

    private final ExecutionRecorder recorder = Mockito.mock(ExecutionRecorder.class);

    private final RunEventDispatcher dispatcher = new RunEventDispatcher(recorder);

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
            dispatcher.publish(new IterationFinished(iteration()));

            // then
            Mockito.verifyNoInteractions(recorder);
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
            Mockito.verifyNoInteractions(recorder);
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
    }
}
