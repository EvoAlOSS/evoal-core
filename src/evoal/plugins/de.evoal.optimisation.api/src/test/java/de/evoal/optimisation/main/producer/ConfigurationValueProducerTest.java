package de.evoal.optimisation.main.producer;

import java.lang.reflect.Field;

import jakarta.enterprise.inject.spi.Annotated;
import jakarta.enterprise.inject.spi.InjectionPoint;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.cdi.ConfigurationValue;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.v202704.optimisation.model.OptimisationModule;

import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;

/**
 * The numeric conversion of the configuration values that {@link ConfigurationValueProducer}
 *   injects.
 */
public class ConfigurationValueProducerTest {
    private static final String ACCESS = "algorithm.size";

    private final Blackboard board = Mockito.mock(Blackboard.class);

    private final AttributeHelper helper = Mockito.mock(AttributeHelper.class);

    private final InjectionPoint injectionPoint = Mockito.mock(InjectionPoint.class);

    private final OptimisationModule model = Mockito.mock(OptimisationModule.class);

    private final ConfigurationValueProducer producer = new ConfigurationValueProducer();

    /**
     * Lets the configuration value at {@link #ACCESS} be the given value.
     */
    private void configure(final Object value) {
        Mockito.<Object>when(helper.lookup(model, ACCESS))
               .thenReturn(value);
    }

    @BeforeEach
    public void injectDependencies() throws Exception {
        final Field field = ConfigurationValueProducer.class.getDeclaredField("helper");
        field.setAccessible(true);
        field.set(producer, helper);

        final ConfigurationValue annotation = Mockito.mock(ConfigurationValue.class);
        Mockito.when(annotation.entry())
               .thenReturn(OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION);
        Mockito.when(annotation.access())
               .thenReturn(ACCESS);

        final Annotated annotated = Mockito.mock(Annotated.class);
        Mockito.when(annotated.getAnnotation(ConfigurationValue.class))
               .thenReturn(annotation);
        Mockito.when(injectionPoint.getAnnotated())
               .thenReturn(annotated);

        Mockito.<Object>when(board.get(OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION))
               .thenReturn(model);
    }

    @Nested
    @DisplayName("given a configuration value that is a fractional number")
    class FractionalValue {
        @Test
        public void aDoubleInjectionPointGetsTheValue() {
            // when
            final Double value = producer.injectDoubleValue(injectionPoint, board);

            // then
            Assertions.assertEquals(2.5, value);
        }

        @Test
        public void anIntegerInjectionPointIsRejectedWithThePath() {
            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> producer.injectIntegerValue(injectionPoint, board));

            // then
            final String message = e.getMessage();
            final boolean namesThePath = message.contains(ACCESS);
            Assertions.assertTrue(namesThePath, message);
        }

        @BeforeEach
        public void configureTheValue() {
            configure(2.5);
        }
    }

    @Nested
    @DisplayName("given a configuration value that is a long")
    class LongValue {
        @Test
        public void aDoubleInjectionPointGetsTheValueAsDouble() {
            // when
            final Double value = producer.injectDoubleValue(injectionPoint, board);

            // then
            Assertions.assertEquals(42.0, value);
        }

        @Test
        public void anIntegerInjectionPointGetsTheValueAsInteger() {
            // when
            final Integer value = producer.injectIntegerValue(injectionPoint, board);

            // then
            Assertions.assertEquals(42, value);
        }

        @BeforeEach
        public void configureTheValue() {
            configure(42L);
        }
    }

    @Nested
    @DisplayName("given a configuration value without a value")
    class MissingValue {
        @Test
        public void anIntegerInjectionPointGetsNull() {
            // when
            final Integer value = producer.injectIntegerValue(injectionPoint, board);

            // then
            Assertions.assertNull(value);
        }

        @BeforeEach
        public void configureTheValue() {
            configure(null);
        }
    }
}
