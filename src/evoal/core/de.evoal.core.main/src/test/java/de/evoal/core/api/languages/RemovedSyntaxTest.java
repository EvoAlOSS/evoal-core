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
import de.evoal.languages.v202704.base.Import;
import de.evoal.languages.v202704.base.Module;

/**
 * Tests that removed syntax is rejected: {@code with constraints:}, {@code value}, {@code tree},
 *   {@code self} without an attribute and entries of the section {@code constraints:} that are no
 *   calls (#398), any form of {@code document} but {@code document := [...];} (#400), and an import
 *   whose target is not one quoted name (#401). The former keywords are names without quotes.
 */
public class RemovedSyntaxTest {
    /** The start of an algorithm, up to the place of {@code document}. */
    private static final String ALGORITHM = "configure a for p { ";

    /** The start of a problem, up to the place of {@code document}. */
    private static final String PROBLEM = "specify problem p { search for data x map with f {} and minimise data y ";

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
    @DisplayName("given document in the problem or in the algorithm")
    public class GivenDocument {
        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                PROBLEM + "document ['a' {}].",
                PROBLEM + "document := ['a' {}].",
                PROBLEM + "document ['a' {}];",
                ALGORITHM + "document ['a' {}].",
                ALGORITHM + "document := ['a' {}].",
                ALGORITHM + "document ['a' {}];"
        })
        public void anyOtherFormIsASyntaxError(final String content) {
            // when
            final List<String> errors = syntaxErrorsOf("test.ol", "module test { " + content + " } }");

            // then
            Assertions.assertFalse(errors.isEmpty());
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                PROBLEM + "document := ['a' {}];",
                PROBLEM + "document := [\n'a' {},\n'b' { c := 1; }\n];",
                PROBLEM + "document := [];",
                ALGORITHM + "document := ['a' {}];",
                ALGORITHM + "document := [\n'a' {},\n'b' { c := 1; }\n];",
                ALGORITHM + "document := [];"
        })
        public void theAssignmentIsAllowed(final String content) {
            // when
            final List<String> errors = syntaxErrorsOf("test.ol", "module test { " + content + " } }");

            // then
            Assertions.assertEquals(List.of(), errors);
        }
    }

    @Nested
    @DisplayName("given an import")
    public class GivenAnImport {
        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                "import \"data\" from a.b.c;",
                "import \"data\" from a.'b'.c;",
                "import \"data\" from 'a'.'b';",
                "import \"data\" from \"a.b.c\";",
                "import \"data\" from ;",
                "import from 'a.b.c';"
        })
        public void anythingButALanguageAndAQuotedTargetIsASyntaxError(final String text) {
            // when
            final List<String> errors = syntaxErrorsOf("test.ddl", text + " module test { }");

            // then
            Assertions.assertFalse(errors.isEmpty());
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"a.b.c", "problems.data", "x-y"})
        public void theQuotedTargetIsTheImportedModule(final String target) {
            // when
            final Module module = LanguageHelper.parse("test.ddl",
                                                       "import \"data\" from '" + target + "'; module test { }");

            // then
            final Import imp = module.getImports().getFirst();
            final String language = imp.getLanguage();
            final String importedNamespace = imp.getImportedNamespace();
            Assertions.assertEquals("data", language);
            Assertions.assertEquals(target, importedNamespace);
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
                "test.ddl | module test { }",
                "test.dl | module test { }",
                "test.generator | module test { pipeline p [ ] begin end }",
                "test.ol | module test { }",
                "test.mll | module test { specify learning-task { input features x output features y "
                + "learning from [\"a\"] serialise to \"b\" } specify model m { } }"
        })
        public void theQuotedTargetIsAllowedInEveryLanguage(final String fileName, final String module) {
            // when
            final List<String> errors = syntaxErrorsOf(fileName, "import \"definitions\" from 'a.b.c'; " + module);

            // then
            Assertions.assertEquals(List.of(), errors);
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
                + "output features tree learning from [\"a\"] serialise to \"b\" } "
                + "specify model value { tree := 1.0; } }"
        })
        public void itNeedsNoQuotes(final String fileName, final String name, final String text) {
            // when
            final List<String> errors = syntaxErrorsOf(fileName, text);

            // then
            Assertions.assertEquals(List.of(), errors, name);
        }
    }
}
