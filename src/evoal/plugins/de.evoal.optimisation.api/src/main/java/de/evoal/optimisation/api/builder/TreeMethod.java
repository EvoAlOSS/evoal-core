package de.evoal.optimisation.api.builder;

import de.evoal.core.api.utils.Requirements;

/**
 * The method that builds a random model candidate: one of the initialisation methods of
 *   tree-based genetic programming (Koza 1992, and Poli, Langdon and McPhee 2008, sec. 2.2) applied
 *   to models. A method gives every candidate a {@link Plan}: the shape (full or grow) and the
 *   depth limit of its tree.
 */
public sealed interface TreeMethod {
    /**
     * @return The largest depth limit the method uses.
     */
    int largestDepthLimit();

    /**
     * @param index The number of the candidate in the stream of the population, starting at 0.
     * @return The shape and the depth limit of the candidate's tree.
     */
    Plan planFor(int index);

    /**
     * @return The smallest depth limit the method uses.
     */
    int smallestDepthLimit();

    /**
     * How a tree is built.
     */
    enum Shape {
        /**
         * As long as the depth limit can be reached, only objects that can reach it are chosen,
         *   optional containments are set and arrays get at least one element. The size limit is
         *   spent depth first from left to right, so a full tree that the size limit cuts has a deep
         *   first branch and short later ones.
         */
        FULL,

        /**
         * Every object that fits the depth limit may be chosen, so branches may end early. The
         *   root of a model is, with a depth limit of at least 1, an object whose minimal tree has a
         *   depth of at least 1 if one fits the size limit, a function in genetic programming (Koza
         *   1990, sec. 3.3, p. 10).
         */
        GROW
    }

    /**
     * The shape and the depth limit of one tree.
     *
     * @param shape How the tree is built.
     * @param depthLimit The largest depth of an object of the tree. The root has depth 0.
     */
    record Plan(Shape shape, int depthLimit) {
        /**
         * @throws IllegalArgumentException if the depth limit is negative.
         */
        public Plan {
            Requirements.requireTrue(depthLimit >= 0, "The depth limit must not be negative.");
        }
    }

    /**
     * Full with a fixed depth limit.
     *
     * @param maximumDepth The depth limit of the trees.
     */
    record Full(int maximumDepth) implements TreeMethod {
        @Override
        public int largestDepthLimit() {
            return maximumDepth;
        }

        @Override
        public Plan planFor(final int index) {
            return new Plan(Shape.FULL, maximumDepth);
        }

        @Override
        public int smallestDepthLimit() {
            return maximumDepth;
        }
    }

    /**
     * Grow with a fixed depth limit. With a depth limit of at least 1, the root of a model is no
     *   single terminal if a class with a containment fits the size limit (Koza 1990, sec. 3.3,
     *   p. 10).
     *
     * @param maximumDepth The depth limit of the trees.
     */
    record Grow(int maximumDepth) implements TreeMethod {
        @Override
        public int largestDepthLimit() {
            return maximumDepth;
        }

        @Override
        public Plan planFor(final int index) {
            return new Plan(Shape.GROW, maximumDepth);
        }

        @Override
        public int smallestDepthLimit() {
            return maximumDepth;
        }
    }

    /**
     * Ramped half-and-half (Koza 1992): the depth limits from {@code minimumDepth} to
     *   {@code maximumDepth} are used in turn, each for one full and one grow tree. Candidate
     *   {@code i} has the depth limit {@code minimumDepth + (i / 2) mod (maximumDepth -
     *   minimumDepth + 1)}. Even candidates are full, odd ones grow. A grow tree can stay below its
     *   depth limit, so the smallest depth limit is no smallest depth of the trees.
     *
     * @param minimumDepth The smallest depth limit.
     * @param maximumDepth The largest depth limit.
     */
    record RampedHalfAndHalf(int minimumDepth, int maximumDepth) implements TreeMethod {
        /**
         * @throws IllegalArgumentException if the minimum depth exceeds the maximum depth.
         */
        public RampedHalfAndHalf {
            Requirements.requireTrue(minimumDepth <= maximumDepth,
                                     "The minimum depth must not exceed the maximum depth.");
        }

        @Override
        public int largestDepthLimit() {
            return maximumDepth;
        }

        @Override
        public Plan planFor(final int index) {
            final int numberOfDepths = maximumDepth - minimumDepth + 1;
            final int depthLimit = minimumDepth + (index / 2) % numberOfDepths;
            final Shape shape = index % 2 == 0 ? Shape.FULL : Shape.GROW;

            return new Plan(shape, depthLimit);
        }

        @Override
        public int smallestDepthLimit() {
            return minimumDepth;
        }
    }
}
