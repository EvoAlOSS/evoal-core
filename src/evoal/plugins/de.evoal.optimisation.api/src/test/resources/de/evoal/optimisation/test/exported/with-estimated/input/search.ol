import "definitions" from 'de.evoal.optimisation.core';

import "data" from 'data';
import "data" from 'estimated';

module 'search' {
    specify problem 'local' {
        search for data 'x'

        map with 'unknown-function' {}

        and minimise data 'y'
    }
}
