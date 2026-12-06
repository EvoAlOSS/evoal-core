package de.evoal.core.api.board;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

public class BlackboardEntryTest {
    @Nested
    @DisplayName("given an entry with the label 'example'")
    public class GivenAnEntry {
        private final BlackboardEntry entry = BlackboardEntry.of("example");

        @Test
        public void theEntryIsNotTheSameAsADifferentLabel() {
            // when
            final boolean same = entry.isSame("example2");

            // then
            Assertions.assertFalse(same);
        }

        @Test
        public void theEntryIsTheSameAsItsOwnLabel() {
            // when
            final boolean same = entry.isSame("example");

            // then
            Assertions.assertTrue(same);
        }

        @Test
        public void theLabelIsTheGivenLabel() {
            // when
            final String label = entry.getLabel();

            // then
            Assertions.assertEquals("example", label);
        }
    }
}
