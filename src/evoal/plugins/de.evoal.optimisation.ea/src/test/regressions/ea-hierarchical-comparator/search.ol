// Regression: the hierarchical comparator on two objectives in opposite directions (minimise
// the Rosenbrock function, maximise the weighted sphere). It compares the weighted sphere first
// and the Rosenbrock function only on equal values, so the best candidate is the one with the
// largest weighted sphere. The order is read from the configuration (#377).
import "definitions" from 'de.evoal.core.math';

import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.pipeline.benchmarks';
import "definitions" from 'de.evoal.pipeline.optimisation';
import "definitions" from 'de.evoal.optimisation.ea.optimisation';

import "data" from 'search';

module 'search' {
    specify problem 'regression' {
        search for data 'x:0', data 'x:1'

        map with 'benchmark-function' {
            'benchmarks' := [
                'benchmark-configuration' {
                    function := rosenbrock {};
                    reads := [data 'x:0', data 'x:1'];
                    writes := [data 'y:0'];
                },
                'benchmark-configuration' {
                    function := 'weighted-sphere' {};
                    reads := [data 'x:0', data 'x:1'];
                    writes := [data 'y:1'];
                }
            ];
        }

        and minimise data 'y:0', maximise data 'y:1'

        document := ['best-candidate-per-iteration' {}, 'memory-model' {}];
    }

    configure 'evolutionary-algorithm' for 'regression' {
        'size-of-population' := 20;
        'number-of-offspring' := 10;
        'initialisation' := 'random-population' {};
        genotype := genotype {
            chromosomes := [
                'double-chromosome' {
                    features := [data 'x:0', data 'x:1'];
                    recombination := [ 'uniform-crossover' {} ];
                    mutation := [ 'gaussian-mutation' { sigma := 0.1; } ];
                }
            ];
        };
        'parent-selection' := 'tournament-selection' {};
        replacement := 'plus-replacement' {
            selection := 'elite-selection' { count := 20; rest := 'random-selection' {}; };
        };
        'boundary-handling' := 'boundary-handling.bounce';
        'comparator' := 'hierarchical-comparator' { order := [data 'y:1', data 'y:0']; };
        'optimisation-function' := 'problem-function' {};
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 10; } ];
    }
}
