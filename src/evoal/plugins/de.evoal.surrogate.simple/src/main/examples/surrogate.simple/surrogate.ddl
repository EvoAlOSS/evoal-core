import "definitions" from 'de.evoal.core.constraints';

module surrogate {
    data:
        /**
         * Input of the model.
         */
        @LowerBoundary { boundary := -5.0; }
        @UpperBoundary { boundary := 5.0; }
        quotient real data 'x:0';

        /**
         * Output of the model.
         */
        quotient real data 'y:0';
}
