import "definitions" from 'de.evoal.optimisation.gp.genetic-programming';
import "definitions" from 'de.evoal.optimisation.gp.test.fitness.expressions';

module 'de.evoal.optimisation.gp.test.fitness.numbers' {
    data:
        /**
         * The expression to search.
         */
        data 'regression-function' of instance 'expression';

        /**
         * A real error.
         */
        quotient real data 'error';

        /**
         * An integer error, which 'symbolic-regression-fitness' cannot write.
         */
        quotient integer data 'count';

        /**
         * The inputs of the fitness cases.
         */
        data 'inputs' of instance 'regression-inputs';

        /**
         * The target of the fitness cases.
         */
        quotient real data 'y0';
}
