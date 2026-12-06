package de.evoal.core.api.utils;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.languages.model.interpreter.numeric.ArithmeticNumberOperations;

class ArithmeticNumberOperationsTest {
    @Nested
    @DisplayName("given two integers")
    class GivenTwoIntegers {
        @Test
        void aDivisionByZeroIsInfinite() {
            Assertions.assertEquals(Double.POSITIVE_INFINITY, ArithmeticNumberOperations.divide(1, 0));
        }

        @Test
        void theModuloIsTheRemainder() {
            Assertions.assertEquals(1, ArithmeticNumberOperations.modulo(10, 3));
        }

        @Test
        void thePowerIsAnInteger() {
            Assertions.assertEquals(8, ArithmeticNumberOperations.pow(2, 3));
        }

        @Test
        void aFractionalQuotientIsAReal() {
            Assertions.assertEquals(0.2, ArithmeticNumberOperations.divide(1, 5));
        }

        @Test
        void theSumIsAnInteger() {
            Assertions.assertEquals(5, ArithmeticNumberOperations.add(2, 3));
        }

        @Test
        void theQuotientIsAReal() {
            Assertions.assertEquals(2.0, ArithmeticNumberOperations.divide(6, 3));
        }

        @Test
        void theProductIsAnInteger() {
            Assertions.assertEquals(12, ArithmeticNumberOperations.multiply(3, 4));
        }

        @Test
        void theDifferenceIsAnInteger() {
            Assertions.assertEquals(1, ArithmeticNumberOperations.minus(4, 3));
        }
    }

    @Nested
    @DisplayName("given two longs")
    class GivenTwoLongs {
        @Test
        void theModuloIsTheRemainder() {
            Assertions.assertEquals(2L, ArithmeticNumberOperations.modulo(14L, 3L));
        }

        @Test
        void thePowerIsALong() {
            Assertions.assertEquals(27L, ArithmeticNumberOperations.pow(3L, 3L));
        }

        @Test
        void theSumIsALong() {
            Assertions.assertEquals(10L, ArithmeticNumberOperations.add(7L, 3L));
        }

        @Test
        void theQuotientIsAReal() {
            Assertions.assertEquals(2.0, ArithmeticNumberOperations.divide(8L, 4L));
            Assertions.assertEquals(2.5, ArithmeticNumberOperations.divide(5L, 2L));
        }

        @Test
        void theProductIsALong() {
            Assertions.assertEquals(20L, ArithmeticNumberOperations.multiply(4L, 5L));
        }

        @Test
        void theDifferenceIsALong() {
            Assertions.assertEquals(5L, ArithmeticNumberOperations.minus(10L, 5L));
        }
    }

    @Nested
    @DisplayName("given two doubles")
    class GivenTwoDoubles {
        @Test
        void thePowerIsADouble() {
            Assertions.assertEquals(16.0, ArithmeticNumberOperations.pow(4.0, 2.0));
        }

        @Test
        void theSumIsADouble() {
            Assertions.assertEquals(5.5, ArithmeticNumberOperations.add(2.2, 3.3));
        }

        @Test
        void theQuotientIsADouble() {
            Assertions.assertEquals(2.5, ArithmeticNumberOperations.divide(5.0, 2.0));
        }

        @Test
        void theProductIsADouble() {
            Assertions.assertEquals(9.0, ArithmeticNumberOperations.multiply(3.0, 3.0));
        }

        @Test
        void theDifferenceIsCloseToTheExactOne() {
            // when
            final double actual = ((Number)ArithmeticNumberOperations.minus(4.4, 3.3)).doubleValue();

            // then
            final double delta = 0.000000000000001;
            Assertions.assertTrue(actual - delta < 1.1 && 1.1 < actual + delta);
        }
    }

    @Nested
    @DisplayName("given operands of different number types")
    class GivenMixedOperands {
        @Test
        void theQuotientIsAReal() {
            Assertions.assertEquals(2.5, ArithmeticNumberOperations.divide(5, 2L));
            Assertions.assertEquals(0.25, ArithmeticNumberOperations.divide(1, 4.0));
        }
    }

    @Nested
    @DisplayName("given an exponent of zero, one or below zero")
    class GivenASpecialExponent {
        @Test
        void aNegativeExponentGivesARealPower() {
            Assertions.assertEquals(0.5, ArithmeticNumberOperations.pow(2, -1));
            Assertions.assertEquals(0.25, ArithmeticNumberOperations.pow(2L, -2L));
        }

        @Test
        void anExponentOfOneGivesTheBase() {
            Assertions.assertEquals(2, ArithmeticNumberOperations.pow(2, 1));
            Assertions.assertEquals(2L, ArithmeticNumberOperations.pow(2L, 1L));
        }

        @Test
        void anExponentOfZeroGivesOne() {
            Assertions.assertEquals(1, ArithmeticNumberOperations.pow(2, 0));
            Assertions.assertEquals(1L, ArithmeticNumberOperations.pow(2L, 0L));
            Assertions.assertEquals(1, ArithmeticNumberOperations.pow(0, 0));
        }
    }

    @Nested
    @DisplayName("given operands of an unsupported type")
    class GivenAnUnsupportedType {
        @Test
        void theAdditionIsRejected() {
            // given
            final AtomicInteger left = new AtomicInteger(1);
            final AtomicInteger right = new AtomicInteger(1);

            // when
            final Exception exception = Assertions.assertThrows(IllegalArgumentException.class, () -> {
                ArithmeticNumberOperations.add(left, right);
            });

            // then
            Assertions.assertTrue(exception.getMessage().contains("Parameters of types"));
        }
    }
}
