package de.evoal.pipeline.api.split;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

/**
 * Rounds the shares of a split to whole numbers of units (see {@code 'split-scheme'} of
 *   {@code de.evoal.pipeline.split}):
 * <ul>
 * <li>{@link #totals} gives every part its number of units by Hamilton's method (largest remainder, Pukelsheim
 *     2017, Chapter 5).</li>
 * <li>{@link #counts} gives every stratum and part a number of units, its exact share rounded down or up, so that
 *     the counts of a stratum add up to its units and those of a part to its total (controlled rounding, Cox and
 *     Ernst 1982). It is computed as a flow in a network with bounds (Bacharach 1966). If the totals leave no such
 *     rounding, every total is free between its exact share rounded down and up, and such a rounding always
 *     exists (integer form of Hoffman's circulation theorem, Hoffman 1960, Schrijver 2017, Theorem 4.7).</li>
 * </ul>
 * A product of a number of units and a share that is within a relative 1e-9 of a whole number counts as that
 *   number, e.g. 100 times 0.29, which is 28.999999999999996 as a {@code double}. The shares are divided by
 *   their sum.
 */
@Slf4j
public final class SplitRounding {
    /**
     * The relative tolerance of a product of a number of units and a share, the tolerance of the sum of the shares.
     */
    private static final double TOLERANCE = 1e-9;

    private SplitRounding() {
    }

    /**
     * @return The number, rounded up, a number within the tolerance of a whole number rounded to it.
     */
    private static long ceilOf(final double exact) {
        final double tolerance = toleranceOf(exact);

        return (long) Math.ceil(exact - tolerance);
    }

    /**
     * Rounds the units of every stratum to the parts.
     *
     * @param unitsOfStrata The number of units of every stratum.
     * @param shares The shares of the parts, positive.
     * @param totals The number of units of every part, e.g. of {@link #totals}. They add up to the units of all
     *   strata. If no controlled rounding has these totals, every total is its exact share rounded down or up
     *   instead.
     * @param strataOrder The strata in the order in which they get the units that rounding down leaves, a
     *   permutation of the strata.
     * @return The number of units of every stratum (first index) and part (second index): its exact share rounded
     *   down or up. The counts of a stratum add up to its units.
     */
    public static int[][] counts(final int @NonNull [] unitsOfStrata, final double @NonNull [] shares,
                                 final int @NonNull [] totals, final int @NonNull [] strataOrder) {
        final double[] normalised = normalised(shares);
        final int strata = unitsOfStrata.length;
        final int parts = normalised.length;
        final int[][] lower = new int[strata][parts];
        final int[][] cells = new int[strata][parts];
        final int[] supplies = new int[strata];
        final int[] usedByParts = new int[parts];
        long units = 0;

        for(int stratum = 0; stratum < strata; ++stratum) {
            int used = 0;
            for(int part = 0; part < parts; ++part) {
                final double exact = unitsOfStrata[stratum] * normalised[part];
                final long down = floorOf(exact);
                final long up = ceilOf(exact);
                lower[stratum][part] = (int) down;
                cells[stratum][part] = (int) (up - down);
                used += (int) down;
                usedByParts[part] += (int) down;
            }

            supplies[stratum] = unitsOfStrata[stratum] - used;
            units += unitsOfStrata[stratum];
        }

        final int[] fixed = new int[parts];
        boolean isPossible = true;
        for(int part = 0; part < parts; ++part) {
            fixed[part] = totals[part] - usedByParts[part];
            isPossible &= fixed[part] >= 0;
        }

        final int[][] extra = isPossible ? roundingFlow(supplies, cells, fixed, fixed, strataOrder) : null;
        if(extra != null) {
            return sum(lower, extra);
        }

        log.debug("The totals {} of Hamilton's method leave no controlled rounding, so every total is its share "
                 + "rounded down or up.", Arrays.toString(totals));
        final int[] minimum = new int[parts];
        final int[] maximum = new int[parts];
        for(int part = 0; part < parts; ++part) {
            final double exact = units * normalised[part];
            final long down = floorOf(exact);
            final long up = ceilOf(exact);
            minimum[part] = Math.max(0, (int) down - usedByParts[part]);
            maximum[part] = (int) up - usedByParts[part];
        }

        final int[][] free = roundingFlow(supplies, cells, minimum, maximum, strataOrder);
        if(free == null) {
            throw new IllegalStateException("There is no controlled rounding of the strata " + Arrays.toString(
                    unitsOfStrata) + " to the shares " + Arrays.toString(shares) + ".");
        }

        return sum(lower, free);
    }

