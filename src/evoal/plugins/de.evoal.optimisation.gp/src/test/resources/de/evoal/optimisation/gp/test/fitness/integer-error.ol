// The error of 'symbolic-regression-fitness' is integer data, which the function cannot write.
// real-error.ol is the same configuration with real data and has no error.
import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.gp.genetic-programming';
import "definitions" from 'de.evoal.optimisation.gp.test.fitness.expressions';

import "data" from 'de.evoal.optimisation.gp.test.fitness.numbers';

module 'de.evoal.optimisation.gp.test.fitness.integer-error' {
    specify problem 'regression-function-search' {
        search for data 'regression-function'

        map with 'symbolic-regression-fitness' {
            function := data 'regression-function';
            error := data 'count';
            measure := 'regression-error.sum-of-absolute-errors';
        }

        and minimise data 'count'

        given 'symbolic-regression' {
            inputs := data 'inputs';
            'fitness-cases' := "cases.csv";
            'target' := data 'y0';
        }
    }
}
