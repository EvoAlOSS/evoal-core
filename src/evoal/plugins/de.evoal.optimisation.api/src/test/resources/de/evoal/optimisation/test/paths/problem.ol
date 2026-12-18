import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.test.paths.types';

import "data" from 'de.evoal.optimisation.test.paths.data';

module de.evoal.optimisation.test.paths.problem {
    specify 'test-problem' 'p' {
        search for data 'x', data 'y'

        map with 'unknown-function' {}

        and minimise data 'z'
    }
}
