import "definitions" from 'de.evoal.core.math';

import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.local_search.optimisation';

import "data" from 'search';

module 'search' {
    specify problem 'bicycle' {
        search for data 'frame', data 'size', data 'gears'

        // the distance of every variable to its target value
        map with 'search-space-distance' {
            'target' := [
                'variable' { var := data 'frame'; val := 'material.aluminium'; },
                'variable' { var := data 'size'; val := 'frame-size.extra small'; },
                'variable' { var := data 'gears'; val := 11; }
            ];
            mapping := [
                'mapping' { input := data 'frame'; output := data 'frame-distance'; },
                'mapping' { input := data 'size'; output := data 'size-distance'; },
                'mapping' { input := data 'gears'; output := data 'gears-distance'; }
            ];
        }

        and minimise data 'frame-distance', minimise data 'size-distance', minimise data 'gears-distance'

        // one row per iteration: the current candidate, and the number of evaluations so far
        document := ['candidates-per-iteration' {}, 'metrics-per-iteration' {}];
    }

    configure 'local-search' for 'bicycle' {
        // neighbours: another material, the next or previous size, or one gear more or less
        'neighbour-choosing-strategy' := 'one-exchange-neighbourhood' {
            // only the numbers have a step
            'number-neighbours' := 'fixed-steps' {
                'step-size' := [ 'step' { var := data 'gears'; size := 1; } ];
            };
        };

        // accept only better neighbours
        'accepting-strategy' := 'hill-climber' {};

        'initialisation' := 'specify-candidates' {
            'candidate-list' := [
                'candidate' {
                    'values' := [
                        'variable' { var := data 'frame'; val := 'material.bamboo'; },
                        'variable' { var := data 'size'; val := 'frame-size.large'; },
                        'variable' { var := data 'gears'; val := 18; }
                    ];
                }
            ];
            'random' := false;
        };

        'comparator' := 'numeric-comparator' {};

        // another material counts as much as a size or gears that are 5 steps away
        'fitness-pipeline' := [
            'weighted-sum' {
                weights := [
                    'variable' { var := data 'frame-distance'; val := 5.0; },
                    'variable' { var := data 'size-distance'; val := 1.0; },
                    'variable' { var := data 'gears-distance'; val := 1.0; }
                ];
                normalise := false;
            }
        ];
        'optimisation-function' := 'problem-function' {};
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 100; } ];
    }
}
