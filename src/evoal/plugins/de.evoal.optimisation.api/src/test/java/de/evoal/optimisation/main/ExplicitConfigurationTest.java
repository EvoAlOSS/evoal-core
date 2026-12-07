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
import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;

import de.evoal.optimisation.api.checks.AbstractCandidateCheck;
import de.evoal.optimisation.main.checks.MaximumAgeCheck;

/**
 * The core types state every mapping (#311): a required attribute has neither a default nor
 *   is it optional, so a configuration that leaves it out is rejected at start with the name
 *   of the attribute. A default is stated in the DL.
 */
public class ExplicitConfigurationTest {
    private static final DefinitionModule MODULE = LanguageHelper.loadFromClasspath("de/evoal/optimisation/core.dl");

    /**
     * Asserts that the type has the attribute and that it is neither optional nor has a default.
     */
    private static void assertRequired(final ClassDefinition type, final String attribute) {
        final String typeName = type.getName();
        final AttributeDefinition definition = type.findAttribute(attribute);
        Assertions.assertNotNull(definition, "'" + typeName + "' has no attribute '" + attribute + "'.");

        final boolean isOptional = definition.isOptional();
        final Object initialisation = definition.getInitialisation();
        Assertions.assertFalse(isOptional, "'" + attribute + "' of '" + typeName + "' is optional.");
        Assertions.assertNull(initialisation, "'" + attribute + "' of '" + typeName + "' has a default.");
    }

    private static ClassDefinition type(final String name) {
        return MODULE.getTypes()
                     .stream()
                     .filter(type -> name.equals(type.getName()))
                     .findFirst()
                     .orElseThrow(() -> new AssertionError("The DL has no type '" + name + "'."));
    }

    @Nested
    @DisplayName("given the definitions of the writers, the scalarisations and the initial candidates")
    class WritersScalarisationsAndInitialCandidates {
        @Test
        public void givenCandidatesComeEitherFromTheListOrFromAFile() {
            // when
            final ClassDefinition specified = type("specify-candidates");
            final ClassDefinition fromFile = type("candidates-from-file");

            // then
            assertRequired(specified, "candidate-list");
            final AttributeDefinition fileOfSpecified = specified.findAttribute("candidate-file");
            Assertions.assertNull(fileOfSpecified);

            assertRequired(fromFile, "candidate-file");
            final AttributeDefinition listOfFromFile = fromFile.findAttribute("candidate-list");
            Assertions.assertNull(listOfFromFile);
        }

        @Test
        public void theCriteriaOfTheStoppingCriteriaWritersAreRequired() {
            // when
            final ClassDefinition perIteration = type("stopping-criteria-per-iteration");
            final ClassDefinition perIndividual = type("stopping-criteria-per-individual");

            // then
            assertRequired(perIteration, "criteria");
            assertRequired(perIndividual, "criteria");
        }

        @Test
        public void theWeightsAndTheReferencePointOfTheTchebycheffScalarisationAreRequired() {
            // when
            final ClassDefinition tchebycheff = type("tchebycheff");
            final ClassDefinition augmentedTchebycheff = type("augmented-tchebycheff");

            // then
            assertRequired(tchebycheff, "weights");
            assertRequired(tchebycheff, "reference-point");
            assertRequired(augmentedTchebycheff, "augmentation");
        }

        @Test
        public void theWeightsOfTheWeightedSumAreRequired() {
            // when
            final ClassDefinition weightedSum = type("weighted-sum");

            // then
            assertRequired(weightedSum, "weights");
        }
    }

    @Nested
    @DisplayName("given the definitions of the checks and the stopping criteria")
    class ChecksAndStoppingCriteria {
        @Test
        public void everyCheckStatesItsReplacementSource() {
            // when
            final ClassDefinition candidateCheck = type("candidate-check");
            final ClassDefinition maximumAge = type("maximum-age");

            // then
            assertRequired(candidateCheck, "replacement-source");
            assertRequired(maximumAge, "replacement-source");
        }

        @Test
        public void theIterationCountStatesItsMaximum() {
            // when
            final ClassDefinition iterationCount = type("iteration-count");

            // then
            assertRequired(iterationCount, "maximum-iterations");
        }

        @Test
        public void theStagnationStatesItsMeasure() {
            // when
            final ClassDefinition stagnation = type("stagnation");

            // then
            assertRequired(stagnation, "measure");
        }
    }

    @Nested
    @DisplayName("given a 'maximum-age' check with the reaction 'warn' and without a 'replacement-source'")
    class WarnCheckWithoutReplacementSource {
        private final MaximumAgeCheck check = new MaximumAgeCheck();

        private EObject configuration;

        private final AttributeEvaluator evaluator = new AttributeEvaluator();

        private final AttributeHelper helper = Mockito.mock(AttributeHelper.class);

        @BeforeEach
        public void configureTheCheck() throws Exception {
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
        public void theCheckIsRejectedWithTheNameOfTheAttribute() {
            // when
            final IllegalStateException exception = Assertions.assertThrows(IllegalStateException.class,
                                                                            () -> check.init(configuration));

            // then
            final String message = exception.getMessage();
            Assertions.assertEquals("No value for attribute 'replacement-source' of 'maximum-age'. "
                                    + "Please check your configuration.",
                                    message);
        }
    }
}
