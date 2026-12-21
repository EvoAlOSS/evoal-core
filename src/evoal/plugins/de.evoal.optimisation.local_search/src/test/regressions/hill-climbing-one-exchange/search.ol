// Regression: hill climbing in the one-exchange neighbourhood with fixed steps and the fixed order. The step
// of 'n' is 3, so the search ends next to the target of 'n'.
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
            'neighbour-order' := 'neighbour-order.fixed';
        };
        'accepting-strategy' := 'hill-climber' {};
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
