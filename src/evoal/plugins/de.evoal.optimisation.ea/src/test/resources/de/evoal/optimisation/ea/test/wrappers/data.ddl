import "definitions" from 'de.evoal.core.constraints';
import "definitions" from 'de.evoal.optimisation.ea.test.models.policy';

/**
 * Data of the tests of the correlation-aware operators on every kind of chromosome.
 */
module 'de.evoal.optimisation.ea.test.wrappers.data' {
    data:
        /**
         * A real search variable.
         */
        @LowerBoundary { boundary := 0.0; inclusive := true; }
        @UpperBoundary { boundary := 1.0; inclusive := true; }
        quotient real data 'x';

        /**
         * An integer search variable.
         */
        @LowerBoundary { boundary := 0; }
        @UpperBoundary { boundary := 10; }
        quotient integer data 'n';

        /**
         * A real search variable of the bit chromosome.
         */
        @LowerBoundary { boundary := 0.0; inclusive := true; }
        @UpperBoundary { boundary := 1.0; inclusive := true; }
        quotient real data 'bits';

        /**
         * A real search variable of the Gray chromosome.
         */
        @LowerBoundary { boundary := 0.0; inclusive := true; }
        @UpperBoundary { boundary := 1.0; inclusive := true; }
        quotient real data 'gray';

        /**
         * A policy of the 2048 example, a model.
         */
        data 'policy' of instance policy;

        /**
         * The objective.
         */
        quotient real data 'y';
}
