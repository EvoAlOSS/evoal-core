package de.evoal.core.api.languages;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.IntegerLiteral;
import de.evoal.languages.v202704.base.expressions.RealLiteral;
import de.evoal.languages.v202704.base.expressions.SiPrefix;

/**
 * The values of number literals with a metric prefix, e.g. {@code 100µ} (#372).
 */
public class LiteralValueTest {
    private static Number integer(final int value, final SiPrefix prefix) {
        final IntegerLiteral literal = ExpressionsFactory.eINSTANCE.createIntegerLiteral();
        literal.setLiteral(value);
        literal.setPrefix(prefix);

        return literal.getValue();
    }

    private static Number real(final double value, final SiPrefix prefix) {
        final RealLiteral literal = ExpressionsFactory.eINSTANCE.createRealLiteral();
        literal.setLiteral(value);
        literal.setPrefix(prefix);

        return literal.getValue();
    }

    @Nested
    @DisplayName("given an integer literal")
    public class GivenAnIntegerLiteral {
        @Test
        public void anIntegerWithoutPrefixStaysAnInteger() {
            Assertions.assertEquals(7, integer(7, SiPrefix.NONE));
        }

        @Test
        public void aFractionalScaledValueIsARealNumber() {
            Assertions.assertEquals(1.0E-4, integer(100, SiPrefix.MICRO));
            Assertions.assertEquals(1.5, integer(1500, SiPrefix.MILLI));
        }

        @Test
        public void aScaledValueBeyondTheRangeOfIntIsARealNumber() {
            Assertions.assertEquals(5.0E9, integer(5, SiPrefix.GIGA));
        }

        @Test
        public void aWholeScaledValueIsAnInteger() {
            Assertions.assertEquals(5000, integer(5, SiPrefix.KILO));
            Assertions.assertEquals(3, integer(3000, SiPrefix.MILLI));
        }
    }

    @Nested
    @DisplayName("given a real literal")
    public class GivenARealLiteral {
        @Test
        public void aRealLiteralIsScaledExactly() {
            Assertions.assertEquals(1.0E-4, real(100.0, SiPrefix.MICRO));
            Assertions.assertEquals(0.1, real(0.1, SiPrefix.NONE));
            Assertions.assertEquals(2500.0, real(2.5, SiPrefix.KILO));
        }
    }
}
