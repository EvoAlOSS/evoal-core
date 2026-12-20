import "definitions" from 'de.evoal.core.constraints';

/**
 * The signals of a run whose models refer to them.
 */
module 'de.evoal.optimisation.test.references.signals' {
    data:
        /**
         * The speed.
         */
        @LowerBoundary { boundary := 0.0; }
        @UpperBoundary { boundary := 30.0; }
        quotient real data 'speed';

        /**
         * The load.
         */
        @LowerBoundary { boundary := 100.0; }
        @UpperBoundary { boundary := 200.0; }
        quotient real data 'load';
}
