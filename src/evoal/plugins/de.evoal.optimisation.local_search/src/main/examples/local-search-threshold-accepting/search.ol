import "definitions" from 'de.evoal.core.math';

import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.pipeline.benchmarks';
import "definitions" from 'de.evoal.pipeline.optimisation';
import "definitions" from 'de.evoal.optimisation.local_search.optimisation';

import "data" from 'search';

module 'search' {
    specify problem 'rastrigin' {
        search for data 'x:0', data 'x:1'

        map with 'benchmark-function' {
            'benchmarks' := [
                'benchmark-configuration' { function := rastrigin {}; reads := [data 'x:0', data 'x:1']; writes := [data 'y:0']; }
            ];
        }

        and minimise data 'y:0'

        // one row per iteration: the current candidate
        document := ['candidates-per-iteration' {}];
    }

    configure 'local-search' for 'rastrigin' {
        // neighbours: every combination of -0.5, 0 and +0.5 per variable, offered in random order
        'neighbour-choosing-strategy' := 'moore-neighbourhood' {
            'step-size' := [
                'variable' { var := data 'x:0'; val := 0.5; },
                'variable' { var := data 'x:1'; val := 0.5; }
            ];
        };

        // accept worse neighbours if they are worse by less than the threshold
        'accepting-strategy' := 'threshold-accepting' {
            'initial-threshold' := 25.0;

            // the threshold falls linearly to 0 within 300 iterations
            'decreasing-function' := 'linear-decrease' { 'iterations' := 300; };
        };

        // all local search examples start at the same point
        'initialisation' := 'specify-candidates' {
            'candidate-list' := [
                'candidate' { 'values' := [ 'variable' { var := data 'x:0'; val := 4.5; }, 'variable' { var := data 'x:1'; val := -4.5; } ]; }
            ];
            'random' := false;
        };

        'comparator' := 'numeric-comparator' {};
        'optimisation-function' := 'problem-function' {};

        // stops at the iteration limit or as soon as the best candidate so far is below 0.01
        'stopping-criteria' := [
            'iteration-count' { 'maximum-iterations' := 300; },
            'target-value' { 'objective' := data 'y:0'; 'target' := 0.01; }
        ];
    }
}
