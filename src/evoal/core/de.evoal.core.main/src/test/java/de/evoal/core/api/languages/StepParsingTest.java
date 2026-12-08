package de.evoal.core.api.languages;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.xtext.resource.XtextSyntaxDiagnostic;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.core.junit.dsl.LanguageHelper;

/**
 * Steps are arguments of call statements, so only the generator language and MLL know them (#397).
 */
public class StepParsingTest {
    private static final String DDL = """
            module test {
                data:
                    @A { 'a' := %s; }
                    quotient real data 'x';
            }
            """;

    private static final String DL = """
            module test {
                const int c := %s;
            }
            """;

    private static final String OL = """
            module test {
                configure 'a' for 'p' {
                    'b' := %s;
                }
            }
            """;

    /**
     * @return Whether the module with the expression has a syntax error. Unresolved references do
     *   not matter here.
     */
    private static boolean hasSyntaxError(final String language, final String expression) {
        final String text = textOf(language, expression);
        final EObject module = LanguageHelper.parseAllowingErrors("test." + language, text);

        return module.eResource()
                     .getErrors()
                     .stream()
                     .anyMatch(XtextSyntaxDiagnostic.class::isInstance);
    }

    private static String textOf(final String language, final String expression) {
        final String module = switch(language) {
            case "ddl" -> DDL;
            case "dl" -> DL;
            default -> OL;
        };

        return module.formatted(expression);
    }

    @ParameterizedTest(name = "{1} in {0}")
    @CsvSource(quoteCharacter = '"',
               value = {"ddl, [pipeline 'main']", "ddl, [step { component 'a' {} }]",
                        "dl, [pipeline 'main']", "dl, [step { component 'a' {} }]",
                        "ol, [pipeline 'main']", "ol, [step { component 'a' {} }]"})
    public void stepsAreASyntaxError(final String language, final String steps) {
        // when
        final boolean hasSyntaxError = hasSyntaxError(language, steps);

        // then
        Assertions.assertTrue(hasSyntaxError);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ddl", "dl", "ol"})
    public void otherElementsAreNone(final String language) {
        // when
        final boolean hasSyntaxError = hasSyntaxError(language, "[1]");

        // then
        Assertions.assertFalse(hasSyntaxError);
    }
}
