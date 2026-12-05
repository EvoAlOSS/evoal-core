import "definitions" from 'de.evoal.core.constraints';

/**
 * Data of the tests of the DL requirements and bounds of 'particle-swarm-optimisation'.
 */
module 'de.evoal.optimisation.pso.test.bounds.data' {
    data:
        /**
         * A search variable with a lower and an upper boundary.
         */
        @LowerBoundary { boundary := -1.0; }
        @UpperBoundary { boundary := 1.0; }
        quotient real data 'x';

        /**
         * A search variable with only a lower boundary.
         */
        @LowerBoundary { boundary := 0.0; }
        quotient real data 'z';

        /**
         * The objective.
         */
        quotient real data 'y';
}
