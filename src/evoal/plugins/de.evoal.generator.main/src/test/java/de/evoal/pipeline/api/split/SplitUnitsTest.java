package de.evoal.pipeline.api.split;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.pipeline.SplitRows;

/**
 * The units and strata of the rows of a split ({@link SplitUnits}).
 */
public class SplitUnitsTest {
    private final SplitRows data = new SplitRows();

    @Nested
    @DisplayName("given rows without groups and strata")
    public class GivenNoGroupsAndStrata {
        @Test
        public void everyRowIsAUnitOfTheOnlyStratum() {
            // given
            final List<TypedEObject> rows = data.rows(new int[] {1, 1, 2}, new int[] {0, 0, 0});

            // when
            final SplitUnits units = SplitUnits.of(rows, "random-split", null, null);

            // then
            Assertions.assertEquals(3, units.numberOfUnits());
            Assertions.assertEquals(1, units.numberOfStrata());
            Assertions.assertFalse(units.isGrouped());
            Assertions.assertEquals("3 rows", units.unitsText(3));
        }
    }

    @Nested
    @DisplayName("given rows with groups and strata")
    public class GivenGroupsAndStrata {
        @Test
        public void theRowsOfAGroupAreOneUnitInTheOrderOfTheirFirstRow() {
            // given
            final List<TypedEObject> rows = data.rows(new int[] {7, 3, 7, 0}, new int[] {1, 2, 1, 1});

            // when
            final SplitUnits units = SplitUnits.of(rows, "random-split", "trace", "label");

            // then
            Assertions.assertEquals(3, units.numberOfUnits());
            final int[] unitsOfRows = IntStream.range(0, rows.size())
                                               .map(units::unitOf)
                                               .toArray();
            Assertions.assertArrayEquals(new int[] {0, 1, 0, 2}, unitsOfRows);
            Assertions.assertEquals(List.of(List.of(0, 2), List.of(1)), units.unitsOfStrata());
            Assertions.assertEquals("the stratum '2' (first row 2)", units.describeStratum(1));
            Assertions.assertEquals("1 group", units.unitsText(1));
        }

        @Test
        public void aGroupWithRowsOfTwoStrataIsAnError() {
            // given
            final List<TypedEObject> rows = data.rows(new int[] {7, 3, 7}, new int[] {1, 2, 2});

            // when
            final IllegalArgumentException e = Assertions.assertThrows(
                    IllegalArgumentException.class, () -> SplitUnits.of(rows, "random-split", "trace", "label"));

            // then
            Assertions.assertEquals("The group '7' of the data 'trace' has rows of two strata of the data 'label' in "
                                    + "'random-split': '1' (row 1) and '2' (row 3). All rows of a group need the "
                                    + "same stratum.", e.getMessage());
        }

        @Test
        public void aRowWithoutAValueOfTheGroupsIsAnError() {
            // given
            final TypedEObject first = data.row(0, 1, 1);
            final TypedEObject second = data.row(1, null, 1);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> SplitUnits.of(List.of(first, second), "ordered-split", "trace", null));

            // then
            Assertions.assertEquals("The row 2 has no value of the data 'trace', which 'groups' of 'ordered-split' "
                                    + "names. Every row needs one.", e.getMessage());
        }

        @Test
        public void aRowWithoutAValueOfTheStrataIsAnError() {
            // given
            final TypedEObject first = data.row(0, 1, null);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> SplitUnits.of(List.of(first), "random-split", null, "label"));

            // then
            Assertions.assertEquals("The row 1 has no value of the data 'label', which 'strata' of 'random-split' "
                                    + "names. Every row needs one.", e.getMessage());
        }
    }
}
