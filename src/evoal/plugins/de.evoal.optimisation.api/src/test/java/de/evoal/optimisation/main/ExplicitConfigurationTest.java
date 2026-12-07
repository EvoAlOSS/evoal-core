package de.evoal.optimisation.main;

import java.lang.reflect.Field;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;
import org.mockito.invocation.InvocationOnMock;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.model.base.definitions.AttributeDefinition;
import de.evoal.languages.model.base.definitions.ClassDefinition;
import de.evoal.languages.model.dl.DefinitionModule;

import de.evoal.optimisation.api.checks.AbstractCandidateCheck;
import de.evoal.optimisation.main.checks.MaximumAgeCheck;

/**
 * The core types state every mapping (#311): a required attribute has neither a default nor
 *   is it optional, so a configuration that leaves it out is rejected at start with the name
 *   of the attribute. A default is stated in the DL.
 */
class ExplicitConfigurationTest {
    private static final DefinitionModule MODULE = LanguageHelper.loadFromClasspath("de/evoal/optimisation/core.dl");

    private static ClassDefinition type(final String name) {
        return MODULE.getTypes()
                     .stream()
                     .filter(type -> name.equals(type.getName()))
                     .findFirst()
                     .orElseThrow(() -> new AssertionError("The DL has no type '" + name + "'."));
    }

    private static AttributeDefinition attribute(final String type, final String attribute) {
        final AttributeDefinition definition = type(type).findAttribute(attribute);
        Assertions.assertNotNull(definition, "'" + type + "' has no attribute '" + attribute + "'.");

        return definition;
    }

    private static void required(final String type, final String attribute) {
        final AttributeDefinition definition = attribute(type, attribute);

        Assertions.assertFalse(definition.isOptional(), "'" + attribute + "' of '" + type + "' is optional.");
        Assertions.assertNull(definition.getInitialisation(), "'" + attribute + "' of '" + type + "' has a default.");
    }

    @Test
    void theCriteriaOfTheStoppingCriteriaWritersAreRequired() {
        required("stopping-criteria-per-iteration", "criteria");
        required("stopping-criteria-per-individual", "criteria");
    }

    @Test
    void theWeightsOfTheWeightedSumAreRequired() {
        required("weighted-sum", "weights");
    }

    @Test
    void theWeightsAndTheReferencePointOfTheTchebycheffScalarisationAreRequired() {
        required("tchebycheff", "weights");
        required("tchebycheff", "reference-point");
        required("augmented-tchebycheff", "augmentation");
    }

    @Test
    void givenCandidatesComeEitherFromTheListOrFromAFile() {
        required("specify-candidates", "candidate-list");
        Assertions.assertNull(type("specify-candidates").findAttribute("candidate-file"));

        required("candidates-from-file", "candidate-file");
        Assertions.assertNull(type("candidates-from-file").findAttribute("candidate-list"));
    }

    @Nested
    @DisplayName("given the definitions of the checks and the stopping criteria")
    class ChecksAndStoppingCriteria {
        @Test
        void everyCheckStatesItsReplacementSource() {
            // then
            required("candidate-check", "replacement-source");
            required("maximum-age", "replacement-source");
        }

        @Test
        void theIterationCountStatesItsMaximum() {
            // then
            required("iteration-count", "maximum-iterations");
        }

        @Test
        void theStagnationStatesItsMeasure() {
            // then
            required("stagnation", "measure");
        }
    }

    @Nested
    @DisplayName("given a 'maximum-age' check with the reaction 'warn' and without a 'replacement-source'")
    class WarnCheckWithoutReplacementSource {
        private final AttributeEvaluator evaluator = new AttributeEvaluator();

        private final AttributeHelper helper = Mockito.mock(AttributeHelper.class);

        private final MaximumAgeCheck check = new MaximumAgeCheck();

        private EObject configuration;

        @BeforeEach
        void configureTheCheck() throws Exception {
            final DynamicEClassProvider dynamicClasses = new DynamicEClassProvider();
            final ClassDefinition maximumAge = type("maximum-age");
            final EClass checkClass = dynamicClasses.toEClass(maximumAge);
            configuration = EcoreUtil.create(checkClass);

            final EStructuralFeature reaction = checkClass.getEStructuralFeature("reaction");
            final EEnum reactions = (EEnum) reaction.getEType();
            final EEnumLiteral warn = reactions.getEEnumLiteral("warn");
            configuration.eSet(reaction, warn);

            final EStructuralFeature iterations = checkClass.getEStructuralFeature("iterations");
            configuration.eSet(iterations, 3);

            Mockito.when(helper.lookup(Mockito.eq(configuration), Mockito.anyString()))
                   .thenAnswer(this::readAttribute);

            final Field helperField = AbstractCandidateCheck.class.getDeclaredField("helper");
            helperField.setAccessible(true);
            helperField.set(check, helper);
        }

        /**
         * Reads the attribute of the configuration as {@link AttributeHelper#lookup} does for a
         *   path of one attribute.
         */
        private Object readAttribute(final InvocationOnMock invocation) {
            final String name = invocation.getArgument(1);
            final EStructuralFeature feature = configuration.eClass().getEStructuralFeature(name);
            final EClassifier type = feature.getEType();

            return evaluator.attributeToJava(configuration, name, type);
        }

        @Test
        void theCheckIsRejectedWithTheNameOfTheAttribute() {
            // when
            final IllegalStateException exception = Assertions.assertThrows(IllegalStateException.class,
                                                                            () -> check.init(configuration));

            // then
            Assertions.assertEquals("No value for attribute 'replacement-source' of 'maximum-age'. "
                                    + "Please check your configuration.",
                                    exception.getMessage());
        }
    }
}
