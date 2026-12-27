package de.evoal.core.api.utils;

import java.lang.reflect.Field;
import java.util.List;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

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

import org.slf4j.LoggerFactory;

import de.evoal.core.api.languages.AttributeEvaluator;

/**
 * Tests {@link AttributeHelper#lookupOptional}, the lookup of an attribute that a configuration
 *   may leave out.
 */
public class AttributeHelperTest {
    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

    private final EClass eClass = EcoreFactory.eINSTANCE.createEClass();

    private Level levelBefore;

    private final Logger logger = (Logger) LoggerFactory.getLogger(AttributeHelper.class);

    @BeforeEach
    public void captureWarnings() {
        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.setName("test");
        eClass.setName("component");
        ePackage.getEClassifiers().add(eClass);

        levelBefore = logger.getLevel();
        logger.setLevel(Level.DEBUG);
        appender.start();
        logger.addAppender(appender);
    }

    /**
     * @return A helper whose (normally injected) evaluator is set.
     */
    private static AttributeHelper helper() throws ReflectiveOperationException {
        final AttributeHelper helper = new AttributeHelper();
        final AttributeEvaluator evaluator = new AttributeEvaluator();
        final Field field = AttributeHelper.class.getDeclaredField("evaluator");
        field.setAccessible(true);
        field.set(helper, evaluator);

        return helper;
    }

    /**
     * @param defaultValue The default of the attribute, {@code null} for none.
     * @return An optional real attribute {@code 'rate'} of the class.
     */
    private EAttribute optionalRate(final String defaultValue) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName("rate");
        attribute.setEType(EcorePackage.Literals.EDOUBLE_OBJECT);
        attribute.setLowerBound(0);
        attribute.setUpperBound(1);
        attribute.setDefaultValueLiteral(defaultValue);
        eClass.getEStructuralFeatures().add(attribute);

        return attribute;
    }

    @AfterEach
    public void releaseWarnings() {
        logger.detachAppender(appender);
        logger.setLevel(levelBefore);
    }

    private List<String> warnings() {
        return appender.list
                       .stream()
                       .filter(event -> event.getLevel() == Level.WARN)
                       .map(ILoggingEvent::getFormattedMessage)
                       .toList();
    }

    @Nested
    @DisplayName("given an optional attribute that the configuration sets")
    class Configured {
        @Test
        public void itGivesTheValue() throws ReflectiveOperationException {
            // given
            final EAttribute attribute = optionalRate(null);
            final EObject configuration = EcoreUtil.create(eClass);
            configuration.eSet(attribute, 0.25);
            final AttributeHelper helper = helper();

            // when
            final Double rate = helper.lookupOptional(configuration, "rate");

            // then
            Assertions.assertEquals(0.25, rate);
        }
    }

    @Nested
    @DisplayName("given an optional attribute with a default that the configuration leaves out")
    class DefaultLeftOut {
        @Test
        public void itGivesTheDefault() throws ReflectiveOperationException {
            // given
            optionalRate("2.5");
            final EObject configuration = EcoreUtil.create(eClass);
            final AttributeHelper helper = helper();

            // when
            final Double rate = helper.lookupOptional(configuration, "rate");

            // then
            Assertions.assertEquals(2.5, rate);
        }
    }

    @Nested
    @DisplayName("given an optional attribute without default that the configuration leaves out")
    class LeftOut {
        @Test
        public void itGivesNullWithoutAWarning() throws ReflectiveOperationException {
            // given
            optionalRate(null);
            final EObject configuration = EcoreUtil.create(eClass);
            final AttributeHelper helper = helper();

            // when
            final Double rate = helper.lookupOptional(configuration, "rate");

            // then
            final List<String> none = List.of();
            Assertions.assertNull(rate);
            Assertions.assertEquals(none, warnings());
        }
    }
}
