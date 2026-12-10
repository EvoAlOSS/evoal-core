package de.evoal.optimisation.main.producer;

import java.lang.reflect.Field;
import java.lang.reflect.Member;
import java.util.List;

import jakarta.enterprise.inject.spi.Annotated;
import jakarta.enterprise.inject.spi.InjectionPoint;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import org.slf4j.LoggerFactory;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.cdi.ConfigurationValue;
import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.core.CoreFactory;
import de.evoal.models.v202704.optimisation.model.ModelFactory;
import de.evoal.models.v202704.optimisation.model.OptimisationModule;
import de.evoal.models.v202704.optimisation.model.Problem;

import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;

/**
 * The numeric conversion of the configuration values that {@link ConfigurationValueProducer}
 *   injects, a missing value for a primitive injection point, and the data of the problem that it
 *   injects from the runtime model.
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

    /**
     * The component whose field is the primitive injection point.
     */
    private static final class Component {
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

    @Nested
    @DisplayName("given a primitive injection point and a configuration value without a value")
    class PrimitiveWithoutValue {
        private final IllegalStateException missing = new IllegalStateException(
                "No value for attribute 'size' of 'test-algorithm'. Please check your configuration.");

        @Test
        public void aBooleanIsRejectedWithTheAttributeAndTheComponent() {
            // given
            injectInto(boolean.class);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> producer.injectBooleanValue(injectionPoint, board));

            // then
            assertRejectedWithTheAttributeAndTheComponent(e);
        }

        @Test
        public void aDoubleIsRejectedWithTheAttributeAndTheComponent() {
            // given
            injectInto(double.class);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> producer.injectDoubleValue(injectionPoint, board));

            // then
            assertRejectedWithTheAttributeAndTheComponent(e);
        }

        @Test
        public void anIntegerObjectGetsNull() {
            // given
            injectInto(Integer.class);

            // when
            final Integer value = producer.injectIntegerValue(injectionPoint, board);

            // then
            Assertions.assertNull(value);
        }

        @Test
        public void anIntIsRejectedWithTheAttributeAndTheComponent() {
            // given
            injectInto(int.class);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> producer.injectIntegerValue(injectionPoint, board));

            // then
            assertRejectedWithTheAttributeAndTheComponent(e);
        }

        private void assertRejectedWithTheAttributeAndTheComponent(final IllegalStateException e) {
            final String message = e.getMessage();
            final Throwable cause = e.getCause();
            Assertions.assertEquals("The configuration value 'algorithm.size' cannot be injected into the primitive "
                                    + "'size' of '" + Component.class.getName() + "': No value for attribute "
                                    + "'size' of 'test-algorithm'. Please check your configuration.", message);
            Assertions.assertSame(missing, cause);
        }

        @BeforeEach
        public void configureTheMissingValue() {
            configure(null);
            Mockito.<Object>when(helper.lookupRequired(model, ACCESS))
                   .thenThrow(missing);

            final Member member = Mockito.mock(Member.class);
            Mockito.when(member.getName())
                   .thenReturn("size");
            Mockito.doReturn(Component.class)
                   .when(member)
                   .getDeclaringClass();
            Mockito.when(injectionPoint.getMember())
                   .thenReturn(member);
        }

        /**
         * Lets the injection point have the type, e.g. {@code double} for {@code double size;}.
         */
        private void injectInto(final Class<?> type) {
            Mockito.doReturn(type)
                   .when(injectionPoint)
                   .getType();
        }
    }

    @Nested
    @DisplayName("given the path of the data of the problem in a runtime model")
    class ProblemData {
        private static final String PROBLEM_DATA = "problem.problemData";

        private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

        private final InjectionPoint dataInjectionPoint = Mockito.mock(InjectionPoint.class);

        private Level levelBefore;

        private final Logger logger = (Logger) LoggerFactory.getLogger(AttributeHelper.class);

        private final Problem problem = ModelFactory.eINSTANCE.createProblem();

        private final Blackboard realBoard = Mockito.mock(Blackboard.class);

        private final AttributeHelper realHelper = new AttributeHelper();

        private final ConfigurationValueProducer realProducer = new ConfigurationValueProducer();

        private final OptimisationModule runtimeModel = ModelFactory.eINSTANCE.createOptimisationModule();

        @Test
        public void aConfigurationInjectionPointGetsNullWithoutData() {
            // when
            final Configuration value = realProducer.injectConfigurationValue(dataInjectionPoint, realBoard);

            // then
            Assertions.assertNull(value);
        }

        @Test
        public void aConfigurationInjectionPointGetsTheData() {
            // given
            final Configuration data = CoreFactory.eINSTANCE.createConfiguration();
            problem.setProblemData(data);

            // when
            final Configuration value = realProducer.injectConfigurationValue(dataInjectionPoint, realBoard);

            // then
            Assertions.assertSame(data, value);
            Assertions.assertEquals(List.of(), warnings());
        }

        @Test
        public void aRequiredFeatureWithoutValueIsStillRejected() {
            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> realProducer.lookup(runtimeModel, "problem.optimisationFunction"));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("No value for attribute 'optimisationFunction' of 'Problem'. "
                                    + "Please check your configuration.", message);
        }

        @Test
        public void aRequiredLookupOfTheMissingDataIsRejectedWithoutWarning() {
            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> realHelper.lookupRequired(runtimeModel, PROBLEM_DATA));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("No value for attribute 'problemData' of 'Problem'. "
                                    + "Please check your configuration.", message);
            Assertions.assertEquals(List.of(), warnings());
        }

        @BeforeEach
        public void recordWarnings() {
            levelBefore = logger.getLevel();
            logger.setLevel(Level.WARN);
            appender.start();
            logger.addAppender(appender);
        }

        @BeforeEach
        public void setUpTheRuntimeModel() throws Exception {
            final Field evaluatorField = AttributeHelper.class.getDeclaredField("evaluator");
            evaluatorField.setAccessible(true);
            evaluatorField.set(realHelper, new AttributeEvaluator());

            final Field helperField = ConfigurationValueProducer.class.getDeclaredField("helper");
            helperField.setAccessible(true);
            helperField.set(realProducer, realHelper);

            final ConfigurationValue annotation = Mockito.mock(ConfigurationValue.class);
            Mockito.when(annotation.entry())
                   .thenReturn(OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION);
            Mockito.when(annotation.access())
                   .thenReturn(PROBLEM_DATA);

            final Annotated annotated = Mockito.mock(Annotated.class);
            Mockito.when(annotated.getAnnotation(ConfigurationValue.class))
                   .thenReturn(annotation);
            Mockito.when(dataInjectionPoint.getAnnotated())
                   .thenReturn(annotated);

            runtimeModel.setProblem(problem);
            Mockito.<Object>when(realBoard.get(OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION))
                   .thenReturn(runtimeModel);
        }

        @AfterEach
        public void stopRecording() {
            logger.detachAppender(appender);
            logger.setLevel(levelBefore);
        }

        @Test
        public void theMissingDataIsWarnedAboutOnce() {
            // when
            realProducer.injectConfigurationValue(dataInjectionPoint, realBoard);

            // then
            Assertions.assertEquals(List.of("No value for the optional attribute 'problemData' of "
                                            + "'optimisation.model.Problem' (path 'problem.problemData'), "
                                            + "using null."),
                                    warnings());
        }

        private List<String> warnings() {
            return appender.list
                           .stream()
                           .filter(event -> event.getLevel() == Level.WARN)
                           .map(ILoggingEvent::getFormattedMessage)
                           .toList();
        }
    }
}
