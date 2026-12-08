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
 * An enum is nominal or ordinal (#399). Only data and data types can be cardinal or quotient, so
 *   these two are keywords of the data description language only.
 */
public class EnumScaleTest {
    private static List<String> errorsOfDdl(final String content) {
        return syntaxErrorsOf("test.ddl", "module test { " + content + " }");
    }

    private static List<String> errorsOfDl(final String content) {
        return syntaxErrorsOf("test.dl", "module test { " + content + " }");
    }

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
    @DisplayName("given an enum with a scale of categories")
    public class GivenAScaleOfCategories {
        @ParameterizedTest
        @ValueSource(strings = {"nominal", "ordinal"})
        public void bothLanguagesAcceptIt(final String scale) {
            // when
            final List<String> dlErrors = errorsOfDl(scale + " enum 'e' ('a');");
            final List<String> ddlErrors = errorsOfDdl("types: " + scale + " enum 'e' ('a');");

            // then
            Assertions.assertEquals(List.of(), dlErrors);
            Assertions.assertEquals(List.of(), ddlErrors);
        }
    }

    @Nested
    @DisplayName("given an enum with a scale of numbers")
    public class GivenAScaleOfNumbers {
        @ParameterizedTest
        @ValueSource(strings = {"cardinal", "quotient"})
        public void bothLanguagesRejectIt(final String scale) {
            // when
            final List<String> dlErrors = errorsOfDl(scale + " enum 'e' ('a');");
            final List<String> ddlErrors = errorsOfDdl("types: " + scale + " enum 'e' ('a');");

            // then
            Assertions.assertFalse(dlErrors.isEmpty());
            Assertions.assertFalse(ddlErrors.isEmpty());
        }

        @ParameterizedTest
        @ValueSource(strings = {"cardinal", "quotient"})
        public void dataAndDataTypesStillHaveIt(final String scale) {
            // when
            final List<String> errors = errorsOfDdl("types: " + scale + " type 't'; data: " + scale
                                                    + " real data 'x';");

            // then
            Assertions.assertEquals(List.of(), errors);
        }
    }

    @Nested
    @DisplayName("given cardinal as a name")
    public class GivenAName {
        @Test
        public void theDdlNeedsQuotes() {
            // when
            final List<String> withoutQuotes = errorsOfDdl("data: quotient real data cardinal;");
            final List<String> withQuotes = errorsOfDdl("data: quotient real data 'cardinal';");

            // then
            Assertions.assertFalse(withoutQuotes.isEmpty());
            Assertions.assertEquals(List.of(), withQuotes);
        }

        @Test
        public void theDlNeedsNoQuotes() {
            // when
            final List<String> errors = errorsOfDl("type cardinal { quotient : real; }");

            // then
            Assertions.assertEquals(List.of(), errors);
        }
    }
}
