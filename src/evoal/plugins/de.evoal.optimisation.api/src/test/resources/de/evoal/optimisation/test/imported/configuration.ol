import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.test.imported.algorithm';

import "data" from 'de.evoal.optimisation.test.imported.data';

import "optimisation" from 'de.evoal.optimisation.test.imported.problem';

module de.evoal.optimisation.test.imported.configuration {
    configure 'test-algorithm' for 'sphere' {
        'initialisation' := 'random-population' {};
        'optimisation-function' := 'problem-function' {};
        'comparator' := 'numeric-comparator' {};
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 10; } ];
    }
}
