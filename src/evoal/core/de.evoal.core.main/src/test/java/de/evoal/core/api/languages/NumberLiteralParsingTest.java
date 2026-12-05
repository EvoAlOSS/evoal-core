package de.evoal.core.api.languages;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.xtext.ISetup;
import org.eclipse.xtext.resource.XtextResourceSet;
import org.eclipse.xtext.resource.XtextSyntaxDiagnostic;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.languages.model.base.expressions.Attribute;
import de.evoal.languages.model.base.expressions.Expression;
import de.evoal.languages.model.base.expressions.Factor;
import de.evoal.languages.model.base.expressions.NumberLiteral;
import de.evoal.languages.model.ddl.dsl.DataDescriptionLanguageStandaloneSetup;
import de.evoal.languages.model.dl.dsl.DefinitionLanguageStandaloneSetup;
import de.evoal.languages.model.interpreter.ConstantEvaluator;

/**
 * Tests how the languages read number literals (#395): both {@code e} and {@code E} start an
 *   exponent, the SI prefix after a number is a name that has to be one of the 20 SI symbols,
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
     * @return The resource of a DDL module whose annotation holds the expression.
     */
    private static Resource ddl(final String expression) throws IOException {
        final DataDescriptionLanguageStandaloneSetup setup = new DataDescriptionLanguageStandaloneSetup();
        final String text = DDL.formatted(expression);

        return load(setup, "ddl", text);
    }

    private static Resource ddlModule(final String text) throws IOException {
        final DataDescriptionLanguageStandaloneSetup setup = new DataDescriptionLanguageStandaloneSetup();

        return load(setup, "ddl", text);
    }

    private static Resource dlModule(final String text) throws IOException {
        final DefinitionLanguageStandaloneSetup setup = new DefinitionLanguageStandaloneSetup();

        return load(setup, "dl", text);
    }

    /**
     * @return The value of the expression, which must parse without syntax errors.
     */
    private static Object evaluate(final String expression) throws IOException {
        final Resource resource = ddl(expression);
        assertNoSyntaxErrors(expression, resource);

        final Attribute attribute = first(resource, Attribute.class);
        final Expression value = attribute.getValue();

        return new ConstantEvaluator().doSwitch(value);
    }

    /**
     * @return The factor of the first number literal of the expression.
     */
    private static Factor factorOf(final String expression) throws IOException {
        final Resource resource = ddl(expression);
        assertNoSyntaxErrors(expression, resource);

        return first(resource, NumberLiteral.class).getFactor();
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

    /**
     * @return The resource of the text, parsed by the language of the setup. Unresolved
     *   references do not matter here.
     */
    private static Resource load(final ISetup setup, final String extension, final String text) throws IOException {
        final XtextResourceSet resourceSet = setup.createInjectorAndDoEMFRegistration()
                                                  .getInstance(XtextResourceSet.class);
        final URI uri = URI.createURI("test." + extension);
        final Resource resource = resourceSet.createResource(uri);
        final byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        final InputStream input = new ByteArrayInputStream(bytes);
        final Map<String, Object> options = Map.of();
        resource.load(input, options);

        return resource;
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
        public void bothSpellingsOfTheExponentAreRead(final String expression, final double expected)
                throws IOException {
            // when
            final Object value = evaluate(expression);

            // then
            Assertions.assertEquals(expected, value);
        }

        @Test
        public void aCapitalExponentIsNoPrefix() throws IOException {
            // when
            final Factor factor = factorOf("1E-7");

            // then
            Assertions.assertEquals(Factor.NONE, factor);
        }
    }

    @Nested
    @DisplayName("given a number with an SI prefix")
    class Prefix {
        @ParameterizedTest
        @CsvSource({ "100M, 100000000", "100 M, 100000000", "5k, 5000", "2da, 20" })
        public void aWholeScaledValueIsAnInteger(final String expression, final int expected) throws IOException {
            // when
            final Object value = evaluate(expression);

            // then
            Assertions.assertEquals(expected, value);
        }

        @ParameterizedTest
        @CsvSource({ "2.5k, 2500.0", "2.5 k, 2500.0", "280µ, 2.8E-4", "100 µ, 1.0E-4", "2 E, 2.0E18" })
        public void anyOtherScaledValueIsAReal(final String expression, final double expected) throws IOException {
            // when
            final Object value = evaluate(expression);

            // then
            Assertions.assertEquals(expected, value);
        }

        @ParameterizedTest
        @ValueSource(strings = { "280µ", "280 µ", "280μ", "280 μ" })
        public void microHasTwoSpellings(final String expression) throws IOException {
            // when
            final Factor factor = factorOf(expression);

            // then
            Assertions.assertEquals(Factor.MICRO, factor);
        }
    }

    @Nested
    @DisplayName("given a name after a number that is no SI prefix")
    class NoPrefix {
        @ParameterizedTest
        @ValueSource(strings = { "2E", "1.5E", "2^k", "2^x", "100 kg" })
        public void theNumberIsASyntaxError(final String expression) throws IOException {
            // given
            final Resource resource = ddl(expression);

            // when
            final List<String> errors = syntaxErrorsOf(resource);

            // then
            Assertions.assertFalse(errors.isEmpty(), expression);
        }

        @Test
        public void theErrorNamesTheTextAndTheSymbols() throws IOException {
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
        public void theErrorOfAnEscapedNameSuggestsAPower() throws IOException {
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
        public void theErrorOfAnotherNameAsksForAMissingSemicolon() throws IOException {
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
        public void theyAreNamesInExpressions(final String expression) throws IOException {
            // when
            final Resource resource = ddl(expression);

            // then
            assertNoSyntaxErrors(expression, resource);
        }

        @Test
        public void theyAreNamesOfData() throws IOException {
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
        public void theyAreNamesOfTypesEnumsAndAttributes() throws IOException {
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
