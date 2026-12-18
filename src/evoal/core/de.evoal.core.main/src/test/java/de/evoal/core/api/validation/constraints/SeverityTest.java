package de.evoal.core.api.validation.constraints;

import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EcoreFactory;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The severity of the constraint annotations, read from the DL literal.
 */
public class SeverityTest {
    @Nested
    @DisplayName("given a severity literal of the DL")
    public class GivenASeverityLiteral {
        @Test
        public void aKnownLiteralIsTheMatchingSeverity() {
            // given
            final EEnumLiteral warning = EcoreFactory.eINSTANCE.createEEnumLiteral();
            warning.setName("warning");

            // when
            final Severity warningSeverity = Severity.of(warning);
            final Severity errorSeverity = Severity.of("error");

            // then
            Assertions.assertEquals(Severity.WARNING, warningSeverity);
            Assertions.assertEquals(Severity.ERROR, errorSeverity);
        }

        @Test
        public void anUnknownLiteralIsRejected() {
            // when, then
            Assertions.assertThrows(IllegalArgumentException.class, () -> Severity.of("info"));
        }
    }
}
