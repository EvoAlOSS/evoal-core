package de.evoal.pipeline.impl.components.split;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.pipeline.SplitRows;
import de.evoal.pipeline.api.split.SplitPart;

/**
 * The ordered split ({@link OrderedSplit}): the first units go to the first part, the next ones to the next part,
 *   without random numbers.
 */
public class OrderedSplitTest {
    private final SplitRows data = new SplitRows();

    @Nested
    @DisplayName("given rows without groups")
    public class GivenRows {
        @Test
        public void theFirstRowsGoToTheFirstPart() {
            // given
            final int[] traces = IntStream.range(0, 10)
                                          .toArray();
            final List<TypedEObject> rows = data.rows(traces, traces);
            final List<SplitPart> parts = SplitRows.parts(0.7, 0.3);
            final OrderedSplit scheme = new OrderedSplit(null);

            // when
            final int[] assignment = scheme.assign(rows, parts);

            // then
            Assertions.assertArrayEquals(new int[] {0, 0, 0, 0, 0, 0, 0, 1, 1, 1}, assignment);
        }

        @Test
        public void equalRemaindersGiveTheUnitToTheEarlierPart() {
            // given
            final int[] traces = IntStream.range(0, 3)
                                          .toArray();
            final List<TypedEObject> rows = data.rows(traces, traces);
            final List<SplitPart> parts = SplitRows.parts(0.5, 0.5);
            final OrderedSplit scheme = new OrderedSplit(null);

            // when
            final int[] assignment = scheme.assign(rows, parts);

            // then
            Assertions.assertArrayEquals(new int[] {0, 0, 1}, assignment);
        }
    }

    @Nested
    @DisplayName("given rows with groups")
    public class GivenGroups {
        @Test
        public void theCutIsBetweenGroupsInTheOrderOfTheirFirstRow() {
            // given: the groups 5, 3, 8 and 1, with the rows of 3 apart
            final List<TypedEObject> rows = data.rows(new int[] {5, 3, 5, 8, 3, 1}, new int[] {0, 0, 0, 0, 0, 0});
            final List<SplitPart> parts = SplitRows.parts(0.5, 0.5);
            final OrderedSplit scheme = new OrderedSplit("trace");

            // when
            final int[] assignment = scheme.assign(rows, parts);

            // then
            Assertions.assertArrayEquals(new int[] {0, 0, 0, 1, 0, 1}, assignment);
        }
    }
}
