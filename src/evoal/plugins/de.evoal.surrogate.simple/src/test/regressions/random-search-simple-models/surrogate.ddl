import "definitions" from 'de.evoal.core.constraints';

module surrogate {
    data:
        /**
         * The input of the line.
         */
        @LowerBoundary { boundary := -5.0; }
        @UpperBoundary { boundary := 5.0; }
        quotient real data 'x:0';

        /**
         * The input of the polynomial, far from 0 compared with its range.
         */
        @LowerBoundary { boundary := 1000.0; }
        @UpperBoundary { boundary := 1010.0; }
        quotient real data 'x:1';

        /**
         * 3 x:0 + 7.
         */
        quotient real data 'y:0';

        /**
         * The Chebyshev polynomial T₅ of (x:1 - 1005) / 5.
         */
        quotient real data 'y:1';
}
