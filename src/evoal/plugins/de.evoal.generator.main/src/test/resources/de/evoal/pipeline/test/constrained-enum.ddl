import "definitions" from 'de.evoal.core.constraints';

/**
 * Data of an annotated enum for the tests of 'constraint-validation'.
 */
module 'de.evoal.pipeline.test.constrained-enum' {
    types:
        @Literature { keys := ["test"]; }
        nominal enum 'colour' ( red, green );
    data:
        data 'c' of enum 'colour';

        @UpperBoundary { boundary := 1.0; }
        quotient real data 'a';
}
