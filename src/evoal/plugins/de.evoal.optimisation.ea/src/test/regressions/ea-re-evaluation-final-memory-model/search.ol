// Regression: the EA of ea-re-evaluation with the best candidate so far by its current
// estimate and the final version of the memory model. The replacement keeps only the 2 best
// members for sure, so a good candidate can be re-evaluated and then leave the population. It can
// stay the best so far, and the memory model contains it (#378).
import "definitions" from 'de.evoal.core.math';

import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.pipeline.benchmarks';
import "definitions" from 'de.evoal.pipeline.optimisation';
import "definitions" from 'de.evoal.optimisation.ea.optimisation';

import "data" from 'search';

module 'search' {
    specify problem 'regression' {
        search for data 'x:0', data 'x:1', data 'x:2'

        map with 'benchmark-function' {
            'benchmarks' := [
                'benchmark-configuration' {
                    function := rastrigin {};
                    reads := [data 'x:0', data 'x:1', data 'x:2'];
                    writes := [data 'y:0'];
                }
            ];
        }

        and minimise data 'y:0'

        document := ['best-candidate-so-far' {}, 'memory-model' {}];
    }

    configure 'evolutionary-algorithm' for 'regression' {
        'size-of-population' := 20;
        'number-of-offspring' := 20;
        'initialisation' := 'random-population' {};
        'parent-selection' := 'random-selection' {};
        genotype := genotype {
            chromosomes := [
                'double-chromosome' {
                    features := [data 'x:0', data 'x:1', data 'x:2'];
                    recombination := [ 'single-point-crossover' { probability := 0.8; } ];
                    mutation := [ 'gaussian-mutation' { 'gene-probability' := 0.5; sigma := 0.2; } ];
                }
            ];
        };
        replacement := 'plus-replacement' {
            selection := 'elite-selection' { count := 2; rest := 'random-selection' {}; };
        };
        'boundary-handling' := 'boundary-handling.bounce';
        'comparator' := 'numeric-comparator' {};
        'optimisation-function' := 'noisy-function' {
            function := 'problem-function' {};
            'standard-deviation' := 2.0;
        };
        'evaluation-strategy' := 're-evaluation' {
            samples := 1;
            'best-so-far' := 'best-current-estimate' { 'minimum-samples' := 2; };
        };
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 10; } ];
    }
}
