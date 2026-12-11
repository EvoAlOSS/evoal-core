import "definitions" from 'de.evoal.pipeline.test.shapes';

/**
 * Structured data for the tests of 'constraint-validation'.
 */
module 'de.evoal.pipeline.test.constrained-structured' {
    data:
        /**
         * A rectangle with annotated attributes and a condition.
         */
        data 'r' of instance 'rectangle';

        /**
         * A small box, whose type and super type each have a condition of severity warning.
         */
        data 'b' of instance 'small-box';

        /**
         * Data whose type has an annotation that only the configuration checks.
         */
        data 'q' of instance 'requiring';

        /**
         * Data whose type has a condition on the configuration tree.
         */
        data 's' of instance 'selecting';

        /**
         * A frame with nested rectangles.
         */
        data 'f' of instance 'frame';

        /**
         * Data whose nested object has an annotation that only the configuration checks.
         */
        data 'h' of instance 'holder';

        /**
         * A tree of nodes, whose type contains itself.
         */
        data 'n' of instance 'node';

        /**
         * A grid whose cells are an array of arrays.
         */
        data 'g' of instance 'grid';
}
