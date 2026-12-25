// The error of 'symbolic-regression-fitness' is real data. integer-error.ol breaks the rule.
import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.gp.genetic-programming';
import "definitions" from 'de.evoal.optimisation.gp.test.fitness.expressions';

import "data" from 'de.evoal.optimisation.gp.test.fitness.numbers';

module 'de.evoal.optimisation.gp.test.fitness.real-error' {
    specify problem 'regression-function-search' {
        search for data 'regression-function'

        map with 'symbolic-regression-fitness' {
            function := data 'regression-function';
            error := data 'error';
            measure := 'regression-error.sum-of-absolute-errors';
        }

        and minimise data 'error'

        given 'symbolic-regression' {
            inputs := data 'inputs';
            'fitness-cases' := "cases.csv";
            'target' := data 'y0';
        }
    }
}
