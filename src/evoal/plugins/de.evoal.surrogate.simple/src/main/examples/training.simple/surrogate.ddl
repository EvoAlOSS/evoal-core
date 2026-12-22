import "definitions" from 'de.evoal.core.constraints';

module surrogate {
    data:
        /**
         * Index of a grid point. The generator computes x:0 from it.
         */
        quotient real data 'k';

        /**
         * Input of the models.
         */
        @LowerBoundary { boundary := -5.0; }
        @UpperBoundary { boundary := 5.0; }
        quotient real data 'x:0';

        /**
         * Output of the models: 10 - (x:0 - 1)² with noise.
         */
        quotient real data 'y:0';
}
