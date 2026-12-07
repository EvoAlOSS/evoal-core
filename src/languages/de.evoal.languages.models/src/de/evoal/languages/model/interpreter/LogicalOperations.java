package de.evoal.languages.model.interpreter;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;

/**
 * The logical operators and the equality of the expression language, shared by every
 *   evaluator of expressions so that they all give the same results.
 *
 * <ul>
 *   <li>{@code AND}, {@code OR}, {@code XOR} and {@code NOT} take boolean operands only. Any
 *     other operand, {@code null} included, is a {@link NonBooleanOperandException} that names
 *     the operator and the value.</li>
 *   <li>{@code AND} and {@code OR} stop at the first operand that decides the result, so later
 *     operands are not evaluated.</li>
 *   <li>{@code XOR} is true if an odd number of its operands is true.</li>
 *   <li>Two numbers are equal if their values are equal, whatever their types ({@code 1 = 1.0}
 *     is true). If one of them is a {@code float} or {@code double}, both are compared as
 *     {@code double}, so {@code NaN} is not equal to itself and {@code 0.0} equals
 *     {@code -0.0}. Otherwise they are compared exactly: whole numbers as {@link BigInteger},
 *     a {@link BigDecimal} by its value. Other values are equal if
 *     {@link Objects#equals(Object, Object)} says so.</li>
 * </ul>
 */
public final class LogicalOperations {
    private LogicalOperations() {
    }

    /**
     * Evaluates the operands of an {@code AND} from left to right until one is false.
     *
     * @param operands The operands.
     * @param evaluator Evaluates one operand.
     * @param <T> The type of the operands.
     * @return Whether every operand is true.
     * @throws NonBooleanOperandException if an evaluated operand is not a boolean.
     */
    public static <T> boolean and(final List<T> operands, final Function<? super T, Object> evaluator) {
        for(final T operand : operands) {
            final Object value = evaluator.apply(operand);

            if(!requireBoolean("AND", value)) {
                return false;
            }
        }

        return true;
    }

    private static BigDecimal bigDecimalOf(final Number number) {
        if(number instanceof BigDecimal decimal) {
            return decimal;
        }

        return new BigDecimal(bigIntegerOf(number));
    }

    private static BigInteger bigIntegerOf(final Number number) {
        if(number instanceof BigInteger integer) {
            return integer;
        }

        return BigInteger.valueOf(number.longValue());
    }

    /**
     * @param left The left operand.
     * @param right The right operand.
     * @return Whether both operands are equal: numbers by their values (see the class
     *   documentation), other values by {@link Objects#equals(Object, Object)}.
     */
    public static boolean isEqual(final Object left, final Object right) {
        if(left instanceof Number leftNumber && right instanceof Number rightNumber) {
            return numbersAreEqual(leftNumber, rightNumber);
        }

        return Objects.equals(left, right);
    }

    private static boolean isFloatingPoint(final Number number) {
        return number instanceof Double || number instanceof Float;
    }

    private static boolean isWholeNumber(final Number number) {
        return number instanceof Integer
                || number instanceof Long
                || number instanceof Short
                || number instanceof Byte
                || number instanceof BigInteger
                || number instanceof AtomicInteger
                || number instanceof AtomicLong;
    }

    /**
     * @param operand The value of the operand of a {@code NOT}.
     * @return The negated operand.
     * @throws NonBooleanOperandException if the operand is not a boolean.
     */
    public static boolean not(final Object operand) {
        return !requireBoolean("NOT", operand);
    }

    private static boolean numbersAreEqual(final Number left, final Number right) {
        final boolean exact = (isWholeNumber(left) || left instanceof BigDecimal)
                && (isWholeNumber(right) || right instanceof BigDecimal);

        if(isFloatingPoint(left) || isFloatingPoint(right) || !exact) {
            return left.doubleValue() == right.doubleValue();
        }

        if(left instanceof BigDecimal || right instanceof BigDecimal) {
            return bigDecimalOf(left).compareTo(bigDecimalOf(right)) == 0;
        }

        return bigIntegerOf(left).equals(bigIntegerOf(right));
    }

    /**
     * Evaluates the operands of an {@code OR} from left to right until one is true.
     *
     * @param operands The operands.
     * @param evaluator Evaluates one operand.
     * @param <T> The type of the operands.
     * @return Whether at least one operand is true.
     * @throws NonBooleanOperandException if an evaluated operand is not a boolean.
     */
    public static <T> boolean or(final List<T> operands, final Function<? super T, Object> evaluator) {
        for(final T operand : operands) {
            final Object value = evaluator.apply(operand);

            if(requireBoolean("OR", value)) {
                return true;
            }
        }

        return false;
    }

    private static boolean requireBoolean(final String operator, final Object operand) {
        if(operand instanceof Boolean value) {
            return value;
        }

        if(operand == null) {
            throw new NonBooleanOperandException("The operands of " + operator
                                                  + " must be boolean, but one has no value.");
        }

        final String type = operand.getClass().getSimpleName();

        throw new NonBooleanOperandException("The operands of " + operator + " must be boolean, but one is "
                                             + operand + " (" + type + ").");
    }

    /**
     * Evaluates every operand of an {@code XOR}.
     *
     * @param operands The operands.
     * @param evaluator Evaluates one operand.
     * @param <T> The type of the operands.
     * @return Whether an odd number of operands is true.
     * @throws NonBooleanOperandException if an evaluated operand is not a boolean.
     */
    public static <T> boolean xor(final List<T> operands, final Function<? super T, Object> evaluator) {
        boolean result = false;

        for(final T operand : operands) {
            final Object value = evaluator.apply(operand);

            result = result ^ requireBoolean("XOR", value);
        }

        return result;
    }
}
