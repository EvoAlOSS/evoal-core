package de.evoal.surrogate.main.internal;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import de.evoal.languages.v202704.base.expressions.Factor;

/**
 * The printer writes number literals with their SI prefix after a space, e.g. {@code 100 µ}
 *   (#372, #395).
 */
public class UseCasePrinterTest {
    @Nested
    @DisplayName("given a number literal without a prefix")
    class WithoutPrefix {
        @Test
        public void nothingFollowsTheNumber() {
            // when
            final String prefix = UseCasePrinter.prefix(Factor.NONE);

            // then
            Assertions.assertEquals("", prefix);
        }
    }

    @Nested
    @DisplayName("given a number literal with a prefix")
    class WithPrefix {
        @Test
        public void everyPrefixHasItsOwnSymbol() {
            // when
            final Set<String> prefixes = Arrays.stream(Factor.values())
                                               .filter(factor -> factor != Factor.NONE)
                                               .map(UseCasePrinter::prefix)
                                               .collect(Collectors.toSet());

            // then
            Assertions.assertEquals(Factor.values().length - 1, prefixes.size());
            Assertions.assertFalse(prefixes.contains(""));
        }

        @ParameterizedTest
        @CsvSource({ "MICRO, ' µ'", "MILLI, ' m'", "KILO, ' k'", "MEGA, ' M'", "EXA, ' E'", "DEKA, ' da'" })
        public void theSymbolOfTheLanguagesFollowsASpace(final Factor factor, final String expected) {
            // when
            final String prefix = UseCasePrinter.prefix(factor);

            // then
            Assertions.assertEquals(expected, prefix);
        }
    }
}
