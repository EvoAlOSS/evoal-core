// Regression: random search with a constraint check. A sample that violates x_0 + x_1 >= 1 is
// resampled before the evaluation, so it costs no evaluation. The memory model records the steps
// of every iteration with the check, and the number of samples of every resampled candidate.
import "definitions" from 'de.evoal.core.math';

import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.pipeline.benchmarks';
import "definitions" from 'de.evoal.pipeline.optimisation';
import "definitions" from 'de.evoal.optimisation.random_search.optimisation';

import "data" from 'search';

module 'search' {
    specify problem 'regression' {
        search for data 'x:0', data 'x:1'

        map with 'benchmark-function' {
            'benchmarks' := [
                'benchmark-configuration' {
                    function := rastrigin {};
                    reads := [data 'x:0', data 'x:1'];
                    writes := [data 'y:0'];
                }
            ];
        }

        and minimise data 'y:0'

        document := ['memory-model' { 'steps' := true; }];
    }

    configure 'random-search' for 'regression' {
        'samples-per-iteration' := 4;
        'initialisation' := 'random-population' {};
        'candidate-checks' := [
            'constraint-check' {
                group := "budget";
                reaction := 'check-reaction.resample';
                'replacement-source' := 'random-population' {};
            }
        ];
        'comparator' := 'numeric-comparator' {};
        'optimisation-function' := 'problem-function' {};

        'stopping-criteria' := [
            'iteration-count' { 'maximum-iterations' := 2; }
        ];
    }
}
