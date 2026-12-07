package de.evoal.core.api.languages;

import java.util.List;

import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.xtext.resource.XtextSyntaxDiagnostic;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.interpreter.ConstantEvaluator;
import de.evoal.languages.v202704.base.expressions.Attribute;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.NumberLiteral;
import de.evoal.languages.v202704.base.expressions.SiPrefix;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.languages.v202704.dl.DefinitionModule;

/**
 * Tests how the languages read number literals (#395): both {@code e} and {@code E} start an
 *   exponent, the SI prefix after a number is a name that has to be one of the 24 SI symbols,
 *   and single letters such as {@code k} are names everywhere else.
 */
public class NumberLiteralParsingTest {
    /** A DDL module whose annotation holds the expression under test. */
    private static final String DDL = """
            module test {
                data:
                    @A { 'a' := %s; }
                    quotient real data 'x';
            }
            """;

    private static void assertNoSyntaxErrors(final String text, final Resource resource) {
        final List<String> errors = syntaxErrorsOf(resource);

        Assertions.assertTrue(errors.isEmpty(), () -> text + ": " + errors);
    }

    /**
     * @return The resource of a DDL module whose annotation holds the expression. Unresolved
     *   references (the annotation type) do not matter here.
     */
    private static Resource ddl(final String expression) {
        final String text = DDL.formatted(expression);

        return ddlModule(text);
    }

    private static Resource ddlModule(final String text) {
        final DataDescriptionModule module = LanguageHelper.parseAllowingErrors("test.ddl", text);

        return module.eResource();
    }

    private static Resource dlModule(final String text) {
        final DefinitionModule module = LanguageHelper.parseAllowingErrors("test.dl", text);

        return module.eResource();
    }

    /**
     * @return The value of the expression, which must parse without syntax errors.
     */
    private static Object evaluate(final String expression) {
        final Resource resource = ddl(expression);
        assertNoSyntaxErrors(expression, resource);

        final Attribute attribute = first(resource, Attribute.class);
        final Expression value = attribute.getValue();

        return new ConstantEvaluator().doSwitch(value);
    }

    /**
     * @return The SI prefix of the first number literal of the expression.
     */
    private static SiPrefix prefixOf(final String expression) {
        final Resource resource = ddl(expression);
        assertNoSyntaxErrors(expression, resource);

        return first(resource, NumberLiteral.class).getPrefix();
    }

    private static <T extends EObject> T first(final Resource resource, final Class<T> type) {
        final TreeIterator<EObject> contents = resource.getAllContents();
        while(contents.hasNext()) {
            final EObject next = contents.next();
            if(type.isInstance(next)) {
                return type.cast(next);
            }
        }

        throw new IllegalStateException("The text has no " + type.getSimpleName() + ".");
    }

    private static List<String> syntaxErrorsOf(final Resource resource) {
        return resource.getErrors()
                       .stream()
                       .filter(XtextSyntaxDiagnostic.class::isInstance)
                       .map(Resource.Diagnostic::getMessage)
                       .toList();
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

        @Test
        public void aCapitalExponentIsNoPrefix() {
            // when
            final SiPrefix prefix = prefixOf("1E-7");

            // then
            Assertions.assertEquals(SiPrefix.NONE, prefix);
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

        @ParameterizedTest
        @EnumSource(mode = EnumSource.Mode.EXCLUDE, names = "NONE")
        public void everyPrefixIsReadFromItsLiteral(final SiPrefix expected) {
            // given
            final String symbol = expected.getLiteral();

            // when
            final SiPrefix prefix = prefixOf("2 " + symbol);

            // then
            Assertions.assertEquals(expected, prefix);
        }

        @ParameterizedTest
        @ValueSource(strings = { "280µ", "280 µ", "280μ", "280 μ" })
        public void microHasTwoSpellings(final String expression) {
            // when
            final SiPrefix prefix = prefixOf(expression);

            // then
            Assertions.assertEquals(SiPrefix.MICRO, prefix);
        }
    }

    @Nested
    @DisplayName("given a name after a number that is no SI prefix")
    class NoPrefix {
        @ParameterizedTest
        @ValueSource(strings = { "2E", "1.5E", "2^k", "2^x", "100 kg", "2 None", "2 NONE", "2 Kilo", "2 K" })
        public void theNumberIsASyntaxError(final String expression) {
            // given
            final Resource resource = ddl(expression);

            // when
            final List<String> errors = syntaxErrorsOf(resource);

            // then
            Assertions.assertFalse(errors.isEmpty(), expression);
        }

        @Test
        public void theErrorNamesTheTextAndTheSymbols() {
            // given
            final Resource resource = ddl("100 kg");

            // when
            final List<String> errors = syntaxErrorsOf(resource);

            // then
            final boolean named = errors.stream()
                                        .anyMatch(message -> message.contains("'kg'") && message.contains("da, d, c"));
            Assertions.assertTrue(named, errors::toString);
        }

        @Test
        public void theErrorOfAnEscapedNameSuggestsAPower() {
            // given
            final Resource resource = ddl("2^x");

            // when
            final List<String> errors = syntaxErrorsOf(resource);

            // then
            final boolean hinted = errors.stream()
                                         .anyMatch(message -> message.contains("For a power, write a space"));
            Assertions.assertTrue(hinted, errors::toString);
        }

        @Test
        public void theErrorOfAnotherNameAsksForAMissingSemicolon() {
            // given
            final Resource resource = ddl("100 kg");

            // when
            final List<String> errors = syntaxErrorsOf(resource);

            // then
            final boolean hinted = errors.stream()
                                         .anyMatch(message -> message.contains("Is a ';' missing before 'kg'?"));
            Assertions.assertTrue(hinted, errors::toString);
        }
    }

    @Nested
    @DisplayName("given single letters as names")
    class SingleLetters {
        @ParameterizedTest
        @ValueSource(strings = { "2 * k", "k * 2", "E + 1", "c", "1k * k" })
        public void theyAreNamesInExpressions(final String expression) {
            // when
            final Resource resource = ddl(expression);

            // then
            assertNoSyntaxErrors(expression, resource);
        }

        @Test
        public void theyAreNamesOfData() {
            // given
            final String text = """
                    module test {
                        data:
                            quotient real data k;
                            nominal string data c;
                    }
                    """;

            // when
            final Resource resource = ddlModule(text);

            // then
            assertNoSyntaxErrors(text, resource);
        }

        @Test
        public void theyAreNamesOfTypesEnumsAndAttributes() {
            // given
            final String text = """
                    module test {
                        nominal enum c ( a, c, E );

                        type k {
                            y : real := 1E-7;
                            p : enum c := c.a;
                        }
                    }
                    """;

            // when
            final Resource resource = dlModule(text);

            // then
            assertNoSyntaxErrors(text, resource);

            final NumberLiteral literal = first(resource, NumberLiteral.class);
            final Number value = literal.getValue();
            Assertions.assertEquals(1.0e-7, value);
        }
    }
}
