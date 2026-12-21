import "definitions" from 'de.evoal.optimisation.core';

import "data" from 'de.evoal.optimisation.test.constants.search';

/**
 * A problem whose constraint and linkage are written with constants.
 */
module 'de.evoal.optimisation.test.constants.search' {
    specify problem 'constrained' {
        search for data 'x0', data 'x1'
        map with 'unknown-function' {}
        and minimise data 'loss'
    }
}
