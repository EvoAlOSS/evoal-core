import "definitions" from 'de.evoal.core.constraints';

module search {
    types:
        /**
         * Literals without an order.
         */
        nominal enum 'colour' ( red, green, blue, black );

        /**
         * Literals from the smallest to the largest one.
         */
        ordinal enum 'size' ( tiny, small, medium, large, huge );

    data:
        /**
         * A nominal enum of the search space.
         */
        data 'c' of enum 'colour';

        /**
         * An ordinal enum of the search space.
         */
        data 's' of enum 'size';

        /**
         * A boolean of the search space.
         */
        boolean data 'b';

        /**
         * An integer of the search space.
         */
        @LowerBoundary { boundary := 0; inclusive := true; }
        @UpperBoundary { boundary := 20; inclusive := true; }
        quotient integer data 'n';

        /**
         * A real of the search space.
         */
        @LowerBoundary { boundary := -5.0; inclusive := true; }
        @UpperBoundary { boundary := 5.0; inclusive := true; }
        quotient real data 'x';

        /**
         * The distance of the colour to its target.
         */
        quotient real data 'c-distance';

        /**
         * The distance of the size to its target.
         */
        quotient real data 's-distance';

        /**
         * The distance of the boolean to its target.
         */
        quotient real data 'b-distance';

        /**
         * The distance of the integer to its target.
         */
        quotient real data 'n-distance';

        /**
         * The distance of the real to its target.
         */
        quotient real data 'x-distance';
}
