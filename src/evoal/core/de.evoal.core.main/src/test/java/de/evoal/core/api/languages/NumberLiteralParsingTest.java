package de.evoal.core.api.languages;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.interpreter.ConstantEvaluator;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.dl.DefinitionModule;

/**
 * Tests the values of number literals (#395): both {@code e} and {@code E} start an exponent, and
 *   an SI prefix after a number scales it by its power of ten. {@code evoal-lang} tests which
 *   names are prefixes and where single letters are names.
 */
public class NumberLiteralParsingTest {
    /**
     * @return The value of the expression as the real constant of a DL module.
     */
    private static Object evaluate(final String expression) {
        final String text = """
                module test {
                    const real 'c' := %s;
                }
                """.formatted(expression);
        final DefinitionModule module = LanguageHelper.parse("test.dl", text);
        final Expression value = module.getConstants()
                                       .getFirst()
                                       .getValue();

        return new ConstantEvaluator().doSwitch(value);
    }

    @Nested
    @DisplayName("given a number with an exponent")
    class Exponent {
        @ParameterizedTest
        @CsvSource({ "1E-7, 1.0E-7", "1e-7, 1.0E-7", "1E7, 1.0E7", "1E+7, 1.0E7", "1e+7, 1.0E7", "2.5E-3, 2.5E-3" })
        public void bothSpellingsOfTheExponentAreRead(final String expression, final double expected) {
            // when
            final Object value = evaluate(expression);

            // then
            Assertions.assertEquals(expected, value);
        }
    }

    @Nested
    @DisplayName("given a number with an SI prefix")
    class Prefix {
        @ParameterizedTest
        @CsvSource({ "100M, 100000000", "100 M, 100000000", "5k, 5000", "2da, 20" })
        public void aWholeScaledValueIsAnInteger(final String expression, final int expected) {
            // when
            final Object value = evaluate(expression);

            // then
            Assertions.assertEquals(expected, value);
        }

        @ParameterizedTest
        @CsvSource({ "2.5k, 2500.0", "2.5 k, 2500.0", "280µ, 2.8E-4", "100 µ, 1.0E-4", "2 E, 2.0E18" })
        public void anyOtherScaledValueIsAReal(final String expression, final double expected) {
            // when
            final Object value = evaluate(expression);

            // then
            Assertions.assertEquals(expected, value);
        }

        @ParameterizedTest
        @CsvSource({ "Q, 30", "R, 27", "Y, 24", "Z, 21", "E, 18", "P, 15", "T, 12", "G, 9", "M, 6", "k, 3", "h, 2",
                     "da, 1", "d, -1", "c, -2", "m, -3", "µ, -6", "n, -9", "p, -12", "f, -15", "a, -18", "z, -21",
                     "y, -24", "r, -27", "q, -30" })
        public void everySymbolScalesByItsPowerOfTen(final String symbol, final int exponent) {
            // when
            final Number value = (Number) evaluate("2.5 " + symbol);

            // then
            final double scaled = value.doubleValue();
            final double expected = Double.parseDouble("2.5E" + exponent);
            Assertions.assertEquals(expected, scaled);
        }
    }
}
