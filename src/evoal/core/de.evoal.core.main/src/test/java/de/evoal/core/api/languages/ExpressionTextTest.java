package de.evoal.core.api.languages;

import java.util.List;

import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.core.language.api.ExportedModels;
import de.evoal.core.language.api.ExportedSources;
import de.evoal.languages.v202704.base.definitions.BaseDataDescription;
import de.evoal.languages.v202704.base.expressions.AddOrSubtractExpression;
import de.evoal.languages.v202704.base.expressions.AndExpression;
import de.evoal.languages.v202704.base.expressions.ArrayExpression;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.base.expressions.MultiplyDivideModuloExpression;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.languages.v202704.dl.DefinitionModule;

public class ExpressionTextTest {
    /**
     * @return The first (outermost) expression of the parsed DDL text, e.g., an annotation.
     */
    private static Expression firstExpressionOf(final String text) {
        final DataDescriptionModule module = LanguageHelper.parse("test.ddl", text);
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
     * @return The value of the constant {@code 'c'} of the given DL type in a DL text, which
     *   declares the reals {@code 'a'} and {@code 'b'} as well.
     */
    private static <T extends Expression> T valueOf(final String dlType, final String value, final Class<T> type) {
        final String text = """
                module test {
                    const real 'a' := 1.0;
                    const real 'b' := 2.0;
                    const %s 'c' := %s;
                }
                """.formatted(dlType, value);
        final DefinitionModule module = LanguageHelper.parse("test.dl", text);
        final Expression expression = module.getConstants()
                                            .getLast()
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
                    import "definitions" from 'de.evoal.core.constraints';

                    module test {
                        data:
                            @UpperBoundary { 'boundary' := 2.5   * /* factor */ 2.0; }
                            quotient real data 'x';
                    }
                    """);

            // when
            final String text = ExpressionText.of(expression);

            // then
            Assertions.assertEquals("@UpperBoundary { 'boundary' := 2.5 * 2.0; }", text);
        }
    }

    @Nested
    @DisplayName("given an expression with operators")
    public class GivenOperators {
        @Test
        public void theTextOfAConditionContainsAllItsOperators() {
            // given
            final Expression condition = valueOf("boolean", "1 + 2 < 3 AND !(a = b)", AndExpression.class);

            // when
            final String text = ExpressionText.of(condition);

            // then
            Assertions.assertEquals("1 + 2 < 3 AND !(a = b)", text);
        }

        @Test
        public void theTextOfAnArrayElementIsTheElement() {
            // given
            final ArrayExpression array = valueOf("array real", "[1 + 2, 3]", ArrayExpression.class);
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
            final MultiplyDivideModuloExpression product = valueOf("real", "(1 + 2) * (3 - 4)",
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
            final AddOrSubtractExpression sum = valueOf("real", "2 * 3 + 4 ^ 5", AddOrSubtractExpression.class);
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
                    import "definitions" from 'de.evoal.core.constraints';

                    module test {
                        data:
                            @UpperBoundary { 'boundary' := 1; }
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
    @DisplayName("given the export of a DDL file with imports")
    public class GivenAnExportedFile {
        private final List<Resource> resources = ExportedModels.read(CheckedInExports.folderOf("ddl-imports"));

        private DataDescriptionModule main() {
            return (DataDescriptionModule) resources.getLast().getContents().getFirst();
        }

        @Test
        public void theTextOfAnExpressionIsTheTextOfTheExport() {
            // given
            final Instance boundary = ((BaseDataDescription) main().getDescriptions().getFirst()).getConstraints()
                                                                                                .getFirst();

            // when
            final String text = ExpressionText.of(boundary.getAttributes().getFirst().getValue());

            // then
            Assertions.assertEquals("2 * 0.5", text);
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
