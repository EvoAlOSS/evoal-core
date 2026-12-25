package de.evoal.optimisation.gp.api;

import java.util.function.DoubleBinaryOperator;
import java.util.function.DoubleUnaryOperator;

/**
 * The operation of a function node of an expression. The operands are the values of the
 *   containments of the node, in the order of its attributes. A function of one or two operands
 *   is applied to them without an array ({@link #apply(double)}, {@link #apply(double, double)}),
 *   every other one to the array of its operands ({@link #apply(double[])}).
 */
public interface ExpressionFunction {
    /**
     * @return A function of two operands.
     */
    static ExpressionFunction binary(final DoubleBinaryOperator operation) {
        return new ExpressionFunction() {
            @Override
            public double apply(final double left, final double right) {
                return operation.applyAsDouble(left, right);
            }

            @Override
            public double apply(final double[] operands) {
                return operation.applyAsDouble(operands[0], operands[1]);
            }

            @Override
            public int arity() {
                return 2;
            }
        };
    }

    /**
     * @return A function of one operand.
     */
    static ExpressionFunction unary(final DoubleUnaryOperator operation) {
        return new ExpressionFunction() {
            @Override
            public double apply(final double operand) {
                return operation.applyAsDouble(operand);
            }

            @Override
            public double apply(final double[] operands) {
                return operation.applyAsDouble(operands[0]);
            }

            @Override
            public int arity() {
                return 1;
            }
        };
    }

    /**
     * Applies a function of one operand. The default passes it in an array to
     *   {@link #apply(double[])}.
     *
     * @param operand The value of the operand.
     * @return The value of the function.
     */
    default double apply(final double operand) {
        return apply(new double[] {operand});
    }

    /**
     * Applies a function of two operands. The default passes them in an array to
     *   {@link #apply(double[])}.
     *
     * @param left The value of the first operand.
     * @param right The value of the second operand.
     * @return The value of the function.
     */
    default double apply(final double left, final double right) {
        return apply(new double[] {left, right});
    }

    /**
     * @param operands The values of the operands, {@link #arity()} many.
     * @return The value of the function.
     */
    double apply(double[] operands);

    /**
     * @return The number of operands.
     */
    int arity();
}
