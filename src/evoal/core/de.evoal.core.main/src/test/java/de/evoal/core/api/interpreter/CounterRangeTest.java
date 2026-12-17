package de.evoal.core.api.interpreter;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.IntegerLiteral;
import de.evoal.languages.v202704.base.expressions.MultiplyDivideModuloExpression;
import de.evoal.languages.v202704.base.expressions.MultiplyDivideModuloOperator;
import de.evoal.languages.v202704.execution.CounterRange;
import de.evoal.languages.v202704.execution.ExecutionFactory;

/**
 * Tests the counter range of loops, {@code [start to end increment by increment]}: start and
 *   end are inclusive, and an increment that never reaches the end is rejected (#332).
 */
public class CounterRangeTest {
    @SuppressWarnings("unchecked")
    private static List<Integer> count(final int start, final int end, final int increment) {
        final ProgramExecutionSwitch interpreter = new ProgramExecutionSwitch(new InterpreterState());
        final Stream<Integer> values = (Stream<Integer>) interpreter.doSwitch(range(start, end, increment));

        return values.toList();
    }

    private static IntegerLiteral integer(final int value) {
        final IntegerLiteral literal = ExpressionsFactory.eINSTANCE.createIntegerLiteral();
        literal.setLiteral(value);

        return literal;
    }

    private static CounterRange range(final int start, final int end, final int increment) {
        final CounterRange range = ExecutionFactory.eINSTANCE.createCounterRange();
        range.setStart(integer(start));
        range.setEnd(integer(end));
        range.setIncrement(integer(increment));

        return range;
    }

    @Nested
    @DisplayName("given a counter range whose increment reaches the end")
    public class GivenAReachableEnd {
        @Test
        public void aDescendingRangeIncludesBothEnds() {
            Assertions.assertEquals(List.of(3, 2, 1, 0), count(3, 0, -1));
            Assertions.assertEquals(List.of(-1, -3, -5), count(-1, -5, -2));
        }

        @Test
        public void anAscendingRangeIncludesBothEnds() {
            Assertions.assertEquals(List.of(0, 2, 4, 6, 8, 10), count(0, 10, 2));
            Assertions.assertEquals(List.of(0, 3, 6, 9), count(0, 10, 3));
        }

        @Test
        public void aRangeEndingAtTheLargestIntDoesNotWrapAround() {
            // when
            final List<Integer> values = count(Integer.MAX_VALUE - 1, Integer.MAX_VALUE, 1);

            // then
            Assertions.assertEquals(List.of(Integer.MAX_VALUE - 1, Integer.MAX_VALUE), values);
        }

        @Test
        public void aRangeWithEqualStartAndEndGivesOneValue() {
            Assertions.assertEquals(List.of(3), count(3, 3, 1));
            Assertions.assertEquals(List.of(3), count(3, 3, -1));
        }
    }

    @Nested
    @DisplayName("given a division of integers as a bound")
    public class GivenADivisionOfIntegers {
        @Test
        public void itsFractionIsCut() {
            // given
            final CounterRange range = range(0, 0, 1);
            final MultiplyDivideModuloExpression end = ExpressionsFactory.eINSTANCE
                                                                         .createMultiplyDivideModuloExpression();
            end.setLeftOperand(integer(5));
            end.getOperators().add(MultiplyDivideModuloOperator.DIVIDE);
            end.getOperands().add(integer(2));
            range.setEnd(end);

            // when
            @SuppressWarnings("unchecked")
            final Stream<Integer> values = (Stream<Integer>) new ProgramExecutionSwitch(new InterpreterState())
                    .doSwitch(range);

            // then
            Assertions.assertEquals(List.of(0, 1, 2), values.toList());
        }
    }

    @Nested
    @DisplayName("given a counter range whose increment never reaches the end")
    public class GivenAnUnreachableEnd {
        @Test
        public void anIncrementOfZeroIsRejected() {
            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> count(0, 10, 0));

            // then
            Assertions.assertEquals("The increment of the counter range [0 to 10 increment by 0] must not be 0.",
                                    e.getMessage());
        }

        @Test
        public void anIncrementPointingAwayFromTheEndIsRejected() {
            // when
            final IllegalArgumentException up = Assertions.assertThrows(IllegalArgumentException.class,
                                                                        () -> count(0, 10, -1));
            final IllegalArgumentException down = Assertions.assertThrows(IllegalArgumentException.class,
                                                                          () -> count(10, 0, 2));

            // then
            Assertions.assertEquals("The counter range [0 to 10 increment by -1] counts up, "
                                    + "so its increment must be positive.",
                                    up.getMessage());
            Assertions.assertEquals("The counter range [10 to 0 increment by 2] counts down, "
                                    + "so its increment must be negative.",
                                    down.getMessage());
        }
    }
}
