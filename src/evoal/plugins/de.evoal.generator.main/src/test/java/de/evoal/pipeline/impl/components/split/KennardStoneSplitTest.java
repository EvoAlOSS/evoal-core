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
 * The split of Kennard and Stone ({@link KennardStoneSplit}): the rows in the order of Kennard-Stone over the
 *   features, cut into the parts.
 */
public class KennardStoneSplitTest {
    private final SplitRows data = new SplitRows();

    /**
     * @return The rows 0 to count - 1, whose {@code x} is their position and whose {@code y} is the remainder of the
     *   position divided by 3.
     */
    private List<TypedEObject> rows(final int count) {
        return IntStream.range(0, count)
                        .mapToObj(this::rowAt)
                        .toList();
    }

    /**
     * @return The row at the position of {@link #rows}.
     */
    private TypedEObject rowAt(final int position) {
        final double y = position % 3;

        return data.row(position, y, position, position);
    }

    private static KennardStoneSplit scheme(final String... features) {
        return new KennardStoneSplit(List.of(features), new EuclideanDistance(), 2);
    }

    @Nested
    @DisplayName("given rows on a line")
    public class GivenRowsOnALine {
        @Test
        public void theFirstPartGetsTheRowsChosenFirstInTheOrderOfTheStream() {
            // given: the order 0, 9, 4, 2, 6, 1, ...
            final List<TypedEObject> rows = rows(10);
            final List<SplitPart> parts = SplitRows.parts(0.4, 0.6);

            // when
            final int[] assignment = scheme("x").assign(rows, parts);

            // then
            Assertions.assertArrayEquals(new int[] {0, 1, 0, 1, 0, 1, 1, 1, 1, 0}, assignment);
        }

        @Test
        public void threePartsCutTheOrderIntoPieces() {
            // given: the order 0, 9, 4, then 2, 6, 1, then the rest
            final List<TypedEObject> rows = rows(10);
            final List<SplitPart> parts = SplitRows.parts(0.3, 0.3, 0.4);

            // when
            final int[] assignment = scheme("x").assign(rows, parts);

            // then
            Assertions.assertArrayEquals(new int[] {0, 1, 1, 2, 0, 2, 1, 2, 2, 0}, assignment);
        }

        @Test
        public void theSameRowsGiveTheSamePartsAgain() {
            // given
            final List<TypedEObject> rows = rows(25);
            final List<SplitPart> parts = SplitRows.parts(0.7, 0.3);

            // when
            final int[] first = scheme("x", "y").assign(rows, parts);
            final int[] second = scheme("x", "y").assign(rows, parts);

            // then
            Assertions.assertArrayEquals(first, second);
        }

        @Test
        public void aSingleRowGoesToTheSecondPartAsWithTheOrderedSplit() {
            // given
            final List<TypedEObject> rows = rows(1);
            final List<SplitPart> parts = SplitRows.parts(0.3, 0.7);

            // when
            final int[] assignment = scheme("x").assign(rows, parts);

            // then
            Assertions.assertArrayEquals(new int[] {1}, assignment);
        }
    }

    @Nested
    @DisplayName("given rows that cannot be divided")
    public class GivenInvalidRows {
        @Test
        public void aMissingValueStopsTheRun() {
            // given
            final List<TypedEObject> rows = List.of(data.row(0, 1.0, 0, 0), data.row(1, null, 1, 0),
                                                    data.row(2, 3.0, 2, 0));
            final List<SplitPart> parts = SplitRows.parts(0.5, 0.5);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> scheme("x", "y").assign(rows, parts));

            // then
            Assertions.assertEquals("The row 2 has no value of the data 'y', which 'features' of "
                                    + "'kennard-stone-split' names. Every row needs one.",
                                    e.getMessage());
        }

        @Test
        public void aValueThatIsNotFiniteStopsTheRun() {
            // given
            final List<TypedEObject> rows = List.of(data.row(0, 1, 0), data.row(Double.POSITIVE_INFINITY, 2, 0));
            final List<SplitPart> parts = SplitRows.parts(0.5, 0.5);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> scheme("x").assign(rows, parts));

            // then
            Assertions.assertEquals("The value 'Infinity' of the data 'x' in the row 2 is no finite number, but "
                                    + "'kennard-stone-split' needs one for every data of 'features'.",
                                    e.getMessage());
        }

        @Test
        public void featuresThatAreAllConstantStopTheRun() {
            // given
            final List<TypedEObject> rows = List.of(data.row(1, 4.0, 0, 0), data.row(1, 4.0, 1, 1),
                                                    data.row(1, 4.0, 2, 2));
            final List<SplitPart> parts = SplitRows.parts(0.5, 0.5);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> scheme("x", "y").assign(rows, parts));

            // then
            Assertions.assertEquals("The data 'x' and 'y' of 'features' of 'kennard-stone-split' have the same "
                                    + "values in all 3 rows, so every distance is 0 and no row is farther from the "
                                    + "others than any other.",
                                    e.getMessage());
        }
    }
}
