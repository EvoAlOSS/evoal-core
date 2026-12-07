package de.evoal.optimisation.main.producer;

import jakarta.enterprise.inject.spi.Annotated;
import jakarta.enterprise.inject.spi.InjectionPoint;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.cdi.BlackboardValue;

import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;

/**
 * The integer values that {@link BlackboardValueProducer} injects.
 */
public class BlackboardValueProducerTest {
    private static final String KEY = OptimisationBlackboardEntries.EVALUATION_ITERATIONS;

    private final Blackboard board = Mockito.mock(Blackboard.class);

    private final InjectionPoint injectionPoint = Mockito.mock(InjectionPoint.class);

    private final BlackboardValueProducer producer = new BlackboardValueProducer();

    /**
     * Lets the blackboard entry {@link #KEY} be the given value.
     */
    private void bind(final Object value) {
        Mockito.<Object>when(board.get(KEY))
               .thenReturn(value);
    }

    @BeforeEach
    public void mockTheInjectionPoint() {
        final BlackboardValue annotation = Mockito.mock(BlackboardValue.class);
        Mockito.when(annotation.value())
               .thenReturn(KEY);

        final Annotated annotated = Mockito.mock(Annotated.class);
        Mockito.when(annotated.getAnnotation(BlackboardValue.class))
               .thenReturn(annotation);
        Mockito.when(injectionPoint.getAnnotated())
               .thenReturn(annotated);
    }

    @Nested
    @DisplayName("given a text that is an integer")
    class IntegerText {
        @Test
        public void theIntegerIsInjected() {
            // given
            bind("12");

            // when
            final Integer value = producer.injectIntegerValue(injectionPoint, board);

            // then
            Assertions.assertEquals(12, value);
        }
    }

    @Nested
    @DisplayName("given a text that is no integer")
    class NoIntegerText {
        @BeforeEach
        public void bindTheText() {
            bind("twelve");
        }

        @Test
        public void theValueIsRejectedWithKeyAndValue() {
            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> producer.injectIntegerValue(injectionPoint, board));

            // then
            final String message = e.getMessage();
            final boolean namesTheKey = message.contains(KEY);
            final boolean namesTheValue = message.contains("twelve");
            Assertions.assertTrue(namesTheKey, message);
            Assertions.assertTrue(namesTheValue, message);
        }
    }
}
