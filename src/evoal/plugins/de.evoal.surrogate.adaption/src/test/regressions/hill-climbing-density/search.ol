// Regression: hill climbing on a surrogate whose maximised prediction is adapted by the
// kernel density of input and prediction (kind 'both', the probability p of Plump et al. 2022
// with the range of the training values). #288 revises the formula v · p^r + (1 − p) / p^e.
// model.pson is the nearly constant SVR of the former adaption example; #288 chooses a new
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

        and maximise data 'y:0'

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

        'fitness-pipeline' := [
            'kernel-density' {
                kind := 'density-kind.both';
                exponent := 2.0;
                'root-exponent' := 1.0;
            }
        ];

        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 10; } ];
    }
}
