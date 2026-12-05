import "definitions" from 'de.evoal.core.junit.dsl.valid.types';

import "data" from 'de.evoal.core.junit.dsl.valid.data';

module 'de.evoal.core.junit.dsl.valid.search' {
    specify 'test-problem' 'test' {
        search for data 'x'

        map with 'test-function' {}

        and minimise data 'y'
    }
}
