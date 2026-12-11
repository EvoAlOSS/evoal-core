import "definitions" from 'de.evoal.optimisation.gp.genetic-programming';
import "definitions" from 'gp-two-inputs';

module 'gp-two-inputs' {
    data:
        /**
         * The expression to search.
         */
        data 'regression-function' of instance 'expression';

        /**
         * The error of the expression on the fitness cases.
         */
        quotient real data 'error';

        /**
         * The inputs of the fitness cases, whose attributes name the columns.
         */
        data 'inputs' of instance 'regression-inputs';

        /**
         * The target of the fitness cases.
         */
        quotient real data 'y0';
}
