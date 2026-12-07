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

import de.evoal.languages.v202704.base.expressions.SiPrefix;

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
            final String prefix = UseCasePrinter.prefix(SiPrefix.NONE);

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
            final Set<String> prefixes = Arrays.stream(SiPrefix.values())
                                               .filter(prefix -> prefix != SiPrefix.NONE)
                                               .map(UseCasePrinter::prefix)
                                               .collect(Collectors.toSet());

            // then
            Assertions.assertEquals(SiPrefix.values().length - 1, prefixes.size());
            Assertions.assertFalse(prefixes.contains(""));
        }

        @ParameterizedTest
        @CsvSource({ "MICRO, ' µ'", "MILLI, ' m'", "KILO, ' k'", "MEGA, ' M'", "EXA, ' E'", "DECA, ' da'",
                     "QUETTA, ' Q'", "RONNA, ' R'", "RONTO, ' r'", "QUECTO, ' q'" })
        public void theSymbolOfTheLanguagesFollowsASpace(final SiPrefix prefix, final String expected) {
            // when
            final String printed = UseCasePrinter.prefix(prefix);

            // then
            Assertions.assertEquals(expected, printed);
        }
    }
}
