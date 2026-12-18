import "definitions" from 'de.evoal.optimisation.test.paths.types';

import "data" from 'de.evoal.optimisation.test.paths.data';

import "optimisation" from 'de.evoal.optimisation.test.paths.problem';

module de.evoal.optimisation.test.paths.configuration {
    configure 'test-algorithm' for 'p' {
        'swarm' := 'swarm' {};
        'mover' := 'special-mover' {};
        'criteria' := [
            'count-criterion' { 'maximum' := 100; },
            'any-of' { 'criteria' := [ 'count-criterion' { 'maximum' := 50; },
                                       'any-of' { 'criteria' := [ 'count-criterion' {} ]; } ]; },
            'all-of' { 'criteria' := [ 'count-criterion' { 'maximum' := 1; } ]; }
        ];
        'features' := [ data 'x', data 'y' ];
        'others' := [ data 'bounded', data 'positive', data 'colour' ];
        'enums' := [ data 's' ];
        'decreases' := [ 'decrease' { 'iterations' := 10; }, 'decrease' { 'iterations' := 9; } ];
    }
}
