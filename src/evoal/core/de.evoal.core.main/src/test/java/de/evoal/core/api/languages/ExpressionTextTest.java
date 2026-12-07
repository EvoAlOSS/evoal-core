package de.evoal.core.api.languages;

import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;

public class ExpressionTextTest {
    /**
     * @return The first (outermost) expression of the parsed DDL text, e.g., an annotation.
     */
    private static Expression firstExpressionOf(final String text) {
        final DataDescriptionModule module = LanguageHelper.parseAllowingErrors("test.ddl", text);
        final Resource resource = module.eResource();

        final TreeIterator<EObject> contents = resource.getAllContents();
        while(contents.hasNext()) {
            if(contents.next() instanceof Expression expression) {
                return expression;
            }
        }

        throw new IllegalStateException("The text has no expression.");
    }

    @Nested
    @DisplayName("given an expression parsed from a DDL text")
    public class GivenAParsedExpression {
        @Test
        public void theTextIsTheSourceTextWithoutComments() {
            // given
            final Expression expression = firstExpressionOf("""
                    module test {
                        data:
                            @Boundary { 'boundary' := 2.5   * /* factor */ 2.0; }
                            quotient real data 'x';
                    }
                    """);

            // when
            final String text = ExpressionText.of(expression);

            // then
            Assertions.assertEquals("Boundary { 'boundary' := 2.5 * 2.0; }", text);
        }
    }

    @Nested
    @DisplayName("given an expression without source text")
    public class GivenAnExpressionWithoutSource {
        @Test
        public void theTextIsTheToStringOfTheExpression() {
            // given
            final Expression expression = ExpressionsFactory.eINSTANCE.createIntegerLiteral();

            // when
            final String text = ExpressionText.of(expression);

            // then
            Assertions.assertEquals(expression.toString(), text);
        }
    }
}
