package de.evoal.optimisation.api.statistics.writer;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.optimisation.EnumSpaces;

/**
 * The types of the columns of the statistics writers.
 */
public class ColumnTypeTest {
    @Nested
    @DisplayName("given data of an enum")
    class EnumData {
        @Test
        public void theColumnIsAText() {
            // given
            final EnumSpaces enums = new EnumSpaces();

            // when
            final ColumnType type = ColumnType.of(enums.c);

            // then
            Assertions.assertEquals(ColumnType.STRING, type);
        }
    }
}
