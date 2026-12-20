import "definitions" from 'de.evoal.core.constraints';
import "definitions" from 'formulas';

module search {
    data:
        /**
         * A formula about the signals.
         */
        data 'formula' of instance formula;

        /**
         * The speed of the vehicle.
         */
        @LowerBoundary { boundary := 0.0; }
        @UpperBoundary { boundary := 30.0; }
        quotient real data 'speed';

        /**
         * The rotational speed of the engine.
         */
        @LowerBoundary { boundary := 600.0; }
        @UpperBoundary { boundary := 6000.0; }
        quotient real data 'engine speed';

        /**
         * The time of the simulation.
         */
        @LowerBoundary { boundary := 0.0; }
        @UpperBoundary { boundary := 50.0; }
        quotient real data 'time';

        /**
         * The number of objects of the formula.
         */
        quotient integer data 'size';
}
