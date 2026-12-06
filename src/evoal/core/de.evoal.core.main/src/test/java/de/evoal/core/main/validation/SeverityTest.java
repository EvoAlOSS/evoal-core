package de.evoal.core.main.validation;

import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EcoreFactory;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.validation.constraints.Severity;
import de.evoal.core.api.validation.model.Diagnostics;

/**
 * The severity of the constraint annotations: read from the DL literal, and reported by the
 *   {@link ConstraintValidator} at the matching level, so only an error stops the run.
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

    @Nested
    @DisplayName("given a severity of a constraint")
    public class GivenASeverity {
        @Test
        public void aWarningIsReportedAsWarningAndAnErrorAsError() {
            // when
            final Diagnostics.Level warningLevel = ConstraintValidator.levelOf(Severity.WARNING);
            final Diagnostics.Level errorLevel = ConstraintValidator.levelOf(Severity.ERROR);

            // then
            Assertions.assertEquals(Diagnostics.Level.Warning, warningLevel);
            Assertions.assertEquals(Diagnostics.Level.Error, errorLevel);
        }
    }
}
