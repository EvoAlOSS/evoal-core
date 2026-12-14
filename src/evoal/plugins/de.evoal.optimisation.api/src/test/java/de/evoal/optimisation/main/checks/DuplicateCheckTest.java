package de.evoal.optimisation.main.checks;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.optimisation.EnumSpaces;
import de.evoal.optimisation.api.builder.ModelTrees;
import de.evoal.optimisation.api.checks.CandidateCheck;
import de.evoal.optimisation.api.checks.CandidateCheckProducer;
import de.evoal.optimisation.api.checks.CheckPoint;
import de.evoal.optimisation.api.checks.CheckReaction;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.Lineage;

/**
 * Which candidates are equal for the {@link DuplicateCheck}. The reactions are tested in
 *   {@link de.evoal.optimisation.api.checks.CheckStepsTest}.
 */
public class DuplicateCheckTest {
    private final DuplicateCheck check = new DuplicateCheck(CheckReaction.RESAMPLE, 10);

    private void assertDifferent(final TypedEObject first, final TypedEObject second) {
        final Optional<String> failure = failureOf(first, second);
        final Optional<String> passed = Optional.empty();

        Assertions.assertEquals(passed, failure);
    }

    private void assertEqual(final TypedEObject first, final TypedEObject second) {
        final Optional<String> failure = failureOf(first, second);
        final Optional<String> expected = Optional.of("another candidate has the same values");

        Assertions.assertEquals(expected, failure);
    }

    /**
     * @return Why a candidate with the first input fails if a candidate with the second one exists.
     */
    private Optional<String> failureOf(final TypedEObject first, final TypedEObject second) {
        final Candidate candidate = new Candidate(first, Lineage.NONE);
        final Candidate other = new Candidate(second, Lineage.NONE);
        final List<Candidate> others = List.of(other);

        return check.test(candidate, others);
    }

    @Nested
    @DisplayName("given a search space with two numbers")
    class Numbers {
        private final EAttribute n = attribute("n", EcorePackage.Literals.EINT);

        private final EAttribute x = attribute("x", EcorePackage.Literals.EDOUBLE);

        private final Space space = spaceOf(x, n);

        @Test
        public void aCandidateIsComparedWithAllOthers() {
            // given
            final Candidate candidate = candidate(1.0, 1);
            final Candidate different = candidate(2.0, 1);
            final Candidate equal = candidate(1.0, 1);
            final List<Candidate> withoutDuplicate = List.of(different);
            final List<Candidate> withDuplicate = List.of(different, equal);
            final List<Candidate> none = List.of();

            // when
            final boolean passesWithoutDuplicate = check.test(candidate, withoutDuplicate).isEmpty();
            final boolean passesWithDuplicate = check.test(candidate, withDuplicate).isEmpty();
            final boolean passesAlone = check.test(candidate, none).isEmpty();

            // then
            Assertions.assertTrue(passesWithoutDuplicate);
            Assertions.assertFalse(passesWithDuplicate);
            Assertions.assertTrue(passesAlone);
        }

        private EAttribute attribute(final String name, final EClassifier type) {
            final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
            attribute.setName(name);
            attribute.setEType(type);

            return attribute;
        }

        private Candidate candidate(final double valueOfX, final int valueOfN) {
            final TypedEObject input = input(valueOfX, valueOfN);

            return new Candidate(input, Lineage.NONE);
        }

        @Test
        public void equalNumbersAreEqual() {
            // given
            final TypedEObject first = input(0.1, 3);
            final TypedEObject second = input(0.1, 3);

            // then
            assertEqual(first, second);
        }

        private TypedEObject input(final double valueOfX, final int valueOfN) {
            final TypedEObject input = space.newEObject();
            input.eSet(x, valueOfX);
            input.eSet(n, valueOfN);

            return input;
        }

        @Test
        public void notANumberEqualsItselfAndTheZerosDiffer() {
            // given
            final TypedEObject notANumber = input(Double.NaN, 1);
            final TypedEObject otherNotANumber = input(Double.NaN, 1);
            final TypedEObject positiveZero = input(0.0, 1);
            final TypedEObject negativeZero = input(-0.0, 1);

            // then
            assertEqual(notANumber, otherNotANumber);
            assertDifferent(positiveZero, negativeZero);
        }

