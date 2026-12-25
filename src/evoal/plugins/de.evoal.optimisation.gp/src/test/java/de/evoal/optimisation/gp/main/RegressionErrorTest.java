package de.evoal.optimisation.gp.main;

import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EcoreFactory;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The error measures of the DL enumeration {@code 'regression-error'} by their literals.
 */
public class RegressionErrorTest {
    /**
     * @return A literal of the name, outside of any enumeration.
     */
    private static EEnumLiteral literal(final String name) {
        final EEnumLiteral literal = EcoreFactory.eINSTANCE.createEEnumLiteral();
        literal.setName(name);

        return literal;
    }

    @Nested
    @DisplayName("given literals of 'regression-error' by their names")
    class Literals {
        @Test
        public void anUnknownLiteralIsRejected() {
            // given
            final EEnumLiteral unknown = literal("median-absolute-error");

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> RegressionError.of(unknown));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("Unknown regression error 'median-absolute-error'.", message);
        }

        @Test
        public void everyLiteralOfTheDlHasItsMeasure() {
            // given
            final EEnumLiteral squaredLiteral = literal("mean-squared-error");
            final EEnumLiteral absoluteLiteral = literal("sum-of-absolute-errors");

            // when
            final RegressionError squared = RegressionError.of(squaredLiteral);
            final RegressionError absolute = RegressionError.of(absoluteLiteral);

            // then
            Assertions.assertEquals(RegressionError.MEAN_SQUARED_ERROR, squared);
            Assertions.assertEquals(RegressionError.SUM_OF_ABSOLUTE_ERRORS, absolute);
        }
    }
}
