package de.evoal.optimisation.gp.main;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.optimisation.api.checks.CheckPoint;
import de.evoal.optimisation.api.checks.CheckReaction;
import de.evoal.optimisation.api.models.AttributeNames;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.Lineage;

import de.evoal.optimisation.gp.Expressions;

/**
 * {@code 'uses-variable'} on expressions of the variables of the inputs x0 and x1 and the
 *   constant c.
 */
public class UsesVariableCheckTest {
    private final Expressions expressions = new Expressions("de/evoal/optimisation/gp/test/terms.dl");

    /**
     * The classes of the expressions.
     */
    private final DynamicEClassProvider classes = expressions.dynamicClasses();

    private final EReference function = EcoreFactory.eINSTANCE.createEReference();

    private final Space space;

    public UsesVariableCheckTest() {
        final EClass search = EcoreFactory.eINSTANCE.createEClass();
        final EClass expression = expressions.library("expression");
        function.setName("f");
        function.setContainment(true);
        function.setEType(expression);
        search.getEStructuralFeatures().add(function);
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(search);
        space = new Space(search);
    }

    private Candidate candidate(final EObject root) {
        final TypedEObject input = space.newEObject();
        input.eSet(function, root);

        return new Candidate(input, Lineage.NONE);
    }

    @Nested
    @DisplayName("given a problem whose inputs are x0 and x1")
    class GivenTwoInputs {
        /**
         * The names of a run whose problem gives the inputs x0 and x1.
         */
        private final AttributeNames names;

        GivenTwoInputs() {
            final EReference inputs = expressions.structuredData("inputs", "test-inputs");
            final EObject problemData = expressions.symbolicRegression("inputs", inputs);
            names = expressions.namesOf(problemData);
        }

        @Test
        public void aConstantExpressionFails() {
            // given
            final UsesVariableCheck check = check(CheckReaction.RESAMPLE, 1);
            final EObject one = expressions.constant("c", 1.0);
            final EObject two = expressions.constant("c", 2.0);
            final EObject constant = expressions.function("plus", one, two);
            final Candidate candidate = candidate(constant);

            // when
            final Optional<String> failure = check.test(candidate);

            // then
            final Optional<String> expected = Optional.of("the expression 'f' uses 0 different inputs, at least 1 "
                                                          + "are required");
            Assertions.assertEquals(expected, failure);
        }

        @Test
        public void aCountAboveTheNumberOfInputsIsRejected() {
            // given
            final UsesVariableCheck check = check(CheckReaction.RESAMPLE, 3);

            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                                                                      () -> check.requireReachableCount(classes));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The 'count' of 'uses-variable' is 3, but the expressions of 'f' have only 2 "
                                    + "inputs (x0, x1), so no expression could pass the check.", message);
        }

        @Test
        public void anInputUsedTwiceIsCountedOnce() {
            // given
            final UsesVariableCheck one = check(CheckReaction.WARN, 1);
            final UsesVariableCheck two = check(CheckReaction.WARN, 2);
            final EObject left = expressions.variable("x0");
            final EObject right = expressions.variable("x0");
            final EObject square = expressions.function("multiply", left, right);
            final Candidate candidate = candidate(square);

            // when
            final Optional<String> withOne = one.test(candidate);
            final Optional<String> withTwo = two.test(candidate);

            // then
            final Optional<String> expected = Optional.of("the expression 'f' uses 1 different inputs, at least 2 "
                                                          + "are required");
            final boolean passesWithOne = withOne.isEmpty();
            Assertions.assertTrue(passesWithOne);
            Assertions.assertEquals(expected, withTwo);
        }

        /**
         * @return The check of the function with the names of the run.
         */
        private UsesVariableCheck check(final CheckReaction reaction, final int count) {
            return new UsesVariableCheck(reaction, function, count, names);
        }

        @Test
        public void theCheckTestsNewCandidatesWithoutRepair() {
            // given
            final UsesVariableCheck check = check(CheckReaction.WARN, 1);

            // when
            final CheckPoint checkPoint = check.checkPoint();
            final Set<CheckReaction> reactions = check.supportedReactions();
            final boolean hasRepair = check.repair()
                                           .isPresent();

            // then
            final Set<CheckReaction> expected = EnumSet.of(CheckReaction.WARN, CheckReaction.REPLACE,
                                                           CheckReaction.RESAMPLE);
            Assertions.assertEquals(CheckPoint.NEW_CANDIDATES, checkPoint);
            Assertions.assertEquals(expected, reactions);
            Assertions.assertFalse(hasRepair);
        }

        @Test
        public void theInputsOfTheExpressionsAreTheInputsOfTheProblem() throws InitializationException {
            // given
            final UsesVariableCheck check = check(CheckReaction.WARN, 2);

            // when
            final Set<String> inputs = check.inputsOf(classes);

            // then
            final Set<String> expected = Set.of("x0", "x1");
            Assertions.assertEquals(expected, inputs);
            Assertions.assertDoesNotThrow(() -> check.requireReachableCount(classes));
        }

        @Test
        public void theRootCounts() {
            // given
            final UsesVariableCheck check = check(CheckReaction.WARN, 1);
            final EObject x1 = expressions.variable("x1");
            final Candidate candidate = candidate(x1);

            // when
            final Optional<String> failure = check.test(candidate);

            // then
            final boolean passes = failure.isEmpty();
            Assertions.assertTrue(passes);
        }

        @Test
        public void twoInputsPassACountOfTwo() {
            // given
            final UsesVariableCheck check = check(CheckReaction.WARN, 2);
            final EObject x0 = expressions.variable("x0");
            final EObject x1 = expressions.variable("x1");
            final EObject sum = expressions.function("plus", x0, x1);
            final Candidate candidate = candidate(sum);

            // when
            final Optional<String> failure = check.test(candidate);

            // then
            final boolean passes = failure.isEmpty();
            Assertions.assertTrue(passes);
        }
    }

    @Nested
    @DisplayName("given a problem without data")
    class GivenNoProblemData {
        @Test
        public void theCountIsRejected() {
            // given
            final AttributeNames names = expressions.namesOf(null);
            final UsesVariableCheck check = new UsesVariableCheck(CheckReaction.RESAMPLE, function, 1, names);

            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                                                                      () -> check.requireReachableCount(classes));

            // then
            final String message = e.getMessage();
            final boolean namesTheMissingInputs = message.startsWith("The inputs of the expressions of 'f' are "
                                                                     + "unknown: 'input' names attributes of 'inputs' "
                                                                     + "of the problem data, but");
            Assertions.assertTrue(namesTheMissingInputs, message);
        }
    }
}
