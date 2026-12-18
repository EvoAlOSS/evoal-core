package de.evoal.core.api.languages;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.interpreter.ConstantEvaluator;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.dl.DefinitionModule;

/**
 * Tests how the languages parse and compute arithmetic (#332). Numbers have no sign of their
 *   own, so {@code 4-1} is a subtraction, an operator may repeat, {@code /} divides as reals and
 *   array elements are expressions.
 */
public class ExpressionArithmeticTest {
    private static Object evaluate(final String expression) {
        return new ConstantEvaluator().doSwitch(parse(expression));
    }

    /**
     * @return The value of the constant {@code 'c'} of the DL text, whose value is the expression:
     *   a real, or an array of reals for an expression in brackets. The text declares the function
     *   {@code 'range'}.
     */
    private static Expression parse(final String expression) {
        final String type = expression.startsWith("[") ? "array real" : "real";
        final String text = """
                module test {
                    def real 'range'(real 'lower', real 'upper');

                    const %s 'c' := %s;
                }
                """.formatted(type, expression);
        final DefinitionModule module = LanguageHelper.parse("test.dl", text);

        return module.getConstants()
                     .getFirst()
                     .getValue();
    }

    @Nested
    @DisplayName("given an arithmetic expression")
    public class GivenAnArithmeticExpression {
        @Test
        public void aDivisionOfIntegersIsAReal() {
            // when, then
            Assertions.assertEquals(0.2, evaluate("1 / 5"));
            Assertions.assertEquals(5.0, evaluate("10 / 2"));
        }

        @Test
        public void aNegativeNumberIsAUnaryMinus() {
            // when, then
            Assertions.assertEquals(-4, evaluate("-4"));
            Assertions.assertEquals(-4, evaluate("- 4"));
            Assertions.assertEquals(-5.12, evaluate("-5.12"));
            Assertions.assertEquals(7, evaluate("4 - -3"));
        }

        @Test
        public void theSignOfANegativeExponentStaysPartOfTheNumber() {
            // when, then
            Assertions.assertEquals(1.0e-4, evaluate("1.0e-4"));
            Assertions.assertEquals(-2.0e-4, evaluate("-2e-4"));
        }

        @Test
        public void everyOperationOfARepeatedOperatorIsKept() {
            // when, then
            Assertions.assertEquals(5, evaluate("10 - 3 - 2"));
            Assertions.assertEquals(40, evaluate("2 * 5 * 4"));
            Assertions.assertEquals(0.9, (Double) evaluate("0.5 + 0.2 + 0.2"), 1.0e-12);
            Assertions.assertEquals(4, evaluate("- - 4"));
        }

        @Test
        public void aSubtractionWithoutSpacesIsStillASubtraction() {
            // when, then
            Assertions.assertEquals(3, evaluate("4-1"));
            Assertions.assertEquals(3, evaluate("4 - 1"));
            Assertions.assertEquals(2.5, evaluate("4.0-1.5"));
        }

        @Test
        public void theElementsOfAnArrayAreExpressions() {
            // when, then
            Assertions.assertEquals(List.of(-1, 2), evaluate("[-1, 2]"));
            Assertions.assertEquals(List.of(-10.0, 0.0), evaluate("[-10.00, 0.0]"));
            Assertions.assertEquals(List.of(2, 6, 0.5), evaluate("[1 + 1, 2 * 3, 1 / 2]"));
        }
    }

    @Nested
    @DisplayName("given a call with negative arguments")
    public class GivenACallWithNegativeArguments {
        @Test
        public void theCallParsesWithoutSyntaxErrors() {
            // when, then
            // only parsed: the function has no implementation here
            parse("'range'(-5.12, -3.00)");
        }
    }
}
