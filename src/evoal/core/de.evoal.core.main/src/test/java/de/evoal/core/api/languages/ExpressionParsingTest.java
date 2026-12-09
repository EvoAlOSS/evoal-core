package de.evoal.core.api.languages;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceImpl;
import org.eclipse.xtext.resource.XtextSyntaxDiagnostic;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.interpreter.ConstantEvaluator;
import de.evoal.languages.v202704.base.expressions.AddOrSubtractExpression;
import de.evoal.languages.v202704.base.expressions.AddOrSubtractOperator;
import de.evoal.languages.v202704.base.expressions.ArrayExpression;
import de.evoal.languages.v202704.base.expressions.Attribute;
import de.evoal.languages.v202704.base.expressions.ComparisonExpression;
import de.evoal.languages.v202704.base.expressions.ComparisonOperator;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ExpressionsPackage;
import de.evoal.languages.v202704.base.expressions.IntegerLiteral;
import de.evoal.languages.v202704.base.expressions.MultiplyDivideModuloExpression;
import de.evoal.languages.v202704.base.expressions.MultiplyDivideModuloOperator;
import de.evoal.languages.v202704.base.expressions.NotExpression;
import de.evoal.languages.v202704.base.expressions.OrExpression;
import de.evoal.languages.v202704.base.expressions.PowerOfExpression;
import de.evoal.languages.v202704.base.expressions.UnaryAddOrSubtractExpression;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;

/**
 * Tests the model of parsed expressions (#397): an object of a precedence level exists only if
 *   its operator occurs, and parentheses have no object of their own.
 */
public class ExpressionParsingTest {
    private static void assertEqualModels(final Expression expected, final Expression actual) {
        final boolean isEqual = EcoreUtil.equals(expected, actual);

        Assertions.assertTrue(isEqual, () -> expected + " differs from " + actual);
    }

    private static Object evaluate(final String text) {
        final Expression expression = parse(text);

        return new ConstantEvaluator().doSwitch(expression);
    }

    /**
     * @return The value of the attribute of an annotation in a DDL module, which must parse
     *   without syntax errors. Unresolved references do not matter here.
     */
    private static Expression parse(final String expression) {
        final String text = """
                module test {
                    data:
                        @A { 'a' := %s; }
                        quotient real data 'x';
                }
                """.formatted(expression);
        final DataDescriptionModule module = LanguageHelper.parseAllowingErrors("test.ddl", text);
        final Resource resource = module.eResource();
        final List<String> syntaxErrors = resource.getErrors()
                                                  .stream()
                                                  .filter(XtextSyntaxDiagnostic.class::isInstance)
                                                  .map(Resource.Diagnostic::getMessage)
                                                  .toList();
        Assertions.assertTrue(syntaxErrors.isEmpty(), () -> expression + ": " + syntaxErrors);

        final TreeIterator<EObject> contents = resource.getAllContents();
        while(contents.hasNext()) {
            if(contents.next() instanceof Attribute attribute) {
                return attribute.getValue();
            }
        }

        throw new IllegalStateException("The text has no attribute.");
    }

    /**
     * @return The expression after it was written to XMI and read again.
     */
    private static Expression throughXmi(final Expression expression) throws IOException {
        final URI uri = URI.createURI("expression.xmi");
        final Expression copy = EcoreUtil.copy(expression);
        final Resource written = new XMIResourceImpl(uri);
        written.getContents().add(copy);

        final ByteArrayOutputStream output = new ByteArrayOutputStream();
        written.save(output, Map.of());

        final byte[] bytes = output.toByteArray();
        final Resource read = new XMIResourceImpl(uri);
        read.load(new ByteArrayInputStream(bytes), Map.of());

        return (Expression) read.getContents().getFirst();
    }

    @Nested
    @DisplayName("given an expression without operators")
    public class GivenNoOperators {
        @Test
        public void theElementsOfAnArrayAreTheirValues() {
            // when
            final Expression expression = parse("[1, (2)]");

            // then
            final ArrayExpression array = Assertions.assertInstanceOf(ArrayExpression.class, expression);
            final List<Expression> values = array.getValues();
            Assertions.assertInstanceOf(IntegerLiteral.class, values.get(0));
            Assertions.assertInstanceOf(IntegerLiteral.class, values.get(1));
        }

        @Test
        public void theLiteralIsTheOnlyObject() {
            // when
            final Expression expression = parse("3");

            // then
            Assertions.assertInstanceOf(IntegerLiteral.class, expression);
            Assertions.assertInstanceOf(Attribute.class, expression.eContainer());
        }

        @ParameterizedTest
        @ValueSource(strings = {"3", "\"text\"", "true", "[1, 2]", "1 + 2", "-3", "1 < 2", "true OR false"})
        public void parenthesesAroundTheExpressionDoNotChangeTheModel(final String text) {
            // when
            final Expression without = parse(text);
            final Expression with = parse("((" + text + "))");

            // then
            assertEqualModels(without, with);
        }
    }

    @Nested
    @DisplayName("given an expression with operators")
    public class GivenOperators {
        @Test
        public void aNegationAppliesToTheComparisonAfterIt() {
            // when
            final Expression expression = parse("!a = b OR c");

            // then
            final OrExpression or = Assertions.assertInstanceOf(OrExpression.class, expression);
            final List<Expression> operands = or.getSubExpressions();
            Assertions.assertEquals(2, operands.size());

            final Expression first = operands.get(0);
            final Expression second = operands.get(1);
            final NotExpression not = Assertions.assertInstanceOf(NotExpression.class, first);
            Assertions.assertInstanceOf(ComparisonExpression.class, not.getOperand());
            Assertions.assertInstanceOf(ValueDefinitionReference.class, second);
        }

