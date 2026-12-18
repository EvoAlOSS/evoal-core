import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.pipeline.optimisation';
import "definitions" from 'de.evoal.optimisation.local_search.optimisation';

import "data" from 'de.evoal.optimisation.local_search.test.linear.data';

module 'de.evoal.optimisation.local_search.test.linear.nested-any-of' {
    specify problem 'p' {
        search for data 'x'

        map with 'unknown-function' {}

        and minimise data 'y'
    }

    configure 'local-search' for 'p' {
        'accepting-strategy' := 'simulated-annealing' {
            'decreasing-function' := 'linear-decrease' { 'iterations' := 10; };
            'initial-temperature' := 40.0;
            'acceptance-probability' := 'metropolis-criterion' {};
        };
        'neighbour-choosing-strategy' := 'moore-neighbourhood' {
            'step-size' := [ 'variable' { var := data 'x'; val := 0.5; } ];
        };
        'initialisation' := 'specify-candidates' {
            'candidate-list' := [ 'candidate' { 'values' := [ 'variable' { var := data 'x'; val := 0.0; } ]; } ];
            'random' := false;
        };
        'comparator' := 'numeric-comparator' {};
        'optimisation-function' := 'problem-function' {};
        'stopping-criteria' := [
            'evaluation-budget' { 'maximum-evaluations' := 100; },
            'any-of' {
                criteria := [
                    stagnation { iterations := 3; measure := 'best-fitness' {}; },
                    'any-of' { criteria := [ 'iteration-count' { 'maximum-iterations' := 5; } ]; }
                ];
            }
        ];
    }
}