        @Test
        public void oneDifferentNumberIsEnough() {
            // given
            final TypedEObject first = input(0.1, 3);
            final double nextDouble = Math.nextUp(0.1);
            final TypedEObject otherX = input(nextDouble, 3);
            final TypedEObject otherN = input(0.1, 4);

            // then: there is no tolerance
            assertDifferent(first, otherX);
            assertDifferent(first, otherN);
        }

        @Test
        public void valuesWithTheSameHashAreCompared() {
            // given: the hash of a double combines its halves with exclusive or, so a value and the one with
            // swapped halves have the same hash
            final double value = Double.longBitsToDouble(0x3ff00000_40000000L);
            final double swapped = Double.longBitsToDouble(0x40000000_3ff00000L);
            final TypedEObject first = input(value, 1);
            final TypedEObject second = input(swapped, 1);

            // when
            final int hashOfFirst = ModelTrees.hash(first);
            final int hashOfSecond = ModelTrees.hash(second);

            // then
            Assertions.assertEquals(hashOfFirst, hashOfSecond);
            assertDifferent(first, second);
        }
    }

    @Nested
    @DisplayName("given a search space with two enums")
    class Enums {
        private final EnumSpaces spaces = new EnumSpaces();

        @Test
        public void theLiteralsOfAllEnumsAreCompared() {
            // given
            final TypedEObject first = spaces.row("red", "small");
            final TypedEObject equal = spaces.row("red", "small");
            final TypedEObject different = spaces.row("red", "medium");

            // then
            assertEqual(first, equal);
            assertDifferent(first, different);
        }
    }

    @Nested
    @DisplayName("given a search space with an expression and a policy")
    class Models {
        private final DynamicEClassProvider dynamicClasses = new DynamicEClassProvider();

        private final DefinitionModule expressions =
                LanguageHelper.loadFromClasspath("de/evoal/optimisation/test/models/expressions.dl");

        private final EReference expression = modelOf("expression", expressions, "term");

        private final DefinitionModule policies =
                LanguageHelper.loadFromClasspath("de/evoal/optimisation/test/models/policy.dl");

        private final EReference policy = modelOf("policy", policies, "policy");

        private final Space space = spaceOf(expression, policy);

        @Test
        public void anUnsetOptionalAttributeDiffersFromEveryValue() {
            // given
            final EObject withoutWeight = object(expressions, "labelled");
            final EObject withWeight = object(expressions, "labelled", "weight", 5);
            final EObject withZeroWeight = object(expressions, "labelled", "weight", 0);
            final TypedEObject without = input(withoutWeight, null);
            final TypedEObject with = input(withWeight, null);
            final TypedEObject withZero = input(withZeroWeight, null);

            // then
            assertDifferent(without, with);
            assertDifferent(without, withZero);
        }

        private EClass classOf(final DefinitionModule module, final String name) {
            final ClassDefinition type = module.getTypes()
                                               .stream()
                                               .filter(definition -> name.equals(definition.getName()))
                                               .findFirst()
                                               .orElseThrow();

            return dynamicClasses.toEClass(type);
        }

        private EObject constant(final double value) {
            return object(expressions, "constant", "value", value);
        }

        /**
         * @return A candidate with copies of the models, {@code null} for no model.
         */
        private TypedEObject input(final EObject valueOfExpression, final EObject valueOfPolicy) {
            final TypedEObject input = space.newEObject();
            if(valueOfExpression != null) {
                final EObject copy = EcoreUtil.copy(valueOfExpression);
                input.eSet(expression, copy);
            }
            if(valueOfPolicy != null) {
                final EObject copy = EcoreUtil.copy(valueOfPolicy);
                input.eSet(policy, copy);
            }

            return input;
        }

        private EReference modelOf(final String name, final DefinitionModule module, final String type) {
            final EClass eClass = classOf(module, type);
            final EReference reference = EcoreFactory.eINSTANCE.createEReference();
            reference.setName(name);
            reference.setContainment(true);
            reference.setEType(eClass);

            return reference;
        }

