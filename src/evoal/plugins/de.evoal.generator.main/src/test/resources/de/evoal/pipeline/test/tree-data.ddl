import "definitions" from 'de.evoal.pipeline.test.trees';

/**
 * Models and numbers for the tests of the steps that read models.
 */
module 'de.evoal.pipeline.test.tree-data' {
    data:
        /**
         * The model of a candidate.
         */
        data 'f' of instance 'tree';

        /**
         * The objective.
         */
        quotient real data 'error';

        /**
         * Data that a run does not have.
         */
        quotient real data 'z';

        /**
         * The number of the iteration.
         */
        nominal integer data 'i';

        /**
         * The number of the individual.
         */
        nominal integer data 'id';

        /**
         * The number of the repetition.
         */
        nominal integer data 'r';

        /**
         * The number of the target.
         */
        nominal integer data 't';

        /**
         * The size of the model.
         */
        quotient integer data 'nodes';

        /**
         * The depth of the model.
         */
        quotient real data 'depth';
}
