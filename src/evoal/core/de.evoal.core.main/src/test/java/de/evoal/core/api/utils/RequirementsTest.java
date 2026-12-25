package de.evoal.core.api.utils;

import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class RequirementsTest {
    @Nested
    @DisplayName("given a false condition")
    public class GivenAFalseCondition {
        @Test
        public void requiringTrueReportsThatTrueWasExpected() {
            // when
            final IllegalArgumentException exception = Assertions.assertThrows(IllegalArgumentException.class,
                                                                               () -> Requirements.requireTrue(false));

            // then
            Assertions.assertEquals("Value expected to be true.", exception.getMessage());
        }
    }

    @Nested
    @DisplayName("given a value that is no probability")
    public class GivenNoProbability {
        @ParameterizedTest
        @ValueSource(doubles = { -0.1, 1.1, Double.NaN, Double.POSITIVE_INFINITY })
        public void theValueIsRejectedAsProbability(final double value) {
            Assertions.assertThrows(IllegalArgumentException.class, () -> Requirements.requireProbability(value));
        }

        @ParameterizedTest
        @ValueSource(doubles = { 0.0, 0.5, 1.0 })
        public void aValidProbabilityIsReturnedUnchanged(final double value) {
            Assertions.assertEquals(value, Requirements.requireProbability(value));
        }
    }

    @Nested
    @DisplayName("given a value that may be negative")
    public class GivenAPossiblyNegativeValue {
        @ParameterizedTest
        @ValueSource(doubles = { -1.0, -Double.MIN_VALUE, Double.NaN })
        public void negativeValuesAndNaNAreRejected(final double value) {
            Assertions.assertThrows(IllegalArgumentException.class, () -> Requirements.nonNegative(value));
        }

        @ParameterizedTest
        @ValueSource(doubles = { 0.0, 2.5, Double.POSITIVE_INFINITY })
        public void aNonNegativeValueIsReturnedUnchanged(final double value) {
            Assertions.assertEquals(value, Requirements.nonNegative(value));
        }
    }

    @Nested
    @DisplayName("given an element of the wrong type in a list")
    public class GivenAnElementOfTheWrongType {
        @Test
        public void theMessageNamesBothTypes() {
            // given
            final List<Object> list = List.of("text");

            // when
            final IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> Requirements.requireType(list, 0, Integer.class));

            // then
            Assertions.assertEquals("Object of type java.lang.String is not assignable to type java.lang.Integer.",
                                    exception.getMessage());
        }
    }

    @Nested
    @DisplayName("given a passing check with a message supplier")
    public class GivenAPassingCheckWithASupplier {
        private final Supplier<String> message = () -> Assertions.fail("The message supplier must not be called.");

        @Test
        public void requiringTrueDoesNotCallTheSupplier() {
            // when
            final Executable call = () -> Requirements.requireTrue(true, message);

            // then
            Assertions.assertDoesNotThrow(call);
        }

        @Test
        public void requiringFalseDoesNotCallTheSupplier() {
            // when
            final Executable call = () -> Requirements.requireFalse(false, message);

            // then
            Assertions.assertDoesNotThrow(call);
        }

        @Test
        public void requiringNotNullDoesNotCallTheSupplier() {
            // when
            final Executable call = () -> Requirements.requireNotNull(new Object(), message);

            // then
            Assertions.assertDoesNotThrow(call);
        }
    }

    @Nested
    @DisplayName("given a failing check with a message supplier")
    public class GivenAFailingCheckWithASupplier {
        private final Supplier<String> message = () -> "The supplied message.";

        @Test
        public void requiringTrueReportsTheSuppliedMessage() {
            // when
            final IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> Requirements.requireTrue(false, message));

            // then
            Assertions.assertEquals("The supplied message.", exception.getMessage());
        }

        @Test
        public void requiringFalseReportsTheSuppliedMessage() {
            // when
            final IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> Requirements.requireFalse(true, message));

            // then
            Assertions.assertEquals("The supplied message.", exception.getMessage());
        }

        @Test
        public void requiringNotNullReportsThePrefixAndTheSuppliedMessage() {
            // when
            final NullPointerException exception = Assertions.assertThrows(
                    NullPointerException.class,
                    () -> Requirements.requireNotNull(null, message));

            // then
            Assertions.assertEquals("Object is not allowed to be null: The supplied message.", exception.getMessage());
        }
    }

    @Nested
    @DisplayName("given a failing check with a null supplier")
    public class GivenAFailingCheckWithANullSupplier {
        private final Supplier<String> message = null;

        @Test
        public void requiringTrueReportsTheFailedCheckWithoutMessage() {
            // when
            final IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> Requirements.requireTrue(false, message));

            // then
            Assertions.assertNull(exception.getMessage());
        }

        @Test
        public void requiringFalseReportsTheFailedCheckWithoutMessage() {
            // when
            final IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> Requirements.requireFalse(true, message));

            // then
            Assertions.assertNull(exception.getMessage());
        }

        @Test
        public void requiringNotNullReportsThePrefixFollowedByNull() {
            // when
            final NullPointerException exception = Assertions.assertThrows(
                    NullPointerException.class,
                    () -> Requirements.requireNotNull(null, message));

            // then
            Assertions.assertEquals("Object is not allowed to be null: null", exception.getMessage());
        }
    }
}
