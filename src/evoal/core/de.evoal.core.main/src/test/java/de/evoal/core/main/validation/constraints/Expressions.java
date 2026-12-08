package de.evoal.core.main.validation.constraints;

import java.util.List;

import de.evoal.languages.v202704.base.expressions.AddOrSubtractExpression;
import de.evoal.languages.v202704.base.expressions.AddOrSubtractOperator;
import de.evoal.languages.v202704.base.expressions.ComparisonExpression;
import de.evoal.languages.v202704.base.expressions.ComparisonOperator;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.IntegerLiteral;
import de.evoal.languages.v202704.base.expressions.MultiplyDivideModuloExpression;
import de.evoal.languages.v202704.base.expressions.MultiplyDivideModuloOperator;
import de.evoal.languages.v202704.base.expressions.PartialComparisonExpression;
import de.evoal.languages.v202704.base.expressions.RealLiteral;
import de.evoal.languages.v202704.base.expressions.UnaryAddOrSubtractExpression;
import de.evoal.languages.v202704.base.expressions.XorExpression;

/**
 * Builds expressions as the parser does, e.g. {@code 2.0 / 4.0} as a product of two literals.
 */
final class Expressions {
    private static final ExpressionsFactory FACTORY = ExpressionsFactory.eINSTANCE;

    private Expressions() {
    }

    static RealLiteral real(final double value) {
        final RealLiteral literal = FACTORY.createRealLiteral();
        literal.setLiteral(value);
        return literal;
    }

    static IntegerLiteral integer(final int value) {
        final IntegerLiteral literal = FACTORY.createIntegerLiteral();
        literal.setLiteral(value);
        return literal;
    }

    /**
     * @return {@code operators expression}, e.g. {@code - 0.5}.
     */
    static UnaryAddOrSubtractExpression unary(final Expression expression,
                                              final AddOrSubtractOperator... operators) {
        final UnaryAddOrSubtractExpression unary = FACTORY.createUnaryAddOrSubtractExpression();
        unary.getOperators().addAll(List.of(operators));
        unary.setSubExpression(expression);
        return unary;
    }

    /**
     * @return {@code left operator right}, e.g. {@code 2.0 / 4.0}.
     */
    static MultiplyDivideModuloExpression product(final Expression left,
                                                  final MultiplyDivideModuloOperator operator,
                                                  final Expression right) {
        final MultiplyDivideModuloExpression product = FACTORY.createMultiplyDivideModuloExpression();
        product.setLeftOperand(left);
        product.getOperators().add(operator);
        product.getOperands().add(right);
        return product;
    }

    /**
     * @return {@code left operator right}, e.g. {@code self.'c1' + self.'c2'}.
     */
    static AddOrSubtractExpression sum(final Expression left,
                                       final AddOrSubtractOperator operator,
                                       final Expression right) {
        final AddOrSubtractExpression sum = FACTORY.createAddOrSubtractExpression();
        sum.setLeftOperand(left);
        sum.getOperators().add(operator);
        sum.getOperands().add(right);
        return sum;
    }

    /**
     * @return {@code left operator right}, e.g. {@code self.'c1' + self.'c2' >= 4.0}.
     */
    static ComparisonExpression comparison(final Expression left,
                                           final ComparisonOperator operator,
                                           final Expression right) {
        final PartialComparisonExpression partial = FACTORY.createPartialComparisonExpression();
        partial.setOperator(operator);
        partial.setSubExpression(right);

        final ComparisonExpression comparison = FACTORY.createComparisonExpression();
        comparison.setLeftOperand(left);
        comparison.getComparison().add(partial);
        return comparison;
    }

    /**
     * @return {@code first XOR second XOR ...}, e.g. {@code self.'c1' >= 2.0 XOR self.'c2' >= 2.0}.
     */
    static XorExpression xor(final Expression... operands) {
        final XorExpression xor = FACTORY.createXorExpression();
        xor.getSubExpressions().addAll(List.of(operands));
        return xor;
    }
}
