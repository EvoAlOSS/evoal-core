import "definitions" from 'de.evoal.core.math';

import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.local_search.optimisation';
import "definitions" from 'de.evoal.surrogate.optimisation';
import "definitions" from 'de.evoal.surrogate.adaption.interval.optimisation';

import "data" from 'surrogate';

// The hill climbing of search.ol with the prediction adapted by its prediction interval.
module 'adapted-search' {
    specify problem 'example-search' {
        search for data 'x:0'

        map with 'unknown-function' {}

        and minimise data 'y:0'

        document := ['candidates-per-iteration' {}, 'memory-model' {}];
    }

    configure 'local-search' for 'example-search' {
        'neighbour-choosing-strategy' := 'moore-neighbourhood' {
            'step-size' := ['variable' { var := data 'x:0'; val := 0.02; }];
            'neighbour-order' := 'neighbour-order.fixed';
        };
        'accepting-strategy' := 'hill-climber' {};
        'initialisation' := 'specify-candidates' {
            'candidate-list' := [
                'candidate' { 'values' := ['variable' { var := data 'x:0'; val := 0.6; }]; }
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

        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 20; } ];
    }
}
