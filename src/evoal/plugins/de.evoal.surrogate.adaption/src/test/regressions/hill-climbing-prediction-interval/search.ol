// Regression: hill climbing on an SVR surrogate whose minimised prediction is adapted by
// the width of its prediction interval. #288 revises the formula 2 · v² / width.
// model.pson is the nearly constant SVR of the former adaption example. #288 chooses a new
// model together with the new formulas.
import "definitions" from 'de.evoal.core.math';

import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.local_search.optimisation';
import "definitions" from 'de.evoal.surrogate.optimisation';

import "definitions" from 'de.evoal.surrogate.adaption.density.optimisation';
import "definitions" from 'de.evoal.surrogate.adaption.interval.optimisation';

import "data" from 'surrogate';

module 'search' {
    specify problem 'regression' {
        search for data 'x:0'

        map with 'unknown-function' {}

        and minimise data 'y:0'

        document := ['candidates-per-iteration' {}, 'memory-model' {}];
    }

    configure 'local-search' for 'regression' {
        'neighbour-choosing-strategy' := 'moore-neighbourhood' {
            'step-size' := ['variable' { var := data 'x:0'; val := 0.2; }];
            'neighbour-order' := 'neighbour-order.fixed';
        };
        'accepting-strategy' := 'hill-climber' {};
        'initialisation' := 'specify-candidates' {
            'candidate-list' := [
                'candidate' { 'values' := ['variable' { var := data 'x:0'; val := 1.0; }]; }
            ];
            'random' := false;
        };
        'comparator' := 'numeric-comparator' {};

        'optimisation-function' := 'surrogate' {
            'model-file' := "model.pson";
            'input-space' := [data 'x:0'];
            'output-space' := [data 'y:0'];
        };

        // a 90 % interval, z = 1.645, with which the references were made
        'fitness-pipeline' := ['prediction-interval' { 'confidence-level' := 0.9; }];

        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 10; } ];
    }
}
