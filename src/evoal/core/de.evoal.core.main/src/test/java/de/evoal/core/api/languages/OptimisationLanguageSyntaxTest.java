package de.evoal.core.api.languages;

import java.util.List;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.xtext.resource.XtextSyntaxDiagnostic;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.core.junit.dsl.LanguageHelper;

/**
 * Tests the syntax of the optimisation language: the data of a problem ({@code given}) is one
 *   instance after the goals and before {@code document} (#411), and {@code given} names a
 *   problem only in quotes. The texts are those of the situations "the data of a problem" and
 *   "the name of a problem" in {@code rejected-syntax.test.ts} of {@code @evoal/language}, so that
 *   Xtext and Langium accept and reject the same texts.
 */
public class OptimisationLanguageSyntaxTest {
    /** A problem whose name is the placeholder. */
    private static final String NAMED_PROBLEM = "specify problem %s { search for data x map with f {} "
                                                + "and minimise data y }";

    /** The start of a problem, up to the place of {@code given}. */
    private static final String PROBLEM = "specify problem p { search for data x map with f {} and minimise data y ";

    /**
     * @return The syntax errors of the text. Unresolved references do not matter here.
     */
    private static List<String> syntaxErrorsOf(final String text) {
        final EObject module = LanguageHelper.parseAllowingErrors("test.ol", text);

        return module.eResource()
                     .getErrors()
                     .stream()
                     .filter(XtextSyntaxDiagnostic.class::isInstance)
                     .map(Resource.Diagnostic::getMessage)
                     .toList();
    }

    @Nested
    @DisplayName("given the data of a problem")
    public class GivenProblemData {
        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                PROBLEM + "given 'a' {} document := [];",
                PROBLEM + "given 'a' {}",
                PROBLEM + "given m.'a' {}",
                PROBLEM + "given 'a' { b := data 'x'; }"
        })
        public void oneInstanceAfterTheGoalsIsAllowed(final String content) {
            // when
            final List<String> errors = syntaxErrorsOf("module test { " + content + " } }");

            // then
            Assertions.assertEquals(List.of(), errors);
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                PROBLEM + "given",
                PROBLEM + "given data 'x'",
                PROBLEM + "document := []; given 'a' {}",
                PROBLEM + "given 'a' {} given 'b' {}"
        })
        public void anythingElseIsASyntaxError(final String content) {
            // when
            final List<String> errors = syntaxErrorsOf("module test { " + content + " } }");

            // then
            Assertions.assertFalse(errors.isEmpty());
        }
    }

    @Nested
    @DisplayName("given the name of a problem")
    public class GivenProblemName {
        @Test
        public void theKeywordGivenInQuotesIsAName() {
            // given
            final String problem = NAMED_PROBLEM.formatted("'given'");

            // when
            final List<String> errors = syntaxErrorsOf("module test { " + problem + " }");

            // then
            Assertions.assertEquals(List.of(), errors);
        }

        @Test
        public void theBareKeywordGivenIsNoName() {
            // given
            final String problem = NAMED_PROBLEM.formatted("given");

            // when
            final List<String> errors = syntaxErrorsOf("module test { " + problem + " }");

            // then
            Assertions.assertFalse(errors.isEmpty());
        }
    }
}
