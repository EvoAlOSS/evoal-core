import "definitions" from 'de.evoal.core.constraints';

module surrogate {
    data:
        /**
         * Input of the Gaussian process and of the Forrester function.
         */
        @LowerBoundary { boundary := 0.0; inclusive := true; }
        @UpperBoundary { boundary := 1.0; inclusive := true; }
        quotient real data 'x:0';

        /**
         * Prediction of the Gaussian process, minimised by the search.
         */
        quotient real data 'y:0';

        /**
         * The Forrester function itself, minimised by the search.
         */
        quotient real data 'y:1';
}
