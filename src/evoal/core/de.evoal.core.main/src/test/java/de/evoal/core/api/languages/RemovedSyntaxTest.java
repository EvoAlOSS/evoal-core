package de.evoal.core.api.languages;

import java.util.List;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.xtext.resource.XtextSyntaxDiagnostic;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.core.junit.dsl.LanguageHelper;

/**
 * Tests that the syntax that had no effect is gone (#398): {@code with constraints:},
 *   {@code value}, {@code tree}, {@code self} without an attribute and entries of the section
 *   {@code constraints:} that are no calls. The former keywords are names without quotes.
 */
public class RemovedSyntaxTest {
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
    @DisplayName("given a condition after with constraints:")
    public class GivenWithConstraints {
        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                "types: quotient type 't' with constraints: 1.0 > 0.0; ;",
                "types: nominal enum 'e' ('a') with constraints: 1.0 > 0.0; ;",
                "data: quotient real data 'x' with constraints: 1.0 > 0.0; ;",
                "data: real data 'x' of type 't' with constraints: 1.0 > 0.0; ;"
        })
        public void theDdlRejectsIt(final String content) {
            // when
            final List<String> errors = syntaxErrorsOf("test.ddl", "module test { " + content + " }");

            // then
            Assertions.assertFalse(errors.isEmpty());
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = "nominal enum 'e' ('a') with constraints: 1.0 > 0.0; ;")
        public void theDlRejectsIt(final String content) {
            // when
            final List<String> errors = syntaxErrorsOf("test.dl", "module test { " + content + " }");

            // then
            Assertions.assertFalse(errors.isEmpty());
        }
    }

    @Nested
    @DisplayName("given a removed expression")
    public class GivenARemovedExpression {
        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"tree x", "tree 'x'", "self", "self > 1.0", "self.'x'."})
        public void itIsASyntaxError(final String expression) {
            // when
            final List<String> errors = syntaxErrorsOf("test.dl",
                                                       "module test { @A { a := " + expression + "; } type 't' {} }");

            // then
            Assertions.assertFalse(errors.isEmpty());
        }
    }

    @Nested
    @DisplayName("given an entry of the section constraints:")
    public class GivenASectionEntry {
        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                "data 'x' < 1;",
                "!constraint(data 'x' < 1, \"a\");",
                "-correlation(data 'x', data 'y', 0.5);",
                "(constraint(data 'x' < 1, \"a\"));",
                "constraint(data 'x' < 1, \"a\") AND constraint(data 'y' < 1, \"a\");",
                "constraint(data 'x' < 1, \"a\")"
        })
        public void anythingButACallIsASyntaxError(final String entry) {
            // when
            final List<String> errors = syntaxErrorsOf("test.ddl", "module test { constraints: " + entry + " }");

            // then
            Assertions.assertFalse(errors.isEmpty());
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                "constraint(data 'x' < 1 AND !(data 'y' < 1), \"a\");",
                "constraint(data 'x' < 1, \"a\"); 'standard-deviation'(data 'x', 0.5);"
        })
        public void callsAreAllowed(final String entries) {
            // when
            final List<String> errors = syntaxErrorsOf("test.ddl", "module test { constraints: " + entries + " }");

            // then
            Assertions.assertEquals(List.of(), errors);
        }
    }

    @Nested
    @DisplayName("given a former keyword as a name")
    public class GivenAFormerKeyword {
        @ParameterizedTest(name = "{0} in {1}")
        @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
                "test.ddl | value | module test { data: quotient real data value; }",
                "test.ddl | tree | module test { data: quotient real data tree; }",
                "test.ddl | with | module test { data: quotient real data with; }",
                "test.dl | value | module test { type value { value : real; } }",
                "test.dl | tree | module test { type tree { tree : real; } }",
                "test.dl | with | module test { type with { with : real; } }",
                "test.dl | constraints | module test { type constraints { constraints : real; } }",
                "test.generator | value | module value { pipeline value [ ] begin end }",
                "test.generator | tree | module tree { pipeline tree [ ] begin end }",
                "test.ol | value and tree | module value { specify problem tree { search for data value "
                + "map with value { tree := 1.0; } and minimise data tree } }",
                "test.mll | value and tree | module value { specify learning-task { input features value "
                + "output features tree learning from [\"a\"] serialise to \"b\" } specify validation steps [ ] "
                + "specify preparation steps [ ] specify model value { tree := 1.0; } }"
        })
        public void itNeedsNoQuotes(final String fileName, final String name, final String text) {
            // when
            final List<String> errors = syntaxErrorsOf(fileName, text);

            // then
            Assertions.assertEquals(List.of(), errors, name);
        }
    }
}
