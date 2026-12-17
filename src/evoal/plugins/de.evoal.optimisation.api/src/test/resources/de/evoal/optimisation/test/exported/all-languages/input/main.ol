import "definitions" from 'de.evoal.optimisation.core';
import "data" from 'same-name';
import "optimisation" from 'empty';
import "data" from 'other.same-name';
import "data" from 'unused';

module main {
    specify problem 'local' {
        search for data 'x'
        map with 'unknown-function' {}
        and minimise data 'y'
    }
}
