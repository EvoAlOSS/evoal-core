package de.evoal.core.main.validation.constraints;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.languages.interpreter.ConstantEvaluator;
import de.evoal.languages.v202704.base.definitions.ConstantDefinition;
import de.evoal.languages.v202704.base.definitions.DefinitionsFactory;
import de.evoal.languages.v202704.base.expressions.AddOrSubtractOperator;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.MultiplyDivideModuloOperator;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;

import de.evoal.core.api.validation.constraints.ConstraintCheck;

import static de.evoal.core.main.validation.constraints.Expressions.integer;
import static de.evoal.core.main.validation.constraints.Expressions.product;
import static de.evoal.core.main.validation.constraints.Expressions.real;
import static de.evoal.core.main.validation.constraints.Expressions.term;
import static de.evoal.core.main.validation.constraints.Expressions.unary;

/**
 * Tests the checks on values as the {@link de.evoal.core.main.validation.ConstraintValidator}
 *   computes them ({@link ConstantEvaluator}): formulas are evaluated, not read from their
 *   leftmost literal.
 */
public class ComputedValuesTest {
    private static ConstraintCheck check(final BoundaryChecker checker, final Expression value) {
        return checker.check(new ConstantEvaluator().doSwitch(value));
    }

    @Nested
    @DisplayName("given a formula as value")
    public class GivenAFormula {
        @Test
        public void theResultOfADivisionIsChecked() {
            // given
            // 2.0 / 4.0 = 0.5 (the former checker read 2.0)
            final Expression half = product(real(2.0), MultiplyDivideModuloOperator.DIVIDE, real(4.0));
            final UpperBoundaryChecker aboveHalf = new UpperBoundaryChecker(1.0, true);
            final UpperBoundaryChecker belowHalf = new UpperBoundaryChecker(0.4, true);

            // when
            final ConstraintCheck aboveHalfCheck = check(aboveHalf, half);
            final ConstraintCheck belowHalfCheck = check(belowHalf, half);

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, aboveHalfCheck);
            Assertions.assertInstanceOf(ConstraintCheck.Violated.class, belowHalfCheck);
        }

        @Test
        public void theRealResultOfAnIntegerDivisionIsChecked() {
            // given
            // 1 / 5 = 0.2, also with integers (#332), so an exclusive lower bound of 0 accepts it
            final Expression fifth = product(integer(1), MultiplyDivideModuloOperator.DIVIDE, integer(5));
            final LowerBoundaryChecker positive = new LowerBoundaryChecker(0.0, false);
            final UpperBoundaryChecker belowFifth = new UpperBoundaryChecker(0.1, true);

            // when
            final ConstraintCheck positiveCheck = check(positive, fifth);
            final ConstraintCheck belowFifthCheck = check(belowFifth, fifth);

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, positiveCheck);
            Assertions.assertInstanceOf(ConstraintCheck.Violated.class, belowFifthCheck);
        }

        @Test
        public void aNegatedValueKeepsItsSign() {
            // given
            // - 0.5 (the former checker read 0.5)
            final Expression negative = term(unary(real(0.5), AddOrSubtractOperator.SUBTRACT));
            final LowerBoundaryChecker nonNegative = new LowerBoundaryChecker(0.0, true);

            // when
            final ConstraintCheck check = check(nonNegative, negative);

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Violated.class, check);
        }

        @Test
        public void aSmallFractionIsAccepted() {
            // given
            // 1.0 / 30.0, as in the regressions
            final Expression fraction = product(real(1.0), MultiplyDivideModuloOperator.DIVIDE, real(30.0));
            final LowerBoundaryChecker positive = new LowerBoundaryChecker(0.0, false);

            // when
            final ConstraintCheck check = check(positive, fraction);

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, check);
        }
    }

    @Nested
    @DisplayName("given a reference to a constant as value")
    public class GivenAConstantReference {
        @Test
        public void theValueOfTheConstantIsChecked() {
            // given
            final ConstantDefinition constant = DefinitionsFactory.eINSTANCE.createConstantDefinition();
            constant.setName("rate");
            constant.setValue(term(real(1.5)));

            final ValueDefinitionReference reference = ExpressionsFactory.eINSTANCE.createValueDefinitionReference();
            reference.setDefinition(constant);

            final Expression value = term(reference);
            final UpperBoundaryChecker atMostOne = new UpperBoundaryChecker(1.0, true);

            // when
            final ConstraintCheck check = check(atMostOne, value);

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Violated.class, check);
        }
    }
}
