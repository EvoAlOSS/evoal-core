package de.evoal.core.api.languages;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceImpl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.interpreter.ConstantEvaluator;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.dl.DefinitionModule;

/**
 * Tests the parsed expressions (#397): {@link ConstantEvaluator} computes them in the order of the
 *   precedence of their operators, and their model is the same after XMI. {@code evoal-lang}
 *   tests the structure of the model (expression-structure.test.ts).
 */
public class ExpressionParsingTest {
    private static void assertEqualModels(final Expression expected, final Expression actual) {
        final boolean isEqual = EcoreUtil.equals(expected, actual);

        Assertions.assertTrue(isEqual, () -> expected + " differs from " + actual);
    }

    private static Object evaluate(final String text) {
        final Expression expression = parse("real", text);

        return new ConstantEvaluator().doSwitch(expression);
    }

    /**
     * @return The value of the constant {@code 'c'} of the given type in a DL module.
     */
    private static Expression parse(final String type, final String expression) {
        final String text = """
                module test {
                    const %s 'c' := %s;
                }
                """.formatted(type, expression);
        final DefinitionModule module = LanguageHelper.parse("test.dl", text);

        return module.getConstants()
                     .getFirst()
                     .getValue();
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
    @DisplayName("given an expression with operators")
    public class GivenOperators {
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
        @ParameterizedTest(name = "{1}")
        @CsvSource(delimiter = '|', quoteCharacter = '\'', value = {
                "real | 1 + 2 - 3", "real | 1 * 2 / 3 % 4", "real | -2^+3", "boolean | !1 > 2", "boolean | 1 >= 2",
                "boolean | 1 = 2", "boolean | 1 != 2", "boolean | 1 <= 2", "boolean | 1 < 2",
                "boolean | true AND false XOR true OR false", "array real | [1, 2.5]", "string | \"text\""})
        public void theModelIsTheSameAfterXmi(final String type, final String text) throws IOException {
            // given
            final Expression expression = parse(type, text);

            // when
            final Expression read = throughXmi(expression);

            // then
            assertEqualModels(expression, read);
        }
    }
}
