// Regression: hill climbing towards the minimum -6.0 of the Forrester function on the SVR of the
// example surrogate.adaption-search, which the 'problem-function' finds in the problem. The kernel
// density of the training outputs at the prediction adapts the distance from the target (kind
// 'target-based', the use case of Plump et al. 2022). The search stops at 0.70, next to the gap of
// the training data, where the search without adaption walks on to 0.78.
import "definitions" from 'de.evoal.core.math';

import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.local_search.optimisation';
import "definitions" from 'de.evoal.surrogate.optimisation';

import "definitions" from 'de.evoal.surrogate.adaption.density.optimisation';

import "data" from 'surrogate';

module 'search' {
    specify problem 'regression' {
        search for data 'x:0'

        map with 'surrogate' {
            'model-file' := "model.pson";
            'input-space' := [data 'x:0'];
            'output-space' := [data 'y:0'];
        }

        and optimise data 'y:0' towards -6.0 with distance {}

        document := ['candidates-per-iteration' {}, 'memory-model' {}];
    }

    configure 'local-search' for 'regression' {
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

        'optimisation-function' := 'problem-function' {};

        'fitness-pipeline' := [
            'kernel-density' {
                kind := 'density-kind.target-based';
                exponent := 2.0;
                'root-exponent' := 1.0;
            }
        ];

        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 10; } ];
    }
}