        @Test
        public void modelsWithTheSameTreeAreEqual() {
            // given
            final EObject firstSum = sum(constant(0.5), constant(0.25));
            final EObject secondSum = sum(constant(0.5), constant(0.25));
            final TypedEObject first = input(firstSum, null);
            final TypedEObject second = input(secondSum, null);

            // then
            assertEqual(first, second);
        }

        /**
         * @return An object of the type with the values, pairs of name and value.
         */
        private EObject object(final DefinitionModule module, final String type, final Object... values) {
            final EClass eClass = classOf(module, type);
            final EObject object = EcoreUtil.create(eClass);
            for(int i = 0; i + 1 < values.length; i += 2) {
                final EStructuralFeature feature = eClass.getEStructuralFeature((String) values[i]);
                object.eSet(feature, values[i + 1]);
            }

            return object;
        }

        @Test
        public void oneDifferentModelIsEnough() {
            // given
            final EObject sum = sum(constant(0.5), constant(0.25));
            final EObject firstPolicy = object(policies, "policy", "action", 1);
            final EObject secondPolicy = object(policies, "policy", "action", 2);
            final TypedEObject first = input(sum, firstPolicy);
            final TypedEObject second = input(sum, secondPolicy);

            // then
            assertDifferent(first, second);
        }

        @Test
        public void oneDifferentValueOrTypeIsEnough() {
            // given
            final EObject sum = sum(constant(0.5), constant(0.25));
            final EObject otherValue = sum(constant(0.5), constant(0.75));
            final EObject variable = object(expressions, "variable", "index", 1);
            final EObject otherType = sum(constant(0.5), variable);
            final TypedEObject first = input(sum, null);
            final TypedEObject withOtherValue = input(otherValue, null);
            final TypedEObject withOtherType = input(otherType, null);

            // then
            assertDifferent(first, withOtherValue);
            assertDifferent(first, withOtherType);
        }

        private EObject sum(final EObject left, final EObject right) {
            return object(expressions, "plus", "left", left, "right", right);
        }

        @Test
        public void theOrderOfAnArrayCounts() {
            // given
            final EObject firstEntry = object(policies, "Entry", "action", 1);
            final EObject secondEntry = object(policies, "Entry", "action", 2);
            final EObject ordered = object(policies, "policy", "entries", List.of(firstEntry, secondEntry));
            final TypedEObject first = input(null, ordered);
            final TypedEObject equal = input(null, ordered);
            final EObject reversed = object(policies, "policy", "entries", List.of(secondEntry, firstEntry));
            final TypedEObject second = input(null, reversed);

            // then
            assertEqual(first, equal);
            assertDifferent(first, second);
        }
    }

    @Nested
    @DisplayName("given the configuration of the check")
    class Configuration {
        private final Set<CheckPoint> points = Set.of(CheckPoint.NEW_CANDIDATES);

        @Test
        public void repairIsRejected() {
            // given
            final List<CandidateCheck> checks = List.of(new DuplicateCheck(CheckReaction.REPAIR, 10));

            // when
            final Executable validation = () -> CandidateCheckProducer.validate(checks, points, true, "algorithm");

            // then
            Assertions.assertThrows(InitializationException.class, validation);
        }

        @Test
        public void theOtherReactionsAreSupported() {
            // given
            final List<CandidateCheck> checks = List.of(new DuplicateCheck(CheckReaction.WARN, 10),
                                                        new DuplicateCheck(CheckReaction.REPLACE, 10),
                                                        new DuplicateCheck(CheckReaction.RESAMPLE, 10));

            // when
            final Executable validation = () -> CandidateCheckProducer.validate(checks, points, true, "algorithm");

            // then
            Assertions.assertDoesNotThrow(validation);
        }

        @Test
        public void theTestWithoutOtherCandidatesIsRejected() {
            // given
            final EnumSpaces spaces = new EnumSpaces();
            final TypedEObject input = spaces.row("red", "small");
            final Candidate candidate = new Candidate(input, Lineage.NONE);

            // when
            final Executable test = () -> check.test(candidate);

            // then
            Assertions.assertThrows(UnsupportedOperationException.class, test);
        }
    }

    private static Space spaceOf(final EStructuralFeature... features) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers().add(eClass);
        for(final EStructuralFeature feature : features) {
            eClass.getEStructuralFeatures().add(feature);
        }

        return new Space(eClass);
    }
}
