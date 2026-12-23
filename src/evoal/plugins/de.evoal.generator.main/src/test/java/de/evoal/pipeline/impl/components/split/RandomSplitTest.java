package de.evoal.pipeline.impl.components.split;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.random.RandomService;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.pipeline.SplitRows;
import de.evoal.pipeline.api.split.SplitPart;

/**
 * The random split ({@link RandomSplit}): every unit goes to one part, the parts get their shares of every stratum,
 *   and the same seed gives the same assignment.
 */
public class RandomSplitTest {
    /**
     * Ten traces of nine rows each, the traces 0 to 4 with the label 0 and the traces 5 to 9 with the label 1.
     */
    private static final int ROWS_PER_TRACE = 9;

    private static final int TRACES = 10;

    private final SplitRows data = new SplitRows();

    private static int[] assign(final RandomSplit scheme, final List<TypedEObject> rows, final double... shares) {
        final List<SplitPart> parts = SplitRows.parts(shares);

        return scheme.assign(rows, parts);
    }

    private static int[] countsOf(final int[] assignment, final int parts) {
        final int[] counts = new int[parts];
        for(final int part : assignment) {
            ++counts[part];
        }

        return counts;
    }

    private static RandomGenerator random(final long seed) {
        final RandomService service = RandomService.withSeed(seed);

        return service.random("test");
    }

    private List<TypedEObject> traces() {
        final int[] traces = IntStream.range(0, TRACES * ROWS_PER_TRACE)
                                      .map(row -> row % TRACES)
                                      .toArray();
        final int[] labels = IntStream.of(traces)
                                      .map(trace -> trace < TRACES / 2 ? 0 : 1)
                                      .toArray();

        return data.rows(traces, labels);
    }

    @Nested
    @DisplayName("given rows without groups")
    public class GivenRows {
        @Test
        public void everyRowGoesToOnePartAndThePartsGetTheirShares() {
            // given
            final RandomSplit scheme = new RandomSplit(random(42), null, null);

            // when
            final int[] assignment = assign(scheme, traces(), 0.5, 0.3, 0.2);

            // then
            final int[] counts = countsOf(assignment, 3);
            Assertions.assertEquals(90, assignment.length);
            Assertions.assertArrayEquals(new int[] {45, 27, 18}, counts);
        }

        @Test
        public void theSameSeedGivesTheSameAssignmentAndAnotherSeedAnotherOne() {
            // given
            final List<TypedEObject> rows = traces();
            final RandomSplit firstScheme = new RandomSplit(random(42), null, null);
            final RandomSplit sameSeed = new RandomSplit(random(42), null, null);
            final RandomSplit otherSeed = new RandomSplit(random(43), null, null);

            // when
            final int[] first = assign(firstScheme, rows, 0.8, 0.2);
            final int[] again = assign(sameSeed, rows, 0.8, 0.2);
            final int[] other = assign(otherSeed, rows, 0.8, 0.2);

            // then
            final boolean isSame = Arrays.equals(first, other);
            Assertions.assertArrayEquals(first, again);
            Assertions.assertFalse(isSame);
        }

        @Test
        public void noRowsGiveNoAssignment() {
            // given
            final RandomSplit scheme = new RandomSplit(random(42), null, null);

            // when
            final int[] assignment = assign(scheme, List.of(), 0.5, 0.5);

            // then
            Assertions.assertEquals(0, assignment.length);
        }
    }

    @Nested
    @DisplayName("given rows with groups and strata")
    public class GivenGroupsAndStrata {
        @Test
        public void noGroupIsDividedAndEveryPartGetsItsShareOfEveryStratum() {
            // given
            final List<TypedEObject> rows = traces();
            final RandomSplit scheme = new RandomSplit(random(7), "trace", "label");

            // when
            final int[] assignment = assign(scheme, rows, 0.6, 0.4);

            // then: 5 traces per label, 3 and 2 of them per part
            final Map<Object, Integer> partOfTrace = new HashMap<>();
            final int[][] tracesOfLabels = new int[2][2];
            for(int row = 0; row < rows.size(); ++row) {
                final TypedEObject object = rows.get(row);
                final Object trace = data.valueOf(object, "trace");
                final Integer known = partOfTrace.putIfAbsent(trace, assignment[row]);
                if(known == null) {
                    final int label = (Integer) data.valueOf(object, "label");
                    ++tracesOfLabels[label][assignment[row]];
                } else {
                    Assertions.assertEquals(known, assignment[row], "trace " + trace);
                }
            }

            Assertions.assertArrayEquals(new int[] {3, 2}, tracesOfLabels[0]);
            Assertions.assertArrayEquals(new int[] {3, 2}, tracesOfLabels[1]);
        }

        @Test
        public void twoGroupsPerStratumStillFillTheSmallPart() {
            // given: 5 labels of 2 traces, rounding every label alone gives the small part nothing
            final int[] traces = IntStream.range(0, 10)
                                          .toArray();
            final int[] labels = IntStream.of(traces)
                                          .map(trace -> trace / 2)
                                          .toArray();
            final List<TypedEObject> rows = data.rows(traces, labels);
            final RandomSplit scheme = new RandomSplit(random(42), "trace", "label");

            // when
            final int[] assignment = assign(scheme, rows, 0.8, 0.2);

            // then
            final int[] counts = countsOf(assignment, 2);
            Assertions.assertArrayEquals(new int[] {8, 2}, counts);
        }
    }
}
