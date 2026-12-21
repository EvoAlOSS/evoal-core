// Regression: hill climbing in the one-exchange neighbourhood without any setting. The search space has no
// numbers, so 'number-neighbours' is not needed, and the order is random.
import "definitions" from 'de.evoal.core.math';

import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.local_search.optimisation';

import "data" from 'search';

module 'search' {
    specify problem 'regression' {
        search for data 'c', data 's', data 'b'

        map with 'search-space-distance' {
            'target' := [
                'variable' { var := data 'c'; val := 'colour.blue'; },
                'variable' { var := data 's'; val := 'size.large'; },
                'variable' { var := data 'b'; val := true; }
            ];
            mapping := [
                'mapping' { input := data 'c'; output := data 'c-distance'; },
                'mapping' { input := data 's'; output := data 's-distance'; },
                'mapping' { input := data 'b'; output := data 'b-distance'; }
            ];
        }

        and minimise data 'c-distance',
            minimise data 's-distance',
            minimise data 'b-distance'

        document := ['candidates-per-iteration' {}, 'best-candidate-per-iteration' {}];
    }

    configure 'local-search' for 'regression' {
        'neighbour-choosing-strategy' := 'one-exchange-neighbourhood' {};
        'accepting-strategy' := 'hill-climber' {};
        'initialisation' := 'specify-candidates' {
            'candidate-list' := [
                'candidate' {
                    'values' := [
                        'variable' { var := data 'c'; val := 'colour.red'; },
                        'variable' { var := data 's'; val := 'size.tiny'; },
                        'variable' { var := data 'b'; val := false; }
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
                    'variable' { var := data 'b-distance'; val := 1.0; }
                ];
                normalise := false;
            }
        ];
        'optimisation-function' := 'problem-function' {};
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 30; } ];
    }
}
