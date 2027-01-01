// Regression: the regression ea-maximum-age with the final version of the memory model instead of
// the steps version. Both have to keep the same configuration apart from the writers in
// 'document': the lineage graph of EvoAl Workbench collapses the steps version, and its tests
// compare the result with this final version. Here they also compare the replacements of
// 'maximum-age'.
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

        document := ['memory-model' {}];
    }

    configure 'evolutionary-algorithm' for 'regression' {
        'size-of-population' := 10;
        'number-of-offspring' := 10;
        'initialisation' := 'random-population' {};
        genotype := genotype {
            chromosomes := [
                'double-chromosome' {
                    features := [data 'x:0', data 'x:1', data 'x:2'];
                    recombination := [ 'sbx-crossover' { probability := 0.9; } ];
                    mutation := [ 'polynomial-mutation' {} ];
                }
            ];
        };
        'parent-selection' := 'linear-ranking-selection' { 'eta-minus' := 0.5; };
        replacement := 'plus-replacement' {
            selection := 'elite-selection' { count := 2; rest := 'truncation-selection' { threshold := 0.5; }; };
        };
        'candidate-checks' := [
            'maximum-age' {
                iterations := 3;
                reaction := 'check-reaction.replace';
                'replacement-source' := 'random-population' {};
            }
        ];
        'comparator' := 'numeric-comparator' {};
        'optimisation-function' := 'problem-function' {};
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 12; } ];
    }
}
