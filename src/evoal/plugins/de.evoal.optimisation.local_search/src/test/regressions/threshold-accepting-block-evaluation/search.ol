// Regression: threshold accepting with geometric decrease in the one-exchange neighbourhood with fixed steps
//   and the default order (random), which evaluates the offered neighbours in blocks of 2. The run is
//   reproducible for this block size, but the random order makes it no twin of the sequential search.
import "definitions" from 'de.evoal.core.math';

import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.local_search.optimisation';

import "data" from 'search';

module 'search' {
    specify problem 'regression' {
        search for data 'c', data 's', data 'b', data 'n'

        map with 'search-space-distance' {
            'target' := [
                'variable' { var := data 'c'; val := 'colour.blue'; },
                'variable' { var := data 's'; val := 'size.large'; },
                'variable' { var := data 'b'; val := true; },
                'variable' { var := data 'n'; val := 13; }
            ];
            mapping := [
                'mapping' { input := data 'c'; output := data 'c-distance'; },
                'mapping' { input := data 's'; output := data 's-distance'; },
                'mapping' { input := data 'b'; output := data 'b-distance'; },
                'mapping' { input := data 'n'; output := data 'n-distance'; }
            ];
        }

        and minimise data 'c-distance',
            minimise data 's-distance',
            minimise data 'b-distance',
            minimise data 'n-distance'

        document := ['candidates-per-iteration' {}, 'best-candidate-per-iteration' {}];
    }

    configure 'local-search' for 'regression' {
        'neighbour-choosing-strategy' := 'one-exchange-neighbourhood' {
            'number-neighbours' := 'fixed-steps' {
                'step-size' := [ 'step' { var := data 'n'; size := 3; } ];
            };
        };
        'accepting-strategy' := 'threshold-accepting' {
            'initial-threshold' := 2.0;
            'decreasing-function' := 'geometric-decrease' { 'decrease-rate' := 0.5; };
        };
        'neighbour-evaluation' := 'block-evaluation' { 'block-size' := 2; };
        'initialisation' := 'specify-candidates' {
            'candidate-list' := [
                'candidate' {
                    'values' := [
                        'variable' { var := data 'c'; val := 'colour.red'; },
                        'variable' { var := data 's'; val := 'size.tiny'; },
                        'variable' { var := data 'b'; val := false; },
                        'variable' { var := data 'n'; val := 2; }
                    ];
                }
            ];
            'random' := false;
        };
        'comparator' := 'numeric-comparator' {};
        'fitness-pipeline' := [
            'weighted-sum' {
                weights := [
                    'variable' { var := data 'c-distance'; val := 1.0; },
                    'variable' { var := data 's-distance'; val := 1.0; },
                    'variable' { var := data 'b-distance'; val := 1.0; },
                    'variable' { var := data 'n-distance'; val := 1.0; }
                ];
                normalise := false;
            }
        ];
        'optimisation-function' := 'problem-function' {};
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 30; } ];
    }
}
