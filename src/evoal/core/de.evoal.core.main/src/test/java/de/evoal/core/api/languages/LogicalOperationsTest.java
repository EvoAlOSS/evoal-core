package de.evoal.core.api.languages;

import java.math.BigDecimal;
import java.math.BigInteger;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.interpreter.ConstantEvaluator;
import de.evoal.languages.interpreter.LogicalOperations;
import de.evoal.languages.interpreter.NonBooleanOperandException;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.dl.DefinitionModule;

import de.evoal.core.api.dynamic.ValueConverter;

/**
 * Tests the logical operators and the equality of expressions (#404) in both evaluators, the
 *   languages' {@link ConstantEvaluator} and core's {@link ValueConverter}, which share
 *   {@link LogicalOperations}: {@code XOR} is true for an odd number of true operands, numbers
 *   are equal by value, and the logical operators reject a missing value. {@code evoal-lang}
 *   rejects operands that are not boolean before the run.
 */
public class LogicalOperationsTest {
    /**
     * @return The value of the expression, which both evaluators have to agree on.
     */
    private static Object evaluate(final String expression) {
        final Expression parsed = parse(expression);
        final Object interpreted = new ConstantEvaluator().doSwitch(parsed);
        final Object converted = new ValueConverter().doSwitch(parsed);

        Assertions.assertEquals(interpreted, converted, expression);

        return interpreted;
    }

    /**
     * @return The value of the boolean constant of a DL module.
     */
    private static Expression parse(final String expression) {
        final String text = """
                module test {
                    const boolean 'c' := %s;
                }
                """.formatted(expression);
        final DefinitionModule module = LanguageHelper.parse("test.dl", text);

        return module.getConstants()
                     .getFirst()
                     .getValue();
    }

    @Nested
    @DisplayName("given an exclusive or")
    class Xor {
        @ParameterizedTest(name = "{0} is {1}")
        @CsvSource({
                "true XOR false, true",
                "false XOR true, true",
                "true XOR true, false",
                "false XOR false, false"
        })
        public void twoOperandsGiveTheTruthTable(final String expression, final boolean expected) {
            // when
            final Object result = evaluate(expression);

            // then
            Assertions.assertEquals(expected, result);
        }

        @ParameterizedTest(name = "{0} is {1}")
        @CsvSource({
                "true XOR true XOR true, true",
                "true XOR true XOR false, false",
                "true XOR false XOR false, true",
                "false XOR false XOR false, false"
        })
        public void moreOperandsAreTrueForAnOddNumberOfTrueOperands(final String expression,
                                                                     final boolean expected) {
            // when
            final Object result = evaluate(expression);

            // then
            Assertions.assertEquals(expected, result);
        }

        @Test
        public void aComparisonCanBeAnOperand() {
            // when
            final Object result = evaluate("1 < 2 XOR 3 < 2");

            // then
            Assertions.assertEquals(true, result);
        }
    }

    @Nested
    @DisplayName("given AND, OR or NOT")
    class AndOrAndNot {
        @Test
        public void andIsTrueOnlyIfEveryOperandIs() {
            // when
            final Object allTrue = evaluate("true AND true AND true");
            final Object oneFalse = evaluate("true AND false AND true");

            // then
            Assertions.assertEquals(true, allTrue);
            Assertions.assertEquals(false, oneFalse);
        }

        @Test
        public void orIsTrueIfOneOperandIs() {
            // when
            final Object oneTrue = evaluate("false OR false OR true");
            final Object noneTrue = evaluate("false OR false");

            // then
            Assertions.assertEquals(true, oneTrue);
            Assertions.assertEquals(false, noneTrue);
        }

        @Test
        public void notNegatesABoolean() {
            // when
            final Object literal = evaluate("! true");
            final Object comparison = evaluate("! 2 < 1");

            // then
            Assertions.assertEquals(false, literal);
            Assertions.assertEquals(true, comparison);
        }

    }

    @Nested
    @DisplayName("given an equality")
    class Equality {
        @ParameterizedTest(name = "{0} is {1}")
        @CsvSource({
                "1 = 1.0, true",
                "1.0 = 1, true",
                "1 != 1.0, false",
                "2 = 2.5, false",
                "2 != 2.5, true",
                "4 / 2 = 2, true"
        })
        public void numbersAreEqualByValue(final String expression, final boolean expected) {
            // when
            final Object result = evaluate(expression);

            // then
            Assertions.assertEquals(expected, result);
        }

        @Test
        public void stringsAreEqualByContent() {
            // when
            final Object same = evaluate("\"a\" = \"a\"");
            final Object different = evaluate("\"a\" = \"b\"");

            // then
            Assertions.assertEquals(true, same);
            Assertions.assertEquals(false, different);
        }

        @Test
        public void aNumberIsNotEqualToAString() {
            // when
            final Object result = evaluate("1 = \"1\"");

            // then
            Assertions.assertEquals(false, result);
        }

        @Test
        public void anIntegerAndALongAreEqualByValue() {
            // when
            final boolean same = LogicalOperations.isEqual(3, 3L);
            final boolean different = LogicalOperations.isEqual(3, 3000000000L);

            // then
            Assertions.assertTrue(same);
            Assertions.assertFalse(different);
        }

        @Test
        public void notANumberIsNotEqualToItself() {
            // when
            final boolean result = LogicalOperations.isEqual(Double.NaN, Double.NaN);

            // then
            Assertions.assertFalse(result);
        }

        @Test
        public void zeroEqualsNegativeZero() {
            // when
            final boolean result = LogicalOperations.isEqual(0.0, -0.0);

            // then
            Assertions.assertTrue(result);
        }

        @Test
        public void largeLongsAreComparedExactly() {
            // given
            final long large = (1L << 53) + 1;

            // when
            final boolean neighbours = LogicalOperations.isEqual(large, large - 1);
            final boolean same = LogicalOperations.isEqual(large, BigInteger.valueOf(large));

            // then
            Assertions.assertFalse(neighbours);
            Assertions.assertTrue(same);
        }

        @Test
        public void bigDecimalsAreComparedByValue() {
            // when
            final boolean scale = LogicalOperations.isEqual(new BigDecimal("2.0"), new BigDecimal("2.00"));
            final boolean whole = LogicalOperations.isEqual(new BigDecimal("2.0"), 2);
            final boolean different = LogicalOperations.isEqual(new BigDecimal("2.5"), 2L);

            // then
            Assertions.assertTrue(scale);
            Assertions.assertTrue(whole);
            Assertions.assertFalse(different);
        }

        @Test
        public void aFloatingPointOperandComparesAsDouble() {
            // when
            final boolean result = LogicalOperations.isEqual(BigInteger.valueOf(2), 2.0f);

            // then
            Assertions.assertTrue(result);
        }
    }

    @Nested
    @DisplayName("given an operand that is not boolean")
    class OperandsThatAreNotBoolean {
        @Test
        public void aMissingValueIsRejected() {
            // when
            final NonBooleanOperandException exception = Assertions.assertThrows(
                    NonBooleanOperandException.class,
                    () -> LogicalOperations.not(null));

            // then
            Assertions.assertEquals("The operands of NOT must be boolean, but one has no value.",
                                    exception.getMessage());
        }
    }
}
