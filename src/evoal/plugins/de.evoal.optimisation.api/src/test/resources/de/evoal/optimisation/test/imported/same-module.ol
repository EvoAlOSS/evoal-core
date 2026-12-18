import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.test.imported.algorithm';

import "data" from 'de.evoal.optimisation.test.imported.data';

module 'de.evoal.optimisation.test.imported.same-module' {
    specify problem 'local' {
        search for data 'x'

        map with 'unknown-function' {}

        and minimise data 'y'
    }

    configure 'test-algorithm' for 'local' {
        'initialisation' := 'random-population' {};
        'optimisation-function' := 'problem-function' {};
        'comparator' := 'numeric-comparator' {};
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 10; } ];
    }
}
