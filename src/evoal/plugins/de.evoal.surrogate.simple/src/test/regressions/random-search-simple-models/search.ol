// Regression: a multi-model whose parts are the models of surrogate.simple, a line and a polynomial
//   of degree 5, read from a model file. The input of the polynomial is in [1000, 1010] and
//   prepared by 'z-score-normalisation'.
// model.pson was trained on 101 points without noise of the functions in surrogate.ddl, so the
//   search has to find their values.
import "definitions" from 'de.evoal.core.math';

import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.random_search.optimisation';
import "definitions" from 'de.evoal.surrogate.optimisation';

import "data" from 'surrogate';

module 'search' {
    specify problem 'regression' {
        search for data 'x:0', data 'x:1'

        map with 'unknown-function' {}

        and maximise data 'y:0', maximise data 'y:1'

        document := ['candidates-per-iteration' {}];
    }

    configure 'random-search' for 'regression' {
        'samples-per-iteration' := 10;
        'initialisation' := 'random-population' {};
        'comparator' := 'hierarchical-comparator' { order := [data 'y:0', data 'y:1']; };

        'optimisation-function' := 'surrogate' {
            'model-file' := "model.pson";
            'input-space' := [data 'x:0', data 'x:1'];
            'output-space' := [data 'y:0', data 'y:1'];
        };

        'stopping-criteria' := ['iteration-count' { 'maximum-iterations' := 2; }];
    }
}