    /**
     * @return The number, rounded down, a number within the tolerance of a whole number rounded to it.
     */
    private static long floorOf(final double exact) {
        final double tolerance = toleranceOf(exact);

        return (long) Math.floor(exact + tolerance);
    }

    /**
     * @return The shares divided by their sum.
     */
    private static double[] normalised(final double[] shares) {
        final double sum = Arrays.stream(shares)
                                 .sum();

        return Arrays.stream(shares)
                     .map(share -> share / sum)
                     .toArray();
    }

    /**
     * Finds the units that rounding down leaves to the cells with a flow: from the source to every stratum as many
     *   units as it has left, from a stratum to a part at most one unit if the exact count of the cell is no whole
     *   number, and from a part to the sink at least {@code minimum} and at most {@code maximum} units. The flow
     *   first fills the minimums and then goes on to the maximums. Neither step takes a unit from a part to the
     *   sink back, so the result keeps the minimums.
     *
     * @return The units of every cell, {@code null} if no flow places all units within the bounds of the parts.
     */
    private static int[][] roundingFlow(final int[] supplies, final int[][] cells, final int[] minimum,
                                        final int[] maximum, final int[] strataOrder) {
        final int strata = supplies.length;
        final int parts = minimum.length;
        final int source = 0;
        final int sink = strata + parts + 1;
        final UnitFlow flow = new UnitFlow(sink + 1);
        for(final int stratum : strataOrder) {
            flow.add(source, 1 + stratum, supplies[stratum]);
        }

        final int[][] cellArcs = new int[strata][parts];
        for(int stratum = 0; stratum < strata; ++stratum) {
            for(int part = 0; part < parts; ++part) {
                cellArcs[stratum][part] = flow.add(1 + stratum, 1 + strata + part, cells[stratum][part]);
            }
        }

        final int[] partArcs = new int[parts];
        for(int part = 0; part < parts; ++part) {
            partArcs[part] = flow.add(1 + strata + part, sink, minimum[part]);
        }

        final long minimumSum = Arrays.stream(minimum)
                                      .asLongStream()
                                      .sum();
        final long reached = flow.maximise(source, sink);
        if(reached < minimumSum) {
            return null;
        }

        for(int part = 0; part < parts; ++part) {
            flow.raise(partArcs[part], maximum[part] - minimum[part]);
        }

        final long supplySum = Arrays.stream(supplies)
                                     .asLongStream()
                                     .sum();
        final long total = reached + flow.maximise(source, sink);
        if(total < supplySum) {
            return null;
        }

        final int[][] result = new int[strata][parts];
        for(int stratum = 0; stratum < strata; ++stratum) {
            for(int part = 0; part < parts; ++part) {
                result[stratum][part] = flow.flowOf(cellArcs[stratum][part]);
            }
        }

        return result;
    }

    private static int[][] sum(final int[][] first, final int[][] second) {
        final int[][] result = new int[first.length][];
        for(int row = 0; row < first.length; ++row) {
            result[row] = new int[first[row].length];
            for(int column = 0; column < first[row].length; ++column) {
                result[row][column] = first[row][column] + second[row][column];
            }
        }

        return result;
    }

    private static double toleranceOf(final double exact) {
        final double size = Math.max(1.0, Math.abs(exact));

        return TOLERANCE * size;
    }

    /**
     * Hamilton's method (largest remainder): every part gets its exact share of the units rounded down, and the
     *   units that are left go to the parts with the largest remainders, one each.
     *
     * @param units The number of units, not negative.
     * @param shares The shares of the parts, positive.
     * @param tieOrder The parts in the order in which remainders of the same size get a unit, a permutation of the
     *   parts, e.g. 0, 1, 2 for the earlier part first.
     * @return The number of units of every part, each its exact share rounded down or up. They add up to the
     *   units.
     */
    public static int[] totals(final int units, final double @NonNull [] shares, final int @NonNull [] tieOrder) {
        final double[] normalised = normalised(shares);
        final int parts = normalised.length;
        final int[] result = new int[parts];
        final double[] remainders = new double[parts];
        long assigned = 0;
        for(int part = 0; part < parts; ++part) {
            final double exact = units * normalised[part];
            final long down = floorOf(exact);
            result[part] = (int) down;
            remainders[part] = exact - down;
            assigned += down;
        }

        final List<Integer> candidates = new ArrayList<>();
        for(final int part : tieOrder) {
            candidates.add(part);
        }

        for(long left = units - assigned; left > 0 && !candidates.isEmpty(); --left) {
            final double largest = candidates.stream()
                                             .mapToDouble(part -> remainders[part])
                                             .max()
                                             .orElseThrow();
            final double tolerance = toleranceOf(units);
            final Integer next = candidates.stream()
                                           .filter(part -> remainders[part] >= largest - tolerance)
                                           .findFirst()
                                           .orElseThrow();
            ++result[next];
            candidates.remove(next);
        }

        return result;
    }

