// Regression: simulated annealing in the one-exchange neighbourhood, which draws one of all neighbours.
import "definitions" from 'de.evoal.core.math';

import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.local_search.optimisation';

import "data" from 'search';

module 'search' {
    specify problem 'regression' {
        search for data 'c', data 's', data 'b', data 'x'

        map with 'search-space-distance' {
            'target' := [
                'variable' { var := data 'c'; val := 'colour.black'; },
                'variable' { var := data 's'; val := 'size.small'; },
                'variable' { var := data 'b'; val := true; },
                'variable' { var := data 'x'; val := 2.0; }
            ];
            mapping := [
                'mapping' { input := data 'c'; output := data 'c-distance'; },
                'mapping' { input := data 's'; output := data 's-distance'; },
                'mapping' { input := data 'b'; output := data 'b-distance'; },
                'mapping' { input := data 'x'; output := data 'x-distance'; }
            ];
        }

        and minimise data 'c-distance',
            minimise data 's-distance',
            minimise data 'b-distance',
            minimise data 'x-distance'

        document := ['candidates-per-iteration' {}, 'best-candidate-per-iteration' {}];
    }

    configure 'local-search' for 'regression' {
        'neighbour-choosing-strategy' := 'one-exchange-neighbourhood' {
            'number-neighbours' := 'fixed-steps' {
                'step-size' := [ 'step' { var := data 'x'; size := 0.5; } ];
            };
        };
        'accepting-strategy' := 'simulated-annealing' {
            'initial-temperature' := 2.0;
            'decreasing-function' := 'geometric-decrease' { 'decrease-rate' := 0.95; };
            'acceptance-probability' := 'metropolis-criterion' {};
        };
        'initialisation' := 'specify-candidates' {
            'candidate-list' := [
                'candidate' {
                    'values' := [
                        'variable' { var := data 'c'; val := 'colour.green'; },
                        'variable' { var := data 's'; val := 'size.huge'; },
                        'variable' { var := data 'b'; val := false; },
                        'variable' { var := data 'x'; val := -3.0; }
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
                    'variable' { var := data 'x-distance'; val := 1.0; }
                ];
                normalise := false;
            }
        ];
        'optimisation-function' := 'problem-function' {};
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 60; } ];
    }
}
