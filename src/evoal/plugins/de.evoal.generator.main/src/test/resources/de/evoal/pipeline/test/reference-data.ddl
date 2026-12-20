import "definitions" from 'de.evoal.core.constraints';
import "definitions" from 'de.evoal.pipeline.test.references';

/**
 * The model and the signals of a run whose models refer to the signals.
 */
module 'de.evoal.pipeline.test.reference-data' {
    data:
        /**
         * The model of a candidate.
         */
        data 'g' of instance comparison;

        /**
         * The same model of another run.
         */
        data 'h' of instance comparison;

        /**
         * A signal, which no step reads or writes.
         */
        @LowerBoundary { boundary := 0.0; }
        @UpperBoundary { boundary := 30.0; }
        quotient real data 'speed';

        /**
         * The size of a model.
         */
        quotient integer data 'size-of-g';

        /**
         * The size of another model.
         */
        quotient integer data 'size-of-h';
}