    /**
     * A flow network with integer capacities whose flow is maximised with Dinic's algorithm. The arcs are tried in
     *   the order in which they were added.
     */
    private static final class UnitFlow {
        /**
         * The remaining capacity of every arc. The arc {@code a ^ 1} is the reverse arc of {@code a}.
         */
        private final List<Integer> capacities = new ArrayList<>();

        /**
         * The capacity that every arc was given.
         */
        private final List<Integer> given = new ArrayList<>();

        /**
         * The distance of every node from the source in the residual network of the current phase.
         */
        private int[] levels;

        /**
         * The position of the next arc to try in the outgoing arcs of every node, in the current phase.
         */
        private int[] next;

        /**
         * The arcs that leave every node, in the order in which they were added.
         */
        private final List<List<Integer>> outgoing = new ArrayList<>();

        /**
         * The node that every arc leads to.
         */
        private final List<Integer> targets = new ArrayList<>();

        UnitFlow(final int nodes) {
            for(int node = 0; node < nodes; ++node) {
                outgoing.add(new ArrayList<>());
            }
        }

        /**
         * @return The arc.
         */
        int add(final int from, final int to, final int capacity) {
            final int arc = targets.size();
            targets.add(to);
            capacities.add(capacity);
            given.add(capacity);
            outgoing.get(from)
                    .add(arc);
            targets.add(from);
            capacities.add(0);
            given.add(0);
            outgoing.get(to)
                    .add(arc + 1);

            return arc;
        }

        private boolean buildLevels(final int source, final int sink) {
            levels = new int[outgoing.size()];
            Arrays.fill(levels, -1);
            levels[source] = 0;
            final List<Integer> queue = new ArrayList<>();
            queue.add(source);
            for(int index = 0; index < queue.size(); ++index) {
                final int node = queue.get(index);
                for(final int arc : outgoing.get(node)) {
                    final int target = targets.get(arc);
                    if(capacities.get(arc) > 0 && levels[target] < 0) {
                        levels[target] = levels[node] + 1;
                        queue.add(target);
                    }
                }
            }

            return levels[sink] >= 0;
        }

        /**
         * @return The flow on the arc.
         */
        int flowOf(final int arc) {
            return given.get(arc) - capacities.get(arc);
        }

        /**
         * Increases the flow from the source to the sink as far as the capacities allow.
         *
         * @return By how much the flow increased.
         */
        long maximise(final int source, final int sink) {
            long result = 0;
            while(buildLevels(source, sink)) {
                next = new int[outgoing.size()];
                for(int pushed = push(source, sink, Integer.MAX_VALUE); pushed > 0;
                    pushed = push(source, sink, Integer.MAX_VALUE)) {
                    result += pushed;
                }
            }

            return result;
        }

        private int push(final int node, final int sink, final int limit) {
            if(node == sink) {
                return limit;
            }

            final List<Integer> arcs = outgoing.get(node);
            for(; next[node] < arcs.size(); ++next[node]) {
                final int arc = arcs.get(next[node]);
                final int target = targets.get(arc);
                final int capacity = capacities.get(arc);
                final boolean isOnLevel = capacity > 0 && levels[target] == levels[node] + 1;
                if(!isOnLevel) {
                    continue;
                }

                final int amount = Math.min(limit, capacity);
                final int pushed = push(target, sink, amount);
                if(pushed > 0) {
                    capacities.set(arc, capacity - pushed);
                    final int reverse = arc ^ 1;
                    final int reverseCapacity = capacities.get(reverse);
                    capacities.set(reverse, reverseCapacity + pushed);

                    return pushed;
                }
            }

            return 0;
        }

        /**
         * Increases the capacity of the arc.
         */
        void raise(final int arc, final int amount) {
            final int capacity = capacities.get(arc);
            final int total = given.get(arc);
            capacities.set(arc, capacity + amount);
            given.set(arc, total + amount);
        }
    }
}