        @Test
        public void aProductIsAnOperandOfTheSum() {
            // when
            final Expression expression = parse("a + b * c");

            // then
            final AddOrSubtractExpression sum = Assertions.assertInstanceOf(AddOrSubtractExpression.class, expression);
            final List<Expression> operands = sum.getOperands();
            Assertions.assertInstanceOf(ValueDefinitionReference.class, sum.getLeftOperand());
            Assertions.assertEquals(1, operands.size());
            Assertions.assertInstanceOf(MultiplyDivideModuloExpression.class, operands.getFirst());
        }

        @Test
        public void aRepeatedOperatorIsOneObject() {
            // when
            final Expression expression = parse("10 - 3 - 2");

            // then
            final AddOrSubtractExpression difference = Assertions.assertInstanceOf(AddOrSubtractExpression.class,
                                                                                   expression);
            final List<AddOrSubtractOperator> operators = difference.getOperators();
            final List<AddOrSubtractOperator> expectedOperators = List.of(AddOrSubtractOperator.SUBTRACT,
                                                                          AddOrSubtractOperator.SUBTRACT);
            Assertions.assertInstanceOf(IntegerLiteral.class, difference.getLeftOperand());
            Assertions.assertEquals(expectedOperators, operators);
            Assertions.assertEquals(2, difference.getOperands().size());
        }

        @Test
        public void aSignBelongsToTheBaseOfThePower() {
            // when
            final Expression expression = parse("-2^2");

            // then
            final PowerOfExpression power = Assertions.assertInstanceOf(PowerOfExpression.class, expression);
            Assertions.assertInstanceOf(UnaryAddOrSubtractExpression.class, power.getLeftOperand());
        }

        @ParameterizedTest
        @ValueSource(strings = {"a^b", "2^x", "2^k", "a ^ b", "a^'b'"})
        public void theExponentOfAPowerMayBeAName(final String text) {
            // when
            final Expression expression = parse(text);

            // then
            final PowerOfExpression power = Assertions.assertInstanceOf(PowerOfExpression.class, expression);
            Assertions.assertInstanceOf(ValueDefinitionReference.class, power.getRightOperand());
        }

        @Test
        public void parenthesesGroupTheirContent() {
            // when
            final Expression expression = parse("(a + b) * c");

            // then
            final MultiplyDivideModuloExpression product = Assertions.assertInstanceOf(
                    MultiplyDivideModuloExpression.class, expression);
            Assertions.assertInstanceOf(AddOrSubtractExpression.class, product.getLeftOperand());
        }

        @ParameterizedTest
        @CsvSource({"-2^2, 4", "-(2^2), -4", "2^3^2, 512", "(2^3)^2, 64", "1 + 2 * 3, 7", "(1 + 2) * 3, 9"})
        public void theValueFollowsThePrecedence(final String text, final double expected) {
            // when
            final Object value = evaluate(text);

            // then
            final Number number = Assertions.assertInstanceOf(Number.class, value);
            Assertions.assertEquals(expected, number.doubleValue());
        }
    }

    @Nested
    @DisplayName("given an expression with every kind of operator")
    public class GivenEveryOperator {
        @ParameterizedTest
        @ValueSource(strings = {">", ">=", "=", "!=", "<=", "<"})
        public void theLiteralOfAComparisonIsItsSyntax(final String syntax) {
            // when
            final EEnumLiteral literal = ExpressionsPackage.Literals.COMPARISON_OPERATOR
                                                                    .getEEnumLiteralByLiteral(syntax);

            // then
            final ComparisonExpression comparison = (ComparisonExpression) parse("1 " + syntax + " 2");
            final ComparisonOperator operator = comparison.getComparison()
                                                          .getFirst()
                                                          .getOperator();
            Assertions.assertEquals(operator, literal.getInstance());
        }

        @ParameterizedTest
        @ValueSource(strings = {"*", "/", "%"})
        public void theLiteralOfAProductIsItsSyntax(final String syntax) {
            // when
            final EEnumLiteral literal = ExpressionsPackage.Literals.MULTIPLY_DIVIDE_MODULO_OPERATOR
                                                                    .getEEnumLiteralByLiteral(syntax);

            // then
            final MultiplyDivideModuloExpression product = (MultiplyDivideModuloExpression) parse("1 " + syntax + " 2");
            final MultiplyDivideModuloOperator operator = product.getOperators()
                                                                 .getFirst();
            Assertions.assertEquals(operator, literal.getInstance());
        }

        @ParameterizedTest
        @ValueSource(strings = {"+", "-"})
        public void theLiteralOfASumIsItsSyntax(final String syntax) {
            // when
            final EEnumLiteral literal = ExpressionsPackage.Literals.ADD_OR_SUBTRACT_OPERATOR
                                                                    .getEEnumLiteralByLiteral(syntax);

            // then
            final AddOrSubtractExpression sum = (AddOrSubtractExpression) parse("1 " + syntax + " 2");
            final AddOrSubtractOperator operator = sum.getOperators()
                                                      .getFirst();
            Assertions.assertEquals(operator, literal.getInstance());
        }

        @ParameterizedTest
        @ValueSource(strings = {"1 + 2 - 3", "1 * 2 / 3 % 4", "-2^+3", "!1 > 2", "1 >= 2", "1 = 2", "1 != 2", "1 <= 2",
                                "1 < 2", "true AND false XOR true OR false", "[1, \"text\", 2.5]"})
        public void theModelIsTheSameAfterXmi(final String text) throws IOException {
            // given
            final Expression expression = parse(text);

            // when
            final Expression read = throughXmi(expression);

            // then
            assertEqualModels(expression, read);
        }
    }
}
