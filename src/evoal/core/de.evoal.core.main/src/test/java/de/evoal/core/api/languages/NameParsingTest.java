package de.evoal.core.api.languages;

import java.util.List;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.xtext.resource.XtextSyntaxDiagnostic;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.core.junit.dsl.LanguageHelper;

/**
 * Names without quotes (#397): the keywords of one language are names in the others, and a keyword
 *   as a name is written in quotes, not with the escape {@code ^}.
 */
public class NameParsingTest {
    private static final String DDL = """
            module test {
                data:
                    quotient real data %s;
            }
            """;

    private static final String GENERATOR = """
            module test {
                pipeline %s [
                ]

                begin
                end
            }
            """;

    private static final String OL = """
            module test {
                configure 'a' for 'p' {
                    %1$s := %1$s;
                }
            }
            """;

    /**
     * @return The syntax errors of the text. Unresolved references do not matter here.
     */
    private static List<String> syntaxErrorsOf(final String fileName, final String text) {
        final EObject module = LanguageHelper.parseAllowingErrors(fileName, text);

        return module.eResource()
                     .getErrors()
                     .stream()
                     .filter(XtextSyntaxDiagnostic.class::isInstance)
                     .map(Resource.Diagnostic::getMessage)
                     .toList();
    }

    @Nested
    @DisplayName("given a keyword of another language")
    public class GivenAKeywordOfAnotherLanguage {
        @ParameterizedTest
        @ValueSource(strings = {"real", "ordinal", "enum", "type", "abstract", "def"})
        public void itIsANameInAnOptimisationModule(final String name) {
            // given
            final String text = OL.formatted(name);

            // when
            final List<String> errors = syntaxErrorsOf("test.ol", text);

            // then
            Assertions.assertEquals(List.of(), errors);
        }

        @ParameterizedTest
        @ValueSource(strings = {"real", "ordinal", "enum", "type", "abstract", "def"})
        public void itIsANameInAGeneratorModule(final String name) {
            // given
            final String text = GENERATOR.formatted(name);

            // when
            final List<String> errors = syntaxErrorsOf("test.generator", text);

            // then
            Assertions.assertEquals(List.of(), errors);
        }
    }

    @Nested
    @DisplayName("given a keyword of the language")
    public class GivenAKeyword {
        @ParameterizedTest
        @ValueSource(strings = {"data", "^data", "^x"})
        public void withoutQuotesItIsASyntaxError(final String name) {
            // given
            final String text = DDL.formatted(name);

            // when
            final List<String> errors = syntaxErrorsOf("test.ddl", text);

            // then
            Assertions.assertFalse(errors.isEmpty());
        }

        @ParameterizedTest
        @ValueSource(strings = {"'data'", "x"})
        public void withQuotesItIsAName(final String name) {
            // given
            final String text = DDL.formatted(name);

            // when
            final List<String> errors = syntaxErrorsOf("test.ddl", text);

            // then
            Assertions.assertEquals(List.of(), errors);
        }
    }
}
