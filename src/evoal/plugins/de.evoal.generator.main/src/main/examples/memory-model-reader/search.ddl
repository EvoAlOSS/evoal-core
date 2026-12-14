import "definitions" from 'expressions';

/**
 * The data of the search and of the pipeline that reads its candidates.
 */
module 'search' {
    data:
        /**
         * The expression, the search variable.
         */
        data 'formula' of instance 'expression';

        /**
         * The number of objects of the expression, the objective of the search.
         */
        quotient integer data 'size';

        /**
         * The iteration of a candidate. Only the pipeline uses it.
         */
        ordinal integer data 'iteration';

        /**
         * The number of a candidate in the run. Only the pipeline uses it.
         */
        nominal integer data 'individual';

        /**
         * The number of objects of the expression, calculated by the pipeline.
         */
        quotient integer data 'calculated-size';

        /**
         * The depth of the expression, calculated by the pipeline.
         */
        quotient integer data 'calculated-depth';
}
