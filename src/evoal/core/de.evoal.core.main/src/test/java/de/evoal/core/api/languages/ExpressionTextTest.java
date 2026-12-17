package de.evoal.core.api.languages;

import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.expressions.AddOrSubtractExpression;
import de.evoal.languages.v202704.base.expressions.AndExpression;
import de.evoal.languages.v202704.base.expressions.ArrayExpression;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.base.expressions.MultiplyDivideModuloExpression;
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

    /**
     * @return The value of an attribute in a DDL text. Unresolved references do not matter here.
     */
    private static <T extends Expression> T valueOf(final String value, final Class<T> type) {
        final String text = """
                module test {
                    data:
                        @A { 'a' := %s; }
                        quotient real data 'x';
                }
                """.formatted(value);
        final Instance annotation = (Instance) firstExpressionOf(text);
        final Expression expression = annotation.getAttributes()
                                                .getFirst()
                                                .getValue();

        return Assertions.assertInstanceOf(type, expression);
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
            Assertions.assertEquals("@Boundary { 'boundary' := 2.5 * 2.0; }", text);
        }
    }

    @Nested
    @DisplayName("given an expression with operators")
    public class GivenOperators {
        @Test
        public void theTextOfAConditionContainsAllItsOperators() {
            // given
            final Expression condition = valueOf("1 + 2 < 3 AND !(a = b)", AndExpression.class);

            // when
            final String text = ExpressionText.of(condition);

            // then
            Assertions.assertEquals("1 + 2 < 3 AND !(a = b)", text);
        }

        @Test
        public void theTextOfAnArrayElementIsTheElement() {
            // given
            final ArrayExpression array = valueOf("[1 + 2, 3]", ArrayExpression.class);
            final Expression sum = array.getValues().get(0);
            final Expression literal = array.getValues().get(1);

            // when
            final String textOfSum = ExpressionText.of(sum);
            final String textOfLiteral = ExpressionText.of(literal);

            // then
            Assertions.assertEquals("1 + 2", textOfSum);
            Assertions.assertEquals("3", textOfLiteral);
        }

        @Test
        public void theTextOfAnOperandInParenthesesHasThem() {
            // given
            final MultiplyDivideModuloExpression product = valueOf("(1 + 2) * (3 - 4)",
                                                                   MultiplyDivideModuloExpression.class);
            final Expression left = product.getLeftOperand();
            final Expression right = product.getOperands().getFirst();

            // when
            final String textOfProduct = ExpressionText.of(product);
            final String textOfLeft = ExpressionText.of(left);
            final String textOfRight = ExpressionText.of(right);

            // then
            Assertions.assertEquals("(1 + 2) * (3 - 4)", textOfProduct);
            Assertions.assertEquals("(1 + 2)", textOfLeft);
            Assertions.assertEquals("(3 - 4)", textOfRight);
        }

        @Test
        public void theTextsOfTheOperandsDoNotContainTheOperator() {
            // given
            final AddOrSubtractExpression sum = valueOf("2 * 3 + 4 ^ 5", AddOrSubtractExpression.class);
            final Expression left = sum.getLeftOperand();
            final Expression right = sum.getOperands().getFirst();

            // when
            final String textOfSum = ExpressionText.of(sum);
            final String textOfLeft = ExpressionText.of(left);
            final String textOfRight = ExpressionText.of(right);

            // then
            Assertions.assertEquals("2 * 3 + 4 ^ 5", textOfSum);
            Assertions.assertEquals("2 * 3", textOfLeft);
            Assertions.assertEquals("4 ^ 5", textOfRight);
        }
    }

    @Nested
    @DisplayName("given an expression of an export of evoal-lang")
    public class GivenAnExportedExpression {
        @Test
        public void theTextIsTheTextOfTheExportAlsoIfThereIsANodeModel() {
            // given
            final Expression expression = firstExpressionOf("""
                    module test {
                        data:
                            @Boundary { 'boundary' := 1; }
                            quotient real data 'x';
                    }
                    """);
            ExportedSources.attach(expression, 3, "the exported text");

            // when
            final String text = ExpressionText.of(expression);

            // then
            Assertions.assertEquals("the exported text", text);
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
