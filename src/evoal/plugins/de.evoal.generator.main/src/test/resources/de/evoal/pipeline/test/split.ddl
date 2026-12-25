/**
 * Data of the tests of the split: rows of traces, each with a label.
 */
module 'de.evoal.pipeline.test.split' {
    data:
        /**
         * A measured value.
         */
        quotient real data 'x';

        /**
         * A second measured value, e.g. a second feature of a Kennard-Stone split.
         */
        cardinal real data 'y';

        /**
         * The trace that the row belongs to, the groups of a split.
         */
        nominal integer data 'trace';

        /**
         * The label of the trace, the strata of a split.
         */
        nominal integer data 'label';
}
