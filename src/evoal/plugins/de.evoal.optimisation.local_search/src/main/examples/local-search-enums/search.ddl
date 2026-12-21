import "definitions" from 'de.evoal.core.constraints';

/**
 * Search space of the example local-search-enums: the variants of a bicycle.
 */
module search {
    types:
        /**
         * The material of the frame. The materials have no order.
         */
        nominal enum 'material' ( steel, aluminium, carbon, titanium, bamboo, magnesium );

        /**
         * The size of the frame, from the smallest to the largest one.
         */
        ordinal enum 'frame-size' ( 'extra small', small, medium, large, 'extra large' );

    data:
        /**
         * The material of the frame.
         */
        data 'frame' of enum 'material';

        /**
         * The size of the frame.
         */
        data 'size' of enum 'frame-size';

        /**
         * The number of gears.
         */
        @LowerBoundary { boundary := 1; inclusive := true; }
        @UpperBoundary { boundary := 30; inclusive := true; }
        quotient integer data 'gears';

        /**
         * The distance to the material of the target, 0 or 1.
         */
        quotient real data 'frame-distance';

        /**
         * The distance to the size of the target, in literals.
         */
        quotient real data 'size-distance';

        /**
         * The distance to the number of gears of the target.
         */
        quotient real data 'gears-distance';
}
